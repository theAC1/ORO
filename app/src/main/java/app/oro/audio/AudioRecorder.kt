package app.oro.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures 16 kHz mono float PCM from the microphone on a dedicated thread
 * and delivers fixed-size chunks via [onChunk] (invoked on that thread).
 * Each chunk is a fresh copy — callers may hand it to other threads.
 */
class AudioRecorder(
    private val sampleRate: Int,
    private val chunkSize: Int,
    private val onChunk: (FloatArray) -> Unit,
    private val onError: (String) -> Unit,
) : Recorder {
    private val running = AtomicBoolean(false)
    private var thread: Thread? = null

    @Volatile
    private var activeRecord: AudioRecord? = null

    /** Caller must hold RECORD_AUDIO permission before calling. */
    override fun start() {
        if (!running.compareAndSet(false, true)) return
        thread = Thread(::captureLoop, "oro-audio").apply { start() }
    }

    /** Stops capture and waits for the capture thread to finish. */
    override fun stop() {
        running.set(false)
        // AudioRecord.stop() from another thread unblocks a pending blocking read(),
        // so the capture thread cannot outlive the join below with the mic open.
        runCatching { activeRecord?.stop() }
        thread?.join(2_000)
        thread = null
    }

    @SuppressLint("MissingPermission")
    private fun captureLoop() {
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_FLOAT,
        )
        if (minBuffer <= 0) {
            running.set(false)
            onError("Microphone does not support ${sampleRate / 1000} kHz mono capture")
            return
        }
        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_FLOAT,
            maxOf(minBuffer, chunkSize * Float.SIZE_BYTES * 4),
        )
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                running.set(false)
                onError("Could not open microphone")
                return
            }
            activeRecord = record
            record.startRecording()
            val buffer = FloatArray(chunkSize)
            while (running.get()) {
                val read = record.read(buffer, 0, chunkSize, AudioRecord.READ_BLOCKING)
                when {
                    read > 0 -> onChunk(buffer.copyOf(read))
                    read == 0 -> Thread.sleep(5)
                    else -> {
                        running.set(false)
                        onError("Microphone read failed (code $read)")
                    }
                }
            }
        } finally {
            activeRecord = null
            runCatching { record.stop() }
            record.release()
        }
    }
}
