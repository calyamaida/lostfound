package com.example.lostfound.data.repository

import com.example.lostfound.core.AuthorizedCaller
import com.example.lostfound.core.SessionManager
import com.example.lostfound.core.SupabaseConfig
import com.example.lostfound.core.UserSession
import com.example.lostfound.data.model.Category
import com.example.lostfound.data.model.Report
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.dto.CreateReportRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.util.UUID

class ReportRepository(
    sessionManager: SessionManager,
    private val reportApi: com.example.lostfound.data.remote.ReportApi = RemoteRetrofitClient.reportApi,
    private val supabaseApi: com.example.lostfound.data.remote.SupabaseApi = RemoteRetrofitClient.supabaseApi,
    private val caller: AuthorizedCaller = AuthorizedCaller(sessionManager)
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

    private suspend fun <T> executeWithRefresh(
        request: suspend (UserSession) -> Response<T>
    ): Response<T> = caller.call(request)

    private suspend fun requireSession(): UserSession = caller.requireSession()

    private fun bearer(accessToken: String) = "Bearer $accessToken"

    private fun readHttpError(code: Int, body: String?): String {
        val detail = body?.takeIf { it.isNotBlank() }
        return if (detail == null) {
            "Request ke Supabase gagal (HTTP $code). Periksa koneksi, token login, dan policy RLS."
        } else {
            "Supabase mengembalikan HTTP $code: $detail"
        }
    }
}