package com.lakubekas.app.data.model

import kotlinx.serialization.Serializable

/** Entitas pengguna (tabel users). Field mengikuti JSON camelCase dari backend. */
@Serializable
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String = "",
    val role: String = ROLE_MEMBER,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val city: String? = null,
    val status: String = "active",
    val createdAt: String? = null,
) {
    val isAdmin: Boolean get() = role == ROLE_ADMIN

    companion object {
        const val ROLE_MEMBER = "member"
        const val ROLE_ADMIN = "admin"
    }
}
