package com.alexa.sentinel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alexa.sentinel.core.theme.SentinelThemeExtras
import com.alexa.sentinel.domain.model.SafetyGuide
import com.alexa.sentinel.ui.components.EmptyStateCard
import com.alexa.sentinel.ui.components.SentinelCard
import com.alexa.sentinel.ui.viewmodel.LearnTab
import com.alexa.sentinel.ui.viewmodel.LearnUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    uiState: LearnUiState,
    onSelectTab: (LearnTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenGuide: (SafetyGuide) -> Unit,
    onCloseGuide: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onAnswerQuestion: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRestartQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeGuide = uiState.selectedGuide
    if (activeGuide != null) {
        ModalBottomSheet(
            onDismissRequest = onCloseGuide,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            GuideDetailSheetContent(
                guide = activeGuide,
                checkedItems = uiState.checkedItems,
                onToggleChecklist = onToggleChecklist,
                onClose = onCloseGuide
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                text = "Security Education",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Concise offline guides, checklists, and awareness quizzes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TabRow(
            selectedTabIndex = uiState.activeTab.ordinal,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            LearnTab.entries.forEach { tab ->
                Tab(
                    selected = uiState.activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label) }
                )
            }
        }

        when (uiState.activeTab) {
            LearnTab.GUIDES -> GuidesTabContent(
                uiState = uiState,
                onSearchChange = onSearchChange,
                onOpenGuide = onOpenGuide
            )
            LearnTab.QUIZ -> QuizTabContent(
                uiState = uiState,
                onAnswerQuestion = onAnswerQuestion,
                onNextQuestion = onNextQuestion,
                onRestartQuiz = onRestartQuiz
            )
        }
    }
}

@Composable
private fun GuidesTabContent(
    uiState: LearnUiState,
    onSearchChange: (String) -> Unit,
    onOpenGuide: (SafetyGuide) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search safety topics...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = SentinelThemeExtras.colors.borderSubtle,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }

        if (uiState.filteredGuides.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "No matching guides",
                    description = "Try searching for phishing, UPI, QR, jobs, delivery, or recovery."
                )
            }
        } else {
            items(uiState.filteredGuides, key = { it.id }) { guide ->
                SentinelCard(onClick = { onOpenGuide(guide) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = guide.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = guide.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Open guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun GuideDetailSheetContent(
    guide: SafetyGuide,
    checkedItems: Set<String>,
    onToggleChecklist: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = guide.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close guide")
            }
        }

        Text(
            text = guide.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Common Warning Signs",
                style = MaterialTheme.typography.titleSmall,
                color = SentinelThemeExtras.colors.riskModerate
            )
            guide.warningSigns.forEach { sign ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = SentinelThemeExtras.colors.riskModerate,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sign,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Defensive Actions",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            guide.defensiveActions.forEach { action ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = action,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Defensive Checklist",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            guide.checklist.forEachIndexed { index, item ->
                val key = "${guide.id}_$index"
                val checked = key in checkedItems
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleChecklist(key) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleChecklist(key) }
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizTabContent(
    uiState: LearnUiState,
    onAnswerQuestion: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRestartQuiz: () -> Unit
) {
    val questions = uiState.quizQuestions
    if (questions.isEmpty()) return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.quizFinished) {
            item {
                SentinelCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Quiz Complete",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${uiState.correctAnswers} / ${questions.size}",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Staying skeptical of urgency, unknown links, and requests for codes helps reduce everyday scam risk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(onClick = onRestartQuiz) {
                            Text("Retake Quiz")
                        }
                    }
                }
            }
        } else {
            val question = questions[uiState.currentQuestionIndex]
            val progress = (uiState.currentQuestionIndex + 1f) / questions.size.toFloat()

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Question ${uiState.currentQuestionIndex + 1} of ${questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Score: ${uiState.correctAnswers}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                SentinelCard {
                    Text(
                        text = question.scenario,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(question.options.indices.toList()) { idx ->
                val optionText = question.options[idx]
                val selected = uiState.selectedOptionIndex
                val isAnswered = selected != null
                val isCorrect = idx == question.correctIndex
                val isChosen = idx == selected
                val colors = SentinelThemeExtras.colors

                val borderColor = when {
                    !isAnswered -> colors.borderSubtle
                    isCorrect -> colors.riskLow
                    isChosen -> colors.riskVeryHigh
                    else -> colors.borderSubtle
                }
                val bgColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surface
                    isCorrect -> colors.riskLow.copy(alpha = 0.12f)
                    isChosen -> colors.riskVeryHigh.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.surface
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    onClick = { if (!isAnswered) onAnswerQuestion(idx) }
                ) {
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            if (uiState.selectedOptionIndex != null) {
                item {
                    SentinelCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        val wasRight = uiState.selectedOptionIndex == question.correctIndex
                        Text(
                            text = if (wasRight) "Correct" else "Not the safest choice",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (wasRight) {
                                SentinelThemeExtras.colors.riskLow
                            } else {
                                SentinelThemeExtras.colors.riskVeryHigh
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onNextQuestion,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (uiState.currentQuestionIndex == questions.lastIndex) {
                                    "View Results"
                                } else {
                                    "Next Question"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
