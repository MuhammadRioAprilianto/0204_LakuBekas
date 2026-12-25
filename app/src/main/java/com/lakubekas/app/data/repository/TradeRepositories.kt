package com.lakubekas.app.data.repository

import android.content.Context
import android.net.Uri
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.Page
import com.lakubekas.app.core.network.apiCall
import com.lakubekas.app.core.network.apiCallPaged
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.data.model.MessageRequest
import com.lakubekas.app.data.model.Offer
import com.lakubekas.app.data.model.OfferMessage
import com.lakubekas.app.data.model.OfferRequest
import com.lakubekas.app.data.model.OfferUpdateRequest
import com.lakubekas.app.data.model.ReasonRequest
import com.lakubekas.app.data.model.RespondRequest
import com.lakubekas.app.data.model.StatusActionRequest
import com.lakubekas.app.data.model.Transaction
import com.lakubekas.app.data.model.TransactionFilter
import com.lakubekas.app.data.model.TransactionRequest
import com.lakubekas.app.data.model.TransactionUpdateRequest
import com.lakubekas.app.data.remote.OfferApi
import com.lakubekas.app.data.remote.TransactionApi
import kotlinx.serialization.json.Json

/** Penawaran dan pesan negosiasi (SRS 3.8). */
class OfferRepository(private val api: OfferApi, private val json: Json) {

    /** @param role "seller" = tab Masuk, "buyer" = tab Keluar (REQ-OFR-04, REQ-OFR-07) */
    suspend fun list(role: String, status: String?, query: String, page: Int): ApiResult<Page<Offer>> =
        apiCallPaged(json) {
            api.list(queryOf("role" to role, "status" to status, "q" to query, "page" to page, "limit" to PAGE_SIZE))
        }

    suspend fun detail(id: Int): ApiResult<Offer> = apiCall(json) { api.detail(id) }

    suspend fun create(productId: Int, price: Long, message: String): ApiResult<Offer> =
        apiCall(json) { api.create(OfferRequest(productId, price, message.trim().ifEmpty { null })) }

    /** Ubah harga (Menunggu) atau tawar ulang (Ditawar Balik) oleh pembeli. */
    suspend fun update(id: Int, price: Long, message: String): ApiResult<Offer> =
        apiCall(json) { api.update(id, OfferUpdateRequest(price, message.trim().ifEmpty { null })) }

    suspend fun cancel(id: Int): ApiResult<Offer> = apiCall(json) { api.cancel(id) }

    /** action: accept, reject, counter (REQ-OFR-05). */
    suspend fun respond(id: Int, action: String, counterPrice: Long? = null): ApiResult<Offer> =
        apiCall(json) { api.respond(id, RespondRequest(action, counterPrice)) }

    suspend fun messages(id: Int): ApiResult<List<OfferMessage>> = apiCall(json) { api.messages(id) }

    suspend fun sendMessage(id: Int, message: String): ApiResult<OfferMessage> =
        apiCall(json) { api.sendMessage(id, MessageRequest(message.trim())) }

    companion object {
        const val ACCEPT = "accept"
        const val REJECT = "reject"
        const val COUNTER = "counter"
    }
}

/** Transaksi (SRS 3.9). */
class TransactionRepository(
    private val api: TransactionApi,
    private val context: Context,
    private val json: Json,
) {
    suspend fun list(filter: TransactionFilter, page: Int): ApiResult<Page<Transaction>> = apiCallPaged(json) {
        api.list(
            queryOf(
                "role" to filter.role,
                "status" to filter.status,
                "q" to filter.query,
                "date_from" to filter.dateFrom?.let(DateFormats::apiDate),
                "date_to" to filter.dateTo?.let(DateFormats::apiDate),
                "page" to page,
                "limit" to PAGE_SIZE,
            )
        )
    }

    suspend fun detail(id: Int): ApiResult<Transaction> = apiCall(json) { api.detail(id) }

    suspend fun create(request: TransactionRequest): ApiResult<Transaction> = apiCall(json) { api.create(request) }

    suspend fun update(id: Int, request: TransactionUpdateRequest): ApiResult<Transaction> =
        apiCall(json) { api.update(id, request) }

    /** action: confirm, handover, complete (REQ-TRX-05). */
    suspend fun changeStatus(id: Int, action: String): ApiResult<Transaction> =
        apiCall(json) { api.changeStatus(id, StatusActionRequest(action)) }

    /** REQ-TRX-06: bukti transfer dikompresi sebelum diunggah. */
    suspend fun uploadPaymentProof(id: Int, uri: Uri): ApiResult<Transaction> =
        withCompressedImages(context, listOf(uri)) { files ->
            apiCall(json) { api.uploadPaymentProof(id, files.first().toImagePart("proof")) }
        }

    /** REQ-TRX-07 */
    suspend fun cancel(id: Int, reason: String): ApiResult<Transaction> =
        apiCall(json) { api.cancel(id, ReasonRequest(reason.trim())) }

    companion object {
        const val CONFIRM = "confirm"
        const val HANDOVER = "handover"
        const val COMPLETE = "complete"
    }
}
