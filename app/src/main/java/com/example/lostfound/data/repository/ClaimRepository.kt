package com.example.lostfound.data.repository

import com.example.lostfound.core.AuthorizedCaller
import com.example.lostfound.core.AuthorizedCaller.Companion.bearer
import com.example.lostfound.core.SessionManager
import com.example.lostfound.core.SupabaseConfig
import com.example.lostfound.data.model.Claim
import com.example.lostfound.data.model.ClaimStatus
import com.example.lostfound.data.model.ClaimTarget
import com.example.lostfound.data.remote.ClaimApi
import com.example.lostfound.data.remote.RemoteRetrofitClient
import com.example.lostfound.data.remote.SupabaseApi
import com.example.lostfound.data.remote.dto.ClaimDecisionRequest
import com.example.lostfound.data.remote.dto.CreateClaimRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Report yang dibuka di Form Klaim, beserta alasan kenapa report itu belum bisa
 * diklaim (null berarti boleh diklaim).
 */
data class ClaimTargetCheck(
    val target: ClaimTarget,
    val blockReason: String?
)

/**
 * Repository UC3. Semua akses data klaim lewat sini, ViewModel tidak pernah
 * memanggil Retrofit secara langsung. Setiap fungsi berjalan di Dispatchers.IO
 * dan mengembalikan Result agar ViewModel cukup menangani sukses/gagal.
 */
class ClaimRepository(
    sessionManager: SessionManager,
    private val claimApi: ClaimApi = RemoteRetrofitClient.claimApi,
    private val supabaseApi: SupabaseApi = RemoteRetrofitClient.supabaseApi,
    private val caller: AuthorizedCaller = AuthorizedCaller(sessionManager)
) {

    /** Ambil report yang akan diklaim, lalu cek aturan bisnis sebelum form diisi. */
    suspend fun getClaimTarget(reportId: String): Result<ClaimTargetCheck> =
        withContext(Dispatchers.IO) {
            runCatching {
                val session = caller.requireSession()

                val response = caller.call { s ->
                    claimApi.getClaimTarget(
                        apiKey = SupabaseConfig.API_KEY,
                        authorization = bearer(s.accessToken),
                        idFilter = "eq.$reportId"
                    )
                }
                val target = response.bodyOrThrow().firstOrNull()?.toClaimTarget()
                    ?: throw IllegalStateException("Report tidak ditemukan atau sudah dihapus.")

                val blockReason = when {
                    target.type != "FOUND" ->
                        "Klaim hanya untuk barang temuan. Untuk barang hilang, hubungi pelapor lewat WhatsApp."
                    target.status != "OPEN" ->
                        "Barang ini sudah diklaim dan diserahkan ke pemiliknya."
                    target.reporterId == session.userId ->
                        "Ini report milikmu sendiri, jadi tidak bisa diklaim."
                    hasPendingClaim(reportId, session.userId) ->
                        "Kamu sudah mengajukan klaim untuk barang ini. Tunggu keputusan pelapor di tab Klaim."
                    else -> null
                }
                ClaimTargetCheck(target, blockReason)
            }
        }

    /** CREATE. Jika ada foto bukti, foto diunggah dulu, lalu URL-nya ikut di-POST. */
    suspend fun submitClaim(
        reportId: String,
        proofText: String,
        contactWhatsapp: String,
        photoBytes: ByteArray?
    ): Result<Claim> = withContext(Dispatchers.IO) {
        runCatching {
            val session = caller.requireSession()
            val proofPhotoUrl = photoBytes?.let { uploadProofPhoto(session.userId, it) }

            val request = CreateClaimRequest(
                reportId = reportId,
                proofText = proofText,
                proofPhotoUrl = proofPhotoUrl,
                contactWhatsapp = contactWhatsapp
            )
            val response = caller.call { s ->
                claimApi.createClaim(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(s.accessToken),
                    request = request
                )
            }
            response.bodyOrThrow().firstOrNull()?.toClaim()
                ?: throw IllegalStateException("Server menerima klaim, tetapi tidak mengembalikan datanya.")
        }
    }

    /** READ: klaim yang diajukan user yang sedang login. */
    suspend fun getMyClaims(): Result<List<Claim>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = caller.call { s ->
                claimApi.getMyClaims(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(s.accessToken),
                    claimantFilter = "eq.${s.userId}"
                )
            }
            response.bodyOrThrow().map { it.toClaim() }
        }
    }

    /** READ: klaim yang masuk ke report milik user yang sedang login. */
    suspend fun getIncomingClaims(): Result<List<Claim>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = caller.call { s ->
                claimApi.getIncomingClaims(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(s.accessToken),
                    reportOwnerFilter = "eq.${s.userId}"
                )
            }
            response.bodyOrThrow().map { it.toClaim() }
        }
    }

    /**
     * UPDATE: pelapor menerima atau menolak klaim. Jika diterima, trigger
     * database mengubah report menjadi CLAIMED dan menolak klaim PENDING lainnya.
     */
    suspend fun decideClaim(
        claimId: String,
        approve: Boolean,
        note: String?
    ): Result<Claim> = withContext(Dispatchers.IO) {
        runCatching {
            val request = ClaimDecisionRequest(
                status = if (approve) ClaimStatus.APPROVED else ClaimStatus.REJECTED,
                reviewerNote = note?.trim()?.ifBlank { null },
                reviewedAt = nowIsoUtc()
            )
            val response = caller.call { s ->
                claimApi.decideClaim(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(s.accessToken),
                    idFilter = "eq.$claimId",
                    request = request
                )
            }
            // RLS tidak melempar error jika baris tidak boleh diubah, hasilnya hanya
            // list kosong. Karena itu list kosong dianggap gagal.
            response.bodyOrThrow().firstOrNull()?.toClaim()
                ?: throw IllegalStateException(
                    "Klaim tidak bisa diubah. Mungkin sudah diputuskan sebelumnya. Muat ulang daftar."
                )
        }
    }

    /** DELETE: pengklaim membatalkan klaim yang masih PENDING. */
    suspend fun cancelClaim(claimId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = caller.call { s ->
                claimApi.cancelClaim(
                    apiKey = SupabaseConfig.API_KEY,
                    authorization = bearer(s.accessToken),
                    idFilter = "eq.$claimId"
                )
            }
            if (response.bodyOrThrow().isEmpty()) {
                throw IllegalStateException(
                    "Klaim tidak bisa dibatalkan karena sudah diputuskan pelapor. Muat ulang daftar."
                )
            }
        }
    }

    private suspend fun hasPendingClaim(reportId: String, userId: String): Boolean {
        val response = caller.call { s ->
            claimApi.findPendingClaim(
                apiKey = SupabaseConfig.API_KEY,
                authorization = bearer(s.accessToken),
                reportFilter = "eq.$reportId",
                claimantFilter = "eq.$userId"
            )
        }
        return response.bodyOrThrow().isNotEmpty()
    }

    private suspend fun uploadProofPhoto(userId: String, photoBytes: ByteArray): String {
        val fileName = "${UUID.randomUUID()}.jpg"
        val body = photoBytes.toRequestBody("image/jpeg".toMediaType())

        val response = caller.call { s ->
            supabaseApi.uploadClaimProof(
                userId = userId,
                fileName = fileName,
                apiKey = SupabaseConfig.API_KEY,
                authorization = bearer(s.accessToken),
                contentType = "image/jpeg",
                image = body
            )
        }
        response.bodyOrThrow()

        return "${SupabaseConfig.PROJECT_URL}/storage/v1/object/public/" +
                "${SupabaseConfig.CLAIM_PROOFS_BUCKET}/$userId/$fileName"
    }

    /** Ambil body jika sukses, atau lempar pesan error yang bisa dibaca pengguna. */
    private fun <T> Response<T>.bodyOrThrow(): T {
        if (isSuccessful) {
            return body() ?: throw IllegalStateException("Respons server kosong.")
        }
        throw IllegalStateException(readClaimError(code(), errorBody()?.string()))
    }

    /** Terjemahkan kode error Postgres/PostgREST menjadi pesan untuk pengguna. */
    private fun readClaimError(httpCode: Int, body: String?): String {
        val json = runCatching { JSONObject(body.orEmpty()) }.getOrNull()
        val pgCode = json?.optString("code").orEmpty()
        val message = json?.optString("message")?.takeIf { it.isNotBlank() }

        return when {
            // unique index one_pending_claim_per_user
            pgCode == "23505" ->
                "Kamu sudah punya klaim yang masih menunggu untuk barang ini."
            // pelanggaran policy RLS saat insert
            pgCode == "42501" ->
                "Klaim ditolak server: hanya barang temuan milik orang lain yang masih OPEN yang bisa diklaim."
            httpCode == 413 -> "Foto bukti terlalu besar. Coba foto lain."
            message != null -> "Supabase mengembalikan HTTP $httpCode: $message"
            else -> "Request ke Supabase gagal (HTTP $httpCode). Periksa koneksi lalu coba lagi."
        }
    }

    private fun nowIsoUtc(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())
}
