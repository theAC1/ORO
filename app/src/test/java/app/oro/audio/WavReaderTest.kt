package app.oro.audio

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WavReaderTest {

    private fun wavBytes(
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
        frames: ShortArray,
    ): ByteArray {
        val dataSize = frames.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * channels * bitsPerSample / 8)
        buffer.putShort((channels * bitsPerSample / 8).toShort())
        buffer.putShort(bitsPerSample.toShort())
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        frames.forEach { buffer.putShort(it) }
        return buffer.array()
    }

    @Test
    fun readsMono16k_scaledToFloat() {
        val bytes = wavBytes(16_000, 1, 16, shortArrayOf(0, 16_384, -16_384, 32_767))
        val samples = WavReader.readAs16kMono(ByteArrayInputStream(bytes))
        assertEquals(4, samples.size)
        assertEquals(0f, samples[0], 1e-4f)
        assertEquals(0.5f, samples[1], 1e-4f)
        assertEquals(-0.5f, samples[2], 1e-4f)
    }

    @Test
    fun downmixesStereo() {
        val bytes = wavBytes(16_000, 2, 16, shortArrayOf(16_384, -16_384, 8_192, 8_192))
        val samples = WavReader.readAs16kMono(ByteArrayInputStream(bytes))
        assertEquals(2, samples.size)
        assertEquals(0f, samples[0], 1e-4f)
        assertEquals(0.25f, samples[1], 1e-4f)
    }

    @Test
    fun resamples48kTo16k() {
        val frames = ShortArray(4_800) { 1_000 }
        val bytes = wavBytes(48_000, 1, 16, frames)
        val samples = WavReader.readAs16kMono(ByteArrayInputStream(bytes))
        assertEquals(1_600, samples.size)
    }

    @Test
    fun rejectsNonPcm() {
        val bytes = wavBytes(16_000, 1, 16, shortArrayOf(0, 0))
        bytes[20] = 3 // audioFormat = IEEE float
        assertThrows(IllegalArgumentException::class.java) {
            WavReader.readAs16kMono(ByteArrayInputStream(bytes))
        }
    }
}
