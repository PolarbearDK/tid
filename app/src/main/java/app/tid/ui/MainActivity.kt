package app.tid.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import app.tid.TidApp
import kotlinx.coroutines.launch

/** AppCompatActivity (not ComponentActivity) so the per-app language works on Android < 13. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TidTheme {
                MainScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Auto-stop tasks left running past midnight, and restore the notification after reboot.
        lifecycleScope.launch { (application as TidApp).tracker.onAppResumed() }
    }
}
