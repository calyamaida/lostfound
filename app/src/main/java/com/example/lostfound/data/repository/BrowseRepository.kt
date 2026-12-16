package com.example.lostfound.data.repository

import com.example.lostfound.core.SessionManager
import com.example.lostfound.core.SupabaseConfig
import com.example.lostfound.core.UserSession
import com.example.lostfound.data.model.Category
import com.example.lostfound.data.model.Report
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.ReportApi
import com.example.lostfound.data.remote.AuthApi
import com.example.lostfound.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Response

/** Repository khusus UC2. Tidak mengubah ReportRepository yang dipakai UC1. */
class BrowseRepository(
    private val sessionManager: SessionManager,
    private val reportApi: ReportApi = RemoteRetrofitClient.reportApi,
    private val authApi: AuthApi = RemoteRetrofitClient.authApi
) {
    suspend fun getCategories(): Result<List<Category>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = executeWithRefresh { session ->
                reportApi.getCategories(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(session.accessToken)
                )
            }
            if (!response.isSuccessful) throw httpError(response.code(), response.errorBody()?.string())
            response.body().orEmpty()
        }
    }

    suspend fun getBrowseReports(
        keyword: String,
        type: String,
        categoryId: Int?
    ): Result<List<Report>> = withContext(Dispatchers.IO) {
        runCatching {
            val query = linkedMapOf(
                "select" to "*,categories(name)",
                "status" to "eq.OPEN",
                "order" to "created_at.desc"
            )
            if (type != "ALL") query["type"] = "eq.$type"
            if (categoryId != null) query["category_id"] = "eq.$categoryId"

            val safeKeyword = sanitizeKeyword(keyword)
            if (safeKeyword.isNotBlank()) {
                query["or"] = "(item_name.ilike.*$safeKeyword*,description.ilike.*$safeKeyword*)"
            }

            val response = executeWithRefresh { session ->
                reportApi.getBrowseReports(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(session.accessToken),
                    query = query
                )
            }
            if (!response.isSuccessful) throw httpError(response.code(), response.errorBody()?.string())
            response.body().orEmpty().map { it.toReport() }
        }
    }

    suspend fun getReportDetail(reportId: String): Result<Report> = withContext(Dispatchers.IO) {
        runCatching {
            val query = mapOf(
                "select" to "*,categories(name),profiles(full_name)",
                "id" to "eq.$reportId",
                "limit" to "1"
            )
            val response = executeWithRefresh { session ->
                reportApi.getReportDetail(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(session.accessToken),
                    query = query
                )
            }
            if (!response.isSuccessful) throw httpError(response.code(), response.errorBody()?.string())
            response.body()?.firstOrNull()?.toReport()
                ?: throw IllegalStateException("Laporan tidak ditemukan atau sudah tidak tersedia.")
        }
    }

    private suspend fun <T> executeWithRefresh(
        request: suspend (UserSession) -> Response<T>
    ): Response<T> {
        val initialSession = requireSession()
        val firstResponse = request(initialSession)
        if (firstResponse.code() != 401) return firstResponse

        firstResponse.errorBody()?.close()
        val refreshedSession = refreshAfterUnauthorized(initialSession)
        return request(refreshedSession)
    }

    private suspend fun refreshAfterUnauthorized(failedSession: UserSession): UserSession =
        refreshMutex.withLock {
            val latestSession = requireSession()
            if (latestSession.accessToken != failedSession.accessToken) {
                return@withLock latestSession
            }

            val response = authApi.refreshSession(
                apiKey = SupabaseConfig.API_KEY,
                request = RefreshTokenRequest(latestSession.refreshToken)
            )
            if (!response.isSuccessful) {
                val detail = response.errorBody()?.string().orEmpty()
                sessionManager.clearSession()
                throw IllegalStateException(
                    "Sesi login berakhir. Silakan login kembali. ${detail.take(180)}"
                )
            }

            val body = response.body()
                ?: throw IllegalStateException("Supabase tidak mengembalikan sesi terbaru.")
            val accessToken = body.accessToken
                ?: throw IllegalStateException("Access token baru tidak ditemukan.")
            val refreshToken = body.refreshToken
                ?: throw IllegalStateException("Refresh token baru tidak ditemukan.")

            sessionManager.saveSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = body.user?.id ?: latestSession.userId
            )
            requireSession()
        }

    private suspend fun requireSession(): UserSession = sessionManager.getSession()
        ?: throw IllegalStateException("Sesi login tidak ditemukan. Silakan login kembali.")

    private fun bearer(accessToken: String) = "Bearer $accessToken"

    private fun sanitizeKeyword(value: String): String = value.trim()
        .replace(Regex("[,*()\\\\]"), " ")
        .replace(Regex("\\s+"), " ")

    private fun httpError(code: Int, body: String?): IllegalStateException {
        val message = runCatching {
            val json = JSONObject(body.orEmpty())
            sequenceOf("message", "msg", "details", "hint", "error_description")
                .map { key -> json.optString(key).takeIf { value -> value.isNotBlank() } }
                .firstOrNull { it != null }
        }.getOrNull()
        val fallback = when (code) {
            400 -> "Permintaan tidak valid. Periksa filter dan relasi data Supabase."
            401 -> "Sesi login tidak valid. Silakan login kembali."
            403 -> "Akses ditolak oleh kebijakan keamanan Supabase (RLS)."
            404 -> "Data tidak ditemukan."
            else -> "Permintaan ke Supabase gagal (HTTP $code)."
        }
        return IllegalStateException(message ?: fallback)
    }

    private companion object {
        // Membatasi refresh paralel antar-instance BrowseRepository.
        val refreshMutex = Mutex()
    }
}
