package com.alexa.sentinel.data.repository

import com.alexa.sentinel.data.local.JsonCodec
import com.alexa.sentinel.data.local.ScanHistoryDao
import com.alexa.sentinel.data.local.ScanHistoryEntity
import com.alexa.sentinel.domain.engine.SensitiveDataRedactor
import com.alexa.sentinel.domain.model.MatchedSpan
import com.alexa.sentinel.domain.model.MessageAnalysisResult
import com.alexa.sentinel.domain.model.RiskLevel
import com.alexa.sentinel.domain.model.ScamCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ScanHistoryRepository(private val dao: ScanHistoryDao) {

    fun observeAll(): Flow<List<MessageAnalysisResult>> {
        return dao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    fun observeRecent(limit: Int = 5): Flow<List<MessageAnalysisResult>> {
        return dao.observeRecent(limit).map { entities -> entities.map { it.toDomain() } }
    }

    suspend fun getById(id: Long): MessageAnalysisResult? {
        return dao.getById(id)?.toDomain()
    }

    suspend fun save(result: MessageAnalysisResult): Long {
        val safeRedacted = SensitiveDataRedactor.redact(result.redactedText.ifBlank { result.originalText })
        val safeSpans = remapSpansForText(safeRedacted, result.matchedSpans)

        val entity = ScanHistoryEntity(
            id = if (result.id > 0L) result.id else 0L,
            redactedText = safeRedacted,
            score = result.score.coerceIn(0, 100),
            riskLevel = result.riskLevel.name,
            category = result.category.name,
            evidenceJson = JsonCodec.encodeEvidence(result.evidence),
            urlFindingsJson = JsonCodec.encodeUrlFindings(result.urlFindings),
            matchedPhrasesJson = JsonCodec.encodeStrings(result.matchedPhrases),
            matchedSpansJson = JsonCodec.encodeSpans(safeSpans),
            reasonsJson = JsonCodec.encodeStrings(result.reasons),
            recommendationsJson = JsonCodec.encodeStrings(result.recommendations),
            timestampMillis = result.timestampMillis
        )
        return dao.insert(entity)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun deleteByIds(ids: List<Long>) {
        if (ids.isNotEmpty()) dao.deleteByIds(ids)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }

    private fun remapSpansForText(text: String, spans: List<MatchedSpan>): List<MatchedSpan> {
        val mapped = mutableListOf<MatchedSpan>()
        for (span in spans) {
            if (span.phrase.isBlank()) continue
            val idx = text.indexOf(span.phrase, ignoreCase = true)
            if (idx >= 0 && idx + span.phrase.length <= text.length) {
                mapped.add(
                    MatchedSpan(
                        start = idx,
                        end = idx + span.phrase.length,
                        phrase = span.phrase,
                        severity = span.severity
                    )
                )
            }
        }
        return mapped
            .sortedBy { it.start }
            .fold(mutableListOf()) { acc, next ->
                val last = acc.lastOrNull()
                if (last == null || next.start >= last.end) acc.add(next)
                acc
            }
    }

    private fun ScanHistoryEntity.toDomain(): MessageAnalysisResult {
        return MessageAnalysisResult(
            id = id,
            originalText = redactedText,
            redactedText = redactedText,
            score = score,
            riskLevel = runCatching { RiskLevel.valueOf(riskLevel) }.getOrDefault(RiskLevel.LOW),
            category = runCatching { ScamCategory.valueOf(category) }.getOrDefault(ScamCategory.NONE),
            evidence = JsonCodec.decodeEvidence(evidenceJson),
            urlFindings = JsonCodec.decodeUrlFindings(urlFindingsJson),
            matchedPhrases = JsonCodec.decodeStrings(matchedPhrasesJson),
            matchedSpans = JsonCodec.decodeSpans(matchedSpansJson),
            reasons = JsonCodec.decodeStrings(reasonsJson),
            recommendations = JsonCodec.decodeStrings(recommendationsJson),
            timestampMillis = timestampMillis,
            isSaved = true
        )
    }
}
