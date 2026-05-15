package ru.hse.smartnotes

import android.app.Application
import ru.hse.smartnotes.core.AppContainer

class SmartNotesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}