
package com.example.lostfound.core

import com.example.lostfound.data.remote.AuthApi
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response

/**
 * Mengelola request Supabase yang membutuhkan autentikasi.
 * Jika access token kedaluwarsa, sistem akan melakukan refresh
 * dan mengulangi request satu kali.
 */
class AuthorizedCaller(
    private val sessionManager: SessionManager,
    private val authApi: AuthApi = RemoteRetrofitClient.authApi
) {

    suspend fun <T> call(
        request: suspend (UserSession) -> Response<T>
    ): Response<T> {

        val currentSession = requireSession()
        val firstResponse = request(currentSession)

        // Periksa apakah respons menunjukkan JWT kedaluwarsa.
        if (!shouldRefreshToken(firstResponse)) {
            return firstResponse
        }

        firstResponse.errorBody()?.close()

        // Perbarui token dan ulangi request.
        val refreshedSession =
            refreshSessionAfterUnauthorized(currentSession)

        return request(refreshedSession)
    }

    suspend fun requireSession(): UserSession =
        sessionManager.getSession()
            ?: throw IllegalStateException(
                "Sesi login tidak ditemukan. Silakan login kembali."
            )

    /**
     * Supabase REST API umumnya memberikan HTTP 401.
     * Supabase Storage juga dapat memberikan HTTP 400
     * dengan pesan internal AccessDenied ketika JWT expired.
     */
    private fun <T> shouldRefreshToken(
        response: Response<T>
    ): Boolean {

        if (response.code() == 401) {
            return true
        }

        if (response.code() !in listOf(400, 403)) {
            return false
        }

        val errorBody = response.errorBody() ?: return false

        return runCatching {
            val source = errorBody.source()

            // Membaca salinan body agar respons aslinya tetap tersedia.
            source.request(Long.MAX_VALUE)
            val errorText = source.buffer.clone().readUtf8()

            errorText.contains(
                "claim timestamp check failed",
                ignoreCase = true
            ) && errorText.contains(
                "exp",
                ignoreCase = true
            )
        }.getOrDefault(false)
    }

    /**
     * Refresh token Supabase.
     * Mutex mencegah beberapa request memperbarui token
     * yang sama secara bersamaan.
     */
    private suspend fun refreshSessionAfterUnauthorized(
        failedSession: UserSession
    ): UserSession = refreshMutex.withLock {

        val latestSession = requireSession()

        // Gunakan token terbaru jika sudah diperbarui request lain.
        if (latestSession.accessToken != failedSession.accessToken) {
            return@withLock latestSession
        }

        val refreshResponse = authApi.refreshSession(
            apiKey = SupabaseConfig.API_KEY,
            request = RefreshTokenRequest(
                latestSession.refreshToken
            )
        )

        if (!refreshResponse.isSuccessful) {
            val detail =
                refreshResponse.errorBody()?.string().orEmpty()

            sessionManager.clearSession()

            throw IllegalStateException(
                "Sesi login sudah berakhir dan tidak dapat diperbarui. " +
                        "Silakan login kembali. $detail"
            )
        }

        val body = refreshResponse.body()
            ?: throw IllegalStateException(
                "Supabase tidak mengembalikan data sesi terbaru."
            )

        val newAccessToken = body.accessToken
            ?: throw IllegalStateException(
                "Access token baru tidak ditemukan."
            )

        val newRefreshToken = body.refreshToken
            ?: throw IllegalStateException(
                "Refresh token baru tidak ditemukan."
            )

        // Simpan pasangan token terbaru ke DataStore.
        sessionManager.saveSession(
            accessToken = newAccessToken,
            refreshToken = newRefreshToken,
            userId = body.user?.id ?: latestSession.userId
        )

        requireSession()
    }

    companion object {

        fun bearer(accessToken: String) =
            "Bearer $accessToken"

        private val refreshMutex = Mutex()
    }
}
