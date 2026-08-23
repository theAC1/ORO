package app.oro.transcript

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle

object ClipboardHelper {

    /**
     * Copies [text] to the system clipboard, marked sensitive on Android 13+
     * so OS/OEM clipboard features (previews, cross-device sync like Phone
     * Link) treat dictated content as confidential.
     */
    fun copy(context: Context, text: String): Boolean {
        val manager = context.getSystemService(ClipboardManager::class.java) ?: return false
        val clip = ClipData.newPlainText("ORO transcript", text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        manager.setPrimaryClip(clip)
        return true
    }
}
