package com.example.lostfound.data.repository

import com.example.lostfound.core.SessionManager
import com.example.lostfound.core.SupabaseConfig
import com.example.lostfound.core.UserSession
import com.example.lostfound.data.model.Category
import com.example.lostfound.data.model.Report
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.dto.CreateReportRequest
import com.example.lostfound.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.util.UUID

class ReportRepository(
    private val sessionManager: SessionManager,
    private val reportApi: com.example.lostfound.data.remote.ReportApi = RemoteRetrofitClient.reportApi,
    private val supabaseApi: com.example.lostfound.data.remote.SupabaseApi = RemoteRetrofitClient.supabaseApi,
    private val authApi: com.example.lostfound.data.remote.AuthApi = RemoteRetrofitClient.authApi
) {

    suspend fun getCategories(): Result<List<Category>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = executeWithRefresh { session ->
                reportApi.getCategories(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(session.accessToken)
                )
            }

            if (!response.isSuccessful) {
                throw IllegalStateException(readHttpError(response.code(), response.errorBody()?.string()))
            }
            response.body() ?: emptyList()
        }
    }

    suspend fun getMyReports(): Result<List<Report>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = executeWithRefresh { session ->
                reportApi.getMyReports(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(session.accessToken),
                    userIdFilter = "eq.${session.userId}"
                )
            }

            if (!response.isSuccessful) {
                throw IllegalStateException(readHttpError(response.code(), response.errorBody()?.string()))
            }
            response.body().orEmpty().map { it.toReport() }
        }
    }

    /**
     * Jika foto dipilih, upload foto lebih dulu. Setelah URL publik diperoleh,
     * URL dimasukkan ke photo_url saat POST ke tabel reports.
     */
    suspend fun createReport(
        request: CreateReportRequest,
        photoBytes: ByteArray?
    ): Result<Report> = withContext(Dispatchers.IO) {
        runCatching {
            val initialSession = requireSession()

            val photoUrl = if (photoBytes != null) {
                uploadPhoto(
                    userId = initialSession.userId,
                    photoBytes = photoBytes
                )
            } else {
                null
            }

            val finalRequest = request.copy(photoUrl = photoUrl)
            val response = executeWithRefresh { session ->
                reportApi.createReport(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(session.accessToken),
                    request = finalRequest
                )
            }

            if (!response.isSuccessful) {
                throw IllegalStateException(readHttpError(response.code(), response.errorBody()?.string()))
            }

            response.body()?.firstOrNull()?.toReport()
                ?: throw IllegalStateException("Server menerima request, tetapi tidak mengembalikan data report.")
        }
    }

    private suspend fun uploadPhoto(
        userId: String,
        photoBytes: ByteArray
    ): String {
        val fileName = "${UUID.randomUUID()}.jpg"
        val requestBody = photoBytes.toRequestBody("image/jpeg".toMediaType())

        val response = executeWithRefresh { session ->
            supabaseApi.uploadReportPhoto(
                userId = userId,
                fileName = fileName,
                apiKey = SupabaseConfig.API_KEY,
                authorization = bearer(session.accessToken),
                contentType = "image/jpeg",
                image = requestBody
            )
        }

        if (!response.isSuccessful) {
            throw IllegalStateException(readHttpError(response.code(), response.errorBody()?.string()))
        }

        return "${SupabaseConfig.PROJECT_URL}/storage/v1/object/public/${SupabaseConfig.REPORT_PHOTOS_BUCKET}/$userId/$fileName"
    }

    /**
     * Menjalankan request dengan access token saat ini. Jika Supabase membalas
     * HTTP 401, refresh token ditukar dengan pasangan token baru lalu request
     * dicoba ulang satu kali.
     */
    private suspend fun <T> executeWithRefresh(
        request: suspend (UserSession) -> Response<T>
    ): Response<T> {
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

    private suspend fun requireSession(): UserSession = sessionManager.getSession()
        ?: throw IllegalStateException("Sesi login tidak ditemukan. Silakan login kembali.")

    private fun bearer(accessToken: String) = "Bearer $accessToken"

    private fun readHttpError(code: Int, body: String?): String {
        val detail = body?.takeIf { it.isNotBlank() }
        return if (detail == null) {
            "Request ke Supabase gagal (HTTP $code). Periksa koneksi, token login, dan policy RLS."
        } else {
            "Supabase mengembalikan HTTP $code: $detail"
        }
    }

    private companion object {
        val refreshMutex = Mutex()
    }
}