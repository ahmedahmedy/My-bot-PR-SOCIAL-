package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.simulatorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pr_social_simulator_v2"
)

class WorkspaceRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val snapshotKey = stringPreferencesKey("app_snapshot_v2")

    val snapshotFlow: Flow<AppSnapshot> = context.simulatorDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val raw = prefs[snapshotKey]
            if (raw.isNullOrBlank()) {
                SeedData.initialSnapshot()
            } else {
                runCatching {
                    json.decodeFromString<AppSnapshot>(raw)
                }.getOrElse {
                    SeedData.initialSnapshot()
                }
            }
        }

    suspend fun saveSnapshot(snapshot: AppSnapshot) {
        val encoded = json.encodeToString(AppSnapshot.serializer(), snapshot)
        context.simulatorDataStore.edit { prefs ->
            prefs[snapshotKey] = encoded
        }
    }

    suspend fun resetSession(): AppSnapshot {
        val defaults = SeedData.initialSnapshot()
        saveSnapshot(defaults)
        return defaults
    }
}
