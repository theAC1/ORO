package app.oro.transcript

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.oro.asr.Language
import app.oro.asr.SpeechSegmenter
import app.oro.asr.SpeechToText
import app.oro.audio.Recorder
import app.oro.settings.OroSettings
import app.oro.settings.PauseSensitivity
import kotlin.math.min
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState {
    data object LoadingModel : UiState
    data object Ready : UiState
    data object Recording : UiState
    data object Finalizing : UiState
    data class Failed(val message: String) : UiState
}

sealed interface TranscriptEvent {
    data class CopiedToClipboard(val automatic: Boolean) : TranscriptEvent
}

/**
 * Owns the record → VAD → transcribe → clipboard pipeline.
 *
 * Threading contract: public functions are called from the main thread (UI).
 * Audio chunks arrive on the recorder thread and are segmented by VAD there;
 * closed segments flow through an ordered channel into a consumer on the
 * single-threaded [TranscriptionDeps.asrDispatcher], so transcript order
 * always matches speech order and native objects are never used concurrently.
 */
class TranscriptionController(private val deps: TranscriptionDeps) : ViewModel() {

    private val _state = MutableStateFlow<UiState>(UiState.LoadingModel)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private val _language = MutableStateFlow(deps.initialLanguage)
    val language: StateFlow<Language> = _language.asStateFlow()

    private val _events = MutableSharedFlow<TranscriptEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TranscriptEvent> = _events.asSharedFlow()

    private val _stats = MutableStateFlow<PipelineStats?>(null)
    val stats: StateFlow<PipelineStats?> = _stats.asStateFlow()

    // Debug-only tuning knob (#6): ONNX intra-op threads for the recognizer.
    private val _threads = MutableStateFlow(DEFAULT_THREADS)
    val threads: StateFlow<Int> = _threads.asStateFlow()

    @Volatile
    private var stopRequestedAtMs: Long = 0L

    // Released on the ASR thread only, after in-flight work (see onCleared).
    private var engine: SpeechToText? = null
    private var segmenter: SpeechSegmenter? = null
    private var recorder: Recorder? = null
    private var segmentChannel: Channel<FloatArray>? = null
    private var consumerJob: Job? = null

    // Outlives viewModelScope so teardown can still dispatch onto the ASR thread.
    private val releaseScope = CoroutineScope(SupervisorJob())

    // Settings-driven behavior; updated by the settings collector below.
    @Volatile
    private var autoCopy = true

    @Volatile
    private var fillerFilterEnabled = false
    private var pauseSensitivity = PauseSensitivity.BALANCED

    init {
        loadEngine(_language.value)
        viewModelScope.launch {
            deps.settings.collect { settings -> applySettings(settings) }
        }
    }

    fun setLanguage(language: Language) {
        if (_language.value == language) return
        if (_state.value != UiState.Ready) return
        _language.value = language
        loadEngine(language)
    }

    fun retry() {
        if (_state.value !is UiState.Failed) return
        loadEngine(_language.value)
    }

    /** Debug tuning (#6): reloads the engine with a different thread count. */
    fun setThreads(count: Int) {
        if (_state.value != UiState.Ready) return
        if (_threads.value == count) return
        _threads.value = count
        loadEngine(_language.value)
    }

    fun startRecording() {
        val segmenter = this.segmenter ?: return
        // CAS so a queued loadEngine (which set LoadingModel synchronously)
        // or a double tap can never start two pipelines.
        if (!_state.compareAndSet(UiState.Ready, UiState.Recording)) return
        segmenter.reset()

        val channel = startConsumer()

        recorder = deps.createRecorder(::handleChunk) { message ->
            // Recorder thread: same atomic gate as stopRecording, so the two
            // paths can never finalize (and touch the VAD) concurrently.
            if (beginFinalize()) {
                viewModelScope.launch(deps.ioDispatcher) {
                    finishRecording(UiState.Failed(message))
                }
            }
        }
        recorder?.start()
    }

    fun stopRecording() {
        if (!beginFinalize()) return
        viewModelScope.launch(deps.ioDispatcher) { finishRecording(UiState.Ready) }
    }

    /**
     * Debug benchmarking (#6): runs a pre-recorded 16 kHz mono clip through
     * the exact live pipeline (VAD → segments → recognizer), so runs are
     * reproducible and comparable across settings.
     */
    fun transcribeBenchmark(samples: FloatArray) {
        val segmenter = this.segmenter ?: return
        if (!_state.compareAndSet(UiState.Ready, UiState.Finalizing)) return
        _transcript.value = ""
        // Fresh segment stats so each benchmark run reads clean.
        _stats.update { (it ?: PipelineStats()).copy(segments = emptyList(), lastFinalizeMs = null) }
        stopRequestedAtMs = nowMs()
        val channel = startConsumer()
        viewModelScope.launch(deps.ioDispatcher) {
            segmenter.reset()
            var index = 0
            while (index + CHUNK_SIZE <= samples.size) {
                segmenter.feed(samples.copyOfRange(index, index + CHUNK_SIZE))
                    .forEach { channel.trySend(it) }
                index += CHUNK_SIZE
            }
            segmenter.flush().forEach { channel.trySend(it) }
            completeTranscription(UiState.Ready)
        }
    }

    fun updateTranscript(text: String) {
        if (_state.value == UiState.Recording || _state.value == UiState.Finalizing) return
        _transcript.value = text
    }

    fun clearTranscript() {
        if (_state.value == UiState.Recording || _state.value == UiState.Finalizing) return
        _transcript.value = ""
    }

    fun copyTranscript() {
        val text = _transcript.value.trim()
        if (text.isEmpty()) return
        if (deps.copyToClipboard(text)) {
            _events.tryEmit(TranscriptEvent.CopiedToClipboard(automatic = false))
        }
    }

    override fun onCleared() {
        recorder?.stop()
        recorder = null
        segmentChannel?.close()
        // viewModelScope is already cancelled; the consumer finishes its
        // current native call and stops at the next suspension point. The
        // single-threaded dispatcher runs this release strictly afterwards,
        // so natives are never freed under an in-flight call.
        releaseScope.launch(deps.asrDispatcher) {
            segmenter?.release()
            segmenter = null
            engine?.release()
            engine = null
            deps.shutdown()
        }
    }

    private fun beginFinalize(): Boolean {
        val entered = _state.compareAndSet(UiState.Recording, UiState.Finalizing)
        if (entered) {
            stopRequestedAtMs = nowMs()
        }
        return entered
    }

    private fun loadEngine(language: Language) {
        // Synchronous, so callers on the main thread immediately observe
        // LoadingModel and cannot start recording against a stale Ready.
        _state.value = UiState.LoadingModel
        viewModelScope.launch(deps.asrDispatcher) {
            try {
                val loadStart = nowMs()
                val newEngine = deps.createEngine(language, _threads.value)
                _stats.update { (it ?: PipelineStats()).copy(modelLoadMs = nowMs() - loadStart) }
                engine?.release()
                engine = newEngine
                if (segmenter == null) {
                    segmenter = deps.createSegmenter(pauseSensitivity.minSilenceSec)
                }
                _state.value = UiState.Ready
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                // Old engine was NOT released above, so retry() cannot double-release.
                _state.value = UiState.Failed(t.message ?: t.javaClass.simpleName)
            }
        }
    }

    /** Runs on the recorder thread. */
    private fun handleChunk(chunk: FloatArray) {
        _level.value = normalizedRms(chunk)
        val channel = segmentChannel ?: return
        val segments = segmenter?.feed(chunk) ?: return
        segments.forEach { channel.trySend(it) }
    }

    /** Ordered single-thread consumer: segments in, transcript text out. */
    private fun startConsumer(): Channel<FloatArray> {
        val channel = Channel<FloatArray>(Channel.UNLIMITED)
        segmentChannel = channel
        consumerJob = viewModelScope.launch(deps.asrDispatcher) {
            for (segment in channel) {
                val decodeStart = nowMs()
                val text = engine?.transcribe(segment, SAMPLE_RATE).orEmpty()
                val decodeMs = nowMs() - decodeStart
                val audioMs = segment.size.toLong() * 1000 / SAMPLE_RATE
                _stats.update { (it ?: PipelineStats()).addSegment(audioMs, decodeMs) }
                var clean = text.trim()
                if (fillerFilterEnabled) {
                    clean = stripFillers(clean, _language.value)
                }
                clean = normalizePunctuation(clean)
                if (clean.isNotBlank()) {
                    _transcript.update { current ->
                        if (current.isBlank()) clean else "$current $clean"
                    }
                }
            }
        }
        return channel
    }

    /**
     * Sole finalization path; entered only through [beginFinalize], so it can
     * never run twice for one recording. The recorder is joined before the
     * VAD flush, keeping all segmenter access sequential.
     */
    private suspend fun finishRecording(endState: UiState) {
        recorder?.stop()
        recorder = null
        _level.value = 0f

        val channel = segmentChannel
        segmenter?.flush().orEmpty().forEach { channel?.trySend(it) }
        completeTranscription(endState)
    }

    /** Shared tail of live recording and benchmark: drain, copy, finish. */
    private suspend fun completeTranscription(endState: UiState) {
        segmentChannel?.close()
        consumerJob?.join()
        segmentChannel = null
        consumerJob = null

        val text = _transcript.value.trim()
        if (autoCopy && text.isNotEmpty() && deps.copyToClipboard(text)) {
            _events.tryEmit(TranscriptEvent.CopiedToClipboard(automatic = true))
        }
        if (stopRequestedAtMs != 0L) {
            val finalizeMs = nowMs() - stopRequestedAtMs
            stopRequestedAtMs = 0L
            _stats.update { (it ?: PipelineStats()).copy(lastFinalizeMs = finalizeMs) }
        }
        _state.value = endState
    }

    private fun applySettings(settings: OroSettings) {
        autoCopy = settings.autoCopy
        fillerFilterEnabled = settings.fillerFilter
        if (pauseSensitivity != settings.pauseSensitivity) {
            pauseSensitivity = settings.pauseSensitivity
            // Settings UI is unreachable mid-recording, but guard anyway:
            // never swap the segmenter under a live audio thread.
            if (_state.value != UiState.Recording && _state.value != UiState.Finalizing) {
                viewModelScope.launch(deps.asrDispatcher) {
                    segmenter?.release()
                    segmenter = deps.createSegmenter(settings.pauseSensitivity.minSilenceSec)
                }
            }
        }
    }

    /** Removes standalone hesitation tokens (opt-in, language-aware). */
    private fun stripFillers(text: String, language: Language): String {
        val fillers = FILLERS[language] ?: return text
        val kept = text.split(" ").filter { token ->
            val word = token.trim { it in PUNCTUATION_CHARS }.lowercase()
            word.isEmpty() || word !in fillers
        }
        return kept.joinToString(" ")
            .replace(PUNCTUATION_RUN, "$1")
            .replace(MULTI_SPACE, " ")
            .trim()
    }

    /** Canary emits tokenizer spacing before punctuation ("Wort ,") — strip it. */
    private fun normalizePunctuation(text: String): String =
        text.replace(PUNCTUATION_SPACING, "$1")

    private fun nowMs(): Long = System.nanoTime() / 1_000_000

    private fun normalizedRms(chunk: FloatArray): Float {
        if (chunk.isEmpty()) return 0f
        var sum = 0.0
        for (sample in chunk) {
            sum += sample * sample
        }
        val rms = sqrt(sum / chunk.size).toFloat()
        return min(1f, rms * LEVEL_GAIN)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val DEFAULT_THREADS = 2
        const val CHUNK_SIZE = 512

        // Typical speech RMS sits around 0.05–0.3; scale into a visible 0..1 range.
        private const val LEVEL_GAIN = 6f

        private val PUNCTUATION_SPACING = Regex("\\s+([.,!?;:])")
        private val PUNCTUATION_RUN = Regex("([.,!?;:])(?:\\s*[.,!?;:])+")
        private val MULTI_SPACE = Regex(" {2,}")
        private const val PUNCTUATION_CHARS = ".,!?;:"

        // Conservative, language-aware hesitation tokens. German "um" or
        // Spanish "este" are real words — deliberately NOT in these sets.
        private val FILLERS = mapOf(
            Language.GERMAN to setOf("ähm", "äh", "mhm", "hmm", "hm"),
            Language.ENGLISH to setOf("um", "uh", "uhm", "erm", "hmm"),
            Language.FRENCH to setOf("euh", "heu"),
            Language.SPANISH to setOf("eh", "em"),
        )

        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { TranscriptionController(TranscriptionDeps.production(context)) }
        }
    }
}
