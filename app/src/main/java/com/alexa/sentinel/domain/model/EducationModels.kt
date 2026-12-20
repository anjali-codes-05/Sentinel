package com.alexa.sentinel.domain.model

data class SafetyGuide(
    val id: String,
    val title: String,
    val subtitle: String,
    val summary: String,
    val warningSigns: List<String>,
    val defensiveActions: List<String>,
    val checklist: List<String>,
    val tags: List<String>
)

data class QuizQuestion(
    val id: String,
    val scenario: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)
