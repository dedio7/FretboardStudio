package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.settings.AppSettings
import com.dedio.fretboardstudio.settings.SettingsStorage

/** In-memory stand-in for SharedPreferences so repository and ViewModel tests stay JVM-only. */
class TestSettingsStorage(initial: AppSettings = AppSettings()) : SettingsStorage {
    var saved: AppSettings = initial
        private set

    override fun read(): AppSettings = saved

    override fun write(settings: AppSettings) {
        saved = settings.normalized()
    }
}
