package app.oro.transcript

import app.oro.asr.Language
import app.oro.asr.SpeechSegmenter
import app.oro.asr.SpeechToText
import app.oro.audio.Recorder
import app.oro.settings.OroSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TranscriptionControllerTest {

    private lateinit var dispatcher: TestDispatcher

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeEngine(private val name: String) : SpeechToText {
        var releaseCount = 0

        override fun transcribe(samples: FloatArray, sampleRate: Int): String =
            samples.firstOrNull()?.toInt()?.toString() ?: ""

        override fun release() {
            releaseCount += 1
        }
    }

    private class FakeSegmenter : SpeechSegmenter {
        var nextSegments: List<FloatArray> = emptyList()
        var flushSegments: List<FloatArray> = emptyList()

        override fun feed(chunk: FloatArray): List<FloatArray> {
            val segments = nextSegments
            nextSegments = emptyList()
            return segments
        }

        override fun flush(): List<FloatArray> {
            val segments = flushSegments
            flushSegments = emptyList()
            return segments
        }

        override fun reset() = Unit
        override fun release() = Unit
    }

    private class FakeRecorder : Recorder {
        var started = false
        override fun start() {
            started = true
        }

        override fun stop() {
            started = false
        }
    }

    private class Harness(
        dispatcher: TestDispatcher,
        settings: Flow<OroSettings> = flowOf(OroSettings()),
        val engineFactory: (Language, Int) -> SpeechToText,
    ) {
        val segmenter = FakeSegmenter()
        val copies = mutableListOf<String>()
        var recordersCreated = 0
        var onChunk: ((FloatArray) -> Unit)? = null
        var onError: ((String) -> Unit)? = null

        val controller = TranscriptionController(
            TranscriptionDeps(
                createEngine = engineFactory,
                createSegmenter = { _ -> segmenter },
                createRecorder = { chunk, error ->
                    recordersCreated += 1
                    onChunk = chunk
                    onError = error
                    FakeRecorder()
                },
                copyToClipboard = { text ->
                    copies.add(text)
                    true
                },
                asrDispatcher = dispatcher,
                ioDispatcher = dispatcher,
                settings = settings,
            ),
        )
    }

    @Test
    fun initialLoad_reachesReady() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e1") }
        assertEquals(UiState.LoadingModel, harness.controller.state.value)
        testScheduler.advanceUntilIdle()
        assertEquals(UiState.Ready, harness.controller.state.value)
    }

    @Test
    fun record_appendsSegmentsInOrder_andAutoCopiesOnceOnStop() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e1") }
        testScheduler.advanceUntilIdle()

        harness.controller.startRecording()
        assertEquals(UiState.Recording, harness.controller.state.value)

        harness.segmenter.nextSegments = listOf(floatArrayOf(1f), floatArrayOf(2f))
        harness.onChunk?.invoke(FloatArray(512))
        testScheduler.advanceUntilIdle()
        assertEquals("1 2", harness.controller.transcript.value)

        harness.segmenter.flushSegments = listOf(floatArrayOf(3f))
        harness.controller.stopRecording()
        testScheduler.advanceUntilIdle()

        assertEquals(UiState.Ready, harness.controller.state.value)
        assertEquals("1 2 3", harness.controller.transcript.value)
        assertEquals(listOf("1 2 3"), harness.copies)
    }

    @Test
    fun errorAndStop_finalizeExactlyOnce() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e1") }
        testScheduler.advanceUntilIdle()

        harness.controller.startRecording()
        harness.segmenter.nextSegments = listOf(floatArrayOf(7f))
        harness.onChunk?.invoke(FloatArray(512))

        // Race: mic error and user stop land back to back; CAS lets one win.
        harness.onError?.invoke("mic died")
        harness.controller.stopRecording()
        testScheduler.advanceUntilIdle()

        assertEquals(UiState.Failed("mic died"), harness.controller.state.value)
        assertEquals(1, harness.copies.size)
    }

    @Test
    fun engineCreateFailure_keepsOldEngine_andRetryDoesNotDoubleRelease() = runTest(dispatcher) {
        val engine1 = FakeEngine("e1")
        val engine2 = FakeEngine("e2")
        var calls = 0
        val harness = Harness(dispatcher) { _, _ ->
            calls += 1
            when (calls) {
                1 -> engine1
                2 -> error("model missing")
                else -> engine2
            }
        }
        testScheduler.advanceUntilIdle()
        assertEquals(UiState.Ready, harness.controller.state.value)

        harness.controller.setLanguage(Language.ENGLISH)
        testScheduler.advanceUntilIdle()
        assertTrue(harness.controller.state.value is UiState.Failed)
        assertEquals("old engine must not be released on failed swap", 0, engine1.releaseCount)

        harness.controller.retry()
        testScheduler.advanceUntilIdle()
        assertEquals(UiState.Ready, harness.controller.state.value)
        assertEquals("old engine released exactly once after successful swap", 1, engine1.releaseCount)
        assertEquals(0, engine2.releaseCount)
    }

    @Test
    fun setLanguage_immediatelyBlocksRecording() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e") }
        testScheduler.advanceUntilIdle()

        harness.controller.setLanguage(Language.ENGLISH)
        // State must flip synchronously — before the loader coroutine runs.
        assertEquals(UiState.LoadingModel, harness.controller.state.value)
        harness.controller.startRecording()
        assertEquals(0, harness.recordersCreated)

        testScheduler.advanceUntilIdle()
        assertEquals(UiState.Ready, harness.controller.state.value)
    }

    @Test
    fun segmentText_getsPunctuationSpacingNormalized() = runTest(dispatcher) {
        val punctEngine = object : SpeechToText {
            override fun transcribe(samples: FloatArray, sampleRate: Int): String =
                "Hallo , Welt . Geht es ?"

            override fun release() = Unit
        }
        val harness = Harness(dispatcher) { _, _ -> punctEngine }
        testScheduler.advanceUntilIdle()

        harness.controller.startRecording()
        harness.segmenter.nextSegments = listOf(floatArrayOf(1f))
        harness.onChunk?.invoke(FloatArray(512))
        harness.controller.stopRecording()
        testScheduler.advanceUntilIdle()

        assertEquals("Hallo, Welt. Geht es?", harness.controller.transcript.value)
    }

    @Test
    fun benchmark_runsThroughPipeline_andEndsReady() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e") }
        testScheduler.advanceUntilIdle()

        harness.segmenter.flushSegments = listOf(floatArrayOf(9f))
        harness.controller.transcribeBenchmark(FloatArray(1024))
        assertEquals(UiState.Finalizing, harness.controller.state.value)
        testScheduler.advanceUntilIdle()

        assertEquals(UiState.Ready, harness.controller.state.value)
        assertEquals("9", harness.controller.transcript.value)
        assertEquals(listOf("9"), harness.copies)
    }

    @Test
    fun fillerFilter_removesHesitationTokens_whenEnabled() = runTest(dispatcher) {
        val fillerEngine = object : SpeechToText {
            override fun transcribe(samples: FloatArray, sampleRate: Int): String =
                "Hallo ähm , das ist äh ein Test ."

            override fun release() = Unit
        }
        val harness = Harness(
            dispatcher,
            settings = flowOf(OroSettings(fillerFilter = true)),
        ) { _, _ -> fillerEngine }
        testScheduler.advanceUntilIdle()

        harness.controller.startRecording()
        harness.segmenter.nextSegments = listOf(floatArrayOf(1f))
        harness.onChunk?.invoke(FloatArray(512))
        harness.controller.stopRecording()
        testScheduler.advanceUntilIdle()

        assertEquals("Hallo, das ist ein Test.", harness.controller.transcript.value)
    }

    @Test
    fun autoCopyOff_skipsClipboardOnStop() = runTest(dispatcher) {
        val harness = Harness(
            dispatcher,
            settings = flowOf(OroSettings(autoCopy = false)),
        ) { _, _ -> FakeEngine("e") }
        testScheduler.advanceUntilIdle()

        harness.controller.startRecording()
        harness.segmenter.nextSegments = listOf(floatArrayOf(3f))
        harness.onChunk?.invoke(FloatArray(512))
        harness.controller.stopRecording()
        testScheduler.advanceUntilIdle()

        assertEquals("3", harness.controller.transcript.value)
        assertEquals(emptyList<String>(), harness.copies)
    }

    @Test
    fun stats_accumulateSegmentMetrics() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e") }
        testScheduler.advanceUntilIdle()

        harness.controller.startRecording()
        // 1600 samples at 16kHz = 100ms of audio per segment.
        val segment = FloatArray(1600) { if (it == 0) 5f else 0f }
        harness.segmenter.nextSegments = listOf(segment, segment.copyOf())
        harness.onChunk?.invoke(FloatArray(512))
        harness.controller.stopRecording()
        testScheduler.advanceUntilIdle()

        val stats = harness.controller.stats.value
        assertTrue(stats != null)
        assertEquals(2, stats!!.segmentCount)
        assertEquals(200, stats.totalAudioMs)
        assertTrue("model load time recorded", stats.modelLoadMs != null)
        assertTrue("finalize latency recorded", stats.lastFinalizeMs != null)
    }

    @Test
    fun transcriptEdits_blockedWhileRecordingOrFinalizing() = runTest(dispatcher) {
        val harness = Harness(dispatcher) { _, _ -> FakeEngine("e") }
        testScheduler.advanceUntilIdle()

        harness.controller.updateTranscript("edited")
        assertEquals("edited", harness.controller.transcript.value)

        harness.controller.startRecording()
        harness.controller.updateTranscript("must not apply")
        harness.controller.clearTranscript()
        assertEquals("edited", harness.controller.transcript.value)
    }
}
