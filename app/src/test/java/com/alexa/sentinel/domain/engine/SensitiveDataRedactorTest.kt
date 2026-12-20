package com.alexa.sentinel.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveDataRedactorTest {

    @Test
    fun redactsLabeledAndTrailingOtp() {
        val input = "Your OTP is 492817. Also 837102 is your verification code."
        val redacted = SensitiveDataRedactor.redact(input)
        assertFalse(redacted.contains("492817"))
        assertFalse(redacted.contains("837102"))
        assertTrue(redacted.contains("[REDACTED_CODE]"))
    }

    @Test
    fun redactsPasswordAndCvv() {
        val input = "password: MySecret123! and cvv is 942"
        val redacted = SensitiveDataRedactor.redact(input)
        assertFalse(redacted.contains("MySecret123"))
        assertFalse(redacted.contains("942"))
        assertTrue(redacted.contains("[REDACTED_PASSWORD]"))
        assertTrue(redacted.contains("[REDACTED_CVV]"))
    }

    @Test
    fun redactsCardNumberAndPreservesOnlyLastFour() {
        val input = "Card 4532 1122 3344 5566 was charged."
        val redacted = SensitiveDataRedactor.redact(input)
        assertFalse(redacted.contains("4532"))
        assertTrue(redacted.contains("REDACTED_CARD_5566"))
    }

    @Test
    fun redactsUpiIdEmailAndLongAccountNumber() {
        val input = "Send to scammer@okaxis or contact user@example.com for acct 12345678901234"
        val redacted = SensitiveDataRedactor.redact(input)
        assertFalse(redacted.contains("scammer@okaxis"))
        assertFalse(redacted.contains("user@example.com"))
        assertFalse(redacted.contains("12345678901234"))
        assertTrue(redacted.contains("[REDACTED_UPI_ID]"))
        assertTrue(redacted.contains("[REDACTED_EMAIL]"))
    }
}
