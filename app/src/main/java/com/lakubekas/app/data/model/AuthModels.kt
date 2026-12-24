package com.lakubekas.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String,
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
)

/** Isi `data` dari /auth/login dan /auth/refresh. */
@Serializable
data class AuthPayload(
    val user: User,
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val accessTokenExpiresIn: Long = 900,
)

/** Isi `data` dari /auth/register dan /auth/me. */
@Serializable
data class UserPayload(
    val user: User,
)
