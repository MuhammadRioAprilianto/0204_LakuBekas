package com.lakubekas.app.data.remote

import com.lakubekas.app.core.network.ApiEnvelope
import com.lakubekas.app.core.network.NO_AUTH_HEADER
import com.lakubekas.app.data.model.AuthPayload
import com.lakubekas.app.data.model.LoginRequest
import com.lakubekas.app.data.model.RefreshRequest
import com.lakubekas.app.data.model.RegisterRequest
import com.lakubekas.app.data.model.UserPayload
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

/** Endpoint autentikasi (SRS 4.4). Path relatif terhadap API_BASE_URL (…/api/v1/). */
interface AuthApi {

    @Headers(NO_AUTH_HEADER)
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiEnvelope<UserPayload>>

    @Headers(NO_AUTH_HEADER)
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<AuthPayload>>

    @Headers(NO_AUTH_HEADER)
    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<ApiEnvelope<AuthPayload>>

    @POST("auth/logout")
    suspend fun logout(@Body body: RefreshRequest): Response<ApiEnvelope<JsonElement>>

    @GET("auth/me")
    suspend fun me(): Response<ApiEnvelope<UserPayload>>
}
