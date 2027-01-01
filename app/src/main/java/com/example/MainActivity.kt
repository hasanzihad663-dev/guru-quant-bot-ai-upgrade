package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.BotStateHolder
import com.example.ui.GuruQuantApp
import com.example.ui.theme.GuruQuantTheme
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BotStateHolder.ensureInitialized(this)
        handleShareIntent(intent)
        setContent {
            val settings by BotStateHolder.settings
                .collectAsState()
            GuruQuantTheme(darkTheme = settings.darkTheme) {
                GuruQuantApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Nijer app (PIN screen shoho) samne thakle floating widget hide
        BotStateHolder.setAppInForeground(true)
    }

    override fun onPause() {
        // Quotex/onno app-e gele widget abar dekhabe
        BotStateHolder.setAppInForeground(false)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        // Floating SCAN theke permission na thakle service ei extra diye
        // app khule — AppShell boro Allow button shoho guide dekhabe.
        if (intent?.getBooleanExtra(EXTRA_OPEN_OVERLAY_PERMISSION, false) == true) {
            BotStateHolder.requestOverlayPermissionGuide()
        }
        if (intent?.action != Intent.ACTION_SEND) return
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (uri != null) sharedScreenshotUri.value = uri
    }

    companion object {
        /** Share intent diye asha screenshot — AppShell eta collect kore. */
        val sharedScreenshotUri = MutableStateFlow<Uri?>(null)

        const val EXTRA_OPEN_OVERLAY_PERMISSION = "open_overlay_permission"
    }
}
