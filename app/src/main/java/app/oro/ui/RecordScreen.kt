package app.oro.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.core.content.ContextCompat
import app.oro.BuildConfig
import app.oro.R
import app.oro.audio.WavReader
import app.oro.settings.OroSettings
import app.oro.transcript.ClipboardHelper
import app.oro.transcript.PipelineStats
import app.oro.transcript.TranscriptEvent
import app.oro.transcript.TranscriptionController
import app.oro.transcript.UiState
import app.oro.ui.components.ActionRow
import app.oro.ui.components.CopiedPill
import app.oro.ui.components.LanguageSelector
import app.oro.ui.components.MicButton
import app.oro.ui.components.SettingsSheet
import app.oro.ui.components.StatusLine
import app.oro.ui.components.TickMeter
import app.oro.ui.components.TopBar
import app.oro.ui.components.TranscriptCard
import app.oro.ui.components.rememberRecordingMotion
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroFonts
import app.oro.ui.theme.rememberReducedMotion
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The one screen, per docs/design_handoff_oro_screen. */
@Composable
fun RecordScreen(
    controller: TranscriptionController,
    settings: OroSettings,
    onUpdateSettings: (OroSettings) -> Unit,
) {
    val state by controller.state.collectAsState()
    val transcript by controller.transcript.collectAsState()
    val level by controller.level.collectAsState()
    val language by controller.language.collectAsState()
    val stats by controller.stats.collectAsState()
    val threads by controller.threads.collectAsState()

    val colors = LocalOroColors.current
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()

    val isRecording = state == UiState.Recording
    val busy = isRecording || state == UiState.Finalizing

    var showSettings by remember { mutableStateOf(false) }

    // Copied-pill (also used for the permission rationale).
    var toast by remember { mutableStateOf<String?>(null) }
    val copiedAuto = stringResource(R.string.copied_auto)
    val copiedManual = stringResource(R.string.copied_manual)
    val permissionRationale = stringResource(R.string.permission_rationale)
    // Android 13+ shows its own system-level "copied" overlay for every
    // clipboard write; showing our pill too would double the confirmation
    // (field finding, test 1). Only pre-13 devices need our pill.
    val systemShowsCopyConfirmation = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    LaunchedEffect(controller) {
        controller.events.collect { event ->
            when (event) {
                is TranscriptEvent.CopiedToClipboard ->
                    if (!systemShowsCopyConfirmation) {
                        toast = if (event.automatic) copiedAuto else copiedManual
                    }
            }
        }
    }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2_200)
            toast = null
        }
    }

    // Recording keeps the screen on (no foreground service needed).
    val view = LocalView.current
    DisposableEffect(isRecording) {
        view.keepScreenOn = isRecording
        onDispose { view.keepScreenOn = false }
    }

    // Elapsed timer for the status line.
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(isRecording) {
        if (isRecording) {
            elapsed = 0
            while (true) {
                delay(1_000)
                elapsed += 1
            }
        }
    }

    val motion by rememberRecordingMotion(level, isRecording)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) controller.startRecording() else toast = permissionRationale
    }

    // Debug benchmark (#6): run a WAV through the exact live pipeline.
    val scope = rememberCoroutineScope()
    val wavLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val samples = runCatching {
                    context.contentResolver.openInputStream(uri)?.use(WavReader::readAs16kMono)
                }.getOrNull()
                withContext(Dispatchers.Main) {
                    if (samples != null) {
                        controller.transcribeBenchmark(samples)
                    } else {
                        toast = "WAV nicht lesbar (16-bit PCM nötig)"
                    }
                }
            }
        }
    }

    fun onMicTap() {
        when {
            state == UiState.Recording -> controller.stopRecording()
            state != UiState.Ready -> Unit
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED -> controller.startRecording()

            else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            TopBar(
                settingsEnabled = !busy,
                onSettings = { showSettings = true },
            )
            Spacer(Modifier.height(14.dp))
            LanguageSelector(
                selected = language,
                enabled = state == UiState.Ready,
                onSelect = controller::setLanguage,
            )
            Spacer(Modifier.height(16.dp))
            TranscriptCard(
                transcript = transcript,
                busy = busy,
                reducedMotion = reducedMotion,
                onEdit = controller::updateTranscript,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            Spacer(Modifier.height(14.dp))
            ActionRow(
                hasText = transcript.isNotBlank(),
                onCopy = controller::copyTranscript,
                onShare = {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, transcript.trim())
                    context.startActivity(
                        Intent.createChooser(send, context.getString(R.string.share_chooser_title)),
                    )
                },
                onClear = controller::clearTranscript,
            )
            Spacer(Modifier.height(14.dp))
            TickMeter(
                motion = motion,
                active = isRecording,
                reducedMotion = reducedMotion,
            )
            MicButton(
                state = state,
                motion = motion,
                reducedMotion = reducedMotion,
                onTap = ::onMicTap,
            )
            StatusLine(
                state = state,
                elapsedSec = elapsed,
                hasText = transcript.isNotBlank(),
                reducedMotion = reducedMotion,
                onRetry = controller::retry,
            )
            if (BuildConfig.DEBUG) {
                DebugPanel(
                    stats = stats,
                    threads = threads,
                    ready = state == UiState.Ready,
                    onSetThreads = controller::setThreads,
                    onCopyDiagnostics = {
                        val copied = ClipboardHelper.copy(context, buildDiagnostics(stats, threads))
                        if (copied && !systemShowsCopyConfirmation) {
                            toast = copiedManual
                        }
                    },
                    onWavTest = {
                        wavLauncher.launch(arrayOf("audio/x-wav", "audio/wav", "audio/*"))
                    },
                )
            }
            Spacer(Modifier.height(18.dp))
        }

        CopiedPill(
            text = toast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 256.dp),
        )

        if (showSettings) {
            SettingsSheet(
                settings = settings,
                onDismiss = { showSettings = false },
                onUpdate = onUpdateSettings,
            )
        }
    }
}

/** Debug builds only: pipeline numbers, thread tuning, one-tap diagnostics copy (#6). */
@Composable
private fun DebugPanel(
    stats: PipelineStats?,
    threads: Int,
    ready: Boolean,
    onSetThreads: (Int) -> Unit,
    onCopyDiagnostics: () -> Unit,
    onWavTest: () -> Unit,
) {
    val colors = LocalOroColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (stats != null) {
            val line1 = buildList {
                stats.modelLoadMs?.let { add("model %.1fs".format(it / 1000.0)) }
                stats.averageRtf?.let { add("RTF Ø %.2f (%d seg)".format(it, stats.segmentCount)) }
                stats.lastFinalizeMs?.let { add("stop→text %.1fs".format(it / 1000.0)) }
            }
            if (line1.isNotEmpty()) {
                DebugText(line1.joinToString("  ·  "), colors.faint)
            }
            if (stats.segmentCount > 0) {
                DebugText(
                    "seg Ø %.1fs  ·  RTF first %.2f / min %.2f / max %.2f".format(
                        stats.averageSegmentSec ?: 0.0,
                        stats.firstRtf ?: 0.0,
                        stats.minRtf ?: 0.0,
                        stats.maxRtf ?: 0.0,
                    ),
                    colors.faint,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DebugText("thr:", colors.faint)
            listOf(1, 2, 4, 6).forEach { count ->
                DebugText(
                    text = "$count",
                    color = if (count == threads) colors.goldTx else colors.faint,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = ready,
                    ) { onSetThreads(count) },
                )
            }
            DebugText(
                text = "· diag kopieren",
                color = colors.goldTx,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCopyDiagnostics,
                ),
            )
            DebugText(
                text = "· wav test",
                color = colors.goldTx,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = ready,
                    onClick = onWavTest,
                ),
            )
        }
    }
}

@Composable
private fun DebugText(text: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = OroFonts.mono,
        fontSize = 9.sp,
        color = color,
        modifier = modifier.padding(top = 4.dp),
    )
}

private fun buildDiagnostics(stats: PipelineStats?, threads: Int): String {
    val soc = if (Build.VERSION.SDK_INT >= 31) {
        "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}"
    } else {
        "unknown"
    }
    fun ms(value: Long?) = value?.let { "%.1fs".format(it / 1000.0) } ?: "–"
    fun rtf(value: Double?) = value?.let { "%.2f".format(it) } ?: "–"
    return buildString {
        appendLine(
            "ORO diag · ${Build.MANUFACTURER} ${Build.MODEL} · SDK ${Build.VERSION.SDK_INT} · " +
                "SoC $soc · ${Runtime.getRuntime().availableProcessors()} cores",
        )
        appendLine("threads=$threads · model load=${ms(stats?.modelLoadMs)}")
        appendLine(
            "segments n=${stats?.segmentCount ?: 0} · " +
                "audio Ø ${stats?.averageSegmentSec?.let { "%.1fs".format(it) } ?: "–"}",
        )
        appendLine(
            "RTF Ø ${rtf(stats?.averageRtf)} · first ${rtf(stats?.firstRtf)} · " +
                "min ${rtf(stats?.minRtf)} · max ${rtf(stats?.maxRtf)}",
        )
        append("stop→text ${ms(stats?.lastFinalizeMs)}")
    }
}
