package com.aslen.app.web

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aslen.app.BuildConfig
import com.aslen.app.ui.AslenViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.LinkedHashMap

private enum class PendingImageTarget {
    ANALYZE,
    COMPARE_A,
    COMPARE_B
}

private const val ASLEN_UI_ASSET_URL = "file:///android_asset/aslen_ui.html"
private const val ASLEN_ASSET_PREFIX = "file:///android_asset/"
private const val THUMB_MAX_PX = 480
private const val THUMB_JPEG_QUALITY = 75
private const val MAX_THUMB_CACHE_ENTRIES = 24
private const val MAX_TOPIC_3D_CACHE_ENTRIES = 16
private const val TOPIC_3D_MAX_PX = 512
private const val TOPIC_3D_JPEG_QUALITY = 84
private const val MAX_BASE64_BYTES = 220_000

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AslenWebViewScreen(
    vm: AslenViewModel,
    onShareFile: (File, String) -> Boolean,
    onOpenExternalUrl: (String) -> Unit,
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.uiState.collectAsState()
    val isSpeaking by vm.ttsManager.isSpeaking.collectAsState()
    val isSynthesizing by vm.ttsManager.isSynthesizing.collectAsState()

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var statePushToken by remember { mutableIntStateOf(0) }
    var pendingTarget by remember { mutableStateOf(PendingImageTarget.ANALYZE) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val thumbCache = remember {
        object : LinkedHashMap<String, String>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
                return size > MAX_THUMB_CACHE_ENTRIES
            }
        }
    }
    val topic3dCache = remember {
        object : LinkedHashMap<String, String>(12, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
                return size > MAX_TOPIC_3D_CACHE_ENTRIES
            }
        }
    }

    val safeShareFile: (File, String) -> Unit = { file, mime ->
        if (!onShareFile(file, mime)) {
            vm.showMessage("Paylaşım penceresi açılamadı")
        }
    }

    fun handlePickedUri(target: PendingImageTarget, uri: Uri) {
        when (target) {
            PendingImageTarget.ANALYZE -> vm.analyzeImageUri(uri, "")
            PendingImageTarget.COMPARE_A -> vm.setCompareImage(isSlotA = true, uri = uri)
            PendingImageTarget.COMPARE_B -> vm.setCompareImage(isSlotA = false, uri = uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            handlePickedUri(pendingTarget, uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            handlePickedUri(pendingTarget, uri)
        }
    }

    fun launchCameraCapture(target: PendingImageTarget) {
        runCatching {
            val prefix = if (target == PendingImageTarget.ANALYZE) "aslen_cam_" else "aslen_cmp_"
            val photoFile = File.createTempFile(prefix, ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingTarget = target
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            vm.showMessage("Kamera açılamadı")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    DisposableEffect(Unit) {
        vm.onNotificationPermissionNeeded = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        onDispose {
            vm.onNotificationPermissionNeeded = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture(pendingTarget)
        } else {
            vm.showMessage("Kamera izni gerekli; galeriden seçebilirsiniz.")
        }
    }

    fun startImagePicker(target: PendingImageTarget, source: String) {
        pendingTarget = target
        if (source == "camera") {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                launchCameraCapture(target)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        } else {
            galleryLauncher.launch("image/*")
        }
    }

    val bridge = remember(vm) {
        WebAppBridge(
            vm = vm,
            onRequestInitialState = {
                statePushToken += 1
            },
            onPickImage = { source ->
                startImagePicker(PendingImageTarget.ANALYZE, source)
            },
            onPickCompareImage = { slot, source ->
                val target = if (slot == "B") PendingImageTarget.COMPARE_B else PendingImageTarget.COMPARE_A
                startImagePicker(target, source)
            },
            onSharePoster = { resultId ->
                scope.launch {
                    val file = vm.createPosterFile(resultId.ifBlank { null })
                    if (file != null) {
                        safeShareFile(file, "image/png")
                    } else {
                        vm.showMessage("Paylaşım kartı hazırlanamadı")
                    }
                }
            },
            onExportKaggleZip = {
                if (vm.uiState.value.history.isEmpty()) {
                    vm.showMessage("Dışa aktarılacak kayıt yok")
                } else {
                    scope.launch {
                        val zip = vm.createKaggleZipFile()
                        if (zip != null) {
                            safeShareFile(zip, "application/zip")
                        } else {
                            vm.showMessage("ZIP paketi hazırlanamadı")
                        }
                    }
                }
            },
            onOpenExternalUrl = onOpenExternalUrl
        )
    }

    LaunchedEffect(state, isSpeaking, isSynthesizing, pageLoaded, statePushToken) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect

        val jsonPayload = withContext(Dispatchers.Default) {
            val imgADataUrl = state.compareBitmapA?.let { encodeBitmapToDataUrl(it) }
            val imgBDataUrl = state.compareBitmapB?.let { encodeBitmapToDataUrl(it) }
            val hasApiKey = WebAppBridge.hasUsableGeminiKey(state.settings)
            AslenStateJsonSerializer.serializeState(
                activeProfile = state.activeProfile,
                showOnboarding = !state.settings.hasCompletedOnboarding || state.isReplayingOnboarding,
                isAnalyzing = state.isAnalyzing,
                analyzeStepIndex = state.analyzeStepIndex,
                analyzeStepText = state.analyzeStepText,
                isScanningKaggle = state.isScanningKaggle,
                isSpeaking = isSpeaking,
                isSynthesizing = isSynthesizing,
                currentResult = state.currentResult,
                history = state.history,
                checkedStepsByResult = state.checkedStepsByResult,
                hasImageA = state.compareBitmapA != null,
                hasImageB = state.compareBitmapB != null,
                imageADataUrl = imgADataUrl,
                imageBDataUrl = imgBDataUrl,
                compareGoal = state.compareGoal,
                isComparing = state.isComparing,
                compareResult = state.compareResult,
                compareError = state.compareError,
                settings = state.settings,
                hasApiKey = hasApiKey,
                versionName = BuildConfig.VERSION_NAME,
                resolveImageDataUrl = { path -> resolveCachedFileThumbnail(path, thumbCache) },
                resolveTopic3dDataUrl = { path ->
                    resolveCachedFileThumbnail(path, topic3dCache, TOPIC_3D_MAX_PX, TOPIC_3D_JPEG_QUALITY)
                },
                isTestingApiKey = state.isTestingApiKey,
                apiKeyTestOk = state.apiKeyTestOk,
                apiKeyTestMessage = state.apiKeyTestMessage,
                update = state.update
            )
        }
        val quoted = AslenStateJsonSerializer.quoteForJs(jsonPayload)
        webView.evaluateJavascript("window.__aslenReceiveState && window.__aslenReceiveState($quoted)", null)
    }

    LaunchedEffect(state.snackbarMessage, pageLoaded) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        val webView = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        val quoted = AslenStateJsonSerializer.quoteForJs(msg)
        webView.evaluateJavascript("window.__aslenToast && window.__aslenToast($quoted)", null)
        vm.clearSnackbar()
    }

    BackHandler(enabled = true) {
        val webView = webViewRef
        if (webView == null) {
            onExitApp()
            return@BackHandler
        }
        webView.evaluateJavascript("window.__aslenHandleBack ? !!window.__aslenHandleBack() : false") { result ->
            if (result != "true") {
                onExitApp()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.removeJavascriptInterface("AslenNative")
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101012))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        factory = { ctx ->
            WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(0xFF101012.toInt())
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = true
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    mediaPlaybackRequiresUserGesture = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                    textZoom = 100
                }

                addJavascriptInterface(bridge, "AslenNative")

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url?.toString().orEmpty()
                        if (url.startsWith(ASLEN_ASSET_PREFIX)) {
                            return false
                        }
                        if (WebAppBridge.isAllowedExternalUrl(url)) {
                            onOpenExternalUrl(url)
                        }
                        return true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        pageLoaded = true
                        statePushToken += 1
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        if (BuildConfig.DEBUG && consoleMessage != null) {
                            Log.d(
                                "AslenWebView",
                                "${consoleMessage.messageLevel()}: ${consoleMessage.message()} " +
                                    "(${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                            )
                        }
                        return true
                    }
                }

                loadUrl(ASLEN_UI_ASSET_URL)
                webViewRef = this
            }
        }
    )
}

private fun resolveCachedFileThumbnail(
    imagePath: String?,
    cache: MutableMap<String, String>,
    maxDimPx: Int = THUMB_MAX_PX,
    jpegQuality: Int = THUMB_JPEG_QUALITY
): String? {
    if (imagePath.isNullOrBlank()) return null
    val file = File(imagePath)
    if (!file.exists() || !file.isFile) return null
    val cacheKey = "${file.absolutePath}|${file.lastModified()}|${file.length()}"
    synchronized(cache) {
        cache[cacheKey]?.let { return it }
    }
    val decoded = decodeThumbnailBitmap(file, maxDimPx) ?: return null
    val dataUrl = try {
        encodeBitmapToDataUrl(decoded, maxDimPx, jpegQuality)
    } finally {
        decoded.recycle()
    }
    if (dataUrl != null) {
        synchronized(cache) {
            cache[cacheKey] = dataUrl
        }
    }
    return dataUrl
}

private fun decodeThumbnailBitmap(file: File, maxDimTarget: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (maxDim / sample > maxDimTarget) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(file.absolutePath, opts)
}.getOrNull()

private fun encodeBitmapToDataUrl(
    bitmap: Bitmap,
    maxDimPx: Int = THUMB_MAX_PX,
    jpegQuality: Int = THUMB_JPEG_QUALITY
): String? = runCatching {
    if (bitmap.isRecycled) return@runCatching null
    val scaled = scaleDownIfNeeded(bitmap, maxDimPx)
    val shouldRecycleScaled = scaled !== bitmap
    try {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
        val bytes = baos.toByteArray()
        if (bytes.isEmpty() || bytes.size > MAX_BASE64_BYTES) {
            val lowerBaos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 52, lowerBaos)
            val lowerBytes = lowerBaos.toByteArray()
            if (lowerBytes.isEmpty() || lowerBytes.size > MAX_BASE64_BYTES) return@runCatching null
            "data:image/jpeg;base64," + Base64.encodeToString(lowerBytes, Base64.NO_WRAP)
        } else {
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    } finally {
        if (shouldRecycleScaled) scaled.recycle()
    }
}.getOrNull()

private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
}
