package com.alexa.sentinel.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alexa.sentinel.AppContainer
import com.alexa.sentinel.data.local.PreferencesRepository
import com.alexa.sentinel.data.ocr.OcrResult
import com.alexa.sentinel.data.ocr.OcrTextExtractor
import com.alexa.sentinel.data.repository.ScanHistoryRepository
import com.alexa.sentinel.domain.engine.ScamDetectionEngine
import com.alexa.sentinel.domain.model.AnalysisStats
import com.alexa.sentinel.domain.model.MessageAnalysisResult
import com.alexa.sentinel.domain.model.RiskLevel
import com.alexa.sentinel.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val messageInput: String = "",
    val isAnalyzing: Boolean = false,
    val isExtractingOcr: Boolean = false,
    val ocrReviewText: String? = null,
    val ocrError: String? = null,
    val inputError: String? = null,
    val activeResult: MessageAnalysisResult? = null,
    val feedbackMessage: String? = null
)

class MainViewModel(
    private val detectionEngine: ScamDetectionEngine,
    private val historyRepository: ScanHistoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val ocrTextExtractor: OcrTextExtractor
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.DARK)

    val saveHistoryEnabled: StateFlow<Boolean> = preferencesRepository.saveHistoryEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val allHistory: StateFlow<List<MessageAnalysisResult>> = historyRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentAnalyses: StateFlow<List<MessageAnalysisResult>> = allHistory
        .map { it.take(4) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<AnalysisStats> = allHistory
        .map { list ->
            if (list.isEmpty()) {
                AnalysisStats()
            } else {
                val elevated = list.count {
                    it.riskLevel == RiskLevel.HIGH || it.riskLevel == RiskLevel.VERY_HIGH
                }
                val avg = list.sumOf { it.score } / list.size
                AnalysisStats(
                    totalScans = list.size,
                    elevatedRiskCount = elevated,
                    averageScore = avg
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalysisStats())

    fun updateInput(text: String) {
        _uiState.update {
            it.copy(
                messageInput = text.take(ScamDetectionEngine.MAX_INPUT_LENGTH),
                inputError = null
            )
        }
    }

    fun clearInput() {
        _uiState.update { it.copy(messageInput = "", inputError = null) }
    }

    fun pasteText(text: String) {
        if (text.isBlank()) {
            _uiState.update { it.copy(feedbackMessage = "Clipboard does not contain text.") }
            return
        }
        _uiState.update {
            it.copy(
                messageInput = text.trim().take(ScamDetectionEngine.MAX_INPUT_LENGTH),
                inputError = null,
                feedbackMessage = "Text pasted from clipboard."
            )
        }
    }

    fun analyzeCurrentInput(onResultReady: () -> Unit) {
        val text = _uiState.value.messageInput.trim()
        if (text.isBlank()) {
            _uiState.update { it.copy(inputError = "Enter or paste a message to analyse.") }
            return
        }
        runAnalysis(text, onResultReady)
    }

    fun analyzeText(text: String, onResultReady: () -> Unit) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(feedbackMessage = "No text to analyse.") }
            return
        }
        _uiState.update { it.copy(messageInput = trimmed.take(ScamDetectionEngine.MAX_INPUT_LENGTH)) }
        runAnalysis(trimmed, onResultReady)
    }

    private fun runAnalysis(text: String, onResultReady: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, inputError = null) }
            val result = withContext(Dispatchers.Default) {
                detectionEngine.analyze(text)
            }
            val shouldAutoSave = preferencesRepository.saveHistoryEnabled.first()
            val finalResult = if (shouldAutoSave) {
                val id = withContext(Dispatchers.IO) {
                    historyRepository.save(result)
                }
                result.copy(id = id, isSaved = true)
            } else {
                result.copy(isSaved = false)
            }
            _uiState.update {
                it.copy(
                    isAnalyzing = false,
                    activeResult = finalResult
                )
            }
            onResultReady()
        }
    }

    fun openHistoryResult(result: MessageAnalysisResult, onResultReady: () -> Unit) {
        _uiState.update { it.copy(activeResult = result) }
        onResultReady()
    }

    fun extractTextFromScreenshot(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingOcr = true, ocrError = null) }
            when (val ocrResult = withContext(Dispatchers.IO) { ocrTextExtractor.extractText(uri) }) {
                is OcrResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isExtractingOcr = false,
                            ocrReviewText = ocrResult.text
                        )
                    }
                }
                is OcrResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isExtractingOcr = false,
                            ocrError = ocrResult.message,
                            feedbackMessage = ocrResult.message
                        )
                    }
                }
            }
        }
    }

    fun updateOcrReviewText(text: String) {
        _uiState.update {
            it.copy(ocrReviewText = text.take(ScamDetectionEngine.MAX_INPUT_LENGTH))
        }
    }

    fun dismissOcrReview() {
        _uiState.update { it.copy(ocrReviewText = null, ocrError = null) }
    }

    fun confirmOcrAndAnalyze(onResultReady: () -> Unit) {
        val text = _uiState.value.ocrReviewText?.trim().orEmpty()
        _uiState.update { it.copy(ocrReviewText = null) }
        if (text.isNotBlank()) {
            analyzeText(text, onResultReady)
        } else {
            _uiState.update { it.copy(feedbackMessage = "Extracted text was empty.") }
        }
    }

    fun toggleSaveActiveResult() {
        val active = _uiState.value.activeResult ?: return
        viewModelScope.launch {
            if (active.isSaved && active.id > 0L) {
                withContext(Dispatchers.IO) { historyRepository.deleteById(active.id) }
                _uiState.update {
                    it.copy(
                        activeResult = active.copy(id = 0L, isSaved = false),
                        feedbackMessage = "Removed from local history."
                    )
                }
            } else {
                val id = withContext(Dispatchers.IO) { historyRepository.save(active) }
                _uiState.update {
                    it.copy(
                        activeResult = active.copy(id = id, isSaved = true),
                        feedbackMessage = "Saved redacted result to history."
                    )
                }
            }
        }
    }

    fun deleteActiveResult(onDeleted: () -> Unit) {
        val active = _uiState.value.activeResult ?: return
        viewModelScope.launch {
            if (active.id > 0L) {
                withContext(Dispatchers.IO) { historyRepository.deleteById(active.id) }
            }
            _uiState.update {
                it.copy(activeResult = null, feedbackMessage = "Result deleted.")
            }
            onDeleted()
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun showFeedback(message: String) {
        _uiState.update { it.copy(feedbackMessage = message) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                detectionEngine = container.detectionEngine,
                historyRepository = container.scanHistoryRepository,
                preferencesRepository = container.preferencesRepository,
                ocrTextExtractor = container.ocrTextExtractor
            ) as T
        }
    }
}
