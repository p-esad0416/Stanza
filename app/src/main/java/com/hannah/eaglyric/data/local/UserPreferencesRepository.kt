package com.hannah.eaglyric.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hannah.eaglyric.model.LiveMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "eaglyric_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        // Server-clock millis of the newest published song we've pulled (Firestore serverUpdatedAt).
        val LAST_SERVER_SYNC_MILLIS = longPreferencesKey("last_server_sync_millis")
        val LYRIC_FONT_SIZE_SP = floatPreferencesKey("lyric_font_size_sp")
        val PREFERRED_LIVE_MODE = stringPreferencesKey("preferred_live_mode")
        val ANONYMOUS_INSTALL_ID = stringPreferencesKey("anonymous_install_id")
        val HAS_SEEDED_STARTERS = booleanPreferencesKey("has_seeded_starters")
        val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
        val LAST_VERIFIED_ADMIN_UID = stringPreferencesKey("last_verified_admin_uid")
        val HAS_MIGRATED_LOCAL_ONLY = booleanPreferencesKey("has_migrated_local_only")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
    }

    val lyricFontSizeSp: Flow<Float> = context.dataStore.data.map { prefs ->
        (prefs[Keys.LYRIC_FONT_SIZE_SP] ?: DEFAULT_FONT_SIZE_SP).coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)
    }

    val preferredLiveMode: Flow<LiveMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PREFERRED_LIVE_MODE]
        LiveMode.entries.firstOrNull { it.name == raw } ?: LiveMode.SLIDE_DECK
    }

    val lastSyncTimestamp: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SERVER_SYNC_MILLIS] ?: 0L
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME_ENABLED] ?: false
    }

    suspend fun getLastSyncTimestamp(): Long =
        context.dataStore.data.first()[Keys.LAST_SERVER_SYNC_MILLIS] ?: 0L

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SERVER_SYNC_MILLIS] = timestamp
        }
    }

    /** Last account confirmed as admin, used to keep publishing available while briefly offline. */
    suspend fun getLastVerifiedAdminUid(): String? =
        context.dataStore.data.first()[Keys.LAST_VERIFIED_ADMIN_UID]

    suspend fun setLastVerifiedAdminUid(uid: String?) {
        context.dataStore.edit { prefs ->
            if (uid == null) prefs.remove(Keys.LAST_VERIFIED_ADMIN_UID) else prefs[Keys.LAST_VERIFIED_ADMIN_UID] = uid
        }
    }

    suspend fun hasMigratedLocalOnly(): Boolean =
        context.dataStore.data.first()[Keys.HAS_MIGRATED_LOCAL_ONLY] ?: false

    suspend fun markMigratedLocalOnly() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_MIGRATED_LOCAL_ONLY] = true
        }
    }

    suspend fun adjustFontSize(deltaSp: Float) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LYRIC_FONT_SIZE_SP] ?: DEFAULT_FONT_SIZE_SP
            prefs[Keys.LYRIC_FONT_SIZE_SP] = (current + deltaSp).coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)
        }
    }

    suspend fun setPreferredLiveMode(mode: LiveMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LIVE_MODE] = mode.name
        }
    }

    suspend fun toggleDarkTheme() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DARK_THEME_ENABLED] ?: false
            prefs[Keys.DARK_THEME_ENABLED] = !current
        }
    }

    suspend fun getOrCreateLocalInstallId(): String {
        val existing = context.dataStore.data.first()[Keys.ANONYMOUS_INSTALL_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = "local_${UUID.randomUUID()}"
        context.dataStore.edit { prefs ->
            prefs[Keys.ANONYMOUS_INSTALL_ID] = generated
        }
        return generated
    }

    suspend fun hasSeededStarters(): Boolean =
        context.dataStore.data.first()[Keys.HAS_SEEDED_STARTERS] ?: false

    suspend fun markSeededStarters() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_STARTERS] = true
        }
    }

    val autoUpdateEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_UPDATE_ENABLED] ?: true
    }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.AUTO_UPDATE_ENABLED] = enabled }
    }

    companion object {
        const val DEFAULT_FONT_SIZE_SP = 22f
        const val MIN_FONT_SIZE_SP = 15f
        const val MAX_FONT_SIZE_SP = 38f
    }
}
