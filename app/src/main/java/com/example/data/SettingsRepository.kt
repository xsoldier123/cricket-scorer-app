package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "cs_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val OVERS = intPreferencesKey("overs")
        val PLAYERS = intPreferencesKey("players")
        val THEME = stringPreferencesKey("theme")
        val MODE = stringPreferencesKey("mode")
        val WIDE_RUNS = intPreferencesKey("wide_runs")
        val NB_RUNS = intPreferencesKey("nb_runs")
        val SHOW_NB = booleanPreferencesKey("show_nb")
        val SHOW_LB = booleanPreferencesKey("show_lb")
        val SHOW_RO = booleanPreferencesKey("show_ro")
        val SWAP_RUNS = booleanPreferencesKey("swap_runs")
        val SWAP_BYES = booleanPreferencesKey("swap_byes")
        val SWAP_WIDE = booleanPreferencesKey("swap_wide")
        val SWAP_NB = booleanPreferencesKey("swap_nb")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            overs = (prefs[Keys.OVERS] ?: 6).coerceAtLeast(1),
            players = (prefs[Keys.PLAYERS] ?: 11).coerceAtLeast(2),
            theme = prefs[Keys.THEME] ?: "dark",
            mode = prefs[Keys.MODE] ?: "default",
            wideRuns = prefs[Keys.WIDE_RUNS] ?: 1,
            nbRuns = prefs[Keys.NB_RUNS] ?: 1,
            showNb = prefs[Keys.SHOW_NB] ?: true,
            showLb = prefs[Keys.SHOW_LB] ?: true,
            showRo = prefs[Keys.SHOW_RO] ?: true,
            swapRuns = prefs[Keys.SWAP_RUNS] ?: true,
            swapByes = prefs[Keys.SWAP_BYES] ?: true,
            swapWide = prefs[Keys.SWAP_WIDE] ?: true,
            swapNb = prefs[Keys.SWAP_NB] ?: true
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = AppSettings(
                overs = (prefs[Keys.OVERS] ?: 6).coerceAtLeast(1),
                players = (prefs[Keys.PLAYERS] ?: 11).coerceAtLeast(2),
                theme = prefs[Keys.THEME] ?: "dark",
                mode = prefs[Keys.MODE] ?: "default",
                wideRuns = prefs[Keys.WIDE_RUNS] ?: 1,
                nbRuns = prefs[Keys.NB_RUNS] ?: 1,
                showNb = prefs[Keys.SHOW_NB] ?: true,
                showLb = prefs[Keys.SHOW_LB] ?: true,
                showRo = prefs[Keys.SHOW_RO] ?: true,
                swapRuns = prefs[Keys.SWAP_RUNS] ?: true,
                swapByes = prefs[Keys.SWAP_BYES] ?: true,
                swapWide = prefs[Keys.SWAP_WIDE] ?: true,
                swapNb = prefs[Keys.SWAP_NB] ?: true
            )
            val next = transform(current)
            prefs[Keys.OVERS] = next.overs.coerceAtLeast(0)
            prefs[Keys.PLAYERS] = next.players.coerceAtLeast(0)
            prefs[Keys.THEME] = next.theme
            prefs[Keys.MODE] = next.mode
            prefs[Keys.WIDE_RUNS] = next.wideRuns
            prefs[Keys.NB_RUNS] = next.nbRuns
            prefs[Keys.SHOW_NB] = next.showNb
            prefs[Keys.SHOW_LB] = next.showLb
            prefs[Keys.SHOW_RO] = next.showRo
            prefs[Keys.SWAP_RUNS] = next.swapRuns
            prefs[Keys.SWAP_BYES] = next.swapByes
            prefs[Keys.SWAP_WIDE] = next.swapWide
            prefs[Keys.SWAP_NB] = next.swapNb
        }
    }
}
