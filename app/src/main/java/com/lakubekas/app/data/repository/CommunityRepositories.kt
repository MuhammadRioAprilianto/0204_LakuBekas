package com.lakubekas.app.data.repository

import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.Page
import com.lakubekas.app.core.network.apiCall
import com.lakubekas.app.core.network.apiCallEnvelope
import com.lakubekas.app.core.network.apiCallNoData
import com.lakubekas.app.core.network.apiCallPaged
import com.lakubekas.app.core.network.map
import com.lakubekas.app.data.model.AdminStats
import com.lakubekas.app.data.model.AdminUser
import com.lakubekas.app.data.model.AppNotification
import com.lakubekas.app.data.model.BlockRequest
import com.lakubekas.app.data.model.BlockResult
import com.lakubekas.app.data.model.Report
import com.lakubekas.app.data.model.ReportRequest
import com.lakubekas.app.data.model.ReportUpdateRequest
import com.lakubekas.app.data.model.Review
import com.lakubekas.app.data.model.ReviewRequest
import com.lakubekas.app.data.model.UserStatusRequest
import com.lakubekas.app.data.remote.AdminApi
import com.lakubekas.app.data.remote.NotificationApi
import com.lakubekas.app.data.remote.ReportApi
import com.lakubekas.app.data.remote.ReviewApi
import kotlinx.serialization.json.Json

/** Ulasan dan rating (SRS 3.10). */
class ReviewRepository(private val api: ReviewApi, private val json: Json) {

    /** Ulasan di profil publik penjual, dapat difilter bintang dan dicari isi komentar (REQ-REV-05). */
    suspend fun forSeller(sellerId: Int, rating: Int?, query: String, page: Int): ApiResult<Page<Review>> =
        apiCallPaged(json) {
            api.list(queryOf("seller_id" to sellerId, "rating" to rating, "q" to query, "page" to page, "limit" to PAGE_SIZE))
        }

    /** "Ulasan Saya" (REQ-REV-02). */
    suspend fun mine(rating: Int?, query: String, page: Int): ApiResult<Page<Review>> =
        apiCallPaged(json) {
            api.list(queryOf("mine" to 1, "rating" to rating, "q" to query, "page" to page, "limit" to PAGE_SIZE))
        }

    suspend fun create(transactionId: Int, rating: Int, comment: String): ApiResult<Review> =
        apiCall(json) { api.create(ReviewRequest(transactionId, rating, comment.trim())) }

    suspend fun update(id: Int, rating: Int, comment: String): ApiResult<Review> =
        apiCall(json) { api.update(id, ReviewRequest(rating = rating, comment = comment.trim())) }

    suspend fun delete(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.delete(id) }
}

/** Laporan iklan dan moderasi (SRS 3.11). */
class ReportRepository(private val api: ReportApi, private val json: Json) {

    suspend fun list(status: String?, reason: String?, query: String, page: Int): ApiResult<Page<Report>> =
        apiCallPaged(json) {
            api.list(queryOf("status" to status, "reason" to reason, "q" to query, "page" to page, "limit" to PAGE_SIZE))
        }

    suspend fun detail(id: Int): ApiResult<Report> = apiCall(json) { api.detail(id) }

    suspend fun create(productId: Int, reason: String, description: String): ApiResult<Report> =
        apiCall(json) { api.create(ReportRequest(productId, reason, description.trim())) }

    /** Member mengubah keterangan selama laporan masih Terbuka (REQ-RPT-03). */
    suspend fun updateDescription(id: Int, description: String): ApiResult<Report> =
        apiCall(json) { api.update(id, ReportUpdateRequest(description = description.trim())) }

    /** Admin: ubah status, catatan, dan tindakan (block_product / suspend_seller). */
    suspend fun moderate(id: Int, status: String, adminNote: String, action: String?): ApiResult<Report> =
        apiCall(json) { api.update(id, ReportUpdateRequest(status = status, adminNote = adminNote.trim(), action = action)) }

    suspend fun delete(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.delete(id) }

    companion object {
        const val ACTION_BLOCK_PRODUCT = "block_product"
        const val ACTION_SUSPEND_SELLER = "suspend_seller"
    }
}

/** Satu halaman notifikasi beserta jumlah yang belum dibaca. */
data class NotificationPage(val page: Page<AppNotification>, val unreadCount: Int)

/** Notifikasi in-app (SRS 3.12). */
class NotificationRepository(private val api: NotificationApi, private val json: Json) {

    suspend fun list(page: Int): ApiResult<NotificationPage> =
        apiCallEnvelope(json) { api.list(queryOf("page" to page, "limit" to PAGE_SIZE)) }.map { env ->
            NotificationPage(
                page = Page(
                    items = env.data.items,
                    page = env.meta?.page ?: page,
                    limit = env.meta?.limit ?: PAGE_SIZE,
                    total = env.meta?.total ?: env.data.items.size,
                ),
                unreadCount = env.data.unreadCount,
            )
        }

    /** Untuk badge lonceng di Beranda (REQ-NTF-02). */
    suspend fun unreadCount(): ApiResult<Int> =
        apiCall(json) { api.list(queryOf("page" to 1, "limit" to 1)) }.map { it.unreadCount }

    suspend fun markRead(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.markRead(id) }

    suspend fun markAllRead(): ApiResult<Unit> = apiCallNoData(json) { api.markAllRead() }
}

/** Dashboard dan kelola pengguna Admin (SRS 3.14). */
class AdminRepository(private val api: AdminApi, private val json: Json) {

    suspend fun stats(): ApiResult<AdminStats> = apiCall(json) { api.stats() }

    suspend fun users(query: String, status: String?, page: Int): ApiResult<Page<AdminUser>> =
        apiCallPaged(json) { api.users(queryOf("q" to query, "status" to status, "page" to page, "limit" to PAGE_SIZE)) }

    /** status: active / suspended (REQ-ADM-03). */
    suspend fun setUserStatus(id: Int, status: String, reason: String?): ApiResult<AdminUser> =
        apiCall(json) { api.setUserStatus(id, UserStatusRequest(status, reason?.trim())) }

    /** Blokir / buka blokir iklan (REQ-RPT-06). */
    suspend fun setProductBlocked(id: Int, blocked: Boolean, reason: String?): ApiResult<BlockResult> =
        apiCall(json) { api.blockProduct(id, BlockRequest(blocked, reason?.trim())) }
}
