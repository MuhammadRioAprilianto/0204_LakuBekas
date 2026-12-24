package com.lakubekas.app.data.model

import kotlinx.serialization.Serializable

/** Entitas kategori (tabel categories). */
@Serializable
data class Category(
    val id: Int,
    val name: String,
    val slug: String = "",
    val icon: String = "category",
    val description: String? = null,
    val isActive: Boolean = true,
    val productCount: Int = 0,
)

/** Ringkasan barang untuk kartu di Beranda, Cari, Barang Saya, Favorit. */
@Serializable
data class ProductSummary(
    val id: Int,
    val title: String,
    val price: Long,
    val condition: String,
    val isNegotiable: Boolean = false,
    val cityName: String = "",
    val status: String = "active",
    val blockReason: String? = null,
    val viewCount: Int = 0,
    val thumbnailUrl: String? = null,
    val categoryId: Int = 0,
    val categoryName: String? = null,
    val sellerId: Int = 0,
    val sellerName: String? = null,
    val favoriteId: Int? = null,
    val offerCount: Int? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class ProductImage(
    val id: Int,
    val url: String,
    val sortOrder: Int = 0,
)

@Serializable
data class CategoryRef(
    val id: Int,
    val name: String,
    val icon: String = "category",
)

@Serializable
data class SellerInfo(
    val id: Int,
    val name: String,
    val avatarUrl: String? = null,
    val city: String? = null,
    val createdAt: String? = null,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val soldCount: Int = 0,
)

/** Penawaran aktif milik pengguna yang sedang melihat detail barang. */
@Serializable
data class MyOffer(
    val id: Int,
    val status: String,
    val offeredPrice: Long,
    val counterPrice: Long? = null,
    val finalPrice: Long? = null,
)

/** Detail barang (GET /products/{id}). */
@Serializable
data class ProductDetail(
    val id: Int,
    val title: String,
    val description: String,
    val price: Long,
    val condition: String,
    val isNegotiable: Boolean = false,
    val cityName: String = "",
    val status: String = "active",
    val blockReason: String? = null,
    val viewCount: Int = 0,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val category: CategoryRef,
    val images: List<ProductImage> = emptyList(),
    val seller: SellerInfo,
    val isOwner: Boolean = false,
    val favoriteId: Int? = null,
    val myOffer: MyOffer? = null,
    val myTransactionId: Int? = null,
    val hasRunningTransaction: Boolean = false,
) {
    val isActive: Boolean get() = status == "active"
}

/** Filter pencarian (REQ-SRC-02, REQ-SRC-03). */
data class ProductFilter(
    val query: String = "",
    val categoryId: Int? = null,
    val conditions: Set<String> = emptySet(),
    val negotiableOnly: Boolean = false,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val sort: String = SORT_NEWEST,
) {
    /** Jumlah filter aktif yang ditampilkan pada ikon filter. */
    val activeCount: Int
        get() = listOf(
            categoryId != null,
            conditions.isNotEmpty(),
            negotiableOnly,
            minPrice != null || maxPrice != null,
            sort != SORT_NEWEST,
        ).count { it }

    companion object {
        const val SORT_NEWEST = "newest"
        const val SORT_CHEAPEST = "cheapest"
        const val SORT_PRICIEST = "priciest"
        val SORTS = listOf(SORT_NEWEST, SORT_CHEAPEST, SORT_PRICIEST)
    }
}

@Serializable
data class ArchiveRequest(val archived: Boolean)

/** Profil publik penjual (GET /users/{id}). Email/HP/status hanya terisi untuk Admin. */
@Serializable
data class PublicProfile(
    val id: Int,
    val name: String,
    val avatarUrl: String? = null,
    val city: String? = null,
    val bio: String? = null,
    val createdAt: String? = null,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val soldCount: Int = 0,
    val activeProductCount: Int = 0,
    val status: String = "active",
    val email: String? = null,
    val phone: String? = null,
    val suspendReason: String? = null,
)
