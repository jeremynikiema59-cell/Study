package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.StudyCardEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberReview
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanFormula
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    courses: List<CourseEntity>,
    allCards: List<StudyCardEntity>,
    quizAttempts: List<QuizAttemptEntity>,
    recentActivities: List<StudyActivityEntity>,
    autoAdvanceOnKnown: Boolean,
    onAutoAdvanceChanged: (Boolean) -> Unit,
    onOpenCourseToReview: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCourses = courses.size
    val totalCards = allCards.size
    val knownCards = allCards.count { it.masteryStatus == MasteryStatus.KNOWN }
    val reviewCards = allCards.filter { it.masteryStatus == MasteryStatus.REVIEW }
    val totalQuizzes = quizAttempts.size
    val averageScore = if (quizAttempts.isEmpty()) {
        0
    } else {
        quizAttempts.map { it.scorePercent }.average().toInt()
    }
    val globalProgress = if (totalCards == 0) 0 else (knownCards * 100) / totalCards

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
                        text = "Tableau de bord",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextWhite
                    )
                    Text(
                        text = "Suis ta progression globale et tes dernières révisions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            // Global Progress Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightCard),
                    border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MintContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.TrendingUp,
                                            contentDescription = null,
                                            tint = MintGreen
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Progression globale",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = "$knownCards / $totalCards fiches maîtrisées",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted
                                    )
                                }
                            }
                            Text(
                                text = "$globalProgress%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MintGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (globalProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MintGreen,
                            trackColor = MidnightBorder
                        )
                    }
                }
            }

            // 2x2 KPI Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardKpiTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.MenuBook,
                        tint = VioletBright,
                        container = VioletContainer,
                        value = totalCourses.toString(),
                        label = "Cours importés"
                    )
                    DashboardKpiTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Style,
                        tint = CyanFormula,
                        container = CyanContainer,
                        value = totalCards.toString(),
                        label = "Fiches créées"
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardKpiTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Quiz,
                        tint = AmberReview,
                        container = AmberContainer,
                        value = totalQuizzes.toString(),
                        label = "Quiz réalisés"
                    )
                    DashboardKpiTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.EmojiEvents,
                        tint = MintGreen,
                        container = MintContainer,
                        value = if (totalQuizzes == 0) "—" else "$averageScore%",
                        label = "Score moyen"
                    )
                }
            }

            // DataStore Preference Toggle
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightCard),
                    border = BorderStroke(1.dp, MidnightBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Défilement automatique",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Passer à la carte suivante après « Je connais »",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = autoAdvanceOnKnown,
                            onCheckedChange = onAutoAdvanceChanged,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MidnightNavy,
                                checkedTrackColor = MintGreen,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = MidnightBorder
                            )
                        )
                    }
                }
            }

            // Cards flagged for review
            if (reviewCards.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = AmberReview)
                        Text(
                            text = "Fiches marquées « À revoir » (${reviewCards.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextWhite
                        )
                    }
                }

                items(reviewCards.take(5), key = { it.id }) { card ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCourseToReview(card.courseId) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightCard),
                        border = BorderStroke(1.dp, AmberReview.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = AmberReview
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${card.chapterTitle} • ${card.type.labelFr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Recent Activity Timeline
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = VioletBright)
                    Text(
                        text = "Activité de révision récente",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextWhite
                    )
                }
            }

            if (recentActivities.isEmpty()) {
                item {
                    Text(
                        text = "Aucune activité enregistrée pour le moment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            } else {
                items(recentActivities, key = { it.id }) { activity ->
                    val formatter = SimpleDateFormat("dd/MM • HH:mm", Locale.getDefault())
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activity.courseTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activity.actionLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MintGreen
                                )
                            }
                            Text(
                                text = formatter.format(Date(activity.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiTile(
    icon: ImageVector,
    tint: Color,
    container: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard),
        border = BorderStroke(1.dp, MidnightBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = container,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
        }
    }
}
