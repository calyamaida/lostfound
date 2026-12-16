package com.example.lostfound.data.remote

import com.example.lostfound.data.remote.dto.ClaimDecisionRequest
import com.example.lostfound.data.remote.dto.ClaimIdResponse
import com.example.lostfound.data.remote.dto.ClaimResponse
import com.example.lostfound.data.remote.dto.ClaimTargetResponse
import com.example.lostfound.data.remote.dto.CreateClaimRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Endpoint UC3 (Mengajukan klaim barang). Filter PostgREST ditulis sebagai
 * query `kolom=operator.nilai`, misalnya `id=eq.<uuid>`.
 */
interface ClaimApi {

    // Ringkasan report yang akan diklaim (Form Klaim).
    // GET /rest/v1/reports?id=eq.{id}&select=...
    @GET("rest/v1/reports")
    suspend fun getClaimTarget(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("id") idFilter: String,
        @Query("select") select: String =
            "id,user_id,type,item_name,location,event_date,photo_url,status,categories(name),profiles(full_name)"
    ): Response<List<ClaimTargetResponse>>

    // Cek klaim PENDING milik user pada report yang sama (mencegah klaim ganda).
    @GET("rest/v1/claims")
    suspend fun findPendingClaim(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("report_id") reportFilter: String,
        @Query("claimant_id") claimantFilter: String,
        @Query("status") statusFilter: String = "eq.PENDING",
        @Query("select") select: String = "id"
    ): Response<List<ClaimIdResponse>>

    // CREATE: ajukan klaim. Header Prefer membuat Supabase mengembalikan baris baru.
    @POST("rest/v1/claims")
    @Headers("Prefer: return=representation")
    suspend fun createClaim(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Body request: CreateClaimRequest
    ): Response<List<ClaimResponse>>

    // READ: Klaim Saya (klaim yang diajukan user).
    @GET("rest/v1/claims")
    suspend fun getMyClaims(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("claimant_id") claimantFilter: String,
        @Query("select") select: String =
            "*,reports(item_name,photo_url,contact_whatsapp,user_id,status,profiles(full_name))",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ClaimResponse>>

    // READ: Klaim Masuk (klaim atas report milik user).
    // reports!inner + filter reports.user_id = hanya klaim yang report-nya milik user.
    @GET("rest/v1/claims")
    suspend fun getIncomingClaims(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("reports.user_id") reportOwnerFilter: String,
        @Query("select") select: String =
            "*,reports!inner(item_name,photo_url,contact_whatsapp,user_id,status),profiles(full_name)",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ClaimResponse>>

    // UPDATE: pelapor menerima/menolak. Filter status=eq.PENDING agar klaim
    // yang sudah diputuskan tidak bisa diubah lagi.
    @PATCH("rest/v1/claims")
    @Headers("Prefer: return=representation")
    suspend fun decideClaim(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("id") idFilter: String,
        @Body request: ClaimDecisionRequest,
        @Query("status") statusFilter: String = "eq.PENDING"
    ): Response<List<ClaimResponse>>

    // DELETE: pengklaim membatalkan klaim yang masih PENDING.
    @DELETE("rest/v1/claims")
    @Headers("Prefer: return=representation")
    suspend fun cancelClaim(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("id") idFilter: String,
        @Query("status") statusFilter: String = "eq.PENDING"
    ): Response<List<ClaimResponse>>
}
