package com.alexa.sentinel.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.alexa.sentinel.AppContainer
import com.alexa.sentinel.data.repository.EducationRepository
import com.alexa.sentinel.domain.model.QuizQuestion
import com.alexa.sentinel.domain.model.SafetyGuide
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class LearnTab(val label: String) {
    GUIDES("Safety Guides"),
    QUIZ("Awareness Quiz")
}

data class LearnUiState(
    val activeTab: LearnTab = LearnTab.GUIDES,
    val searchQuery: String = "",
    val allGuides: List<SafetyGuide> = emptyList(),
    val filteredGuides: List<SafetyGuide> = emptyList(),
    val selectedGuide: SafetyGuide? = null,
    val checkedItems: Set<String> = emptySet(),
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctAnswers: Int = 0,
    val quizFinished: Boolean = false
)

class LearnViewModel(
    educationRepository: EducationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LearnUiState(
            allGuides = educationRepository.guides,
            filteredGuides = educationRepository.guides,
            quizQuestions = educationRepository.quizQuestions
        )
    )
    val uiState: StateFlow<LearnUiState> = _uiState.asStateFlow()

    fun setTab(tab: LearnTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateSearch(query: String) {
        _uiState.update { state ->
            val filtered = if (query.isBlank()) {
                state.allGuides
            } else {
                state.allGuides.filter { guide ->
                    guide.title.contains(query, ignoreCase = true) ||
                        guide.subtitle.contains(query, ignoreCase = true) ||
                        guide.summary.contains(query, ignoreCase = true) ||
                        guide.tags.any { it.contains(query, ignoreCase = true) }
                }
            }
            state.copy(searchQuery = query, filteredGuides = filtered)
        }
    }

    fun openGuide(guide: SafetyGuide) {
        _uiState.update { it.copy(selectedGuide = guide) }
    }

    fun closeGuide() {
        _uiState.update { it.copy(selectedGuide = null) }
    }

    fun toggleChecklistItem(key: String) {
        _uiState.update { state ->
            val next = if (key in state.checkedItems) state.checkedItems - key else state.checkedItems + key
            state.copy(checkedItems = next)
        }
    }

    fun answerQuestion(optionIndex: Int) {
        _uiState.update { state ->
            if (state.selectedOptionIndex != null || state.quizFinished) return@update state
            val current = state.quizQuestions[state.currentQuestionIndex]
            val isCorrect = optionIndex == current.correctIndex
            state.copy(
                selectedOptionIndex = optionIndex,
                correctAnswers = if (isCorrect) state.correctAnswers + 1 else state.correctAnswers
            )
        }
    }

    fun nextQuestion() {
        _uiState.update { state ->
            val nextIdx = state.currentQuestionIndex + 1
            if (nextIdx >= state.quizQuestions.size) {
                state.copy(quizFinished = true, selectedOptionIndex = null)
            } else {
                state.copy(currentQuestionIndex = nextIdx, selectedOptionIndex = null)
            }
        }
    }

    fun restartQuiz() {
        _uiState.update {
            it.copy(
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctAnswers = 0,
                quizFinished = false
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LearnViewModel(container.educationRepository) as T
        }
    }
}
