package ru.hse.smartnotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ru.hse.smartnotes.presentation.navigation.AppNavHost
import ru.hse.smartnotes.ui.theme.SmartNotesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as SmartNotesApp

        setContent {
            SmartNotesTheme {
                AppNavHost(container = app.container)
            }
        }
    }
}