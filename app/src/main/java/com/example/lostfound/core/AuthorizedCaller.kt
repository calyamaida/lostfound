package com.example.lostfound.core

import com.example.lostfound.data.remote.AuthApi
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response

/**
 * Pembungkus request ke Supabase yang membutuhkan login. Dipakai bersama oleh
 * semua repository (UC1, UC2, UC3) agar logika refresh token tidak disalin ulang.
 *
 * Alur: request dijalankan dengan access token saat ini. Jika Supabase membalas
 * HTTP 401 (token kedaluwarsa), refresh token ditukar dengan pasangan token baru,
 * lalu request dicoba ulang satu kali.
 */
class AuthorizedCaller(
    private val sessionManager: SessionManager,
    private val authApi: AuthApi = RemoteRetrofitClient.authApi
) {

    suspend fun <T> call(request: suspend (UserSession) -> Response<T>): Response<T> {
        val currentSession = requireSession()
        val firstResponse = request(currentSession)

        if (firstResponse.code() != 401) {
            return firstResponse
        }

        // Tutup body error awal sebelum melakukan request refresh dan retry.
        firstResponse.errorBody()?.close()

        val refreshedSession = refreshSessionAfterUnauthorized(currentSession)
        return request(refreshedSession)
    }

    suspend fun requireSession(): UserSession = sessionManager.getSession()
        ?: throw IllegalStateException("Sesi login tidak ditemukan. Silakan login kembali.")

    /**
     * Refresh token Supabase bersifat berotasi (token lama tidak boleh dipakai
     * lagi). Mutex mencegah dua request bersamaan menukar refresh token yang sama.
     * Jika request lain sudah memperbarui sesi, token baru langsung digunakan.
     */
    private suspend fun refreshSessionAfterUnauthorized(
        failedSession: UserSession
    ): UserSession = refreshMutex.withLock {
        val latestSession = requireSession()

        if (latestSession.accessToken != failedSession.accessToken) {
            return@withLock latestSession
        }

        val refreshResponse = authApi.refreshSession(
            apiKey = SupabaseConfig.API_KEY,
            request = RefreshTokenRequest(latestSession.refreshToken)
        )

        if (!refreshResponse.isSuccessful) {
            val detail = refreshResponse.errorBody()?.string().orEmpty()
            sessionManager.clearSession()
            throw IllegalStateException(
                "Sesi login sudah berakhir dan tidak dapat diperbarui. Silakan login kembali. " +
                        detail.takeIf { it.isNotBlank() }.orEmpty()
            )
        }

        val body = refreshResponse.body()
            ?: throw IllegalStateException("Supabase tidak mengembalikan data sesi terbaru.")
        val newAccessToken = body.accessToken
            ?: throw IllegalStateException("Access token baru tidak ditemukan pada respons refresh.")
        val newRefreshToken = body.refreshToken
            ?: throw IllegalStateException("Refresh token baru tidak ditemukan pada respons refresh.")

        sessionManager.saveSession(
            accessToken = newAccessToken,
            refreshToken = newRefreshToken,
            userId = body.user?.id ?: latestSession.userId
        )

        requireSession()
    }

    companion object {
        fun bearer(accessToken: String) = "Bearer $accessToken"

        // Satu mutex untuk seluruh aplikasi, karena semua repository memakai sesi yang sama.
        private val refreshMutex = Mutex()
    }
}
