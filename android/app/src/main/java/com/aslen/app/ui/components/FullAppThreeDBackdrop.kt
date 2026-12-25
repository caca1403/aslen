package com.aslen.app.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Tüm uygulamanın görsel katmanı TEK bir Three.js sahnesidir:
 * "kanıt masası" (kağıt dosya, polaroidler, büyüteç, damga, veri sütunları).
 * Her ekran (İncele / Kıyasla / Dosyalarım / Ayarlar / Sonuç) aynı sahnede
 * kamera hareketiyle karşılanır; Compose katmanı yalnızca metin ve
 * dokunma işlevlerini taşır.
 *
 * Not: Android 14+ WebView'da LAYER_TYPE_HARDWARE zorlamak Compose
 * AndroidView içinde WebGL framebuffer'ı siyah bırakabildiği için
 * varsayılan donanım katmanı kullanılır.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FullAppThreeDBackdrop(
    sceneMode: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(Color.parseColor(if (isDark) "#171411" else "#F3ECDC"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    isClickable = false
                    isFocusable = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            view?.evaluateJavascript(
                                "if(window.setAslenScene) window.setAslenScene('$sceneMode', $isDark);",
                                null
                            )
                        }
                    }
                    loadUrl("file:///android_asset/full_stage_3d.html")
                }
            },
            update = { webView ->
                webView.evaluateJavascript(
                    "if(window.setAslenScene) window.setAslenScene('$sceneMode', $isDark);",
                    null
                )
            }
        )
        content()
    }
}
