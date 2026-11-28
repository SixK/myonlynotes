package fr.myonlynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import fr.myonlynotes.ui.MyOnlyNotesApp
import fr.myonlynotes.ui.theme.MyOnlyNotesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyOnlyNotesTheme {
                MyOnlyNotesApp()
            }
        }
    }
}
