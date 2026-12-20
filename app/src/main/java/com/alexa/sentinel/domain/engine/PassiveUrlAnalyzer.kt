package com.alexa.sentinel.domain.engine

import com.alexa.sentinel.domain.model.UrlFinding
import java.net.URI

/**
 * Performs passive local inspection of URLs found in submitted text.
 * Never connects to, resolves, executes, or downloads from any URL.
 */
object PassiveUrlAnalyzer {

    private val urlRegex = Regex(
        pattern = """(?i)\b(?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+"""
    )

    private val bareDomainRegex = Regex(
        pattern = """(?i)(?<![@/\w])([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.(?:com|net|org|in|co|io|info|biz|xyz|top|click|site|online|shop|vip|club|live|link|buzz|icu|tk|ml|ga|cf|gq|zip|mov|support|verify|secure|app|apk|ly|gd|gl|gy|cc|me|ai)(?:/[^\s<>"{}|\\^`\[\]]*)?)"""
    )

    private val ipv4HostRegex = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")

    private val shorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
        "tiny.cc", "rb.gy", "cutt.ly", "shorturl.at", "s.id", "rebrand.ly",
        "lnkd.in", "bit.do", "v.gd", "shorte.st", "clck.ru"
    )

    private val highRiskTlds = setOf(
        "xyz", "top", "click", "zip", "mov", "tk", "ml", "ga", "cf", "gq",
        "buzz", "icu", "vip", "monster", "rest", "work", "support"
    )

    private val brandTerms = listOf(
        "paypal", "google", "apple", "amazon", "microsoft", "netflix", "whatsapp",
        "instagram", "facebook", "telegram", "sbi", "hdfc", "icici", "axis", "kotak",
        "paytm", "phonepe", "gpay", "bhim", "upi", "aadhaar", "incometax", "indiapost",
        "fedex", "dhl", "bluedart", "flipkart", "myntra", "meesho", "kyc", "bank"
    )

    private val suspiciousUrlKeywords = listOf(
        "verify", "login", "signin", "update", "kyc", "secure", "account",
        "refund", "reward", "claim", "unlock", "suspend", "blocked", "pan",
        "apk", "download", "otp", "bonus", "gift", "prize", "support", "helpdesk"
    )

    fun extractUrls(text: String): List<String> {
        val results = linkedSetOf<String>()
        urlRegex.findAll(text).forEach { match ->
            val cleaned = trimTrailingPunctuation(match.value)
            if (cleaned.length >= 4) results.add(cleaned)
        }
        bareDomainRegex.findAll(text).forEach { match ->
            val candidate = trimTrailingPunctuation(match.groupValues[1])
            val alreadyCaptured = results.any { it.contains(candidate, ignoreCase = true) }
            if (!alreadyCaptured && candidate.length >= 4) {
                results.add(candidate)
            }
        }
        return results.toList().take(20)
    }

    fun analyzeAll(text: String): List<UrlFinding> {
        return extractUrls(text).map { analyzeSingleUrl(it) }
    }

    fun analyzeSingleUrl(rawUrl: String): UrlFinding {
        val normalizedForParsing = when {
            rawUrl.startsWith("http://", ignoreCase = true) -> rawUrl
            rawUrl.startsWith("https://", ignoreCase = true) -> rawUrl
            else -> "http://$rawUrl"
        }

        val hasExplicitScheme = rawUrl.startsWith("http://", ignoreCase = true) ||
            rawUrl.startsWith("https://", ignoreCase = true)

        val parsedUri = runCatching { URI(normalizedForParsing) }.getOrNull()
        val scheme = when {
            hasExplicitScheme -> parsedUri?.scheme?.lowercase().orEmpty().ifBlank { "unknown" }
            else -> "none"
        }
        val rawHost = parsedUri?.host?.lowercase().orEmpty().ifBlank {
            extractFallbackHost(normalizedForParsing)
        }
        val rawPath = parsedUri?.rawPath.orEmpty()
        val rawQuery = parsedUri?.rawQuery.orEmpty()
        val userInfo = parsedUri?.rawUserInfo.orEmpty()

        val indicators = mutableListOf<String>()
        val explanations = mutableListOf<String>()
        var score = 0

        if (parsedUri == null || rawHost.isBlank()) {
            indicators.add("Malformed or unusual URL format")
            explanations.add("The link could not be parsed cleanly as a standard web address, which is sometimes used to confuse browsers or hide destinations.")
            score += 18
        }

        if (scheme == "http") {
            indicators.add("Insecure HTTP scheme")
            explanations.add("HTTP traffic is not encrypted. Note that HTTPS alone does not prove a site is legitimate.")
            score += 12
        }

        if (userInfo.isNotBlank() || rawUrl.contains("@")) {
            val hostPartAfterAt = rawUrl.substringAfter("://").substringAfter("@", "")
            if (hostPartAfterAt.isNotBlank()) {
                indicators.add("Contains '@' symbol in URL")
                explanations.add("Attackers use '@' before the real hostname to make a link appear to belong to a trusted site.")
                score += 26
            }
        }

        if (rawHost.isNotBlank()) {
            if (ipv4HostRegex.matches(rawHost) || rawHost.contains(":")) {
                indicators.add("IP-address-based URL")
                explanations.add("Legitimate organisations rarely ask users to open links pointing directly to a numeric IP address instead of a domain name.")
                score += 28
            }

            if (shorteners.any { rawHost == it || rawHost.endsWith(".$it") }) {
                indicators.add("URL shortener detected")
                explanations.add("Shortened links hide the actual destination domain. Sentinel never expands or visits links automatically.")
                score += 16
            }

            if (rawHost.contains("xn--")) {
                indicators.add("Punycode / internationalised domain encoding")
                explanations.add("Domains starting with 'xn--' can render lookalike characters from other alphabets to imitate known brands.")
                score += 25
            }

            if (hasMixedScriptOrHomoglyph(rawHost)) {
                indicators.add("Potential lookalike characters in hostname")
                explanations.add("The hostname contains non-ASCII or suspiciously substituted characters that may visually mimic a legitimate brand.")
                score += 24
            }

            val hostLabels = rawHost.split('.').filter { it.isNotBlank() }
            if (hostLabels.size >= 4) {
                indicators.add("Deeply nested subdomains (${hostLabels.size} levels)")
                explanations.add("Misleading subdomains place a familiar name on the left while the real registered domain sits on the right.")
                score += 16
            }

            val tld = hostLabels.lastOrNull().orEmpty()
            if (tld in highRiskTlds) {
                indicators.add("Uncommon or frequently abused top-level domain (.$tld)")
                explanations.add("While not proof of fraud on its own, '.$tld' domains appear disproportionately often in phishing and scam campaigns.")
                score += 12
            }

            val hyphenCount = rawHost.count { it == '-' }
            if (hyphenCount >= 3) {
                indicators.add("Excessive hyphens in domain name")
                explanations.add("Long hyphenated domains are frequently generated to impersonate support portals or verification pages.")
                score += 10
            }

            // Detect brand impersonation inside subdomain or non-official domain
            val registeredApprox = if (hostLabels.size >= 2) {
                hostLabels.takeLast(2).joinToString(".")
            } else {
                rawHost
            }
            val matchedBrand = brandTerms.firstOrNull { brand ->
                rawHost.contains(brand) && registeredApprox !in setOf(
                    "$brand.com", "$brand.in", "$brand.co", "$brand.org", "$brand.net"
                )
            }
            if (matchedBrand != null && (hostLabels.size >= 3 || hyphenCount >= 1 || tld in highRiskTlds || rawPath.lowercase().let { p -> suspiciousUrlKeywords.any { p.contains(it) } })) {
                indicators.add("Possible brand or service name inside third-party domain ('$matchedBrand')")
                explanations.add("The domain references '$matchedBrand' alongside extra words or subdomains, which is a common impersonation pattern.")
                score += 22
            }

            if (rawHost.contains("0") || rawHost.contains("1")) {
                val leetSuspicion = rawHost.replace('0', 'o').replace('1', 'l')
                val spoofed = brandTerms.firstOrNull { brand ->
                    brand.length >= 4 && leetSuspicion.contains(brand) && !rawHost.contains(brand)
                }
                if (spoofed != null) {
                    indicators.add("Digit-for-letter lookalike substitution in domain")
                    explanations.add("Replacing letters with digits (such as '0' for 'o' or '1' for 'l') is a classic lookalike technique mimicking '$spoofed'.")
                    score += 26
                }
            }
        }

        val combinedPathQuery = "$rawPath?$rawQuery".lowercase()
        val percentEncodedMatches = Regex("""%[0-9a-f]{2}""").findAll(rawUrl).count()
        if (percentEncodedMatches >= 4) {
            indicators.add("Heavy URL percent-encoding")
            explanations.add("Excessive encoded characters can be used to obscure the true path, target, or suspicious parameters.")
            score += 14
        }

        if (rawUrl.length > 140) {
            indicators.add("Unusually long URL")
            explanations.add("Very long URLs can hide the destination or embed tracking and credential-harvesting parameters.")
            score += 8
        }

        if (combinedPathQuery.endsWith(".apk") || combinedPathQuery.contains(".apk?")) {
            indicators.add("Direct Android app package (.apk) reference")
            explanations.add("Unexpected messages linking directly to .apk files carry a high risk of malicious software installation.")
            score += 28
        }

        val matchedKeywordCount = suspiciousUrlKeywords.count { combinedPathQuery.contains(it) }
        if (matchedKeywordCount >= 2 && score > 0) {
            indicators.add("Action-focused path terms (login, verify, KYC, reward, etc.)")
            explanations.add("Combining credential or reward terms with unusual domain traits strongly resembles phishing URLs.")
            score += 10
        }

        return UrlFinding(
            rawUrl = rawUrl,
            host = rawHost,
            scheme = scheme,
            indicators = indicators,
            explanations = explanations,
            riskScore = score.coerceIn(0, 100)
        )
    }

    private fun trimTrailingPunctuation(url: String): String {
        return url.trimEnd('.', ',', ';', ':', ')', ']', '!', '?')
    }

    private fun extractFallbackHost(url: String): String {
        return url.substringAfter("://", url)
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringAfter("@")
            .substringBefore(":")
            .lowercase()
    }

    private fun hasMixedScriptOrHomoglyph(host: String): Boolean {
        val hasNonAscii = host.any { it.code > 127 }
        if (hasNonAscii) return true
        // Look for suspicious double-char substitutions like "rn" standing in for "m" in known brands
        val brandHomoglyphs = listOf("arnazon", "paypa1", "rnicrosoft", "g00gle", "app1e", "f1ipkart", "netf1ix")
        return brandHomoglyphs.any { host.contains(it) }
    }
}
