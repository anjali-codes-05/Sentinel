package com.alexa.sentinel.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val redactedText: String,
    val score: Int,
    val riskLevel: String,
    val category: String,
    val evidenceJson: String,
    val urlFindingsJson: String,
    val matchedPhrasesJson: String,
    val matchedSpansJson: String,
    val reasonsJson: String,
    val recommendationsJson: String,
    val timestampMillis: Long
)
