package com.aslen.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

class TurkishTtsManager(context: Context) {

    private val appContext = context.applicationContext

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    @Volatile
    private var ready = false
    private var tts: TextToSpeech? = null

    private var pendingText: String? = null
    private var pendingRate: Float = 0.96f
    @Volatile
    private var lastUtteranceId: String? = null

    private val preferredVoiceTokens = listOf("network", "neural", "wavenet", "efu", "ama", "mfm")
    private val urlRegex = Regex("https?://\\S+")
    private val markdownRegex = Regex("[*#`_~]+")
    private val separatorRegex = Regex("[·|/]+")
    private val percentRegex = Regex("%(\\d+)")
    private val multiSpaceRegex = Regex("\\s+")
    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+")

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

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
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
            speak(queuedText, queuedRate)
        }
    }

    private fun selectBestTurkishVoice(engine: TextToSpeech): Voice? {
        val allVoices = runCatching { engine.voices }.getOrNull().orEmpty()
        val turkishVoices = allVoices.filter { voice ->
            voice.locale?.language?.equals("tr", ignoreCase = true) == true &&
                voice.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
        }
        if (turkishVoices.isEmpty()) return null

        val ranked = turkishVoices.sortedWith(
            compareByDescending<Voice> { it.quality }
                .thenByDescending { voice ->
                    val lowerName = voice.name.lowercase(Locale.ROOT)
                    voice.quality >= Voice.QUALITY_HIGH &&
                        preferredVoiceTokens.any { token -> lowerName.contains(token) }
                }
                .thenByDescending { !it.isNetworkConnectionRequired }
                .thenBy { it.latency }
        )

        return ranked.firstOrNull { voice ->
            val lowerName = voice.name.lowercase(Locale.ROOT)
            voice.quality >= Voice.QUALITY_HIGH &&
                preferredVoiceTokens.any { token -> lowerName.contains(token) }
        } ?: ranked.firstOrNull { !it.isNetworkConnectionRequired }
            ?: ranked.firstOrNull()
    }

    fun speak(text: String, rate: Float = 0.96f) {
        val engine = tts ?: return
        if (!ready) {
            synchronized(this) {
                pendingText = text
                pendingRate = rate
            }
            return
        }

        val cleaned = cleanTurkishText(text)
        if (cleaned.isBlank()) return

        val chunks = splitIntoNaturalChunks(cleaned)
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
        synchronized(this) { pendingText = null }
        lastUtteranceId = null
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        synchronized(this) { pendingText = null }
        lastUtteranceId = null
        ready = false
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isSpeaking.value = false
    }

    companion object {
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private const val DEFAULT_PITCH = 0.98f
        private const val SENTENCE_PAUSE_MS = 180L
        private const val MAX_CHUNK_CHARS = 220
        private const val MIN_CHUNK_CHARS = 28
    }
}

