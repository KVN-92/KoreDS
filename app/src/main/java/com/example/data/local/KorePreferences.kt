package com.example.data.local

import android.content.Context
import android.os.Environment
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.koreDataStore by preferencesDataStore(name = "koreds_settings")

enum class FaceButtonLayout {
    NINTENDO,
    XBOX
}

enum class RommAuthMode {
    OAUTH,
    API_TOKEN
}

data class UserSettings(
    val rootRomsPath: String,
    val splitDualScreenSimulator: Boolean,
    val buttonLayout: FaceButtonLayout,
    val focusHapticsEnabled: Boolean,
    val rommBaseUrl: String,
    val rommAuthMode: RommAuthMode,
    val rommUsername: String,
    val rommAccessToken: String,
    val rommApiToken: String,
    val raUsername: String,
    val raApiKey: String
) {
    val isRommConfigured: Boolean
        get() = rommBaseUrl.isNotBlank() && (
            (rommAuthMode == RommAuthMode.OAUTH && rommAccessToken.isNotBlank()) ||
                (rommAuthMode == RommAuthMode.API_TOKEN && rommApiToken.isNotBlank())
            )

    val activeRommBearerToken: String
        get() = if (rommAuthMode == RommAuthMode.API_TOKEN) rommApiToken else rommAccessToken

    val isRaConfigured: Boolean
        get() = raUsername.isNotBlank() && raApiKey.isNotBlank()
}

class KorePreferences(private val context: Context) {
    private object Keys {
        val ROOT_ROMS_PATH = stringPreferencesKey("root_roms_path")
        val SPLIT_SIMULATOR = booleanPreferencesKey("split_dual_screen_simulator")
        val BUTTON_LAYOUT = stringPreferencesKey("button_layout")
        val FOCUS_HAPTICS = booleanPreferencesKey("focus_haptics")
        val ROMM_BASE_URL = stringPreferencesKey("romm_base_url")
        val ROMM_AUTH_MODE = stringPreferencesKey("romm_auth_mode")
        val ROMM_USERNAME = stringPreferencesKey("romm_username")
        val ROMM_ACCESS_TOKEN = stringPreferencesKey("romm_access_token")
        val ROMM_API_TOKEN = stringPreferencesKey("romm_api_token")
        val RA_USERNAME = stringPreferencesKey("ra_username")
        val RA_API_KEY = stringPreferencesKey("ra_api_key")
    }

    private fun defaultRomsPath(): String {
        val externalRoot = runCatching {
            Environment.getExternalStorageDirectory()?.absolutePath
        }.getOrNull()
        return if (!externalRoot.isNullOrBlank()) {
            File(externalRoot, "ROMs").absolutePath
        } else {
            File(context.getExternalFilesDir(null) ?: context.filesDir, "ROMs").absolutePath
        }
    }

    val settingsFlow: Flow<UserSettings> = context.koreDataStore.data.map { prefs ->
        val layoutRaw = prefs[Keys.BUTTON_LAYOUT] ?: FaceButtonLayout.NINTENDO.name
        val authModeRaw = prefs[Keys.ROMM_AUTH_MODE] ?: RommAuthMode.OAUTH.name
        UserSettings(
            rootRomsPath = prefs[Keys.ROOT_ROMS_PATH] ?: defaultRomsPath(),
            splitDualScreenSimulator = prefs[Keys.SPLIT_SIMULATOR] ?: false,
            buttonLayout = runCatching { FaceButtonLayout.valueOf(layoutRaw) }
                .getOrDefault(FaceButtonLayout.NINTENDO),
            focusHapticsEnabled = prefs[Keys.FOCUS_HAPTICS] ?: true,
            rommBaseUrl = prefs[Keys.ROMM_BASE_URL] ?: "",
            rommAuthMode = runCatching { RommAuthMode.valueOf(authModeRaw) }
                .getOrDefault(RommAuthMode.OAUTH),
            rommUsername = prefs[Keys.ROMM_USERNAME] ?: "",
            rommAccessToken = prefs[Keys.ROMM_ACCESS_TOKEN] ?: "",
            rommApiToken = prefs[Keys.ROMM_API_TOKEN] ?: "",
            raUsername = prefs[Keys.RA_USERNAME] ?: "",
            raApiKey = prefs[Keys.RA_API_KEY] ?: ""
        )
    }

    suspend fun setRootRomsPath(path: String) {
        context.koreDataStore.edit { it[Keys.ROOT_ROMS_PATH] = path.trim() }
    }

    suspend fun setSplitSimulator(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SPLIT_SIMULATOR] = enabled }
    }

    suspend fun setButtonLayout(layout: FaceButtonLayout) {
        context.koreDataStore.edit { it[Keys.BUTTON_LAYOUT] = layout.name }
    }

    suspend fun setFocusHaptics(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.FOCUS_HAPTICS] = enabled }
    }

    suspend fun saveRommSession(
        baseUrl: String,
        authMode: RommAuthMode,
        username: String,
        accessToken: String,
        apiToken: String
    ) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        context.koreDataStore.edit { prefs ->
            prefs[Keys.ROMM_BASE_URL] = cleanUrl
            prefs[Keys.ROMM_AUTH_MODE] = authMode.name
            prefs[Keys.ROMM_USERNAME] = username.trim()
            prefs[Keys.ROMM_ACCESS_TOKEN] = accessToken.trim()
            prefs[Keys.ROMM_API_TOKEN] = apiToken.trim()
        }
    }

    suspend fun saveRaCredentials(username: String, apiKey: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.RA_USERNAME] = username.trim()
            prefs[Keys.RA_API_KEY] = apiKey.trim()
        }
    }

    suspend fun clearAllCredentials() {
        context.koreDataStore.edit { prefs ->
            prefs.remove(Keys.ROMM_ACCESS_TOKEN)
            prefs.remove(Keys.ROMM_API_TOKEN)
            prefs.remove(Keys.ROMM_USERNAME)
            prefs.remove(Keys.RA_USERNAME)
            prefs.remove(Keys.RA_API_KEY)
        }
    }
}
