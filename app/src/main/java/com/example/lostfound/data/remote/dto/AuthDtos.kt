package com.example.lostfound.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Body untuk POST /auth/v1/signup. */
data class SignUpRequest(
    val email: String,
    val password: String,
    @SerializedName("data")
    val userData: SignUpUserData
)

/** Metadata ini dibaca trigger Supabase untuk membuat baris di public.profiles. */
data class SignUpUserData(
    @SerializedName("full_name")
    val fullName: String,
    val nim: String? = null,
    val whatsapp: String? = null
)

/** Body untuk POST /auth/v1/token?grant_type=password. */
data class LoginRequest(
    val email: String,
    val password: String
)

/** Body untuk POST /auth/v1/token?grant_type=refresh_token. */
data class RefreshTokenRequest(
    @SerializedName("refresh_token")
    val refreshToken: String
)

/** Respons Supabase Auth untuk signup, login, dan refresh. */
data class AuthResponse(
    @SerializedName("access_token")
    val accessToken: String? = null,
    @SerializedName("refresh_token")
    val refreshToken: String? = null,
    val user: AuthUser? = null
)

data class AuthUser(
    val id: String
)