package com.lakubekas.app.data.model

import kotlinx.serialization.Serializable

/** Referensi singkat pengguna lain (pihak lawan, pelapor, pengulas). */
@Serializable
data class UserRef(
    val id: Int,
    val name: String,
    val avatarUrl: String? = null,
)

@Serializable
data class ProfileRequest(
    val name: String,
    val phone: String,
    val city: String,
    val bio: String,
)

/** Alamat / titik temu (tabel addresses). */
@Serializable
data class Address(
    val id: Int,
    val label: String,
    val recipientName: String,
    val phone: String,
    val provinceId: String,
    val provinceName: String,
    val cityId: String,
    val cityName: String,
    val detail: String,
    val isMeetingPoint: Boolean = false,
    val isDefault: Boolean = false,
    val createdAt: String? = null,
)

@Serializable
data class AddressRequest(
    val label: String,
    val recipientName: String,
    val phone: String,
    val provinceId: String,
    val provinceName: String,
    val cityId: String,
    val cityName: String,
    val detail: String,
    val isMeetingPoint: Boolean,
    val isDefault: Boolean,
)

/** Wilayah dari Public API Wilayah Indonesia (provinsi atau kabupaten/kota). */
@Serializable
data class Region(
    val id: String,
    val name: String,
)

@Serializable
data class Favorite(
    val id: Int,
    val note: String? = null,
    val createdAt: String? = null,
    val product: ProductSummary,
)

@Serializable
data class FavoriteRequest(val productId: Int, val note: String? = null)

@Serializable
data class NoteRequest(val note: String)

@Serializable
data class CategoryRequest(
    val name: String,
    val icon: String,
    val description: String,
    val isActive: Boolean,
)

@Serializable
data class AppNotification(
    val id: Int,
    val type: String,
    val title: String,
    val body: String,
    val refType: String? = null,
    val refId: Int? = null,
    val isRead: Boolean = false,
    val createdAt: String? = null,
)

@Serializable
data class NotificationPayload(
    val items: List<AppNotification> = emptyList(),
    val unreadCount: Int = 0,
)
