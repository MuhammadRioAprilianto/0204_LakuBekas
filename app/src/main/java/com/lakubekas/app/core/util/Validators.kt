package com.lakubekas.app.core.util

import androidx.annotation.StringRes
import com.lakubekas.app.R

/**
 * Validasi formulir di sisi klien. Aturannya sama dengan validasi di server (backend/src/utils/validators.js).
 * Setiap fungsi mengembalikan `null` bila valid, atau id string resource pesan error.
 */
object Validators {

    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val PHONE_REGEX = Regex("^(08|\\+62)[0-9]{8,12}$")

    const val MIN_PRICE = 1_000L
    const val MAX_PRICE = 100_000_000L
    const val MAX_PHOTOS = 5

    // ---------- Akun (REQ-AUTH-01, REQ-PRF-01) ----------

    @StringRes
    fun name(value: String): Int? =
        if (value.trim().length in 3..50) null else R.string.validation_name

    @StringRes
    fun email(value: String): Int? =
        if (EMAIL_REGEX.matches(value.trim())) null else R.string.validation_email

    @StringRes
    fun phone(value: String): Int? =
        if (PHONE_REGEX.matches(value.trim())) null else R.string.validation_phone

    /** Kata sandi baru: minimal 8 karakter, ada huruf dan angka. */
    @StringRes
    fun newPassword(value: String): Int? {
        val hasLetter = value.any { it in 'a'..'z' || it in 'A'..'Z' }
        val hasDigit = value.any { it.isDigit() }
        return if (value.length >= 8 && hasLetter && hasDigit) null else R.string.validation_password
    }

    @StringRes
    fun passwordRequired(value: String): Int? =
        if (value.isNotEmpty()) null else R.string.validation_password_required

    @StringRes
    fun passwordConfirm(password: String, confirm: String): Int? =
        if (password == confirm) null else R.string.validation_password_confirm

    @StringRes
    fun bio(value: String): Int? = if (value.trim().length <= 160) null else R.string.validation_bio

    // ---------- Alamat (REQ-PRF-03) ----------

    @StringRes
    fun addressLabel(value: String): Int? =
        if (value.trim().length in 2..30) null else R.string.validation_address_label

    @StringRes
    fun recipient(value: String): Int? =
        if (value.trim().length in 3..50) null else R.string.validation_recipient

    @StringRes
    fun addressDetail(value: String): Int? =
        if (value.trim().length in 10..255) null else R.string.validation_address_detail

    // ---------- Kategori (REQ-CAT-01) ----------

    @StringRes
    fun categoryName(value: String): Int? =
        if (value.trim().length in 3..30) null else R.string.validation_category_name

    // ---------- Iklan (REQ-PRD-01) ----------

    @StringRes
    fun productTitle(value: String): Int? =
        if (value.trim().length in 5..80) null else R.string.validation_product_title

    @StringRes
    fun productPrice(value: Long?): Int? =
        if (value != null && value in MIN_PRICE..MAX_PRICE) null else R.string.validation_product_price

    @StringRes
    fun productDescription(value: String): Int? =
        if (value.trim().length in 20..2000) null else R.string.validation_product_description

    @StringRes
    fun productPhotos(count: Int): Int? =
        if (count in 1..MAX_PHOTOS) null else R.string.validation_product_photos

    @StringRes
    fun required(value: String): Int? = if (value.isNotBlank()) null else R.string.validation_required

    // ---------- Penawaran (REQ-OFR-01, REQ-OFR-02) ----------

    @StringRes
    fun offerPrice(value: Long?, listedPrice: Long): Int? = when {
        value == null || value <= 0 -> R.string.validation_offer_required
        value >= listedPrice -> R.string.validation_offer_too_high
        else -> null
    }

    /** REQ-OFR-02: peringatan (bukan error) bila tawaran di bawah 50% harga iklan. */
    fun isLowOffer(value: Long?, listedPrice: Long): Boolean =
        value != null && value > 0 && value * 2 < listedPrice

    @StringRes
    fun maxLength(value: String, max: Int): Int? =
        if (value.trim().length <= max) null else R.string.validation_too_long

    // ---------- Ulasan & laporan ----------

    @StringRes
    fun rating(value: Int): Int? = if (value in 1..5) null else R.string.validation_rating

    @StringRes
    fun reportDescription(value: String): Int? =
        if (value.trim().length in 10..500) null else R.string.validation_report_description

    /** Alasan pembatalan/penangguhan/blokir: 5–255 karakter. */
    @StringRes
    fun reason(value: String): Int? =
        if (value.trim().length in 5..255) null else R.string.validation_reason
}
