package app.oro.transcript

import android.content.Context
import app.oro.asr.AsrEngine
import app.oro.asr.Language
import app.oro.asr.SpeechSegmenter
import app.oro.asr.SpeechToText
import app.oro.asr.VadSegmenter
import app.oro.audio.AudioRecorder
import app.oro.audio.Recorder
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher

/**
 * Constructor seams for [TranscriptionController]; production wiring lives in
 * [production], tests supply fakes.
 *
 * [asrDispatcher] MUST be single-threaded: both native sherpa-onnx objects are
 * not thread-safe, and the teardown protocol relies on FIFO execution to
 * release them only after in-flight work has finished.
 */
class TranscriptionDeps(
    val createEngine: (Language, Int) -> SpeechToText,
    val createSegmenter: () -> SpeechSegmenter,
    val createRecorder: (onChunk: (FloatArray) -> Unit, onError: (String) -> Unit) -> Recorder,
    val copyToClipboard: (String) -> Boolean,
    val asrDispatcher: CoroutineDispatcher,
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    val shutdown: () -> Unit = {},
) {
    companion object {
        fun production(context: Context): TranscriptionDeps {
            val appContext = context.applicationContext
            val dispatcher = Executors
                .newSingleThreadExecutor { runnable -> Thread(runnable, "oro-asr") }
                .asCoroutineDispatcher()
            return TranscriptionDeps(
                createEngine = { language, numThreads ->
                    AsrEngine.create(appContext.assets, language, numThreads)
                },
                createSegmenter = { VadSegmenter(appContext.assets) },
                createRecorder = { onChunk, onError ->
                    AudioRecorder(
                        sampleRate = VadSegmenter.SAMPLE_RATE,
                        chunkSize = VadSegmenter.WINDOW_SIZE,
                        onChunk = onChunk,
                        onError = onError,
                    )
                },
                copyToClipboard = { text -> ClipboardHelper.copy(appContext, text) },
                asrDispatcher = dispatcher,
                shutdown = { dispatcher.close() },
            )
        }
    }
}
