package app.oro

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import app.oro.settings.SettingsRepository
import app.oro.ui.OroApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // FLAG_SECURE is opt-in via settings ("privacy screen"): blocks
        // screenshots/recording/Recents thumbnail of transcripts. Default off
        // by product decision (2026-08-24) — users own their transcripts.
        lifecycleScope.launch {
            SettingsRepository.get(this@MainActivity).settings.collect { settings ->
                if (settings.privacyScreen) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE,
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
        enableEdgeToEdge()
        setContent { OroApp() }
    }
}
