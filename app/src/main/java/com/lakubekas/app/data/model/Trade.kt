package com.lakubekas.app.data.model

import kotlinx.serialization.Serializable

// ======================= Penawaran (3.8) =======================

@Serializable
data class OfferProduct(
    val id: Int,
    val title: String,
    val price: Long,
    val status: String = "active",
    val isNegotiable: Boolean = true,
    val thumbnailUrl: String? = null,
)

/** Penawaran dari sudut pandang pengguna yang login: role = "buyer" atau "seller". */
@Serializable
data class Offer(
    val id: Int,
    val status: String,
    val role: String,
    val offeredPrice: Long,
    val counterPrice: Long? = null,
    val finalPrice: Long? = null,
    val expiresAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val product: OfferProduct,
    val counterpart: UserRef,
    val lastMessage: String? = null,
    val transactionId: Int? = null,
) {
    val isBuyer: Boolean get() = role == "buyer"
    val isOpen: Boolean get() = status == "pending" || status == "countered" || status == "accepted"

    /** Harga yang sedang dibahas: kesepakatan, tawar balik, atau tawaran pembeli. */
    val currentPrice: Long get() = finalPrice ?: counterPrice ?: offeredPrice
}

@Serializable
data class OfferMessage(
    val id: Int,
    val senderId: Int? = null,
    val senderName: String? = null,
    val message: String,
    val isSystem: Boolean = false,
    val isMine: Boolean = false,
    val createdAt: String? = null,
)

@Serializable
data class OfferRequest(val productId: Int, val offeredPrice: Long, val message: String? = null)

@Serializable
data class OfferUpdateRequest(val offeredPrice: Long, val message: String? = null)

@Serializable
data class RespondRequest(val action: String, val counterPrice: Long? = null)

@Serializable
data class MessageRequest(val message: String)

// ======================= Transaksi (3.9) =======================

@Serializable
data class TransactionProduct(
    val id: Int,
    val title: String,
    val price: Long = 0,
    val status: String = "active",
    val condition: String = "good",
    val thumbnailUrl: String? = null,
)

@Serializable
data class Counterpart(
    val id: Int,
    val name: String,
    val avatarUrl: String? = null,
    /** Hanya terisi setelah transaksi Dikonfirmasi (NFR-SEC-07). */
    val phone: String? = null,
)

@Serializable
data class TransactionReview(
    val id: Int,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val canEdit: Boolean = false,
)

@Serializable
data class TransactionEvent(
    val type: String,
    val title: String = "",
    val createdAt: String? = null,
)

@Serializable
data class Transaction(
    val id: Int,
    val code: String,
    val status: String,
    val role: String,
    val finalPrice: Long,
    val handoverMethod: String,
    val paymentMethod: String,
    val meetingTime: String? = null,
    val note: String? = null,
    val addressId: Int? = null,
    val addressSnapshot: String = "",
    val paymentProofUrl: String? = null,
    val cancelReason: String? = null,
    val cancelledBy: Int? = null,
    val cancelledByMe: Boolean = false,
    val offerId: Int? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val product: TransactionProduct,
    val counterpart: Counterpart,
    val buyer: UserRef,
    val seller: UserRef,
    val review: TransactionReview? = null,
    val history: List<TransactionEvent> = emptyList(),
) {
    val isBuyer: Boolean get() = role == "buyer"
}

@Serializable
data class TransactionRequest(
    val offerId: Int? = null,
    val productId: Int? = null,
    val addressId: Int,
    val handoverMethod: String,
    val paymentMethod: String,
    val meetingTime: String,
    val note: String,
)

@Serializable
data class TransactionUpdateRequest(
    val addressId: Int,
    val meetingTime: String,
    val note: String,
)

@Serializable
data class StatusActionRequest(val action: String)

@Serializable
data class ReasonRequest(val reason: String)

/** Filter daftar transaksi (REQ-TRX-08). */
data class TransactionFilter(
    val role: String = "buyer",
    val status: String? = null,
    val query: String = "",
    val dateFrom: java.time.LocalDate? = null,
    val dateTo: java.time.LocalDate? = null,
)

// ======================= Ulasan (3.10) =======================

@Serializable
data class ReviewProduct(
    val id: Int,
    val title: String,
    val thumbnailUrl: String? = null,
)

@Serializable
data class Review(
    val id: Int,
    val transactionId: Int,
    val transactionCode: String? = null,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val isMine: Boolean = false,
    val canEdit: Boolean = false,
    val reviewer: UserRef,
    val seller: UserRef,
    val product: ReviewProduct,
)

@Serializable
data class ReviewRequest(
    val transactionId: Int? = null,
    val rating: Int,
    val comment: String,
)

// ======================= Laporan (3.11) =======================

@Serializable
data class ReportProduct(
    val id: Int,
    val title: String,
    val status: String = "active",
    val blockReason: String? = null,
    val thumbnailUrl: String? = null,
    val sellerId: Int = 0,
    val sellerName: String? = null,
    val sellerStatus: String = "active",
)

@Serializable
data class Report(
    val id: Int,
    val reason: String,
    val description: String,
    val status: String,
    val adminNote: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val product: ReportProduct,
    val reporter: UserRef,
)

@Serializable
data class ReportRequest(val productId: Int, val reason: String, val description: String)

/** Member mengisi description; Admin mengisi status, adminNote, dan action. */
@Serializable
data class ReportUpdateRequest(
    val description: String? = null,
    val status: String? = null,
    val adminNote: String? = null,
    val action: String? = null,
)

// ======================= Admin (3.14) =======================

@Serializable
data class MonthCount(val month: String, val total: Int)

@Serializable
data class AdminStats(
    val totalUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val activeProducts: Int = 0,
    val blockedProducts: Int = 0,
    val completedThisMonth: Int = 0,
    val openReports: Int = 0,
    val completedPerMonth: List<MonthCount> = emptyList(),
    val latestReports: List<Report> = emptyList(),
)

@Serializable
data class AdminUser(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String = "",
    val avatarUrl: String? = null,
    val city: String? = null,
    val status: String = "active",
    val suspendReason: String? = null,
    val productCount: Int = 0,
    val createdAt: String? = null,
)

@Serializable
data class UserStatusRequest(val status: String, val reason: String? = null)

@Serializable
data class BlockRequest(val blocked: Boolean, val reason: String? = null)

@Serializable
data class BlockResult(val id: Int, val status: String, val blockReason: String? = null)
