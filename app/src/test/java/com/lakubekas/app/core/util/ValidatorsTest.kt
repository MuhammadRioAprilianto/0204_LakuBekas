package com.lakubekas.app.core.util

import com.lakubekas.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** NFR-QA-04: unit test validator formulir registrasi/login. */
class ValidatorsTest {

    @Test
    fun name_validLength_returnsNull() {
        assertNull(Validators.name("Raka Pratama"))
    }

    @Test
    fun name_tooShort_returnsError() {
        assertEquals(R.string.validation_name, Validators.name("Ra"))
    }

    @Test
    fun email_valid_returnsNull() {
        assertNull(Validators.email("raka@mail.com"))
    }

    @Test
    fun email_withoutDomain_returnsError() {
        assertEquals(R.string.validation_email, Validators.email("raka@mail"))
    }

    @Test
    fun phone_startsWith08_returnsNull() {
        assertNull(Validators.phone("081234567890"))
    }

    @Test
    fun phone_startsWithPlus62_returnsNull() {
        assertNull(Validators.phone("+6281234567890"))
    }

    @Test
    fun phone_wrongPrefix_returnsError() {
        assertEquals(R.string.validation_phone, Validators.phone("0212345678"))
    }

    @Test
    fun newPassword_lettersAndDigits_returnsNull() {
        assertNull(Validators.newPassword("rahasia123"))
    }

    @Test
    fun newPassword_onlyLetters_returnsError() {
        assertEquals(R.string.validation_password, Validators.newPassword("rahasiasekali"))
    }

    @Test
    fun newPassword_tooShort_returnsError() {
        assertEquals(R.string.validation_password, Validators.newPassword("abc12"))
    }

    @Test
    fun passwordConfirm_mismatch_returnsError() {
        assertEquals(R.string.validation_password_confirm, Validators.passwordConfirm("rahasia123", "rahasia124"))
    }

    @Test
    fun rupiah_formatsWithDots() {
        assertEquals("Rp1.250.000", Formatters.rupiah(1_250_000))
        assertEquals("Rp45.000", Formatters.rupiah(45_000))
    }

    @Test
    fun initials_takesFirstTwoWords() {
        assertEquals("RP", Formatters.initials("Raka Pratama Putra"))
    }
}
