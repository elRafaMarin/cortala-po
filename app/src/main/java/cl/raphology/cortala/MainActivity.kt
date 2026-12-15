package cl.raphology.cortala

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.raphology.cortala.ui.navigation.CortalaPoApp
import cl.raphology.cortala.ui.theme.CortalaPoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as CortalaPoApplication).container

        setContent {
            CortalaPoTheme {
                CortalaPoApp(appContainer = appContainer)
            }
        }
    }
}
