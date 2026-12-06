package com.velocity.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "velocity_settings")

data class VelocitySettings(
    val defaultThreads: Int = 16,
    val maxSimultaneousDownloads: Int = 3,
    val wifiOnlyDefault: Boolean = false,
    val adBlockEnabled: Boolean = true,
    val autoCatchDownloads: Boolean = true,
    val forceCrystalDarkWeb: Boolean = false,
    val destinationTreeUri: String? = null,
    val destinationLabel: String = "Downloads/Velocity"
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val DEFAULT_THREADS = intPreferencesKey("default_threads")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val AD_BLOCK = booleanPreferencesKey("ad_block")
        val AUTO_CATCH = booleanPreferencesKey("auto_catch")
        val FORCE_DARK_WEB = booleanPreferencesKey("force_dark_web")
        val DEST_TREE_URI = stringPreferencesKey("dest_tree_uri")
        val DEST_LABEL = stringPreferencesKey("dest_label")
    }

    val settings: Flow<VelocitySettings> = context.dataStore.data.map { prefs ->
        VelocitySettings(
            defaultThreads = (prefs[Keys.DEFAULT_THREADS] ?: 16).coerceIn(1, 16),
            maxSimultaneousDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 3).coerceIn(1, 5),
            wifiOnlyDefault = prefs[Keys.WIFI_ONLY] ?: false,
            adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
            autoCatchDownloads = prefs[Keys.AUTO_CATCH] ?: true,
            forceCrystalDarkWeb = prefs[Keys.FORCE_DARK_WEB] ?: false,
            destinationTreeUri = prefs[Keys.DEST_TREE_URI],
            destinationLabel = prefs[Keys.DEST_LABEL] ?: "Downloads/Velocity"
        )
    }

    suspend fun setDefaultThreads(threads: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_THREADS] = threads.coerceIn(1, 16) }
    }

    suspend fun setMaxSimultaneous(count: Int) {
        context.dataStore.edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 5) }
    }

    suspend fun setWifiOnlyDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AD_BLOCK] = enabled }
    }

    suspend fun setAutoCatchDownloads(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CATCH] = enabled }
    }

    suspend fun setForceCrystalDarkWeb(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FORCE_DARK_WEB] = enabled }
    }

    suspend fun setDestinationFolder(treeUri: String?, label: String) {
        context.dataStore.edit {
            if (treeUri == null) {
                it.remove(Keys.DEST_TREE_URI)
            } else {
                it[Keys.DEST_TREE_URI] = treeUri
            }
            it[Keys.DEST_LABEL] = label
        }
    }
}
