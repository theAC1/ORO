package app.oro.asr

/** Seam for the speech recognizer, so the pipeline is testable without native code. */
interface SpeechToText {
    /** Transcribes one utterance of 16 kHz mono PCM in [-1, 1] float range. */
    fun transcribe(samples: FloatArray, sampleRate: Int): String

    fun release()
}
