package com.example.lostfound.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.findItSessionDataStore by preferencesDataStore(name = "findit_session")

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String
)

/**
 * Menyimpan pasangan access_token dan refresh_token dari Supabase Auth,
 * beserta user.id untuk filter data milik pengguna.
 */
class SessionManager(context: Context) {
    private val dataStore = context.applicationContext.findItSessionDataStore

    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")
    private val userIdKey = stringPreferencesKey("user_id")

    val sessionFlow: Flow<UserSession?> = dataStore.data.map { preferences ->
        val accessToken = preferences[accessTokenKey]
        val refreshToken = preferences[refreshTokenKey]
        val userId = preferences[userIdKey]

        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank() || userId.isNullOrBlank()) {
            null
        } else {
            UserSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = userId
            )
        }
    }

    suspend fun getSession(): UserSession? = sessionFlow.first()

    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String
    ) {
        require(accessToken.isNotBlank()) { "Access token tidak boleh kosong." }
        require(refreshToken.isNotBlank()) { "Refresh token tidak boleh kosong." }
        require(userId.isNotBlank()) { "User ID tidak boleh kosong." }

        dataStore.edit { preferences ->
            preferences[accessTokenKey] = accessToken
            preferences[refreshTokenKey] = refreshToken
            preferences[userIdKey] = userId
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(accessTokenKey)
            preferences.remove(refreshTokenKey)
            preferences.remove(userIdKey)
        }
    }
}