package app.oro.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat
import app.oro.BuildConfig
import app.oro.R
import app.oro.transcript.PipelineStats
import app.oro.transcript.TranscriptEvent
import app.oro.transcript.TranscriptionController
import app.oro.transcript.UiState
import app.oro.ui.components.ActionRow
import app.oro.ui.components.CopiedPill
import app.oro.ui.components.LanguageSelector
import app.oro.ui.components.MicButton
import app.oro.ui.components.StatusLine
import app.oro.ui.components.TickMeter
import app.oro.ui.components.TopBar
import app.oro.ui.components.TranscriptCard
import app.oro.ui.components.rememberRecordingMotion
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroFonts
import app.oro.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

/** The one screen, per docs/design_handoff_oro_screen. */
@Composable
fun RecordScreen(controller: TranscriptionController) {
    val state by controller.state.collectAsState()
    val transcript by controller.transcript.collectAsState()
    val level by controller.level.collectAsState()
    val language by controller.language.collectAsState()
    val stats by controller.stats.collectAsState()

    val colors = LocalOroColors.current
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()

    val isRecording = state == UiState.Recording
    val busy = isRecording || state == UiState.Finalizing

    // Copied-pill (also used for the permission rationale).
    var toast by remember { mutableStateOf<String?>(null) }
    val copiedAuto = stringResource(R.string.copied_auto)
    val copiedManual = stringResource(R.string.copied_manual)
    val permissionRationale = stringResource(R.string.permission_rationale)
    LaunchedEffect(controller) {
        controller.events.collect { event ->
            when (event) {
                is TranscriptEvent.CopiedToClipboard ->
                    toast = if (event.automatic) copiedAuto else copiedManual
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
            TopBar()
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
                DebugStats(stats)
            }
            Spacer(Modifier.height(18.dp))
        }

        CopiedPill(
            text = toast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 256.dp),
        )
    }
}

/** Debug builds only: raw pipeline numbers for issue #6 benchmarking. */
@Composable
private fun DebugStats(stats: PipelineStats?) {
    if (stats == null) return
    val parts = buildList {
        stats.modelLoadMs?.let { add("model %.1fs".format(it / 1000.0)) }
        stats.averageRtf?.let { add("RTF Ø %.2f (%d seg)".format(it, stats.segmentCount)) }
        stats.lastFinalizeMs?.let { add("stop→text %.1fs".format(it / 1000.0)) }
    }
    if (parts.isEmpty()) return
    Text(
        text = parts.joinToString("  ·  "),
        fontFamily = OroFonts.mono,
        fontSize = 9.sp,
        color = LocalOroColors.current.faint,
        modifier = Modifier.padding(top = 6.dp),
    )
}
