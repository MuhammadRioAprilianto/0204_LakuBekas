package com.lakubekas.app.core.util

import com.lakubekas.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** NFR-QA-04: unit test validator formulir iklan (REQ-PRD-01), penawaran (REQ-OFR-01/02), dan pendukungnya. */
class ListingValidatorsTest {

    // ---------- Iklan ----------

    @Test
    fun productTitle_validLength_returnsNull() {
        assertNull(Validators.productTitle("Kipas Angin Miyako"))
    }

    @Test
    fun productTitle_tooShort_returnsError() {
        assertEquals(R.string.validation_product_title, Validators.productTitle("Kip"))
    }

    @Test
    fun productTitle_tooLong_returnsError() {
        assertEquals(R.string.validation_product_title, Validators.productTitle("a".repeat(81)))
    }

    @Test
    fun productPrice_withinRange_returnsNull() {
        assertNull(Validators.productPrice(1_000))
        assertNull(Validators.productPrice(100_000_000))
    }

    @Test
    fun productPrice_outOfRangeOrEmpty_returnsError() {
        assertEquals(R.string.validation_product_price, Validators.productPrice(999))
        assertEquals(R.string.validation_product_price, Validators.productPrice(100_000_001))
        assertEquals(R.string.validation_product_price, Validators.productPrice(null))
    }

    @Test
    fun productDescription_minimum20Characters() {
        assertEquals(R.string.validation_product_description, Validators.productDescription("Masih bagus"))
        assertNull(Validators.productDescription("Masih bagus, jarang dipakai, lengkap dengan dus."))
    }

    @Test
    fun productPhotos_between1And5() {
        assertEquals(R.string.validation_product_photos, Validators.productPhotos(0))
        assertNull(Validators.productPhotos(1))
        assertNull(Validators.productPhotos(5))
        assertEquals(R.string.validation_product_photos, Validators.productPhotos(6))
    }

    // ---------- Penawaran ----------

    @Test
    fun offerPrice_belowListedPrice_returnsNull() {
        assertNull(Validators.offerPrice(120_000, 150_000))
    }

    @Test
    fun offerPrice_emptyOrZero_returnsRequired() {
        assertEquals(R.string.validation_offer_required, Validators.offerPrice(null, 150_000))
        assertEquals(R.string.validation_offer_required, Validators.offerPrice(0, 150_000))
    }

    @Test
    fun offerPrice_equalOrAboveListed_returnsTooHigh() {
        assertEquals(R.string.validation_offer_too_high, Validators.offerPrice(150_000, 150_000))
        assertEquals(R.string.validation_offer_too_high, Validators.offerPrice(160_000, 150_000))
    }

    @Test
    fun lowOfferWarning_onlyBelowHalfPrice() {
        assertTrue(Validators.isLowOffer(70_000, 150_000))
        assertFalse(Validators.isLowOffer(75_000, 150_000))
        assertFalse(Validators.isLowOffer(null, 150_000))
    }

    // ---------- Alamat, ulasan, laporan ----------

    @Test
    fun addressDetail_minimum10Characters() {
        assertEquals(R.string.validation_address_detail, Validators.addressDetail("Jl. A"))
        assertNull(Validators.addressDetail("Jl. Kaliurang Km 5 No. 12"))
    }

    @Test
    fun rating_between1And5() {
        assertEquals(R.string.validation_rating, Validators.rating(0))
        assertNull(Validators.rating(5))
    }

    @Test
    fun reportDescription_between10And500() {
        assertEquals(R.string.validation_report_description, Validators.reportDescription("Palsu"))
        assertNull(Validators.reportDescription("Harga tidak wajar dan minta transfer dulu"))
    }

    // ---------- Formatter ----------

    @Test
    fun parsePrice_ignoresNonDigits() {
        assertEquals(1_250_000L, Formatters.parsePrice("Rp1.250.000"))
        assertNull(Formatters.parsePrice(""))
    }

    @Test
    fun regionName_formatsApiNames() {
        assertEquals("Kab. Sleman", Formatters.regionName("KABUPATEN SLEMAN"))
        assertEquals("Kota Yogyakarta", Formatters.regionName("KOTA YOGYAKARTA"))
        assertEquals("DKI Jakarta", Formatters.regionName("DKI JAKARTA"))
    }
}
