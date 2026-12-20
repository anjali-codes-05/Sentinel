package com.alexa.sentinel.domain.model

enum class RiskLevel(val label: String, val summary: String) {
    LOW(
        label = "Low Risk",
        summary = "Few or no notable scam indicators were found. This does not guarantee safety."
    ),
    MODERATE(
        label = "Moderate Risk",
        summary = "Some cautionary patterns were detected. Verify independently before acting."
    ),
    HIGH(
        label = "High Risk",
        summary = "Multiple suspicious indicators were detected. Exercise strong caution."
    ),
    VERY_HIGH(
        label = "Very High Risk",
        summary = "Strong combined indicators of potential fraud were detected. Do not respond or click links."
    );

    companion object {
        fun fromScore(score: Int): RiskLevel = when {
            score >= 70 -> VERY_HIGH
            score >= 45 -> HIGH
            score >= 22 -> MODERATE
            else -> LOW
        }
    }
}

enum class ScamCategory(val displayName: String) {
    NONE("No Specific Pattern"),
    PHISHING("Phishing & Credential Theft"),
    CREDENTIAL_OTP("OTP / Sensitive Info Request"),
    PAYMENT_UPI("Payment & UPI Fraud"),
    IMPERSONATION("Identity Impersonation"),
    ACCOUNT_SUSPENSION("Account Suspension Lure"),
    THREAT_EXTORTION("Coercion & Threats"),
    REWARD_LOTTERY("Unrealistic Reward / Lottery"),
    JOB_SCAM("Fake Job / Task Offer"),
    DELIVERY_SCAM("Unexpected Delivery Scam"),
    REFUND_SCAM("Refund / Cashback Lure"),
    MALWARE_APP("Unknown App Install Request"),
    SUSPICIOUS_LINK("Suspicious Link Pattern")
}

enum class IndicatorSeverity(val label: String) {
    LOW("Notice"),
    MEDIUM("Caution"),
    HIGH("Warning")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class EvidenceItem(
    val id: String,
    val title: String,
    val description: String,
    val matchedText: String,
    val weight: Int,
    val severity: IndicatorSeverity,
    val category: ScamCategory
)

data class UrlFinding(
    val rawUrl: String,
    val host: String,
    val scheme: String,
    val indicators: List<String>,
    val explanations: List<String>,
    val riskScore: Int
)

data class MatchedSpan(
    val start: Int,
    val end: Int,
    val phrase: String,
    val severity: IndicatorSeverity
)

data class MessageAnalysisResult(
    val id: Long = 0L,
    val originalText: String,
    val redactedText: String,
    val score: Int,
    val riskLevel: RiskLevel,
    val category: ScamCategory,
    val evidence: List<EvidenceItem>,
    val urlFindings: List<UrlFinding>,
    val matchedPhrases: List<String>,
    val matchedSpans: List<MatchedSpan>,
    val reasons: List<String>,
    val recommendations: List<String>,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSaved: Boolean = false
) {
    fun toSanitizedSummary(): String = buildString {
        appendLine("Sentinel Heuristic Analysis Summary")
        appendLine("-----------------------------------")
        appendLine("Relative Risk Score: $score/100 (${riskLevel.label})")
        appendLine("Detected Category: ${category.displayName}")
        appendLine("Note: This is an offline heuristic indicator, not a verified probability.")
        if (reasons.isNotEmpty()) {
            appendLine()
            appendLine("Key Indicators:")
            reasons.forEach { appendLine("- $it") }
        }
        if (urlFindings.isNotEmpty()) {
            appendLine()
            appendLine("Passively Inspected Links:")
            urlFindings.forEach { finding ->
                appendLine("- Host: ${finding.host.ifBlank { finding.rawUrl }} (${finding.scheme.uppercase()})")
                finding.indicators.forEach { appendLine("  * $it") }
            }
        }
        if (recommendations.isNotEmpty()) {
            appendLine()
            appendLine("Recommended Protective Actions:")
            recommendations.forEach { appendLine("- $it") }
        }
        appendLine()
        appendLine("Redacted Excerpt:")
        append(redactedText.take(240))
    }
}

data class AnalysisStats(
    val totalScans: Int = 0,
    val elevatedRiskCount: Int = 0,
    val averageScore: Int = 0
)

enum class HistorySortOption(val label: String) {
    DATE_DESC("Newest first"),
    DATE_ASC("Oldest first"),
    RISK_DESC("Highest risk"),
    RISK_ASC("Lowest risk"),
    CATEGORY("Category")
}
