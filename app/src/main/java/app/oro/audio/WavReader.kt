package app.oro.audio

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal PCM16 WAV reader for the debug benchmark: parses mono/stereo
 * 16-bit PCM, downmixes to mono and linearly resamples to 16 kHz.
 */
object WavReader {

    private const val TARGET_RATE = 16_000

    /**
     * Reads a PCM16 WAV and returns 16 kHz mono float samples in [-1, 1].
     * @throws IllegalArgumentException for anything that is not 16-bit PCM.
     */
    fun readAs16kMono(stream: InputStream): FloatArray {
        val bytes = stream.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(bytes.size > 44) { "File too small for a WAV" }
        require(tag(buffer, 0) == "RIFF" && tag(buffer, 8) == "WAVE") { "Not a WAV file" }

        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0

        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkId = tag(buffer, offset)
            val chunkSize = buffer.getInt(offset + 4)
            when (chunkId) {
                "fmt " -> {
                    val audioFormat = buffer.getShort(offset + 8).toInt()
                    require(audioFormat == 1) { "Only PCM WAV supported (got format $audioFormat)" }
                    channels = buffer.getShort(offset + 10).toInt()
                    sampleRate = buffer.getInt(offset + 12)
                    bitsPerSample = buffer.getShort(offset + 22).toInt()
                }

                "data" -> {
                    dataOffset = offset + 8
                    dataSize = chunkSize
                }
            }
            offset += 8 + chunkSize + (chunkSize % 2)
        }

        require(bitsPerSample == 16) { "Only 16-bit PCM supported (got $bitsPerSample)" }
        require(channels in 1..2) { "Only mono/stereo supported (got $channels channels)" }
        require(sampleRate > 0 && dataOffset > 0 && dataSize > 0) { "Missing fmt/data chunk" }

        val frameCount = dataSize / (2 * channels)
        val mono = FloatArray(frameCount)
        for (frame in 0 until frameCount) {
            val base = dataOffset + frame * 2 * channels
            var sum = 0f
            for (channel in 0 until channels) {
                sum += buffer.getShort(base + channel * 2) / 32768f
            }
            mono[frame] = sum / channels
        }
        return if (sampleRate == TARGET_RATE) mono else resample(mono, sampleRate)
    }

    private fun resample(input: FloatArray, fromRate: Int): FloatArray {
        val ratio = TARGET_RATE.toDouble() / fromRate
        val outLength = (input.size * ratio).toInt()
        val output = FloatArray(outLength)
        for (i in 0 until outLength) {
            val position = i / ratio
            val index = position.toInt()
            val fraction = (position - index).toFloat()
            val next = if (index + 1 < input.size) input[index + 1] else input[index]
            output[i] = input[index] * (1f - fraction) + next * fraction
        }
        return output
    }

    private fun tag(buffer: ByteBuffer, offset: Int): String =
        String(
            byteArrayOf(
                buffer.get(offset),
                buffer.get(offset + 1),
                buffer.get(offset + 2),
                buffer.get(offset + 3),
            ),
            Charsets.US_ASCII,
        )
}
