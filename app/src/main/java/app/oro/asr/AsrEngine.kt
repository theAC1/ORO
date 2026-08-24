package app.oro.asr

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig

/**
 * On-device speech recognizer backed by sherpa-onnx running the bundled
 * NVIDIA Canary-180m-flash int8 model (en/es/de/fr, CC-BY-4.0).
 *
 * Not thread-safe: confine all calls to a single thread. The language is
 * fixed at creation; switching languages means creating a new engine.
 */
class AsrEngine private constructor(private val recognizer: OfflineRecognizer) : SpeechToText {

    override fun transcribe(samples: FloatArray, sampleRate: Int): String {
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(samples, sampleRate)
            recognizer.decode(stream)
            return recognizer.getResult(stream).text.trim()
        } finally {
            stream.release()
        }
    }

    override fun release() = recognizer.release()

    companion object {
        private const val MODEL_DIR = "models/canary"

        fun create(assets: AssetManager, language: Language, numThreads: Int = 2): AsrEngine {
            val config = OfflineRecognizerConfig(
                modelConfig = OfflineModelConfig(
                    canary = OfflineCanaryModelConfig(
                        encoder = "$MODEL_DIR/encoder.int8.onnx",
                        decoder = "$MODEL_DIR/decoder.int8.onnx",
                        srcLang = language.code,
                        tgtLang = language.code,
                        usePnc = true,
                    ),
                    tokens = "$MODEL_DIR/tokens.txt",
                    numThreads = numThreads,
                ),
            )
            return AsrEngine(OfflineRecognizer(assetManager = assets, config = config))
        }
    }
}
