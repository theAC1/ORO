package app.oro.audio

/** Seam for microphone capture, so the pipeline is testable without Android audio. */
interface Recorder {
    fun start()

    /** Must guarantee that no further chunks are delivered after it returns. */
    fun stop()
}
