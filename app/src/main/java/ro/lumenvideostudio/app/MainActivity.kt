package ro.lumenvideostudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import ro.lumenvideostudio.design.LumenTheme
import ro.lumenvideostudio.design.dashboard.LumenDashboard

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumenTheme {
                LumenDashboard(
                    onCreateProject = { /* Stage 1 shell; project workflow follows. */ },
                    onOpenMedia = { /* Media import is implemented in Stage 2. */ }
                )
            }
        }
    }
}
