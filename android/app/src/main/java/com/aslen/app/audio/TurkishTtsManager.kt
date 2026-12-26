package com.aslen.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Base64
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

class TurkishTtsManager(context: Context) {

    private val appContext = context.applicationContext

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val ttsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var ready = false
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeakJob: Job? = null

    private var pendingText: String? = null
    private var pendingRate: Float = 0.96f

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

    private fun onTtsInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            ready = false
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
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null && utteranceId == lastUtteranceId) {
                    _isSpeaking.value = false
                }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _isSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }
        })

        ready = langOk || voiceApplied

        val queuedText: String?
        val queuedRate: Float
        synchronized(this) {
            queuedText = pendingText
            queuedRate = pendingRate
            pendingText = null
        }
        if (ready && !queuedText.isNullOrBlank()) {
            speakWithAndroidTts(queuedText, queuedRate)
        }
    }

    private fun buildSpeechAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun selectBestTurkishVoice(engine: TextToSpeech): Voice? {
        val allVoices = runCatching { engine.voices }.getOrNull().orEmpty()
        val turkishVoices = allVoices.filter { voice ->
            voice.locale?.language?.equals("tr", ignoreCase = true) == true &&
                voice.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
        }
        if (turkishVoices.isEmpty()) return null

        val ranked = turkishVoices.sortedWith(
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
        )

        return ranked.firstOrNull()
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

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            speakWithAndroidTts(cleaned, rate)
            return
        }

        val geminiText = trimForGeminiTts(cleaned)
        val effectiveStyle = style.trim().ifBlank { DEFAULT_SPEECH_STYLE }
        val cacheKey = "$effectiveStyle|$geminiText"
        val wavFile = File(appContext.cacheDir, GEMINI_TTS_CACHE_FILE)
        _isSpeaking.value = true

        activeSpeakJob = ttsScope.launch {
            try {
                if (lastSynthesizedKey == cacheKey && wavFile.exists() && wavFile.length() > 44L) {
                    val cachedPlayed = playWavFile(wavFile, rate) { !isActive }
                    if (cachedPlayed) {
                        return@launch
                    }
                    lastSynthesizedKey = null
                }

                var synthesized: SynthesizedAudio? = null
                for (modelId in GEMINI_TTS_MODELS) {
                    if (!isActive) return@launch
                    synthesized = try {
                        requestGemini38TtsAudio(
                            modelId = modelId,
                            verbatimText = geminiText,
                            style = effectiveStyle,
                            apiKey = trimmedKey
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        null
                    }
                    if (synthesized != null && synthesized.audioBytes.isNotEmpty()) {
                        break
                    }
                }

                if (!isActive) return@launch
                if (synthesized != null && synthesized.audioBytes.isNotEmpty()) {
                    lastSynthesizedKey = null
                    if (isWavContainer(synthesized.audioBytes)) {
                        wavFile.writeBytes(synthesized.audioBytes)
                    } else {
                        writePcmAsWav(synthesized.audioBytes, synthesized.sampleRateHz, wavFile)
                    }
                    lastSynthesizedKey = cacheKey
                    if (!isActive) return@launch
                    val played = playWavFile(wavFile, rate) { !isActive }
                    if (played) {
                        return@launch
                    }
                    lastSynthesizedKey = null
                }
                if (isActive) {
                    _isSpeaking.value = false
                    speakWithAndroidTts(cleaned, rate)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                if (isActive) {
                    _isSpeaking.value = false
                    speakWithAndroidTts(cleaned, rate)
                }
            }
        }
    }

    private data class SynthesizedAudio(
        val audioBytes: ByteArray,
        val sampleRateHz: Int
    )

    private fun requestGemini38TtsAudio(
        modelId: String,
        verbatimText: String,
        style: String,
        apiKey: String
    ): SynthesizedAudio? {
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
            .put(
                "response_format",
                JSONObject().put("type", "audio")
            )
            .put(
                "generation_config",
                JSONObject().put(
                    "speech_config",
                    JSONArray().put(
                        JSONObject().put("voice", GEMINI_VOICE_NAME)
                    )
                )
            )

        val request = Request.Builder()
            .url(GEMINI_INTERACTIONS_ENDPOINT)
            .header("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val rawBody = response.body?.string().orEmpty()
            if (rawBody.isBlank()) return null

            val root = JSONObject(rawBody)
            val steps = root.optJSONArray("steps") ?: return null
            var selectedAudio: JSONObject? = null
            var fallbackAudio: JSONObject? = null

            for (s in 0 until steps.length()) {
                val step = steps.optJSONObject(s) ?: continue
                val isModelOutput = step.optString("type") == "model_output"
                val contentArr = step.optJSONArray("content") ?: continue
                for (c in 0 until contentArr.length()) {
                    val item = contentArr.optJSONObject(c) ?: continue
                    if (item.optString("type") == "audio" && item.optString("data").isNotBlank()) {
                        if (isModelOutput) {
                            selectedAudio = item
                        } else {
                            fallbackAudio = item
                        }
                    }
                }
            }

            val audioBlock = selectedAudio ?: fallbackAudio ?: return null
            val base64Data = audioBlock.optString("data", "")
            if (base64Data.isBlank()) return null
            val mimeType = audioBlock.optString("mime_type", audioBlock.optString("mimeType", "audio/wav"))
            val sampleRate = sampleRateRegex.find(mimeType)
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: DEFAULT_PCM_SAMPLE_RATE
            val audioBytes = Base64.decode(base64Data, Base64.DEFAULT)
            return if (audioBytes.isNotEmpty()) {
                SynthesizedAudio(audioBytes = audioBytes, sampleRateHz = sampleRate)
            } else {
                null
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
            putInt(16) // PCM subchunk size
            putShort(1.toShort()) // AudioFormat = 1 (PCM)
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

    private fun playWavFile(wavFile: File, rate: Float, isCancelled: () -> Boolean = { false }): Boolean {
        return runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(buildSpeechAudioAttributes())
                setDataSource(wavFile.absolutePath)
                setOnCompletionListener {
                    releaseMediaPlayer()
                    _isSpeaking.value = false
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    _isSpeaking.value = false
                    true
                }
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val clampedSpeed = rate.coerceIn(0.85f, 1.15f)
                    if (kotlin.math.abs(clampedSpeed - 1.0f) >= 0.03f) {
                        runCatching {
                            playbackParams = playbackParams.setSpeed(clampedSpeed)
                        }
                    }
                }
            }
            synchronized(this) {
                if (isCancelled()) {
                    runCatching { mp.release() }
                    return false
                }
                releaseMediaPlayerLocked()
                mediaPlayer = mp
            }
            _isSpeaking.value = true
            mp.start()
            true
        }.getOrElse {
            releaseMediaPlayer()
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

    private fun speakWithAndroidTts(cleanedText: String, rate: Float) {
        val engine = tts ?: return
        if (!ready) {
            synchronized(this) {
                pendingText = cleanedText
                pendingRate = rate
            }
            return
        }

        val chunks = splitIntoNaturalChunks(cleanedText)
        if (chunks.isEmpty()) return

        engine.setSpeechRate(rate.coerceIn(0.82f, 1.12f))
        engine.setPitch(DEFAULT_PITCH)

        val batchId = System.currentTimeMillis()
        lastUtteranceId = "aslen_${batchId}_${chunks.lastIndex}"

        chunks.forEachIndexed { index, chunk ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "aslen_${batchId}_$index"
            engine.speak(chunk, queueMode, null, utteranceId)
            if (index < chunks.lastIndex) {
                engine.playSilentUtterance(
                    SENTENCE_PAUSE_MS,
                    TextToSpeech.QUEUE_ADD,
                    "aslen_pause_${batchId}_$index"
                )
            }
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
                if (remaining.isNotBlank()) {
                    sized.add(remaining)
                }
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
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        releaseMediaPlayer()
        synchronized(this) { pendingText = null }
        lastUtteranceId = null
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        ttsScope.cancel()
        releaseMediaPlayer()
        synchronized(this) { pendingText = null }
        lastUtteranceId = null
        lastSynthesizedKey = null
        ready = false
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isSpeaking.value = false
    }

    companion object {
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private const val GEMINI_INTERACTIONS_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/interactions"
        private val GEMINI_TTS_MODELS = listOf(
            "gemini-3.8-flash-tts",
            "gemini-3.8-flash-lite-tts"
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
