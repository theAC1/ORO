package app.oro.asr

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig

/**
 * Splits a continuous 16 kHz mono stream into speech segments using
 * Silero VAD. Feed [WINDOW_SIZE]-sample chunks via [feed]; completed
 * segments are returned as they close so long dictation is transcribed
 * progressively. Not thread-safe, but safe to use from different threads
 * sequentially (never concurrently).
 */
class VadSegmenter(assets: AssetManager) : SpeechSegmenter {

    private val vad = Vad(
        assetManager = assets,
        config = VadModelConfig(
            sileroVadModelConfig = SileroVadModelConfig(
                model = "models/silero_vad.onnx",
                threshold = 0.5f,
                // Tuned down from 0.6s after field test 1 (2026-08-24): with a
                // continuous speaker, segments averaged 14.9s and mostly hit
                // the 18s force-split — which can cut mid-word. A shorter
                // silence threshold lets natural pauses close segments first.
                minSilenceDuration = 0.45f,
                minSpeechDuration = 0.25f,
                windowSize = WINDOW_SIZE,
                // Keep each decode window well inside Canary's comfort zone.
                maxSpeechDuration = 18f,
            ),
            sampleRate = SAMPLE_RATE,
        ),
    )

    /** Accepts one chunk of exactly [WINDOW_SIZE] samples; returns any segments that closed. */
    override fun feed(chunk: FloatArray): List<FloatArray> {
        vad.acceptWaveform(chunk)
        return drain()
    }

    override fun flush(): List<FloatArray> {
        vad.flush()
        return drain()
    }

    override fun reset() = vad.reset()

    override fun release() = vad.release()

    private fun drain(): List<FloatArray> {
        val segments = mutableListOf<FloatArray>()
        while (!vad.empty()) {
            segments.add(vad.front().samples)
            vad.pop()
        }
        return segments
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val WINDOW_SIZE = 512
    }
}
