package com.example.lostfound.data.remote

import com.example.lostfound.data.remote.dto.AuthResponse
import com.example.lostfound.data.remote.dto.LoginRequest
import com.example.lostfound.data.remote.dto.RefreshTokenRequest
import com.example.lostfound.data.remote.dto.SignUpRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

/** Endpoint Supabase Auth bawaan. Seluruh request memakai publishable key pada header apikey. */
interface AuthApi {

    @Headers("Content-Type: application/json")
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body request: SignUpRequest
    ): Response<AuthResponse>

    @Headers("Content-Type: application/json")
    @POST("auth/v1/token?grant_type=password")
    suspend fun login(
        @Header("apikey") apiKey: String,
        @Body request: LoginRequest
    ): Response<AuthResponse>

    /** Memperbarui pasangan access_token dan refresh_token yang sudah kedaluwarsa. */
    @Headers("Content-Type: application/json")
    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSession(
        @Header("apikey") apiKey: String,
        @Body request: RefreshTokenRequest
    ): Response<AuthResponse>
}