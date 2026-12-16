package com.example.lostfound.data.remote

import okhttp3.ResponseBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

interface SupabaseApi {
    // POST /storage/v1/object/report-photos/{user_id}/{uuid}.jpg
    @POST("storage/v1/object/report-photos/{userId}/{fileName}")
    @Headers("x-upsert: false")
    suspend fun uploadReportPhoto(
        @Path("userId") userId: String,
        @Path("fileName") fileName: String,
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String,
        @Body image: RequestBody
    ): Response<ResponseBody>

    // POST /storage/v1/object/claim-proofs/{user_id}/{uuid}.jpg (foto bukti UC3)
    @POST("storage/v1/object/claim-proofs/{userId}/{fileName}")
    @Headers("x-upsert: false")
    suspend fun uploadClaimProof(
        @Path("userId") userId: String,
        @Path("fileName") fileName: String,
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String,
        @Body image: RequestBody
    ): Response<ResponseBody>
}
