package com.alexa.sentinel.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PassiveUrlAnalyzerTest {

    @Test
    fun extractsMultipleUrlsSafely() {
        val text = "Visit http://example.com/a and https://secure-check.xyz/login or bit.ly/abc123."
        val urls = PassiveUrlAnalyzer.extractUrls(text)
        assertEquals(3, urls.size)
    }

    @Test
    fun flagsIpBasedHttpUrl() {
        val finding = PassiveUrlAnalyzer.analyzeSingleUrl("http://203.0.113.42/login")
        assertEquals("203.0.113.42", finding.host)
        assertEquals("http", finding.scheme)
        assertTrue(finding.indicators.any { it.contains("IP-address", ignoreCase = true) })
        assertTrue(finding.indicators.any { it.contains("HTTP", ignoreCase = true) })
    }

    @Test
    fun flagsUrlShortener() {
        val finding = PassiveUrlAnalyzer.analyzeSingleUrl("https://bit.ly/3xDemo")
        assertEquals("bit.ly", finding.host)
        assertTrue(finding.indicators.any { it.contains("shortener", ignoreCase = true) })
    }

    @Test
    fun flagsAtSymbolTrickAndSubdomains() {
        val finding = PassiveUrlAnalyzer.analyzeSingleUrl(
            "https://bank.com@login.verify.account.evil-portal.xyz/kyc"
        )
        assertTrue(finding.indicators.any { it.contains("@") })
        assertTrue(finding.indicators.any { it.contains("subdomain", ignoreCase = true) })
    }

    @Test
    fun flagsPunycodeAndApkReference() {
        val finding = PassiveUrlAnalyzer.analyzeSingleUrl("https://xn--pple-43d.xyz/update.apk")
        assertTrue(finding.indicators.any { it.contains("Punycode", ignoreCase = true) })
        assertTrue(finding.indicators.any { it.contains(".apk", ignoreCase = true) })
    }

    @Test
    fun flagsDigitSubstitutionLookalike() {
        val finding = PassiveUrlAnalyzer.analyzeSingleUrl("https://paypa1-secure.com/signin")
        assertTrue(finding.indicators.any { it.contains("lookalike", ignoreCase = true) })
    }

    @Test
    fun handlesMalformedUrlGracefully() {
        val finding = PassiveUrlAnalyzer.analyzeSingleUrl("http://[invalid host")
        assertTrue(finding.indicators.any { it.contains("Malformed", ignoreCase = true) })
    }
}
