package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.NetworkModeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexora_prefs")

data class UserPreferences(
    val selectedModeId: NetworkModeId = NetworkModeId.LTE_WCDMA_GSM,
    val previousModeId: NetworkModeId = NetworkModeId.LTE_WCDMA_GSM,
    val smartEngineEnabled: Boolean = true,
    val callProtectionEnabled: Boolean = true,
    val selectedSimSlot: Int = 0,
    val languageCode: String = "ar",
    val refreshIntervalSec: Int = 3
)

class NexoraPreferences(private val context: Context) {

    private object Keys {
        val SELECTED_MODE = stringPreferencesKey("selected_mode_id")
        val PREVIOUS_MODE = stringPreferencesKey("previous_mode_id")
        val SMART_ENGINE = booleanPreferencesKey("smart_engine_enabled")
        val CALL_PROTECTION = booleanPreferencesKey("call_protection_enabled")
        val SELECTED_SIM_SLOT = intPreferencesKey("selected_sim_slot")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_sec")
    }

    val preferencesFlow: Flow<UserPreferences> = context.nexoraDataStore.data.map { prefs ->
        val selectedMode = prefs[Keys.SELECTED_MODE]?.let {
            runCatching { NetworkModeId.valueOf(it) }.getOrNull()
        } ?: NetworkModeId.LTE_WCDMA_GSM
        val previousMode = prefs[Keys.PREVIOUS_MODE]?.let {
            runCatching { NetworkModeId.valueOf(it) }.getOrNull()
        } ?: NetworkModeId.LTE_WCDMA_GSM

        UserPreferences(
            selectedModeId = selectedMode,
            previousModeId = previousMode,
            smartEngineEnabled = prefs[Keys.SMART_ENGINE] ?: true,
            callProtectionEnabled = prefs[Keys.CALL_PROTECTION] ?: true,
            selectedSimSlot = prefs[Keys.SELECTED_SIM_SLOT] ?: 0,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ar",
            refreshIntervalSec = (prefs[Keys.REFRESH_INTERVAL] ?: 3).coerceIn(2, 10)
        )
    }

    suspend fun saveSelectedMode(newMode: NetworkModeId) {
        context.nexoraDataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_MODE] ?: NetworkModeId.LTE_WCDMA_GSM.name
            if (current != newMode.name) {
                prefs[Keys.PREVIOUS_MODE] = current
            }
            prefs[Keys.SELECTED_MODE] = newMode.name
        }
    }

    suspend fun restoreDefaultMode() {
        context.nexoraDataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_MODE] ?: NetworkModeId.LTE_WCDMA_GSM.name
            prefs[Keys.PREVIOUS_MODE] = current
            prefs[Keys.SELECTED_MODE] = NetworkModeId.LTE_WCDMA_GSM.name
        }
    }

    suspend fun setSmartEngineEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.SMART_ENGINE] = enabled }
    }

    suspend fun setCallProtectionEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.CALL_PROTECTION] = enabled }
    }

    suspend fun setSelectedSimSlot(slot: Int) {
        context.nexoraDataStore.edit { it[Keys.SELECTED_SIM_SLOT] = slot }
    }

    suspend fun setLanguageCode(code: String) {
        context.nexoraDataStore.edit { it[Keys.LANGUAGE_CODE] = if (code == "ar") "ar" else "en" }
    }

    suspend fun setRefreshIntervalSec(seconds: Int) {
        context.nexoraDataStore.edit { it[Keys.REFRESH_INTERVAL] = seconds.coerceIn(2, 10) }
    }
}
