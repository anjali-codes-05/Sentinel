package com.alexa.sentinel.domain.engine

import com.alexa.sentinel.domain.model.RiskLevel
import com.alexa.sentinel.domain.model.ScamCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamDetectionEngineTest {

    private val engine = ScamDetectionEngine()

    @Test
    fun emptyInputReturnsZeroLowRisk() {
        val result = engine.analyze("   ")
        assertEquals(0, result.score)
        assertEquals(RiskLevel.LOW, result.riskLevel)
        assertEquals(ScamCategory.NONE, result.category)
    }

    @Test
    fun benignConversationalMessageStaysLowRisk() {
        val result = engine.analyze("Hey, are we still meeting at 6 pm for coffee tomorrow? Let me know!")
        assertEquals(RiskLevel.LOW, result.riskLevel)
        assertTrue("Expected low score, got ${result.score}", result.score < 22)
    }

    @Test
    fun genuineBankOtpAlertWithWarningStaysLowOrModerate() {
        val result = engine.analyze(
            "482910 is your OTP for login. It is valid for 10 minutes. For your security, never share this OTP with anyone."
        )
        assertTrue("Expected benign OTP alert to stay low (<22), got ${result.score}", result.score < 22)
    }

    @Test
    fun singleMildKeywordDoesNotTriggerHighRisk() {
        val result = engine.analyze("Please note the urgent schedule update for our team lunch on Friday.")
        assertTrue("Expected single urgency keyword to stay low, got ${result.score}", result.score < 22)
    }

    @Test
    fun phishingAccountSuspensionWithShortLinkScoresHighOrVeryHigh() {
        val result = engine.analyze(
            "URGENT: Your bank account will be suspended within 2 hours. Click the link http://bit.ly/kyc-update-now to verify your KYC details immediately."
        )
        assertTrue("Expected high/very high risk, got ${result.score}", result.score >= 45)
        assertTrue(result.evidence.isNotEmpty())
        assertTrue(result.urlFindings.isNotEmpty())
    }

    @Test
    fun hinglishOtpRequestScoresElevated() {
        val result = engine.analyze(
            "Aapka account band ho jayega turant! Apna OTP bhejo aur link par click karo http://sbi-kyc-update.xyz/verify"
        )
        assertTrue("Expected very high risk for Hinglish OTP scam, got ${result.score}", result.score >= 70)
        assertEquals(RiskLevel.VERY_HIGH, result.riskLevel)
    }

    @Test
    fun upiPinAndQrReceiveScamDetected() {
        val result = engine.analyze(
            "Your refund of Rs 2500 is approved. Scan this QR code to receive money and enter your UPI PIN to confirm."
        )
        assertTrue("Expected elevated risk, got ${result.score}", result.score >= 45)
        assertEquals(ScamCategory.PAYMENT_UPI, result.category)
    }

    @Test
    fun fakeJobTaskOfferDetected() {
        val result = engine.analyze(
            "Part-time job! Work from home and earn Rs. 5,000 daily by liking videos. Join our Telegram task group and pay a small registration fee."
        )
        assertTrue("Expected elevated risk for job scam, got ${result.score}", result.score >= 45)
    }

    @Test
    fun apkInstallRequestDetected() {
        val result = engine.analyze(
            "Urgent: Download the .apk file from http://192.168.1.45/support.apk and install AnyDesk for KYC verification."
        )
        assertTrue("Expected very high risk for APK/remote access lure, got ${result.score}", result.score >= 70)
    }

    @Test
    fun deliveryScamDetected() {
        val result = engine.analyze(
            "Your parcel is held due to incomplete address. Pay the redelivery fee within 24 hours at http://parcel-help.top/update"
        )
        assertTrue("Expected elevated risk for delivery scam, got ${result.score}", result.score >= 45)
    }
}
