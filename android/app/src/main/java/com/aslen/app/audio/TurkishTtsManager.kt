package com.aslen.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Base64
import android.util.Log
import com.aslen.app.model.GEMINI_TTS_FALLBACK_MODEL
import com.aslen.app.model.GEMINI_TTS_PRIMARY_MODEL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class TurkishTtsManager(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    private val ttsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cacheMutex = Mutex()
    private val playbackGeneration = AtomicLong(0L)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var ready = false

    @Volatile
    private var initCompleted = false

    @Volatile
    private var initFailed = false
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeakJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private var pendingText: String? = null
    private var pendingRate: Float = 0.96f
    private var pendingGeneration: Long = 0L

    @Volatile
    private var activeBatchPrefix: String? = null

    @Volatile
    private var lastUtteranceId: String? = null

    @Volatile
    private var lastSynthesizedKey: String? = null

    private val preferredVoiceOrder = listOf(
        "tr-tr-x-efu-network",
        "tr-tr-x-ama-network",
        "tr-tr-x-mfm-network",
        "tr-tr-x-efu-local"
    )
    private val preferredVoiceTokens = listOf("network", "neural", "wavenet", "efu", "ama", "mfm")
    private val urlRegex = Regex("https?://\\S+")
    private val markdownRegex = Regex("[*#`_~\\[\\]]+")
    private val separatorRegex = Regex("[·|/]+")
    private val percentRegex = Regex("%(\\d+)")
    private val multiSpaceRegex = Regex("\\s+")
    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+")
    private val sampleRateRegex = Regex("rate=(\\d+)")

    private sealed interface SynthesisResult {
        data class Success(
            val audioBytes: ByteArray,
            val sampleRateHz: Int,
            val mimeType: String
        ) : SynthesisResult

        data class Failure(
            val httpCode: Int?,
            val message: String,
            val retryable: Boolean
        ) : SynthesisResult
    }

    init {
        val listener = TextToSpeech.OnInitListener { status ->
            onTtsInit(status)
        }
        val hasGoogleTts = runCatching {
            appContext.packageManager.getPackageInfo(GOOGLE_TTS_PACKAGE, 0)
            true
        }.getOrDefault(false)

        tts = if (hasGoogleTts) {
            runCatching {
                TextToSpeech(appContext, listener, GOOGLE_TTS_PACKAGE)
            }.getOrElse {
                TextToSpeech(appContext, listener)
            }
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    private fun onTtsInit(status: Int) {
        val engine = tts ?: run {
            ready = false
            initCompleted = true
            initFailed = true
            return
        }
        if (status != TextToSpeech.SUCCESS) {
            ready = false
            initCompleted = true
            initFailed = true
            val hadPending = synchronized(this) {
                val exists = !pendingText.isNullOrBlank()
                pendingText = null
                exists
            }
            if (hadPending) {
                _isSpeaking.value = false
                _statusMessage.value = "Cihaz ses motoru başlatılamadı."
            }
            return
        }

        val audioAttrs = buildSpeechAudioAttributes()
        runCatching { engine.setAudioAttributes(audioAttrs) }

        val trLocale = Locale.forLanguageTag("tr-TR")
        val langResult = engine.setLanguage(trLocale)
        val langOk = langResult != TextToSpeech.LANG_MISSING_DATA &&
            langResult != TextToSpeech.LANG_NOT_SUPPORTED

        val bestVoice = selectBestTurkishVoice(engine)
        val voiceApplied = if (bestVoice != null) {
            runCatching { engine.setVoice(bestVoice) == TextToSpeech.SUCCESS }.getOrDefault(false)
        } else {
            false
        }

        engine.setPitch(DEFAULT_PITCH)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val prefix = activeBatchPrefix
                if (prefix != null && utteranceId?.startsWith(prefix) == true) {
                    _isSpeaking.value = true
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null && utteranceId == lastUtteranceId) {
                    abandonAudioFocus()
                    _isSpeaking.value = false
                }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                val prefix = activeBatchPrefix
                if (prefix != null && utteranceId?.startsWith(prefix) == true) {
                    abandonAudioFocus()
                    _isSpeaking.value = false
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                val prefix = activeBatchPrefix
                if (prefix != null && utteranceId?.startsWith(prefix) == true) {
                    abandonAudioFocus()
                    _isSpeaking.value = false
                    _statusMessage.value = "Cihaz sesi oynatılamadı (kod $errorCode)"
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                val prefix = activeBatchPrefix
                if (prefix != null && utteranceId?.startsWith(prefix) == true) {
                    abandonAudioFocus()
                    _isSpeaking.value = false
                }
            }
        })

        ready = langOk || voiceApplied
        initCompleted = true
        initFailed = !ready

        val queuedText: String?
        val queuedRate: Float
        val queuedGen: Long
        synchronized(this) {
            queuedText = pendingText
            queuedRate = pendingRate
            queuedGen = pendingGeneration
            pendingText = null
        }
        if (!queuedText.isNullOrBlank() && queuedGen == playbackGeneration.get()) {
            if (ready) {
                speakWithAndroidTts(queuedText, queuedRate, queuedGen)
            } else {
                _isSpeaking.value = false
                _statusMessage.value = "Türkçe cihaz sesi hazır değil; TTS dil paketini kontrol edin."
            }
        }
    }

    private fun buildSpeechAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(buildSpeechAudioAttributes())
                    .setOnAudioFocusChangeListener { focusChange ->
                        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            stop()
                        }
                    }
                    .build()
                    .also { audioFocusRequest = it }
                manager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(null)
            }
        }
    }

    private fun selectBestTurkishVoice(engine: TextToSpeech): Voice? {
        val allVoices = runCatching { engine.voices }.getOrNull().orEmpty()
        val turkishVoices = allVoices.filter { voice ->
            voice.locale?.language?.equals("tr", ignoreCase = true) == true &&
                voice.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
        }
        if (turkishVoices.isEmpty()) return null

        return turkishVoices.sortedWith(
            compareBy<Voice> { voice ->
                val idx = preferredVoiceOrder.indexOf(voice.name.lowercase(Locale.ROOT))
                if (idx >= 0) idx else Int.MAX_VALUE
            }
                .thenByDescending { it.quality }
                .thenByDescending { voice ->
                    val lowerName = voice.name.lowercase(Locale.ROOT)
                    preferredVoiceTokens.any { token -> lowerName.contains(token) }
                }
                .thenBy { it.latency }
        ).firstOrNull()
    }

    fun speak(text: String, rate: Float = 0.96f) {
        speakNatural(text = text, rate = rate, apiKey = "")
    }

    fun speakNatural(
        text: String,
        rate: Float = 0.96f,
        apiKey: String = "",
        style: String = DEFAULT_SPEECH_STYLE
    ) {
        val cleaned = cleanTurkishText(text)
        if (cleaned.isBlank()) return

        stop()
        val generation = playbackGeneration.get()

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            speakWithAndroidTts(cleaned, rate, generation)
            return
        }

        val geminiText = trimForGeminiTts(cleaned)
        val effectiveStyle = style.trim().ifBlank { DEFAULT_SPEECH_STYLE }
        val cacheKey = "$effectiveStyle|$geminiText"
        val wavFile = File(appContext.cacheDir, GEMINI_TTS_CACHE_FILE)

        _isSynthesizing.value = true
        _isSpeaking.value = true

        activeSpeakJob = ttsScope.launch {
            try {
                val cachedPlayable = cacheMutex.withLock {
                    lastSynthesizedKey == cacheKey && wavFile.exists() && wavFile.length() > 44L
                }
                if (cachedPlayable && isActive && generation == playbackGeneration.get()) {
                    _isSynthesizing.value = false
                    val played = playAudioFile(wavFile, rate, generation)
                    if (played) return@launch
                    cacheMutex.withLock { lastSynthesizedKey = null }
                }

                var selected: SynthesisResult.Success? = null
                var lastFailure: SynthesisResult.Failure? = null

                for (modelId in GEMINI_TTS_MODELS) {
                    if (!isActive || generation != playbackGeneration.get()) return@launch
                    when (
                        val result = requestGemini38TtsAudio(
                            modelId = modelId,
                            verbatimText = geminiText,
                            style = effectiveStyle,
                            apiKey = trimmedKey
                        )
                    ) {
                        is SynthesisResult.Success -> {
                            selected = result
                            break
                        }
                        is SynthesisResult.Failure -> {
                            lastFailure = result
                            Log.w(TAG, "TTS $modelId failed (http=${result.httpCode}): ${result.message}")
                            if (!result.retryable) break
                        }
                    }
                }

                if (!isActive || generation != playbackGeneration.get()) return@launch

                if (selected != null) {
                    val mime = selected.mimeType.lowercase(Locale.ROOT)
                    val targetFile = when {
                        isWavContainer(selected.audioBytes) || mime.contains("wav") -> wavFile
                        mime.contains("pcm") || mime.contains("l16") || mime.isBlank() -> wavFile
                        mime.contains("mpeg") || mime.contains("mp3") -> File(appContext.cacheDir, "aslen_tts.mp3")
                        mime.contains("ogg") || mime.contains("opus") -> File(appContext.cacheDir, "aslen_tts.ogg")
                        else -> {
                            Log.w(TAG, "Unsupported TTS mime type: $mime")
                            null
                        }
                    }

                    if (targetFile != null) {
                        val written = writeAudioAtomically(selected, targetFile, mime, cacheKey)
                        if (written && isActive && generation == playbackGeneration.get()) {
                            _isSynthesizing.value = false
                            val played = playAudioFile(targetFile, rate, generation)
                            if (played) return@launch
                            cacheMutex.withLock { lastSynthesizedKey = null }
                        }
                    }
                }

                if (isActive && generation == playbackGeneration.get()) {
                    _isSynthesizing.value = false
                    if (lastFailure != null && lastFailure.httpCode in setOf(401, 403)) {
                        _statusMessage.value = "Gemini ses anahtarı geçersiz; cihaz sesi kullanılıyor."
                    } else if (lastFailure != null) {
                        _statusMessage.value = "Gemini sesi yanıt vermedi; cihaz sesi kullanılıyor."
                    }
                    speakWithAndroidTts(cleaned, rate, generation)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e(TAG, "TTS pipeline failed", t)
                if (isActive && generation == playbackGeneration.get()) {
                    _isSynthesizing.value = false
                    _statusMessage.value = "Doğal ses açılamadı; cihaz sesi kullanılıyor."
                    speakWithAndroidTts(cleaned, rate, generation)
                }
            } finally {
                if (generation == playbackGeneration.get()) {
                    _isSynthesizing.value = false
                }
            }
        }
    }

    private suspend fun writeAudioAtomically(
        audio: SynthesisResult.Success,
        targetFile: File,
        mimeLower: String,
        cacheKey: String
    ): Boolean = cacheMutex.withLock {
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        return@withLock runCatching {
            when {
                isWavContainer(audio.audioBytes) || mimeLower.contains("mpeg") || mimeLower.contains("mp3") ||
                    mimeLower.contains("ogg") || mimeLower.contains("opus") -> {
                    FileOutputStream(tempFile).use { fos ->
                        fos.write(audio.audioBytes)
                        fos.flush()
                    }
                }
                else -> {
                    writePcmAsWav(audio.audioBytes, audio.sampleRateHz, tempFile)
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            lastSynthesizedKey = if (targetFile.name == GEMINI_TTS_CACHE_FILE) cacheKey else null
            true
        }.getOrElse { err ->
            Log.e(TAG, "Failed writing TTS audio cache", err)
            tempFile.delete()
            lastSynthesizedKey = null
            false
        }
    }

    private fun requestGemini38TtsAudio(
        modelId: String,
        verbatimText: String,
        style: String,
        apiKey: String
    ): SynthesisResult {
        val bodyJson = JSONObject()
            .put("model", modelId)
            .put(
                "input",
                JSONArray().put(
                    JSONObject()
                        .put("type", "user_input")
                        .put(
                            "content",
                            JSONArray().put(
                                JSONObject()
                                    .put("type", "text")
                                    .put("text", verbatimText)
                                    .put(
                                        "annotations",
                                        JSONArray().put(
                                            JSONObject()
                                                .put("type", "speech_metadata")
                                                .put("style", style)
                                        )
                                    )
                            )
                        )
                )
            )
            .put("response_format", JSONObject().put("type", "audio"))
            .put(
                "generation_config",
                JSONObject().put(
                    "speech_config",
                    JSONArray().put(JSONObject().put("voice", GEMINI_VOICE_NAME))
                )
            )

        val request = Request.Builder()
            .url(GEMINI_INTERACTIONS_ENDPOINT)
            .header("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val call = httpClient.newCall(request)
        activeCall = call
        return try {
            call.execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val retryable = response.code !in setOf(400, 401, 403)
                    return SynthesisResult.Failure(
                        httpCode = response.code,
                        message = rawBody.take(160),
                        retryable = retryable
                    )
                }
                if (rawBody.isBlank()) {
                    return SynthesisResult.Failure(response.code, "Empty TTS response", retryable = true)
                }

                val root = JSONObject(rawBody)
                val steps = root.optJSONArray("steps")
                    ?: return SynthesisResult.Failure(response.code, "Missing steps", retryable = true)
                var selectedAudio: JSONObject? = null
                var fallbackAudio: JSONObject? = null

                for (s in 0 until steps.length()) {
                    val step = steps.optJSONObject(s) ?: continue
                    val isModelOutput = step.optString("type") == "model_output"
                    val contentArr = step.optJSONArray("content") ?: continue
                    for (c in 0 until contentArr.length()) {
                        val item = contentArr.optJSONObject(c) ?: continue
                        if (item.optString("type") == "audio" && item.optString("data").isNotBlank()) {
                            if (isModelOutput) selectedAudio = item else fallbackAudio = item
                        }
                    }
                }

                val audioBlock = selectedAudio ?: fallbackAudio
                    ?: return SynthesisResult.Failure(response.code, "No audio block", retryable = true)
                val base64Data = audioBlock.optString("data", "")
                if (base64Data.isBlank()) {
                    return SynthesisResult.Failure(response.code, "Blank base64 audio", retryable = true)
                }
                val mimeType = audioBlock.optString("mime_type", audioBlock.optString("mimeType", ""))
                val sampleRate = sampleRateRegex.find(mimeType)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: DEFAULT_PCM_SAMPLE_RATE
                val audioBytes = Base64.decode(base64Data, Base64.DEFAULT)
                if (audioBytes.isEmpty()) {
                    SynthesisResult.Failure(response.code, "Decoded empty audio", retryable = true)
                } else {
                    SynthesisResult.Success(audioBytes = audioBytes, sampleRateHz = sampleRate, mimeType = mimeType)
                }
            }
        } catch (t: Throwable) {
            if (call.isCanceled()) {
                throw CancellationException("TTS request cancelled")
            }
            SynthesisResult.Failure(httpCode = null, message = t.message.orEmpty().take(160), retryable = true)
        } finally {
            if (activeCall === call) {
                activeCall = null
            }
        }
    }

    private fun writePcmAsWav(pcmData: ByteArray, sampleRateHz: Int, outFile: File) {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRateHz * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put('R'.code.toByte())
            put('I'.code.toByte())
            put('F'.code.toByte())
            put('F'.code.toByte())
            putInt(chunkSize)
            put('W'.code.toByte())
            put('A'.code.toByte())
            put('V'.code.toByte())
            put('E'.code.toByte())
            put('f'.code.toByte())
            put('m'.code.toByte())
            put('t'.code.toByte())
            put(' '.code.toByte())
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRateHz)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put('d'.code.toByte())
            put('a'.code.toByte())
            put('t'.code.toByte())
            put('a'.code.toByte())
            putInt(dataSize)
        }.array()

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcmData)
            fos.flush()
        }
    }

    private fun playAudioFile(audioFile: File, rate: Float, generation: Long): Boolean {
        var created: MediaPlayer? = null
        return runCatching {
            val mp = MediaPlayer()
            created = mp
            mp.setAudioAttributes(buildSpeechAudioAttributes())
            mp.setDataSource(audioFile.absolutePath)
            mp.setOnCompletionListener { finished ->
                synchronized(this) {
                    if (mediaPlayer === finished) {
                        releaseMediaPlayerLocked()
                        abandonAudioFocus()
                        _isSpeaking.value = false
                    }
                }
            }
            mp.setOnErrorListener { failed, _, _ ->
                synchronized(this) {
                    if (mediaPlayer === failed) {
                        releaseMediaPlayerLocked()
                        abandonAudioFocus()
                        _isSpeaking.value = false
                    }
                }
                true
            }
            mp.prepare()

            val started = synchronized(this) {
                if (generation != playbackGeneration.get()) {
                    runCatching { mp.release() }
                    return@synchronized false
                }
                releaseMediaPlayerLocked()
                requestAudioFocus()
                mediaPlayer = mp
                _isSpeaking.value = true
                mp.start()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val clampedSpeed = rate.coerceIn(0.85f, 1.15f)
                    if (kotlin.math.abs(clampedSpeed - 1.0f) >= 0.03f) {
                        runCatching { mp.playbackParams = mp.playbackParams.setSpeed(clampedSpeed) }
                    }
                }
                true
            }
            started
        }.getOrElse { err ->
            Log.e(TAG, "MediaPlayer playback failed", err)
            synchronized(this) {
                if (mediaPlayer === created) {
                    releaseMediaPlayerLocked()
                } else {
                    runCatching { created?.release() }
                }
                abandonAudioFocus()
                _isSpeaking.value = false
            }
            false
        }
    }

    private fun releaseMediaPlayer() {
        synchronized(this) {
            releaseMediaPlayerLocked()
        }
    }

    private fun releaseMediaPlayerLocked() {
        val mp = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (mp.isPlaying) {
                mp.stop()
            }
        }
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }

    private fun speakWithAndroidTts(cleanedText: String, rate: Float, generation: Long) {
        val engine = tts ?: run {
            _isSpeaking.value = false
            _statusMessage.value = "Cihaz ses motoru bulunamadı."
            return
        }
        if (!ready) {
            _isSpeaking.value = false
            if (initCompleted && initFailed) {
                _statusMessage.value = "Türkçe cihaz sesi kullanılamıyor; TTS dil paketini kontrol edin."
            } else {
                synchronized(this) {
                    pendingText = cleanedText
                    pendingRate = rate
                    pendingGeneration = generation
                }
                _statusMessage.value = "Cihaz sesi hazırlanıyor, birazdan başlayacak."
            }
            return
        }

        val chunks = splitIntoNaturalChunks(cleanedText)
        if (chunks.isEmpty()) {
            _isSpeaking.value = false
            return
        }

        requestAudioFocus()
        engine.setSpeechRate(rate.coerceIn(0.82f, 1.18f))
        engine.setPitch(DEFAULT_PITCH)

        val prefix = "aslen_${generation}_"
        activeBatchPrefix = prefix
        lastUtteranceId = "${prefix}${chunks.lastIndex}"
        _isSpeaking.value = true

        var enqueuedAny = false
        chunks.forEachIndexed { index, chunk ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "${prefix}$index"
            val result = runCatching {
                engine.speak(chunk, queueMode, null, utteranceId)
            }.getOrDefault(TextToSpeech.ERROR)
            if (result == TextToSpeech.SUCCESS) {
                enqueuedAny = true
                if (index < chunks.lastIndex) {
                    runCatching {
                        engine.playSilentUtterance(
                            SENTENCE_PAUSE_MS,
                            TextToSpeech.QUEUE_ADD,
                            "${prefix}pause_$index"
                        )
                    }
                }
            }
        }
        if (!enqueuedAny) {
            abandonAudioFocus()
            _isSpeaking.value = false
            _statusMessage.value = "Cihaz sesi başlatılamadı."
        }
    }

    private fun cleanTurkishText(raw: String): String {
        return raw
            .replace(urlRegex, " ")
            .replace(markdownRegex, "")
            .replace(separatorRegex, ", ")
            .replace(percentRegex, "yüzde $1")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun trimForGeminiTts(cleaned: String): String {
        if (cleaned.length <= MAX_GEMINI_TTS_CHARS) return cleaned
        val window = cleaned.substring(0, MAX_GEMINI_TTS_CHARS)
        val sentenceCut = maxOf(
            window.lastIndexOf('.'),
            window.lastIndexOf('!'),
            window.lastIndexOf('?')
        )
        if (sentenceCut >= MAX_GEMINI_TTS_CHARS / 2) {
            return window.substring(0, sentenceCut + 1).trim()
        }
        val wordCut = window.lastIndexOf(' ')
        return if (wordCut >= MAX_GEMINI_TTS_CHARS / 2) {
            window.substring(0, wordCut).trim()
        } else {
            window.trim()
        }
    }

    private fun splitIntoNaturalChunks(text: String): List<String> {
        val rawSentences = text.split(sentenceSplitRegex)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (rawSentences.isEmpty()) return emptyList()

        val sized = mutableListOf<String>()
        for (sentence in rawSentences) {
            if (sentence.length <= MAX_CHUNK_CHARS) {
                sized.add(sentence)
            } else {
                var remaining = sentence
                while (remaining.length > MAX_CHUNK_CHARS) {
                    val window = remaining.substring(0, MAX_CHUNK_CHARS)
                    val cutIndex = listOf(
                        window.lastIndexOf(", "),
                        window.lastIndexOf("; "),
                        window.lastIndexOf(' ')
                    ).firstOrNull { it >= MAX_CHUNK_CHARS / 2 } ?: MAX_CHUNK_CHARS
                    sized.add(remaining.substring(0, cutIndex).trim().trimEnd(',', ';'))
                    remaining = remaining.substring(cutIndex).trim().trimStart(',', ';').trim()
                }
                if (remaining.isNotBlank()) sized.add(remaining)
            }
        }

        val merged = mutableListOf<String>()
        for (piece in sized) {
            if (merged.isNotEmpty() &&
                (merged.last().length < MIN_CHUNK_CHARS || piece.length < MIN_CHUNK_CHARS) &&
                merged.last().length + 1 + piece.length <= MAX_CHUNK_CHARS
            ) {
                merged[merged.lastIndex] = "${merged.last()} $piece"
            } else {
                merged.add(piece)
            }
        }
        return merged
    }

    fun stop() {
        playbackGeneration.incrementAndGet()
        activeCall?.cancel()
        activeCall = null
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        releaseMediaPlayer()
        abandonAudioFocus()
        synchronized(this) { pendingText = null }
        activeBatchPrefix = null
        lastUtteranceId = null
        tts?.stop()
        _isSynthesizing.value = false
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        ttsScope.cancel()
        httpClient.dispatcher.cancelAll()
        httpClient.connectionPool.evictAll()
        lastSynthesizedKey = null
        ready = false
        tts?.shutdown()
        tts = null
    }

    companion object {
        private const val TAG = "TurkishTtsManager"
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private const val GEMINI_INTERACTIONS_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/interactions"
        private val GEMINI_TTS_MODELS = listOf(
            GEMINI_TTS_PRIMARY_MODEL,
            GEMINI_TTS_FALLBACK_MODEL
        )
        private const val GEMINI_VOICE_NAME = "Kore"
        private const val DEFAULT_SPEECH_STYLE = "warm, clear, natural Turkish narrator"
        private const val GEMINI_TTS_CACHE_FILE = "aslen_tts.wav"
        private const val DEFAULT_PCM_SAMPLE_RATE = 24000
        private const val MAX_GEMINI_TTS_CHARS = 650
        private const val DEFAULT_PITCH = 1.02f
        private const val SENTENCE_PAUSE_MS = 180L
        private const val MAX_CHUNK_CHARS = 220
        private const val MIN_CHUNK_CHARS = 28

        internal fun isWavContainer(bytes: ByteArray): Boolean {
            if (bytes.size < 12) return false
            return bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'A'.code.toByte() &&
                bytes[10] == 'V'.code.toByte() &&
                bytes[11] == 'E'.code.toByte()
        }
    }
}
