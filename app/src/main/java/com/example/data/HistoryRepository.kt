package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "oge_systems_prefs")

data class HistoryEntry(
    val id: String,
    val eq1: String,
    val eq2: String,
    val answerSummary: String,
    val methodName: String,
    val timestamp: Long
)

class HistoryRepository(private val context: Context) {

    private object Keys {
        val HISTORY_JSON = stringPreferencesKey("history_json")
        val DETAILED_MODE = booleanPreferencesKey("detailed_mode")
    }

    val historyFlow: Flow<List<HistoryEntry>> = context.dataStore.data.map { prefs ->
        parseHistory(prefs[Keys.HISTORY_JSON] ?: "[]")
    }

    val detailedModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DETAILED_MODE] ?: true
    }

    suspend fun setDetailedMode(detailed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DETAILED_MODE] = detailed
        }
    }

    suspend fun addEntry(eq1: String, eq2: String, answerSummary: String, methodName: String) {
        context.dataStore.edit { prefs ->
            val current = parseHistory(prefs[Keys.HISTORY_JSON] ?: "[]").toMutableList()
            current.removeAll { it.eq1 == eq1 && it.eq2 == eq2 }
            current.add(
                0,
                HistoryEntry(
                    id = "${System.currentTimeMillis()}",
                    eq1 = eq1,
                    eq2 = eq2,
                    answerSummary = answerSummary,
                    methodName = methodName,
                    timestamp = System.currentTimeMillis()
                )
            )
            val trimmed = current.take(25)
            prefs[Keys.HISTORY_JSON] = serializeHistory(trimmed)
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HISTORY_JSON] = "[]"
        }
    }

    private fun parseHistory(json: String): List<HistoryEntry> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                HistoryEntry(
                    id = obj.optString("id"),
                    eq1 = obj.optString("eq1"),
                    eq2 = obj.optString("eq2"),
                    answerSummary = obj.optString("answerSummary"),
                    methodName = obj.optString("methodName"),
                    timestamp = obj.optLong("timestamp")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeHistory(items: List<HistoryEntry>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("eq1", item.eq1)
                    put("eq2", item.eq2)
                    put("answerSummary", item.answerSummary)
                    put("methodName", item.methodName)
                    put("timestamp", item.timestamp)
                }
            )
        }
        return arr.toString()
    }
}
