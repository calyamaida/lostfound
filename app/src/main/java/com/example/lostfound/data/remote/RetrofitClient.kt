package com.example.lostfound.data.remote

/** Service factory untuk semua endpoint Supabase yang memakai RetrofitClient bersama. */
object RemoteRetrofitClient {
    val authApi: AuthApi by lazy {
        com.example.lostfound.core.RetrofitClient.retrofit.create(AuthApi::class.java)
    }

    val reportApi: ReportApi by lazy {
        com.example.lostfound.core.RetrofitClient.retrofit.create(ReportApi::class.java)
    }

    val supabaseApi: SupabaseApi by lazy {
        com.example.lostfound.core.RetrofitClient.retrofit.create(SupabaseApi::class.java)
    }

    val claimApi: ClaimApi by lazy {
        com.example.lostfound.core.RetrofitClient.retrofit.create(ClaimApi::class.java)
    }
}
