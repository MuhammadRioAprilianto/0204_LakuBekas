package com.lakubekas.app.core.util

import androidx.annotation.StringRes
import com.lakubekas.app.R

/** Nilai enum dari server (bahasa Inggris) menjadi label Bahasa Indonesia di strings.xml. */
object Labels {

    val CONDITIONS = listOf("like_new", "good", "fair")
    val PRODUCT_STATUSES = listOf("active", "reserved", "sold", "archived", "blocked")
    val OFFER_STATUSES = listOf("pending", "countered", "accepted", "rejected", "cancelled", "expired")
    val TRANSACTION_STATUSES = listOf("waiting", "confirmed", "handover", "completed", "cancelled")
    val REPORT_STATUSES = listOf("open", "reviewed", "resolved", "rejected")
    val REPORT_REASONS = listOf("fraud", "prohibited", "mismatch", "duplicate", "other")
    val HANDOVER_METHODS = listOf("cod", "shipping")
    val PAYMENT_METHODS = listOf("cash", "transfer")

    @StringRes
    fun condition(value: String): Int = when (value) {
        "like_new" -> R.string.condition_like_new
        "good" -> R.string.condition_good
        else -> R.string.condition_fair
    }

    @StringRes
    fun productStatus(value: String): Int = when (value) {
        "active" -> R.string.product_status_active
        "reserved" -> R.string.product_status_reserved
        "sold" -> R.string.product_status_sold
        "archived" -> R.string.product_status_archived
        else -> R.string.product_status_blocked
    }

    @StringRes
    fun offerStatus(value: String): Int = when (value) {
        "pending" -> R.string.offer_status_pending
        "countered" -> R.string.offer_status_countered
        "accepted" -> R.string.offer_status_accepted
        "rejected" -> R.string.offer_status_rejected
        "cancelled" -> R.string.offer_status_cancelled
        else -> R.string.offer_status_expired
    }

    @StringRes
    fun transactionStatus(value: String): Int = when (value) {
        "waiting" -> R.string.trx_status_waiting
        "confirmed" -> R.string.trx_status_confirmed
        "handover" -> R.string.trx_status_handover
        "completed" -> R.string.trx_status_completed
        else -> R.string.trx_status_cancelled
    }

    @StringRes
    fun reportStatus(value: String): Int = when (value) {
        "open" -> R.string.report_status_open
        "reviewed" -> R.string.report_status_reviewed
        "resolved" -> R.string.report_status_resolved
        else -> R.string.report_status_rejected
    }

    @StringRes
    fun reportReason(value: String): Int = when (value) {
        "fraud" -> R.string.report_reason_fraud
        "prohibited" -> R.string.report_reason_prohibited
        "mismatch" -> R.string.report_reason_mismatch
        "duplicate" -> R.string.report_reason_duplicate
        else -> R.string.report_reason_other
    }

    @StringRes
    fun handover(value: String): Int = if (value == "shipping") R.string.handover_shipping else R.string.handover_cod

    @StringRes
    fun payment(value: String): Int = if (value == "transfer") R.string.payment_transfer else R.string.payment_cash

    @StringRes
    fun userStatus(value: String): Int = if (value == "suspended") R.string.user_status_suspended else R.string.user_status_active

    /** Riwayat status transaksi (dibaca dari tipe notifikasi trx_*). */
    @StringRes
    fun transactionEvent(type: String): Int = when (type) {
        "trx_created" -> R.string.trx_event_created
        "trx_updated" -> R.string.trx_event_updated
        "trx_confirmed" -> R.string.trx_event_confirmed
        "trx_payment_proof" -> R.string.trx_event_payment_proof
        "trx_handover" -> R.string.trx_event_handover
        "trx_completed" -> R.string.trx_event_completed
        "trx_cancelled" -> R.string.trx_event_cancelled
        else -> R.string.trx_event_other
    }
}
