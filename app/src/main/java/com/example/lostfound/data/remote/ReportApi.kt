package com.example.lostfound.data.remote

import com.example.lostfound.data.model.Category
import com.example.lostfound.data.remote.dto.CreateReportRequest
import com.example.lostfound.data.remote.dto.ReportResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface ReportApi {
    // Dropdown kategori: GET /rest/v1/categories?select=*&order=name
    @GET("rest/v1/categories")
    suspend fun getCategories(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "name"
    ): Response<List<Category>>

    // Laporan Saya milik user yang sedang login.
    @GET("rest/v1/reports")
    suspend fun getMyReports(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "*,categories(name)",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ReportResponse>>

    // UC2: daftar report OPEN terbaru, dengan filter/search dari QueryMap.
    @GET("rest/v1/reports")
    suspend fun getBrowseReports(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @QueryMap query: Map<String, String>
    ): Response<List<ReportResponse>>

    // UC2: detail report berdasarkan ID, termasuk nama pelapor dari relasi profiles.
    @GET("rest/v1/reports")
    suspend fun getReportDetail(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @QueryMap query: Map<String, String>
    ): Response<List<ReportResponse>>

    // POST report baru. user_id, id, status, created_at, updated_at diatur database.
    @POST("rest/v1/reports")
    @Headers("Prefer: return=representation")
    suspend fun createReport(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Body request: CreateReportRequest
    ): Response<List<ReportResponse>>
}
