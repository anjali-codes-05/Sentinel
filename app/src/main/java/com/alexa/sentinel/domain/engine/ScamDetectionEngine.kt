package com.alexa.sentinel.domain.engine

import com.alexa.sentinel.domain.model.EvidenceItem
import com.alexa.sentinel.domain.model.IndicatorSeverity
import com.alexa.sentinel.domain.model.MatchedSpan
import com.alexa.sentinel.domain.model.MessageAnalysisResult
import com.alexa.sentinel.domain.model.RiskLevel
import com.alexa.sentinel.domain.model.ScamCategory
import com.alexa.sentinel.domain.model.UrlFinding
import kotlin.math.min

/**
 * Offline, explainable NLP-based heuristic detection engine for English and common Hinglish text.
 *
 * Uses text normalisation, tokenisation, weighted phrase/regex rules, contextual amplification,
 * benign-context dampening, and evidence aggregation.
 *
 * All scores represent relative heuristic indicators (0-100), not verified probabilities.
 */
class ScamDetectionEngine {

    private data class HeuristicRule(
        val id: String,
        val title: String,
        val description: String,
        val pattern: Regex,
        val weight: Int,
        val severity: IndicatorSeverity,
        val category: ScamCategory
    )

    private val rules: List<HeuristicRule> = listOf(
        // Artificial urgency & pressure (English + Hinglish)
        HeuristicRule(
            id = "urgency_en",
            title = "Artificial urgency and time pressure",
            description = "Messages that push immediate action aim to rush you before you can verify the claim independently.",
            pattern = Regex("""(?i)\b(act now|urgent(?:ly)?|immediate(?:ly)?|within\s+\d+\s*(?:min|mins|minute|minutes|hour|hours|hr|hrs)|last chance|final (?:warning|notice|reminder)|expires?\s+(?:today|tonight|soon)|today only|right now|time is running out|do not delay)\b"""),
            weight = 14,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.PHISHING
        ),
        HeuristicRule(
            id = "urgency_hi",
            title = "Urgency cue (Hinglish)",
            description = "The message uses pressing Hinglish phrasing to discourage pausing and verifying.",
            pattern = Regex("""(?i)\b(turant|abhi\s+ke\s+abhi|jaldi\s+(?:karo|karen|karein|bhejo|verify|update)|aakhri\s+(?:mauka|warning)|warna\s+(?:block|band|suspend)|nahi\s+to(?:h)?\s+(?:block|band|suspend))\b"""),
            weight = 15,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.PHISHING
        ),

        // Requests for OTP, passwords, PIN, CVV, KYC sensitive data
        HeuristicRule(
            id = "otp_request_en",
            title = "Request for OTP or verification code",
            description = "Legitimate banks, apps, and support teams do not ask you to share one-time passwords or verification codes.",
            pattern = Regex("""(?i)(?<!never\s)(?<!not\s)(?<!n't\s)\b(share|send|tell|give|forward|provide|enter|verify|confirm)\b.{0,28}\b(otp|one[- ]time[- ]password|verification code|security code|login code|6[- ]digit code|4[- ]digit code|mpin|upi\s*pin|atm\s*pin|pin|cvv|cvc|password|passcode)\b"""),
            weight = 32,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.CREDENTIAL_OTP
        ),
        HeuristicRule(
            id = "otp_request_hi",
            title = "OTP / PIN share request (Hinglish)",
            description = "Asking for an OTP, PIN, or password in Hinglish is a strong indicator of account takeover fraud.",
            pattern = Regex("""(?i)\b(otp|pin|mpin|upi\s*pin|cvv|password)\b.{0,24}\b(bhejo|bhej\s*do|batao|bata\s*do|share\s*karo|send\s*karo|dedo|de\s*do|daalo|dalo|enter\s*karo)\b"""),
            weight = 32,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.CREDENTIAL_OTP
        ),
        HeuristicRule(
            id = "sensitive_info_request",
            title = "Request for sensitive personal or banking details",
            description = "Soliciting card numbers, Aadhaar/PAN details, or netbanking credentials via message is unsafe.",
            pattern = Regex("""(?i)\b(share|send|update|submit|confirm|verify)\b.{0,28}\b(card\s*number|debit\s*card|credit\s*card|bank\s*details|account\s*details|aadhaa?r|pan\s*card|net\s*banking|kyc\s*details)\b"""),
            weight = 26,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.CREDENTIAL_OTP
        ),
        HeuristicRule(
            id = "kyc_update_hi",
            title = "KYC / document update pressure (Hinglish)",
            description = "Scammers frequently claim KYC has expired to steal personal documents or trick users into phishing links.",
            pattern = Regex("""(?i)\b(kyc\s+(?:update|verify|expire|pending|band|block)|pan\s+(?:update|link|block|expire)|aadhaa?r\s+(?:update|verify|link))\b"""),
            weight = 22,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.PHISHING
        ),

        // Payment & UPI fraud
        HeuristicRule(
            id = "upi_collect_fraud",
            title = "Suspicious UPI or collect-request instruction",
            description = "You never need to enter your UPI PIN or approve a collect request to receive money or a refund.",
            pattern = Regex("""(?i)\b(enter\s+(?:your\s+)?upi\s*pin|approve\s+(?:the\s+)?(?:collect|payment)\s*request|scan\s+(?:this\s+|the\s+)?qr\s*(?:code)?\s*(?:to\s+)?(?:receive|get|claim|refund)|upi\s*pin\s+to\s+(?:receive|get|claim|refund)|send\s+rs\.?\s*\d{1,5}\s*(?:for|as)\s*(?:verification|refund|processing|registration|delivery))\b"""),
            weight = 34,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.PAYMENT_UPI
        ),
        HeuristicRule(
            id = "payment_fee_request",
            title = "Upfront fee or transfer request",
            description = "Unexpected requests for processing fees, gift cards, crypto, or advance payments are common fraud patterns.",
            pattern = Regex("""(?i)\b(processing fee|registration fee|security deposit|verification fee|customs fee|clearance fee|gift card|crypto(?:currency)?|bitcoin|usdt|transfer immediately|pay now to avoid|paise\s+(?:bhejo|transfer\s*karo|daal\s*do)|payment\s+bhejo)\b"""),
            weight = 24,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.PAYMENT_UPI
        ),

        // Impersonation
        HeuristicRule(
            id = "authority_impersonation",
            title = "Authority or organisation impersonation cue",
            description = "Fraudsters often claim to represent banks, police, customs, courier firms, or government departments to establish false trust.",
            pattern = Regex("""(?i)\b(cyber\s*crime|police\s*department|income\s*tax\s*department|customs\s*(?:officer|department)|reserve\s*bank|rbi\s*notice|bank\s*(?:manager|official|team|security)|electricity\s*(?:board|department|office)|telecom\s*(?:department|authority)|trai\s*notice|court\s*(?:notice|summons)|digital\s*arrest)\b"""),
            weight = 20,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.IMPERSONATION
        ),
        HeuristicRule(
            id = "friend_relative_impersonation",
            title = "Potential contact impersonation",
            description = "Claiming to message from a new number while asking for help or money is a common impersonation tactic.",
            pattern = Regex("""(?i)\b(new\s+number|lost\s+my\s+phone|my\s+old\s+phone\s+broke|mera\s+naya\s+number|save\s+my\s+new\s+number|send\s+money\s+urgently|emergency\s+paise)\b"""),
            weight = 20,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.IMPERSONATION
        ),

        // Account suspension claims
        HeuristicRule(
            id = "account_suspension_en",
            title = "Account suspension or blockage claim",
            description = "Threatening that an account, card, or SIM will be suspended is designed to trigger panic clicks.",
            pattern = Regex("""(?i)\b(account\s+(?:has\s+been\s+|will\s+be\s+|is\s+)?(?:suspended|blocked|locked|frozen|deactivated|closed|restricted)|card\s+(?:has\s+been\s+|will\s+be\s+)?(?:blocked|suspended|deactivated)|sim\s+(?:card\s+)?(?:will\s+be\s+)?(?:blocked|deactivated|suspended)|electricity\s+(?:will\s+be\s+)?(?:disconnected|cut))\b"""),
            weight = 24,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.ACCOUNT_SUSPENSION
        ),
        HeuristicRule(
            id = "account_suspension_hi",
            title = "Account blockage claim (Hinglish)",
            description = "Warning that an account, SIM, or service will be cut off unless you act immediately is a classic lure.",
            pattern = Regex("""(?i)\b(aapka\s+(?:account|khata|sim|card|bijli|number).{0,25}(?:block|band|suspend|cut|deactivate)|khata\s+band|bijli\s+(?:kat|cut)\s+jayegi|connection\s+kat\s+jayega)\b"""),
            weight = 24,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.ACCOUNT_SUSPENSION
        ),

        // Threatening language / coercion
        HeuristicRule(
            id = "threat_coercion",
            title = "Threatening or coercive language",
            description = "Using threats of arrest, legal action, fines, or public exposure pressures victims into complying.",
            pattern = Regex("""(?i)\b(arrest\s+warrant|legal\s+action|fir\s+(?:registered|filed)|jail|lawsuit|seize\s+your\s+account|penalty\s+of\s+rs|leak\s+your\s+(?:photos|videos|data)|warrant\s+issued|permanent(?:ly)?\s+ban(?:ned)?|giraftari|kanooni\s+karwai)\b"""),
            weight = 26,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.THREAT_EXTORTION
        ),

        // Unrealistic rewards / lottery
        HeuristicRule(
            id = "reward_lottery_en",
            title = "Unrealistic prize or reward claim",
            description = "Unexpected lottery wins, cash prizes, or free high-value rewards are frequently used to lure victims.",
            pattern = Regex("""(?i)\b(congratulations.{0,25}(?:won|winner|selected|prize|reward|lottery)|you\s+have\s+won|lucky\s+(?:draw|winner)|jackpot|claim\s+(?:your\s+)?(?:prize|reward|cashback|bonus|gift)|free\s+(?:iphone|laptop|voucher|gift)|100%\s+guaranteed\s+(?:profit|return|income))\b"""),
            weight = 22,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.REWARD_LOTTERY
        ),
        HeuristicRule(
            id = "reward_lottery_hi",
            title = "Prize or cashback lure (Hinglish)",
            description = "Claims of winning a lottery, inaam, or guaranteed cashback should always be treated with skepticism.",
            pattern = Regex("""(?i)\b(aap\s+jeet\s+gaye|inaam|lucky\s+winner|bada\s+offer|double\s+money|paise\s+double|ghar\s+baithe\s+kamao|free\s+mein\s+milega)\b"""),
            weight = 22,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.REWARD_LOTTERY
        ),

        // Fake job / task offers
        HeuristicRule(
            id = "job_scam",
            title = "Unusual job or task-based income offer",
            description = "Unsolicited offers promising high daily pay for simple online tasks often escalate into advance-fee scams.",
            pattern = Regex("""(?i)\b(part[- ]time\s+job|work\s+from\s+home.{0,25}(?:earn|rs\.?|inr|daily|per\s+day)|earn\s+(?:rs\.?|inr|₹|\$)\s*\d[\d,]*\s*(?:per\s+day|daily|weekly|hourly)|like\s+(?:and\s+)?subscribe.{0,20}(?:earn|paid)|telegram\s+(?:task|job|group)|no\s+experience\s+required.{0,20}(?:earn|salary)|hiring\s+urgently.{0,20}whatsapp|daily\s+payout)\b"""),
            weight = 24,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.JOB_SCAM
        ),

        // Delivery scams
        HeuristicRule(
            id = "delivery_scam",
            title = "Unexpected delivery or customs alert",
            description = "Scammers send fake parcel or address-failure notices with links to harvest card details or small fees.",
            pattern = Regex("""(?i)\b(parcel\s+(?:held|stuck|on\s+hold|returned|failed|cannot\s+be\s+delivered)|package\s+(?:held|delayed|on\s+hold|undeliverable)|update\s+(?:your\s+)?delivery\s+address|delivery\s+attempt\s+failed|redelivery\s+fee|incomplete\s+address|customs\s+clearance\s+required)\b"""),
            weight = 20,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.DELIVERY_SCAM
        ),

        // Refund / cashback lures
        HeuristicRule(
            id = "refund_scam",
            title = "Unexpected refund or cashback claim",
            description = "Unexpected refund messages often redirect to phishing pages or ask you to approve payment requests.",
            pattern = Regex("""(?i)\b(refund\s+(?:of|amount|approved|pending|failed|initiated)|claim\s+(?:your\s+)?refund|tax\s+refund|cashback\s+(?:of|credited|pending|claim)|excess\s+payment\s+refund|wrongly\s+credited)\b"""),
            weight = 18,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.REFUND_SCAM
        ),

        // Requests to install unknown apps or remote access tools
        HeuristicRule(
            id = "malware_apk_install",
            title = "Request to install an unknown app or APK",
            description = "Installing apps outside official stores or granting remote access allows attackers to view screens and steal credentials.",
            pattern = Regex("""(?i)\b(download\s+(?:the\s+|this\s+)?\.?apk|install\s+(?:the\s+|this\s+)?(?:app|apk|application|file)|sideload|enable\s+unknown\s+sources|anydesk|teamviewer|quicksupport|rustdesk|screen\s*share(?:ing)?\s+(?:to|for)\s+(?:support|verify|refund|kyc)|remote\s+access\s+app)\b"""),
            weight = 34,
            severity = IndicatorSeverity.HIGH,
            category = ScamCategory.MALWARE_APP
        ),

        // Secrecy / isolation cues
        HeuristicRule(
            id = "secrecy_cue",
            title = "Secrecy or isolation instruction",
            description = "Asking you not to tell family, colleagues, or bank staff is a classic social engineering tactic.",
            pattern = Regex("""(?i)\b(do\s+not\s+tell\s+anyone|don't\s+tell\s+anyone|keep\s+(?:this|it)\s+confidential|do\s+not\s+disconnect\s+the\s+call|stay\s+on\s+the\s+call|kisi\s+ko\s+mat\s+batana|kisi\s+se\s+share\s+mat\s+karna)\b"""),
            weight = 18,
            severity = IndicatorSeverity.MEDIUM,
            category = ScamCategory.THREAT_EXTORTION
        ),

        // Generic call-to-action link click
        HeuristicRule(
            id = "click_link_cta",
            title = "Pressure to click an embedded link",
            description = "Urgent calls to tap a link inside an unexpected message should be avoided in favour of official apps or websites.",
            pattern = Regex("""(?i)\b(click\s+(?:the\s+|this\s+)?link|tap\s+(?:the\s+|this\s+)?link|open\s+(?:the\s+|this\s+)?link|link\s+par\s+click\s+karo|is\s+link\s+pe\s+click|visit\s+immediately|click\s+here\s+to\s+(?:verify|claim|update|unlock|avoid))\b"""),
            weight = 14,
            severity = IndicatorSeverity.LOW,
            category = ScamCategory.PHISHING
        )
    )

    // Phrases that often appear in legitimate transactional/educational alerts and dampen false positives
    private val benignContextPatterns = listOf(
        Regex("""(?i)\b(do\s+not\s+share\s+(?:this\s+|your\s+)?otp|never\s+share\s+(?:your\s+)?(?:otp|pin|password|cvv)|if\s+you\s+did\s+not\s+request\s+this,?\s*(?:please\s+)?ignore)\b"""),
        Regex("""(?i)\b(otp\s+is\s+valid\s+for\s+\d+\s*(?:min|minutes|sec|seconds)|for\s+your\s+security,?\s+do\s+not\s+share)\b"""),
        Regex("""(?i)\b(thank\s+you\s+for\s+(?:your\s+)?(?:order|purchase|payment)|meeting\s+at|see\s+you\s+(?:tomorrow|soon|later)|happy\s+birthday)\b""")
    )

    fun analyze(rawInput: String): MessageAnalysisResult {
        val safeInput = rawInput.trim().take(MAX_INPUT_LENGTH)
        val redacted = SensitiveDataRedactor.redact(safeInput)

        if (safeInput.isBlank()) {
            return MessageAnalysisResult(
                originalText = "",
                redactedText = "",
                score = 0,
                riskLevel = RiskLevel.LOW,
                category = ScamCategory.NONE,
                evidence = emptyList(),
                urlFindings = emptyList(),
                matchedPhrases = emptyList(),
                matchedSpans = emptyList(),
                reasons = emptyList(),
                recommendations = defaultRecommendations(RiskLevel.LOW, ScamCategory.NONE, emptyList())
            )
        }

        val normalizedText = normalizeText(safeInput)
        val tokens = tokenize(normalizedText)

        val evidenceList = mutableListOf<EvidenceItem>()
        val matchedSpans = mutableListOf<MatchedSpan>()
        val categoryScores = mutableMapOf<ScamCategory, Int>()

        for (rule in rules) {
            val matches = rule.pattern.findAll(safeInput).toList()
            if (matches.isNotEmpty()) {
                val firstMatch = matches.first()
                // Avoid giving huge weight for repeating the same phrase many times
                val bonus = if (matches.size > 1) min(6, (matches.size - 1) * 3) else 0
                val effectiveWeight = rule.weight + bonus

                evidenceList.add(
                    EvidenceItem(
                        id = rule.id,
                        title = rule.title,
                        description = rule.description,
                        matchedText = firstMatch.value.trim(),
                        weight = effectiveWeight,
                        severity = rule.severity,
                        category = rule.category
                    )
                )

                categoryScores[rule.category] = (categoryScores[rule.category] ?: 0) + effectiveWeight

                matches.take(4).forEach { match ->
                    matchedSpans.add(
                        MatchedSpan(
                            start = match.range.first,
                            end = match.range.last + 1,
                            phrase = match.value,
                            severity = rule.severity
                        )
                    )
                }
            }
        }

        // Passive URL inspection
        val urlFindings = PassiveUrlAnalyzer.analyzeAll(safeInput)
        var urlContribution = 0
        urlFindings.forEachIndexed { index, finding ->
            val urlSeverity = when {
                finding.riskScore >= 40 -> IndicatorSeverity.HIGH
                finding.riskScore >= 18 -> IndicatorSeverity.MEDIUM
                else -> IndicatorSeverity.LOW
            }
            if (finding.indicators.isNotEmpty()) {
                val urlWeight = (finding.riskScore * 0.65f).toInt().coerceIn(8, 34)
                urlContribution += urlWeight
                evidenceList.add(
                    EvidenceItem(
                        id = "url_finding_$index",
                        title = "Suspicious link pattern: ${finding.host.ifBlank { finding.rawUrl.take(32) }}",
                        description = finding.explanations.firstOrNull()
                            ?: "This link contains structural traits worth verifying independently.",
                        matchedText = finding.rawUrl,
                        weight = urlWeight,
                        severity = urlSeverity,
                        category = ScamCategory.SUSPICIOUS_LINK
                    )
                )
                categoryScores[ScamCategory.SUSPICIOUS_LINK] =
                    (categoryScores[ScamCategory.SUSPICIOUS_LINK] ?: 0) + urlWeight

                val startIdx = safeInput.indexOf(finding.rawUrl)
                if (startIdx >= 0) {
                    matchedSpans.add(
                        MatchedSpan(
                            start = startIdx,
                            end = startIdx + finding.rawUrl.length,
                            phrase = finding.rawUrl,
                            severity = urlSeverity
                        )
                    )
                }
            }
        }

        // Contextual combination bonuses (only when multiple distinct signals align)
        val hasUrgency = evidenceList.any { it.id.startsWith("urgency_") }
        val hasUrl = urlFindings.isNotEmpty()
        val hasRiskyUrl = urlFindings.any { it.riskScore >= 18 }
        val hasSuspension = evidenceList.any { it.category == ScamCategory.ACCOUNT_SUSPENSION }
        val hasCredentialAsk = evidenceList.any { it.category == ScamCategory.CREDENTIAL_OTP }
        val hasPaymentAsk = evidenceList.any { it.category == ScamCategory.PAYMENT_UPI }
        val hasRewardOrJob = evidenceList.any {
            it.category == ScamCategory.REWARD_LOTTERY || it.category == ScamCategory.JOB_SCAM
        }
        val hasImpersonation = evidenceList.any { it.category == ScamCategory.IMPERSONATION }
        val hasThreat = evidenceList.any { it.category == ScamCategory.THREAT_EXTORTION }

        var rawScore = evidenceList.sumOf { it.weight }
        var contextBonus = 0

        if (hasUrgency && hasRiskyUrl) contextBonus += 12
        if (hasSuspension && (hasUrl || hasCredentialAsk)) contextBonus += 14
        if (hasImpersonation && (hasThreat || hasPaymentAsk || hasCredentialAsk)) contextBonus += 12
        if (hasRewardOrJob && (hasPaymentAsk || hasUrl)) contextBonus += 12
        if (hasCredentialAsk && hasUrgency) contextBonus += 10

        rawScore += contextBonus

        // Guard against classifying a message as risky solely due to one minor keyword
        val highSeverityCount = evidenceList.count { it.severity == IndicatorSeverity.HIGH }
        if (evidenceList.size == 1 && highSeverityCount == 0 && !hasRiskyUrl) {
            rawScore = min(rawScore, 19)
        }

        // Benign-context dampening (e.g., genuine bank OTP alert saying "Never share this OTP")
        val benignMatches = benignContextPatterns.count { it.containsMatchIn(safeInput) }
        if (benignMatches > 0 && !hasRiskyUrl && !hasPaymentAsk && !hasThreat) {
            val isExplicitOtpAsk = evidenceList.any {
                it.id == "otp_request_en" || it.id == "otp_request_hi"
            }
            if (!isExplicitOtpAsk) {
                rawScore = (rawScore - (benignMatches * 14)).coerceAtLeast(0)
            }
        }

        // Very short conversational texts without links or credential asks stay low
        if (tokens.size <= 3 && !hasUrl && !hasCredentialAsk && !hasPaymentAsk) {
            rawScore = min(rawScore, 15)
        }

        val finalScore = rawScore.coerceIn(0, 100)
        val riskLevel = RiskLevel.fromScore(finalScore)

        val primaryCategory = if (finalScore < 15 || categoryScores.isEmpty()) {
            ScamCategory.NONE
        } else {
            categoryScores.entries
                .sortedWith(
                    compareByDescending<Map.Entry<ScamCategory, Int>> {
                        if (it.key == ScamCategory.SUSPICIOUS_LINK && categoryScores.size > 1) it.value - 5 else it.value
                    }
                )
                .first()
                .key
        }

        val sortedEvidence = evidenceList.sortedByDescending { it.weight }
        val dedupedSpans = mergeNonOverlappingSpans(matchedSpans)
        val matchedPhrases = sortedEvidence.map { it.matchedText }.distinct().take(10)
        val reasons = buildReasons(sortedEvidence, contextBonus, benignMatches, urlFindings)
        val recommendations = defaultRecommendations(riskLevel, primaryCategory, urlFindings)

        return MessageAnalysisResult(
            originalText = safeInput,
            redactedText = redacted,
            score = finalScore,
            riskLevel = riskLevel,
            category = primaryCategory,
            evidence = sortedEvidence,
            urlFindings = urlFindings,
            matchedPhrases = matchedPhrases,
            matchedSpans = dedupedSpans,
            reasons = reasons,
            recommendations = recommendations
        )
    }

    private fun normalizeText(text: String): String {
        return text
            .lowercase()
            .replace(Regex("""[\u200B-\u200D\uFEFF]"""), "") // zero-width characters
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun tokenize(normalized: String): List<String> {
        return normalized
            .split(Regex("""[^a-z0-9@._:/-]+"""))
            .filter { it.isNotBlank() }
    }

    private fun mergeNonOverlappingSpans(spans: List<MatchedSpan>): List<MatchedSpan> {
        if (spans.isEmpty()) return emptyList()
        val sorted = spans.sortedWith(compareBy<MatchedSpan> { it.start }.thenByDescending { it.end - it.start })
        val result = mutableListOf<MatchedSpan>()
        for (span in sorted) {
            val last = result.lastOrNull()
            if (last == null || span.start >= last.end) {
                result.add(span)
            } else if (span.severity.ordinal > last.severity.ordinal && span.end > last.end) {
                result[result.lastIndex] = span
            }
        }
        return result
    }

    private fun buildReasons(
        evidence: List<EvidenceItem>,
        contextBonus: Int,
        benignMatches: Int,
        urlFindings: List<UrlFinding>
    ): List<String> {
        if (evidence.isEmpty()) {
            return listOf("No strong phrase-level or link-level scam indicators were matched by Sentinel's offline rules.")
        }
        val reasons = evidence.take(5).map { "${it.title} (\"${it.matchedText.take(48)}\")." }.toMutableList()
        if (contextBonus > 0) {
            reasons.add("Multiple independent warning signs appeared together, increasing the combined heuristic indicator.")
        }
        if (urlFindings.any { it.scheme == "https" }) {
            reasons.add("At least one link uses HTTPS; note that HTTPS encrypts traffic but does not prove legitimacy.")
        }
        if (benignMatches > 0) {
            reasons.add("Standard security disclaimer wording was noticed and reduced the score slightly when no stronger risks aligned.")
        }
        return reasons
    }

    private fun defaultRecommendations(
        level: RiskLevel,
        category: ScamCategory,
        urlFindings: List<UrlFinding>
    ): List<String> {
        val recs = mutableListOf<String>()

        when (category) {
            ScamCategory.CREDENTIAL_OTP -> {
                recs.add("Never share OTPs, PINs, CVVs, or passwords over message, call, or unfamiliar links.")
                recs.add("If you already shared a code, change your password immediately and contact your bank through its official app or back-of-card number.")
            }
            ScamCategory.PAYMENT_UPI -> {
                recs.add("Remember: you do not need to enter your UPI PIN or scan a QR code to receive money or a refund.")
                recs.add("Decline unexpected collect requests and avoid paying upfront fees to strangers.")
            }
            ScamCategory.MALWARE_APP -> {
                recs.add("Do not download or install APK files sent through messages, and avoid installing remote-access apps at a caller's request.")
            }
            ScamCategory.JOB_SCAM -> {
                recs.add("Be skeptical of unsolicited offers promising high daily pay for simple tasks or asking for deposits to unlock earnings.")
            }
            ScamCategory.DELIVERY_SCAM -> {
                recs.add("Check parcel status directly inside the official courier or shopping app instead of tapping links in unexpected alerts.")
            }
            ScamCategory.ACCOUNT_SUSPENSION -> {
                recs.add("Open the official app or type the service's website address yourself to check account status.")
            }
            ScamCategory.THREAT_EXTORTION -> {
                recs.add("Do not stay isolated on a call or make panicked payments. Pause and verify with a trusted person or local authorities.")
            }
            ScamCategory.IMPERSONATION -> {
                recs.add("Verify the sender's identity using a previously known phone number or official channel before responding.")
            }
            ScamCategory.REWARD_LOTTERY, ScamCategory.REFUND_SCAM -> {
                recs.add("Treat unexpected prizes, lotteries, and refunds cautiously—do not share personal or payment details to claim them.")
            }
            else -> Unit
        }

        if (urlFindings.isNotEmpty()) {
            recs.add("Do not tap links in suspicious messages. Inspect the hostname carefully before visiting any site manually.")
        }

        when (level) {
            RiskLevel.VERY_HIGH, RiskLevel.HIGH -> {
                recs.add("Do not reply, call back listed numbers, or forward this message without warning others.")
                recs.add("Consider blocking the sender inside your messaging app.")
            }
            RiskLevel.MODERATE -> {
                recs.add("Verify this message independently through an official website or app before taking action.")
            }
            RiskLevel.LOW -> {
                recs.add("Remain cautious—heuristic checks cannot guarantee safety or catch every social-engineering tactic.")
            }
        }

        return recs.distinct().take(5)
    }

    companion object {
        const val MAX_INPUT_LENGTH = 15_000
    }
}
