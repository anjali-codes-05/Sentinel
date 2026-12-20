package com.alexa.sentinel.domain.engine

/**
 * Redacts likely sensitive personal or financial identifiers before text is persisted
 * locally or exported into a sanitised analysis summary.
 */
object SensitiveDataRedactor {

    private val labeledOtpRegex = Regex(
        pattern = """(?i)\b(otp|one[- ]time[- ]password|verification\s+code|security\s+code|login\s+code|passcode|mpin|upi\s*pin|pin)\b(\s*(?:is|:|=|-|\s)\s*)(\d{4,8})\b"""
    )

    private val trailingOtpRegex = Regex(
        pattern = """(?i)\b(\d{4,8})\b(\s+(?:is\s+your|is\s+the)\s+(?:otp|verification\s+code|one[- ]time[- ]password|pin|mpin|code)\b)"""
    )

    private val cvvRegex = Regex(
        pattern = """(?i)\b(cvv|cvc|cid|security\s+digits?)\b(\s*(?:is|:|=|-|\s)\s*)(\d{3,4})\b"""
    )

    private val passwordRegex = Regex(
        pattern = """(?i)\b(password|passwd|pwd)\b(\s*(?:is|:|=)\s*)([^\s,;]{3,40})"""
    )

    private val labeledAccountRegex = Regex(
        pattern = """(?i)\b(a/c|acct|account|acc|ref|reference|policy|card)\s*(?:no\.?|number|#)?(\s*(?:is|:|=|-|\s)\s*)([Xx*]{0,12}\d[\d\s-]{4,18}\d)\b"""
    )

    // 13-19 digit card-like sequences (with optional spaces or hyphens)
    private val cardNumberRegex = Regex(
        pattern = """\b(?:\d[ -]?){13,19}\b"""
    )

    // Aadhaar-like 12-digit identifier grouped as 4-4-4 or continuous 12 digits
    private val aadhaarLikeRegex = Regex(
        pattern = """\b[2-9]\d{3}[\s-]?\d{4}[\s-]?\d{4}\b"""
    )

    // Indian PAN-like identifier
    private val panLikeRegex = Regex(
        pattern = """\b[A-Z]{5}\d{4}[A-Z]\b"""
    )

    // UPI IDs (handle@bank)
    private val upiIdRegex = Regex(
        pattern = """(?i)\b[a-z0-9._-]{2,40}@(okaxis|okhdfcbank|okicici|oksbi|ybl|ibl|axl|paytm|apl|upi|fbl|kotak|sbi|hdfc|icici|barodampay|jio|airtel)\b"""
    )

    // Standalone long digit sequences (9-18 digits) resembling bank account numbers
    private val longAccountDigitsRegex = Regex(
        pattern = """(?<!\d)\d{9,18}(?!\d)"""
    )

    // Email addresses
    private val emailRegex = Regex(
        pattern = """(?i)\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b"""
    )

    fun redact(input: String): String {
        if (input.isBlank()) return input
        var text = input

        text = passwordRegex.replace(text) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED_PASSWORD]"
        }
        text = cvvRegex.replace(text) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED_CVV]"
        }
        text = labeledOtpRegex.replace(text) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED_CODE]"
        }
        text = trailingOtpRegex.replace(text) { match ->
            "[REDACTED_CODE]${match.groupValues[2]}"
        }
        text = cardNumberRegex.replace(text) { match ->
            val digitsOnly = match.value.filter { it.isDigit() }
            if (digitsOnly.length in 13..19) {
                "[REDACTED_CARD_${digitsOnly.takeLast(4)}]"
            } else {
                match.value
            }
        }
        text = aadhaarLikeRegex.replace(text) { "[REDACTED_ID]" }
        text = panLikeRegex.replace(text) { "[REDACTED_TAX_ID]" }
        text = labeledAccountRegex.replace(text) { match ->
            val digits = match.groupValues[3].filter { it.isDigit() }
            val suffix = if (digits.length >= 4) "_${digits.takeLast(4)}" else ""
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED_ACCOUNT$suffix]"
        }
        text = upiIdRegex.replace(text) { "[REDACTED_UPI_ID]" }
        text = emailRegex.replace(text) { "[REDACTED_EMAIL]" }
        text = longAccountDigitsRegex.replace(text) { match ->
            val digits = match.value
            "[REDACTED_NUMBER_${digits.takeLast(3)}]"
        }

        return text
    }
}
