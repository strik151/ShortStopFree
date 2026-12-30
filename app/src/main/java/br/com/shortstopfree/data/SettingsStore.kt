package br.com.shortstopfree.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.shortstopfree.core.BlockAction
import br.com.shortstopfree.core.Schedule
import br.com.shortstopfree.core.Settings
import br.com.shortstopfree.core.Stats
import br.com.shortstopfree.core.Target
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    val settings: Flow<Settings> = store.data.map { read(it) }

    suspend fun update(change: (Settings) -> Settings) {
        store.edit { write(it, change(read(it))) }
    }

    suspend fun recordAttempt(target: Target) = update {
        it.copy(stats = it.stats.add(LocalDate.now(), target))
    }

    private fun read(p: Preferences): Settings {
        val d = Settings()
        return Settings(
            enabled = p[ENABLED] ?: d.enabled,
            blocked = p[BLOCKED]?.mapNotNull { n -> Target.entries.firstOrNull { it.name == n } }?.toSet() ?: d.blocked,
            action = BlockAction.entries.firstOrNull { it.name == p[ACTION] } ?: d.action,
            schedule = Schedule(
                allDay = p[ALL_DAY] ?: d.schedule.allDay,
                startMinute = p[START] ?: d.schedule.startMinute,
                endMinute = p[END] ?: d.schedule.endMinute,
                days = p[DAYS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: d.schedule.days,
            ),
            pauseUntil = p[PAUSE] ?: 0L,
            darkTheme = p[DARK] ?: d.darkTheme,
            minutesPerAttempt = p[MINUTES] ?: d.minutesPerAttempt,
            consented = p[CONSENT] ?: false,
            diagnostic = p[DIAGNOSTIC] ?: false,
            customIds = p[CUSTOM] ?: emptySet(),
            seenIds = p[SEEN] ?: emptySet(),
            stats = Stats.decode(p[STATS] ?: ""),
        )
    }

    private fun write(p: MutablePreferences, s: Settings) {
        p[ENABLED] = s.enabled
        p[BLOCKED] = s.blocked.map { it.name }.toSet()
        p[ACTION] = s.action.name
        p[ALL_DAY] = s.schedule.allDay
        p[START] = s.schedule.startMinute
        p[END] = s.schedule.endMinute
        p[DAYS] = s.schedule.days.map { it.toString() }.toSet()
        p[PAUSE] = s.pauseUntil
        p[DARK] = s.darkTheme
        p[MINUTES] = s.minutesPerAttempt
        p[CONSENT] = s.consented
        p[DIAGNOSTIC] = s.diagnostic
        p[CUSTOM] = s.customIds
        p[SEEN] = s.seenIds
        p[STATS] = s.stats.encode()
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val BLOCKED = stringSetPreferencesKey("blocked")
        val ACTION = stringPreferencesKey("action")
        val ALL_DAY = booleanPreferencesKey("all_day")
        val START = intPreferencesKey("start")
        val END = intPreferencesKey("end")
        val DAYS = stringSetPreferencesKey("days")
        val PAUSE = longPreferencesKey("pause_until")
        val DARK = booleanPreferencesKey("dark")
        val MINUTES = intPreferencesKey("minutes_per_attempt")
        val CONSENT = booleanPreferencesKey("consent")
        val DIAGNOSTIC = booleanPreferencesKey("diagnostic")
        val CUSTOM = stringSetPreferencesKey("custom_ids")
        val SEEN = stringSetPreferencesKey("seen_ids")
        val STATS = stringPreferencesKey("stats")
    }
}
