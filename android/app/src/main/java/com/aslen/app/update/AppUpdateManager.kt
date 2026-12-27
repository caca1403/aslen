package com.aslen.app.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aslen.app.MainActivity
import com.aslen.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Uygulama içi güncelleme akışının arayüze yansıyan durumu. */
data class AppUpdateState(
    val status: String = STATUS_IDLE,
    val currentVersion: String = "",
    val latestVersion: String = "",
    val notes: String = "",
    val releaseUrl: String = "",
    val progress: Int = 0,
    val message: String = "",
    val apkSize: Long = 0L,
    val checkedAt: Long = 0L
) {
    companion object {
        const val STATUS_IDLE = "IDLE"
        const val STATUS_CHECKING = "CHECKING"
        const val STATUS_UP_TO_DATE = "UP_TO_DATE"
        const val STATUS_AVAILABLE = "AVAILABLE"
        const val STATUS_DOWNLOADING = "DOWNLOADING"
        const val STATUS_READY = "READY"
        const val STATUS_PERMISSION_REQUIRED = "PERMISSION_REQUIRED"
        const val STATUS_INSTALLING = "INSTALLING"
        const val STATUS_ERROR = "ERROR"
    }
}

/** GitHub Releases yanıtından çıkarılan gerçek sürüm bilgisi. */
data class ParsedRelease(
    val tag: String,
    val version: String,
    val notes: String,
    val htmlUrl: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long,
    val sha256: String
)

const val ASLEN_LATEST_RELEASE_URL = "https://api.github.com/repos/caca1403/aslen/releases/latest"

/** "v2.3.6" ile "2.3.5" gibi sürüm adlarını sayısal parçalarına göre karşılaştırır; pozitifse a daha yenidir. */
fun compareVersionNames(a: String, b: String): Int {
    fun parts(v: String): List<Int> = v.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .split('.')
        .map { it.trim().toIntOrNull() ?: 0 }
    val pa = parts(a)
    val pb = parts(b)
    val n = maxOf(pa.size, pb.size)
    for (i in 0 until n) {
        val diff = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
        if (diff != 0) return diff
    }
    return 0
}

private val releaseJson = Json { ignoreUnknownKeys = true; isLenient = true }

private fun JsonObject.text(key: String): String =
    this[key]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

/** GitHub "latest release" JSON'undan tag, not, APK bağlantısı, boyut ve sha256 özetini çıkarır. */
fun parseLatestRelease(json: String): ParsedRelease {
    val root = releaseJson.parseToJsonElement(json).jsonObject
    val tag = root.text("tag_name")
    if (tag.isEmpty()) throw IllegalArgumentException("tag_name yok")
    val version = tag.removePrefix("v").removePrefix("V")
    val assets = root["assets"]?.let { if (it is JsonArray) it else JsonArray(emptyList()) } ?: JsonArray(emptyList())
    var chosen: JsonObject? = null
    for (element in assets) {
        val asset = element as? JsonObject ?: continue
        val name = asset.text("name")
        if (name.isNotEmpty() && name.endsWith(".apk", ignoreCase = true)) {
            chosen = asset
            break
        }
    }
    val apk = chosen ?: throw IllegalArgumentException("APK varlığı yok")
    val url = apk.text("browser_download_url")
    if (url.isEmpty()) throw IllegalArgumentException("APK bağlantısı yok")
    val digest = apk.text("digest")
    val sha256 = if (digest.startsWith("sha256:", ignoreCase = true)) {
        digest.substringAfter(':').trim().lowercase()
    } else {
        ""
    }
    return ParsedRelease(
        tag = tag,
        version = version,
        notes = root.text("body").take(1200),
        htmlUrl = root.text("html_url"),
        apkUrl = url,
        apkName = apk.text("name"),
        apkSize = apk["size"]?.jsonPrimitive?.longOrNull?.coerceAtLeast(0L) ?: 0L,
        sha256 = sha256
    )
}

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

fun sha256Hex(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            md.update(buf, 0, n)
        }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
}

/**
 * Cihaz içinden uygulama güncellemesi: GitHub Releases'teki en son sürümü denetler, yeni sürüm varsa
 * bildirim gönderir, APK'yı indirip sha256 + imza doğrulamasından sonra sistem kurulum ekranını açar.
 * APK, kurulu uygulamayla aynı paket adına ve aynı imza sertifikasına sahip değilse kurulum reddedilir.
 */
class AppUpdateManager(
    private val context: Context,
    private val currentVersion: String,
    private val onState: (AppUpdateState) -> Unit
) {
    /** Bildirim izni yoksa (Android 13+) ekran katmanı bu geri çağrıyla izin ister. */
    @Volatile
    var onNotificationPermissionNeeded: (() -> Unit)? = null

    private val prefs = context.getSharedPreferences("aslen_update", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()
    private val downloadHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.MINUTES)
        .build()

    @Volatile
    private var latest: ParsedRelease? = null
    private val lock = Any()
    private var state = AppUpdateState(currentVersion = currentVersion)

    private fun emit(next: AppUpdateState) {
        synchronized(lock) { state = next }
        onState(next)
    }

    fun current(): AppUpdateState = synchronized(lock) { state }

    fun shouldAutoCheck(now: Long = System.currentTimeMillis()): Boolean {
        val last = prefs.getLong("last_check", 0L)
        return now - last > AUTO_CHECK_INTERVAL_MS
    }

    private fun updatesDir(): File = File(context.filesDir, "updates").apply { mkdirs() }

    private fun apkFileFor(release: ParsedRelease): File = File(updatesDir(), "aslen-${release.version}.apk")

    /** En son sürümü GitHub Releases'ten okur; yeni sürüm varsa AVAILABLE, yoksa UP_TO_DATE döndürür. */
    suspend fun check(manual: Boolean): AppUpdateState = withContext(Dispatchers.IO) {
        val previous = current()
        emit(
            previous.copy(
                status = AppUpdateState.STATUS_CHECKING,
                progress = 0,
                message = "Güncellemeler denetleniyor…",
                checkedAt = System.currentTimeMillis()
            )
        )
        val request = Request.Builder()
            .url(ASLEN_LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Aslen-Android/$currentVersion")
            .get()
            .build()
        val result = try {
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val release = parseLatestRelease(body)
                prefs.edit().putLong("last_check", System.currentTimeMillis()).apply()
                val now = System.currentTimeMillis()
                if (compareVersionNames(release.version, currentVersion) > 0) {
                    latest = release
                    if (manual || prefs.getString("notified_tag", "") != release.tag) {
                        maybeNotifyAvailable(release, manual)
                    }
                    AppUpdateState(
                        status = AppUpdateState.STATUS_AVAILABLE,
                        currentVersion = currentVersion,
                        latestVersion = release.version,
                        notes = release.notes,
                        releaseUrl = release.htmlUrl,
                        progress = 0,
                        message = "Yeni sürüm mevcut: v${release.version} (cihazındaki: v$currentVersion).",
                        apkSize = release.apkSize,
                        checkedAt = now
                    )
                } else {
                    AppUpdateState(
                        status = AppUpdateState.STATUS_UP_TO_DATE,
                        currentVersion = currentVersion,
                        latestVersion = release.version,
                        progress = 0,
                        message = "Aslen güncel: v$currentVersion (en son sürüm v${release.version}).",
                        checkedAt = now
                    )
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Update check failed: ${t.message}")
            previous.copy(
                status = AppUpdateState.STATUS_ERROR,
                progress = 0,
                message = "Güncelleme denetlenemedi. İnternet bağlantını kontrol edip tekrar dene.",
                checkedAt = System.currentTimeMillis()
            )
        }
        emit(result)
        result
    }

    /** Yeni sürümün APK'sını indirir; boyut ve sha256 eşleşmezse dosyayı siler ve hata durumuna geçer. */
    suspend fun downloadLatest(): File? = withContext(Dispatchers.IO) {
        val release = latest
        if (release == null) {
            emit(current().copy(status = AppUpdateState.STATUS_ERROR, message = "Önce güncellemeleri denetle."))
            return@withContext null
        }
        val dir = updatesDir()
        val target = apkFileFor(release)
        val part = File(dir, "aslen-${release.version}.apk.part")
        emit(
            current().copy(
                status = AppUpdateState.STATUS_DOWNLOADING,
                progress = 0,
                latestVersion = release.version,
                notes = release.notes,
                releaseUrl = release.htmlUrl,
                apkSize = release.apkSize,
                message = "v${release.version} indiriliyor… %0"
            )
        )
        try {
            val request = Request.Builder()
                .url(release.apkUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "Aslen-Android/$currentVersion")
                .get()
                .build()
            var downloaded = 0L
            var lastReported = -1
            downloadHttp.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("Boş yanıt")
                val total = if (release.apkSize > 0L) release.apkSize else body.contentLength()
                if (total > MAX_APK_BYTES) throw IOException("APK beklenenden büyük")
                body.byteStream().use { input ->
                    FileOutputStream(part).use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            if (downloaded > MAX_APK_BYTES) throw IOException("APK beklenenden büyük")
                            if (total > 0L) {
                                val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                                if (pct != lastReported && pct >= lastReported + 2) {
                                    lastReported = pct
                                    emit(
                                        current().copy(
                                            status = AppUpdateState.STATUS_DOWNLOADING,
                                            progress = pct,
                                            message = "v${release.version} indiriliyor… %$pct"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (release.apkSize > 0L && part.length() != release.apkSize) {
                throw IOException("Boyut uyuşmuyor: ${part.length()} / ${release.apkSize}")
            }
            if (release.sha256.isNotBlank() && !sha256Hex(part).equals(release.sha256, ignoreCase = true)) {
                throw IOException("sha256 uyuşmuyor")
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            prefs.edit()
                .putString("ready_tag", release.tag)
                .putString("ready_path", target.absolutePath)
                .apply()
            emit(
                current().copy(
                    status = AppUpdateState.STATUS_READY,
                    progress = 100,
                    message = "v${release.version} indirildi (${target.length() / (1024 * 1024)} MB); kuruluma hazır.",
                    checkedAt = System.currentTimeMillis()
                )
            )
            notifyReady(release, target)
            target
        } catch (t: Throwable) {
            part.delete()
            Log.w(TAG, "Update download failed: ${t.message}")
            emit(
                current().copy(
                    status = AppUpdateState.STATUS_ERROR,
                    progress = 0,
                    message = "Güncelleme indirilemedi. Bağlantını kontrol edip tekrar dene."
                )
            )
            null
        }
    }

    /** İndirilen APK'yı doğrular ve sistem kurulum ekranını açar; izin gerekiyorsa ayar ekranına yönlendirir. */
    fun installReady(): AppUpdateState {
        val release = latest
        val file = release?.let { apkFileFor(it).takeIf { f -> f.exists() } }
            ?: prefs.getString("ready_path", "")?.let { File(it).takeIf { f -> f.exists() } }
        if (file == null) {
            val s = current().copy(status = AppUpdateState.STATUS_ERROR, message = "İndirilmiş güncelleme bulunamadı; yeniden denetle.")
            emit(s)
            return s
        }
        val expectedSha = release?.sha256.orEmpty()
        if (expectedSha.isNotBlank() && !sha256Hex(file).equals(expectedSha, ignoreCase = true)) {
            file.delete()
            val s = current().copy(status = AppUpdateState.STATUS_ERROR, message = "İndirilen dosya doğrulanamadı; yeniden indir.")
            emit(s)
            return s
        }
        val verifyError = verifyApk(file)
        if (verifyError != null) {
            file.delete()
            val s = current().copy(status = AppUpdateState.STATUS_ERROR, message = verifyError)
            emit(s)
            return s
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            val s = current().copy(
                status = AppUpdateState.STATUS_PERMISSION_REQUIRED,
                message = "Kurulum için telefon ayarlarında Aslen'e 'Bilinmeyen kaynaklardan uygulama yükleme' iznini ver, sonra 'Kur' düğmesine tekrar bas."
            )
            emit(s)
            openInstallPermissionSettings()
            return s
        }
        return try {
            context.startActivity(buildInstallIntent(file))
            val s = current().copy(status = AppUpdateState.STATUS_INSTALLING, message = "Kurulum ekranı açıldı; 'Yükle'ye dokun.")
            emit(s)
            s
        } catch (t: Throwable) {
            val s = current().copy(status = AppUpdateState.STATUS_PERMISSION_REQUIRED, message = "Kurulum ekranı açılamadı. İzni verip 'Kur' düğmesine tekrar bas.")
            emit(s)
            s
        }
    }

    private fun openInstallPermissionSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun buildInstallIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** APK'nın paket adı bu uygulamayla aynı mı ve imza sertifikası kurulu uygulamayla eşleşiyor mu? */
    private fun verifyApk(file: File): String? {
        val pm = context.packageManager
        val flags = signatureFlags()
        val archive = runCatching { pm.getPackageArchiveInfo(file.absolutePath, flags) }.getOrNull()
            ?: return "İndirilen dosya geçerli bir APK değil."
        if (archive.packageName != context.packageName) {
            return "İndirilen paket bu uygulamaya ait değil; kurulum durduruldu."
        }
        val installed = runCatching { pm.getPackageInfo(context.packageName, flags) }.getOrNull()
            ?: return "Kurulu uygulama bilgisi okunamadı."
        val archiveSigs = signatureDigests(archive)
        val installedSigs = signatureDigests(installed)
        if (archiveSigs.isEmpty() || installedSigs.isEmpty() || archiveSigs.intersect(installedSigs).isEmpty()) {
            return "İndirilen güncellemenin imzası bu uygulamayla eşleşmiyor; güvenlik için kurulum durduruldu."
        }
        return null
    }

    private fun signatureFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    private fun signatureDigests(info: PackageInfo): Set<String> {
        val out = mutableSetOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo ?: return out
            val certs = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
            certs?.forEach { out.add(sha256Hex(it.toByteArray())) }
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.forEach { out.add(sha256Hex(it.toByteArray())) }
        }
        return out
    }

    private fun openAppIntent(): Intent =
        (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(context, MainActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    private fun notificationsAllowed(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun maybeNotifyAvailable(release: ParsedRelease, manual: Boolean) {
        if (!notificationsAllowed()) {
            if (manual) onNotificationPermissionNeeded?.invoke()
            return
        }
        prefs.edit().putString("notified_tag", release.tag).apply()
        postNotification(
            id = NOTIFICATION_ID_AVAILABLE,
            title = "Aslen güncellemesi hazır: v${release.version}",
            text = "Yeni sürüm yayında. İndirmek için dokun.",
            intent = openAppIntent()
        )
    }

    private fun notifyReady(release: ParsedRelease, file: File) {
        if (!notificationsAllowed()) return
        val intent = if (context.packageManager.canRequestPackageInstalls()) {
            runCatching { buildInstallIntent(file) }.getOrElse { openAppIntent() }
        } else {
            openAppIntent()
        }
        postNotification(
            id = NOTIFICATION_ID_READY,
            title = "Aslen v${release.version} indirildi",
            text = "Kurmak için dokun.",
            intent = intent
        )
    }

    private fun postNotification(id: Int, title: String, text: String, intent: Intent) {
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Uygulama güncellemeleri",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Aslen'in yeni sürümleri hazır olduğunda bildirir." }
                nm.createNotificationChannel(channel)
            }
            val pending = PendingIntent.getActivity(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_update_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            nm.notify(id, notification)
        }.onFailure { Log.w(TAG, "Notification failed: ${it.message}") }
    }

    companion object {
        private const val TAG = "AslenUpdate"
        const val CHANNEL_ID = "aslen_updates"
        const val NOTIFICATION_ID_AVAILABLE = 4301
        const val NOTIFICATION_ID_READY = 4302
        private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
        private const val MAX_APK_BYTES = 350L * 1024L * 1024L
    }
}
