package app.oro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.oro.ui.OroApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Deliberately NO FLAG_SECURE: users own their transcripts and may
        // screenshot them (decision 2026-08-24, see docs/ARCHITECTURE.md).
        // An opt-in "privacy screen" toggle may come with the settings screen.
        enableEdgeToEdge()
        setContent { OroApp() }
    }
}
