package app.oro.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.oro.BuildConfig
import app.oro.R
import app.oro.asr.Language
import app.oro.transcript.PipelineStats
import app.oro.transcript.TranscriptEvent
import app.oro.transcript.TranscriptionController
import app.oro.transcript.UiState
import kotlinx.coroutines.launch

@Composable
fun RecordScreen(controller: TranscriptionController) {
    val state by controller.state.collectAsState()
    val transcript by controller.transcript.collectAsState()
    val level by controller.level.collectAsState()
    val language by controller.language.collectAsState()
    val stats by controller.stats.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val copiedMessage = stringResource(R.string.copied_to_clipboard)
    val permissionRationale = stringResource(R.string.permission_rationale)

    LaunchedEffect(controller) {
        controller.events.collect { event ->
            when (event) {
                TranscriptEvent.CopiedToClipboard ->
                    snackbarHostState.showSnackbar(copiedMessage)
            }
        }
    }

    val isRecording = state == UiState.Recording
    val isBusy = isRecording || state == UiState.Finalizing
    val view = LocalView.current
    DisposableEffect(isRecording) {
        view.keepScreenOn = isRecording
        onDispose { view.keepScreenOn = false }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            controller.startRecording()
        } else {
            scope.launch { snackbarHostState.showSnackbar(permissionRationale) }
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

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LanguageSelector(
                selected = language,
                enabled = state == UiState.Ready,
                onSelect = controller::setLanguage,
            )

            OutlinedTextField(
                value = transcript,
                onValueChange = controller::updateTranscript,
                readOnly = isBusy,
                placeholder = { Text(stringResource(R.string.transcript_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
            )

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

            LevelIndicator(level = level, visible = isRecording)

            MicButton(state = state, onTap = ::onMicTap, onRetry = controller::retry)

            StatusLine(state = state)

            if (BuildConfig.DEBUG) {
                DebugStats(stats)
            }
        }
    }
}

@Composable
private fun LanguageSelector(
    selected: Language,
    enabled: Boolean,
    onSelect: (Language) -> Unit,
) {
    val languages = Language.entries
    SingleChoiceSegmentedButtonRow {
        languages.forEachIndexed { index, item ->
            SegmentedButton(
                selected = item == selected,
                onClick = { onSelect(item) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index = index, count = languages.size),
            ) {
                Text(item.label)
            }
        }
    }
}

@Composable
private fun ActionRow(
    hasText: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClear: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onCopy, enabled = hasText) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null)
            Text(stringResource(R.string.copy), modifier = Modifier.padding(start = 4.dp))
        }
        TextButton(onClick = onShare, enabled = hasText) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Text(stringResource(R.string.share), modifier = Modifier.padding(start = 4.dp))
        }
        TextButton(onClick = onClear, enabled = hasText) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null)
            Text(stringResource(R.string.clear), modifier = Modifier.padding(start = 4.dp))
        }
    }
}

@Composable
private fun LevelIndicator(level: Float, visible: Boolean) {
    val animated by animateFloatAsState(targetValue = if (visible) level else 0f, label = "level")
    LinearProgressIndicator(
        progress = { animated },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .height(6.dp),
    )
}

@Composable
private fun MicButton(state: UiState, onTap: () -> Unit, onRetry: () -> Unit) {
    when (state) {
        UiState.LoadingModel, UiState.Finalizing -> {
            CircularProgressIndicator(modifier = Modifier.size(56.dp))
        }

        is UiState.Failed -> {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }

        UiState.Ready, UiState.Recording -> {
            LargeFloatingActionButton(onClick = onTap) {
                Icon(
                    imageVector = if (state == UiState.Recording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = stringResource(
                        if (state == UiState.Recording) R.string.stop else R.string.record,
                    ),
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusLine(state: UiState) {
    val text = when (state) {
        UiState.LoadingModel -> stringResource(R.string.loading_model)
        UiState.Finalizing -> stringResource(R.string.transcribing)
        is UiState.Failed -> stringResource(R.string.error_model, state.message)
        UiState.Ready, UiState.Recording -> ""
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 12.dp),
    )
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
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(top = 6.dp),
    )
}
