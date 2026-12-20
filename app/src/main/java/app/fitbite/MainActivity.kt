package app.fitbite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.navigation.FitBiteApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitBiteTheme {
                FitBiteApp()
            }
        }
    }
}
