package com.example.lostfound.data.repository

import com.example.lostfound.core.SessionManager
import com.example.lostfound.core.SupabaseConfig
import com.example.lostfound.data.remote.AuthApi
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.dto.LoginRequest
import com.example.lostfound.data.remote.dto.SignUpRequest
import com.example.lostfound.data.remote.dto.SignUpUserData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Hasil register dapat langsung masuk aplikasi atau harus konfirmasi email terlebih dahulu. */
enum class RegisterOutcome {
    SIGNED_IN,
    EMAIL_CONFIRMATION_REQUIRED
}

class AuthRepository(
    private val sessionManager: SessionManager,
    private val authApi: AuthApi = RemoteRetrofitClient.authApi
) {

    suspend fun register(
        fullName: String,
        nim: String,
        whatsapp: String,
        email: String,
        password: String
    ): Result<RegisterOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            checkApiKey()

            val response = authApi.signUp(
                apiKey = SupabaseConfig.API_KEY,
                request = SignUpRequest(
                    email = email.trim(),
                    password = password,
                    userData = SignUpUserData(
                        fullName = fullName.trim(),
                        nim = nim.trim().ifBlank { null },
                        whatsapp = whatsapp.trim().ifBlank { null }
                    )
                )
            )

            if (!response.isSuccessful) {
                throw IllegalStateException(
                    httpError(response.code(), response.errorBody()?.string())
                )
            }

            val body = response.body()
                ?: throw IllegalStateException("Respons registrasi dari Supabase kosong.")

            val userId = body.user?.id
                ?: throw IllegalStateException("Supabase tidak mengembalikan ID pengguna.")

            val accessToken = body.accessToken
            if (accessToken.isNullOrBlank()) {
                // Terjadi bila Confirm Email diaktifkan pada Supabase Auth.
                RegisterOutcome.EMAIL_CONFIRMATION_REQUIRED
            } else {
                val refreshToken = body.refreshToken
                    ?: throw IllegalStateException("Refresh token tidak ditemukan pada respons registrasi.")

                sessionManager.saveSession(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    userId = userId
                )
                RegisterOutcome.SIGNED_IN
            }
        }
    }

    suspend fun login(
        email: String,
        password: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            checkApiKey()

            val response = authApi.login(
                apiKey = SupabaseConfig.API_KEY,
                request = LoginRequest(
                    email = email.trim(),
                    password = password
                )
            )

            if (!response.isSuccessful) {
                throw IllegalStateException(
                    httpError(response.code(), response.errorBody()?.string())
                )
            }

            val body = response.body()
                ?: throw IllegalStateException("Respons login dari Supabase kosong.")
            val accessToken = body.accessToken
                ?: throw IllegalStateException("Access token tidak ditemukan pada respons login.")
            val userId = body.user?.id
                ?: throw IllegalStateException("ID pengguna tidak ditemukan pada respons login.")
            val refreshToken = body.refreshToken
                ?: throw IllegalStateException("Refresh token tidak ditemukan pada respons login.")

            sessionManager.saveSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = userId
            )
        }
    }

    private fun checkApiKey() {
        if (SupabaseConfig.API_KEY.isBlank() ||
            SupabaseConfig.API_KEY.startsWith("ISI_DENGAN")) {
            throw IllegalStateException(
                "Publishable key Supabase belum diisi di SupabaseConfig.kt."
            )
        }
    }

    private fun httpError(code: Int, errorBody: String?): String {
        val serverMessage = runCatching {
            val json = JSONObject(errorBody.orEmpty())
            sequenceOf("msg", "message", "error_description", "error")
                .map { key -> json.optString(key).takeIf { it.isNotBlank() } }
                .firstOrNull { it != null }
        }.getOrNull()

        return serverMessage ?: when (code) {
            400 -> "Data tidak valid atau akun sudah terdaftar. Periksa kembali isianmu."
            401 -> "Email atau password salah."
            422 -> "Data tidak dapat diproses. Periksa format email dan password."
            else -> "Permintaan gagal (HTTP $code). Periksa koneksi dan konfigurasi Supabase."
        }
    }
}