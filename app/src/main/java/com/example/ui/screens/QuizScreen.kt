package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizQuestionEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberReview
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletContainer
import com.example.ui.viewmodel.QuizSessionUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuizScreen(
    courses: List<CourseEntity>,
    allQuizQuestions: List<QuizQuestionEntity>,
    attempts: List<QuizAttemptEntity>,
    quizSession: QuizSessionUiState,
    isOnline: Boolean,
    isGeneratingExtra: Boolean,
    onStartQuiz: (CourseEntity, List<QuizQuestionEntity>) -> Unit,
    onGenerateMoreQuiz: (CourseEntity) -> Unit,
    onSelectOption: (Int) -> Unit,
    onValidateAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
    onOpenCourseToReview: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (quizSession.isActive) {
        BackHandler { onExitQuiz() }

        if (quizSession.isCompleted) {
            QuizResultView(
                session = quizSession,
                onRetake = {
                    val course = courses.firstOrNull { it.id == quizSession.courseId }
                    if (course != null) {
                        val qs = allQuizQuestions.filter { it.courseId == course.id }
                        onStartQuiz(course, qs)
                    } else {
                        onExitQuiz()
                    }
                },
                onReviewInScroll = {
                    val cid = quizSession.courseId
                    onExitQuiz()
                    onOpenCourseToReview(cid)
                },
                onDone = onExitQuiz,
                modifier = modifier
            )
        } else {
            ActiveQuizPlayer(
                session = quizSession,
                onSelectOption = onSelectOption,
                onValidateAnswer = onValidateAnswer,
                onNextQuestion = onNextQuestion,
                onExitQuiz = onExitQuiz,
                modifier = modifier
            )
        }
        return
    }

    // Quiz Hub & History
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Quiz Interactifs",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextWhite
                    )
                    Text(
                        text = "Teste tes connaissances hors ligne avec correction immédiate et recommandations.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            if (courses.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightCard),
                        border = BorderStroke(1.dp, MidnightBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = null,
                                tint = LuminousViolet,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "Aucun quiz disponible",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Importe un cours PDF depuis l'Accueil pour générer automatiquement un quiz QCM.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "Lancer un quiz par cours",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextWhite
                    )
                }

                items(courses, key = { it.id }) { course ->
                    val questions = allQuizQuestions.filter { it.courseId == course.id }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightCard),
                        border = BorderStroke(1.dp, MidnightBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = course.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${course.subject} • ${questions.size} question(s) enregistrée(s)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onGenerateMoreQuiz(course) },
                                    enabled = isOnline && !isGeneratingExtra,
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MidnightBorder)
                                ) {
                                    if (isGeneratingExtra) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = VioletBright,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = "Générer +5 questions",
                                            tint = if (isOnline) VioletBright else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "+5 IA",
                                        color = if (isOnline) VioletBright else TextMuted
                                    )
                                }

                                Button(
                                    onClick = { onStartQuiz(course, questions) },
                                    enabled = questions.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("start_quiz_${course.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LuminousViolet,
                                        contentColor = MidnightNavy
                                    )
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Démarrer le quiz", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (attempts.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MintGreen
                        )
                        Text(
                            text = "Historique des résultats",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextWhite
                        )
                    }
                }

                items(attempts.take(15), key = { it.id }) { attempt ->
                    QuizAttemptHistoryCard(attempt)
                }
            }
        }
    }
}

@Composable
private fun ActiveQuizPlayer(
    session: QuizSessionUiState,
    onSelectOption: (Int) -> Unit,
    onValidateAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentQuestion = session.questions.getOrNull(session.currentIndex) ?: return
    val options = listOf(
        currentQuestion.optionA,
        currentQuestion.optionB,
        currentQuestion.optionC,
        currentQuestion.optionD
    )
    val progress = (session.currentIndex + 1).toFloat() / maxOf(1, session.questions.size).toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onExitQuiz) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quitter le quiz",
                            tint = TextWhite
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.courseTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Question ${session.currentIndex + 1} sur ${session.questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VioletBright
                        )
                    }
                    Surface(
                        color = MintContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${session.correctCount} ✓",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = LuminousViolet,
                    trackColor = MidnightBorder
                )

                Surface(
                    color = VioletContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${currentQuestion.chapterTitle} • ${currentQuestion.notionTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightCard),
                    border = BorderStroke(1.dp, MidnightBorder)
                ) {
                    Text(
                        text = currentQuestion.question,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextWhite,
                        modifier = Modifier.padding(18.dp)
                    )
                }

                options.forEachIndexed { idx, optionText ->
                    val isSelected = session.selectedOption == idx
                    val isCorrectOption = idx == currentQuestion.correctIndex

                    val bgColor = when {
                        !session.isValidated && isSelected -> VioletContainer
                        !session.isValidated -> MidnightCard
                        isCorrectOption -> MintContainer
                        isSelected && !isCorrectOption -> CoralContainer
                        else -> MidnightCard
                    }
                    val borderColor = when {
                        !session.isValidated && isSelected -> LuminousViolet
                        !session.isValidated -> MidnightBorder
                        isCorrectOption -> MintGreen
                        isSelected && !isCorrectOption -> CoralError
                        else -> MidnightBorder
                    }

                    Surface(
                        color = bgColor,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !session.isValidated) { onSelectOption(idx) }
                            .testTag("quiz_option_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MidnightCardElevated,
                                shape = CircleShape,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${'A' + idx}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = borderColor
                                    )
                                }
                            }
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextWhite,
                                modifier = Modifier.weight(1f)
                            )
                            if (session.isValidated && isCorrectOption) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Bonne réponse",
                                    tint = MintGreen
                                )
                            } else if (session.isValidated && isSelected && !isCorrectOption) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Mauvaise réponse",
                                    tint = CoralError
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = session.isValidated) {
                    val userGotIt = session.selectedOption == currentQuestion.correctIndex
                    Surface(
                        color = if (userGotIt) MintContainer else AmberContainer,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            if (userGotIt) MintGreen.copy(alpha = 0.6f) else AmberReview.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (userGotIt) "Bravo ! Bonne réponse" else "Correction & Explication",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (userGotIt) MintGreen else AmberReview
                            )
                            Text(
                                text = currentQuestion.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextWhite
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!session.isValidated) {
                Button(
                    onClick = onValidateAnswer,
                    enabled = session.selectedOption != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("validate_answer_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuminousViolet,
                        contentColor = MidnightNavy
                    )
                ) {
                    Text("Valider la réponse", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onNextQuestion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("next_question_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintGreen,
                        contentColor = MidnightNavy
                    )
                ) {
                    Text(
                        text = if (session.currentIndex == session.questions.lastIndex) {
                            "Voir mon score final"
                        } else {
                            "Question suivante"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizResultView(
    session: QuizSessionUiState,
    onRetake: () -> Unit,
    onReviewInScroll: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = maxOf(1, session.questions.size)
    val percent = (session.correctCount * 100) / total
    val passed = percent >= 60

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = if (passed) MintContainer else AmberContainer,
                shape = CircleShape,
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (passed) MintGreen else AmberReview,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }

            Text(
                text = "Résultat du Quiz",
                style = MaterialTheme.typography.headlineMedium,
                color = TextWhite
            )
            Text(
                text = "$percent% de réussite",
                style = MaterialTheme.typography.displaySmall,
                color = if (passed) MintGreen else AmberReview
            )
            Text(
                text = "${session.correctCount} bonne(s) réponse(s) sur $total • ${session.courseTitle}",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )

            if (session.missedNotions.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberContainer.copy(alpha = 0.7f)),
                    border = BorderStroke(1.dp, AmberReview.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = AmberReview
                            )
                            Text(
                                text = "Notions recommandées à revoir",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberReview
                            )
                        }
                        session.missedNotions.forEach { notion ->
                            Text(
                                text = "• $notion",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextWhite
                            )
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MintContainer),
                    border = BorderStroke(1.dp, MintGreen.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Score parfait ! Toutes les notions de ce quiz sont maîtrisées.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MintGreen,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Button(
                onClick = onReviewInScroll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuminousViolet,
                    contentColor = MidnightNavy
                )
            ) {
                Text("Réviser les fiches du cours", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MidnightBorder)
                ) {
                    Text("Historique", color = TextSecondary)
                }
                Button(
                    onClick = onRetake,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintGreen,
                        contentColor = MidnightNavy
                    )
                ) {
                    Text("Recommencer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QuizAttemptHistoryCard(attempt: QuizAttemptEntity) {
    val formatter = SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault())
    val scoreColor = when {
        attempt.scorePercent >= 75 -> MintGreen
        attempt.scorePercent >= 50 -> AmberReview
        else -> CoralError
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard),
        border = BorderStroke(1.dp, MidnightBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MidnightCardElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${attempt.scorePercent}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = scoreColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${attempt.correctCount}/${attempt.totalQuestions} bonnes réponses • ${formatter.format(Date(attempt.completedAt))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                if (attempt.weakNotions.isNotBlank()) {
                    Text(
                        text = "À revoir : ${attempt.weakNotions}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberReview,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
