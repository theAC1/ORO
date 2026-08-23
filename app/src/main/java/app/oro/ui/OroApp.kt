package app.oro.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import app.oro.transcript.TranscriptionController
import app.oro.ui.theme.OroTheme

@Composable
fun OroApp() {
    OroTheme {
        val context = LocalContext.current
        val controller: TranscriptionController =
            viewModel(factory = TranscriptionController.factory(context))
        RecordScreen(controller)
    }
}
