package com.example.data.repository

import com.example.data.local.EngineEventDao
import com.example.data.local.EngineEventEntity
import com.example.data.local.NexoraPreferences
import com.example.data.local.SpeedTestDao
import com.example.data.local.SpeedTestEntity
import com.example.data.local.UserPreferences
import com.example.data.model.EventSeverity
import com.example.data.model.NetworkModeId
import kotlinx.coroutines.flow.Flow

class NexoraRepository(
    private val speedTestDao: SpeedTestDao,
    private val engineEventDao: EngineEventDao,
    private val preferences: NexoraPreferences
) {
    val speedTestHistory: Flow<List<SpeedTestEntity>> = speedTestDao.observeHistory()
    val engineEvents: Flow<List<EngineEventEntity>> = engineEventDao.observeEvents()
    val userPreferences: Flow<UserPreferences> = preferences.preferencesFlow

    suspend fun saveSpeedTest(result: SpeedTestEntity) {
        speedTestDao.insert(result)
    }

    suspend fun deleteSpeedTest(id: Long) {
        speedTestDao.deleteById(id)
    }

    suspend fun clearSpeedTests() {
        speedTestDao.clearAll()
    }

    suspend fun logEvent(
        severity: EventSeverity,
        titleEn: String,
        titleAr: String,
        detailEn: String,
        detailAr: String,
        networkType: String,
        signalDbm: Int?
    ) {
        engineEventDao.insert(
            EngineEventEntity(
                timestampMs = System.currentTimeMillis(),
                severity = severity.name,
                titleEn = titleEn,
                titleAr = titleAr,
                detailEn = detailEn,
                detailAr = detailAr,
                networkType = networkType,
                signalDbm = signalDbm
            )
        )
    }

    suspend fun clearEvents() {
        engineEventDao.clearAll()
    }

    suspend fun saveSelectedMode(mode: NetworkModeId) = preferences.saveSelectedMode(mode)
    suspend fun restoreDefaultMode() = preferences.restoreDefaultMode()
    suspend fun setSmartEngineEnabled(enabled: Boolean) = preferences.setSmartEngineEnabled(enabled)
    suspend fun setCallProtectionEnabled(enabled: Boolean) = preferences.setCallProtectionEnabled(enabled)
    suspend fun setSelectedSimSlot(slot: Int) = preferences.setSelectedSimSlot(slot)
    suspend fun setLanguageCode(code: String) = preferences.setLanguageCode(code)
    suspend fun setRefreshIntervalSec(seconds: Int) = preferences.setRefreshIntervalSec(seconds)
}
