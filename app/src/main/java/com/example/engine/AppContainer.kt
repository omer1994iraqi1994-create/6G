package com.example.engine

import android.app.Application
import com.example.data.local.NexoraDatabase
import com.example.data.local.NexoraPreferences
import com.example.data.repository.NexoraRepository

class AppContainer(application: Application) {
    private val database by lazy { NexoraDatabase.getInstance(application) }
    val preferences by lazy { NexoraPreferences(application) }
    val repository by lazy {
        NexoraRepository(
            speedTestDao = database.speedTestDao(),
            engineEventDao = database.engineEventDao(),
            preferences = preferences
        )
    }
    val telemetryManager by lazy { NetworkTelemetryManager(application) }
    val modeController by lazy { NetworkModeController(application) }
    val smartEngine by lazy { SmartNetworkEngine() }
    val speedTestEngine by lazy { SpeedTestEngine() }
}
