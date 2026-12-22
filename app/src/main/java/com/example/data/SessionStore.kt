package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.firstOrNull

private val Context.sessionDataStore by preferencesDataStore(name = "ruby_rest_session")

class SessionStore(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val META_FULL_NAME = stringPreferencesKey("meta_full_name")
        val META_REF_CODE = stringPreferencesKey("meta_ref_code")
    }

    suspend fun save(session: UserSession) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSec
            if (session.metadataFullName != null) {
                prefs[Keys.META_FULL_NAME] = session.metadataFullName
            } else {
                prefs.remove(Keys.META_FULL_NAME)
            }
            if (session.metadataReferralCode != null) {
                prefs[Keys.META_REF_CODE] = session.metadataReferralCode
            } else {
                prefs.remove(Keys.META_REF_CODE)
            }
        }
    }

    suspend fun load(): UserSession? {
        val prefs = context.sessionDataStore.data.firstOrNull() ?: return null
        val access = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val refresh = prefs[Keys.REFRESH_TOKEN].orEmpty()
        val userId = prefs[Keys.USER_ID].orEmpty()
        val email = prefs[Keys.EMAIL].orEmpty()
        if (access.isBlank() || userId.isBlank()) return null
        return UserSession(
            accessToken = access,
            refreshToken = refresh,
            userId = userId,
            email = email,
            expiresAtEpochSec = prefs[Keys.EXPIRES_AT] ?: 0L,
            metadataFullName = prefs[Keys.META_FULL_NAME],
            metadataReferralCode = prefs[Keys.META_REF_CODE]
        )
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }
}
