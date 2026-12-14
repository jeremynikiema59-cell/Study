package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StudyCardEntity
import com.example.ui.navigation.SUBJECT_PRESETS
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

@Composable
fun LibraryScreen(
    courses: List<CourseEntity>,
    allCards: List<StudyCardEntity>,
    allQuizQuestions: List<QuizQuestionEntity>,
    selectedSubjectFilter: String,
    onSubjectFilterChanged: (String) -> Unit,
    onResumeCourse: (Long) -> Unit,
    onStartQuizForCourse: (CourseEntity, List<QuizQuestionEntity>) -> Unit,
    onUpdateCourseSubject: (Long, String) -> Unit,
    onDeleteCourse: (CourseEntity) -> Unit,
    onGoToImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var coursePendingDelete by remember { mutableStateOf<CourseEntity?>(null) }

    val availableSubjects = remember(courses) {
        val dynamicSubjects = courses.map { it.subject }.distinct()
        listOf("Toutes") + (dynamicSubjects + SUBJECT_PRESETS.filter { it != "Auto (IA)" }).distinct()
    }

    val filteredCourses = remember(courses, selectedSubjectFilter, searchQuery) {
        courses.filter { course ->
            val matchesSubject = selectedSubjectFilter == "Toutes" ||
                course.subject.equals(selectedSubjectFilter, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                course.title.contains(searchQuery, ignoreCase = true) ||
                course.subject.contains(searchQuery, ignoreCase = true) ||
                course.fileName.contains(searchQuery, ignoreCase = true)
            matchesSubject && matchesQuery
        }
    }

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
                        text = "Bibliothèque Personnelle",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextWhite
                    )
                    Text(
                        text = "Tous tes cours PDF et fiches sont accessibles hors connexion.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Rechercher un cours ou une matière...", color = TextMuted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LuminousViolet,
                        unfocusedBorderColor = MidnightBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedContainerColor = MidnightCard,
                        unfocusedContainerColor = MidnightCard
                    )
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableSubjects) { subject ->
                        FilterChip(
                            selected = selectedSubjectFilter == subject,
                            onClick = { onSubjectFilterChanged(subject) },
                            label = { Text(subject) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuminousViolet,
                                selectedLabelColor = MidnightNavy,
                                containerColor = MidnightCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            if (filteredCourses.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightCard),
                        border = BorderStroke(1.dp, MidnightBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOff,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "Aucun cours trouvé",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Button(
                                onClick = onGoToImport,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminousViolet,
                                    contentColor = MidnightNavy
                                )
                            ) {
                                Text("Importer un PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filteredCourses, key = { it.id }) { course ->
                    val courseCards = allCards.filter { it.courseId == course.id }
                    val courseQuestions = allQuizQuestions.filter { it.courseId == course.id }
                    LibraryCourseItem(
                        course = course,
                        cards = courseCards,
                        questionsCount = courseQuestions.size,
                        onResume = { onResumeCourse(course.id) },
                        onQuiz = { onStartQuizForCourse(course, courseQuestions) },
                        onChangeSubject = { newSubject -> onUpdateCourseSubject(course.id, newSubject) },
                        onDeleteClick = { coursePendingDelete = course }
                    )
                }
            }
        }
    }

    if (coursePendingDelete != null) {
        val target = coursePendingDelete!!
        AlertDialog(
            onDismissRequest = { coursePendingDelete = null },
            containerColor = MidnightCardElevated,
            title = { Text("Supprimer ce cours ?", color = TextWhite) },
            text = {
                Text(
                    "Toutes les fiches, chapitres et résultats liés à « ${target.title} » seront définitivement supprimés.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCourse(target)
                        coursePendingDelete = null
                    }
                ) {
                    Text("Supprimer", color = CoralError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { coursePendingDelete = null }) {
                    Text("Annuler", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LibraryCourseItem(
    course: CourseEntity,
    cards: List<StudyCardEntity>,
    questionsCount: Int,
    onResume: () -> Unit,
    onQuiz: () -> Unit,
    onChangeSubject: (String) -> Unit,
    onDeleteClick: () -> Unit
) {
    val knownCount = cards.count { it.masteryStatus == MasteryStatus.KNOWN }
    val reviewCount = cards.count { it.masteryStatus == MasteryStatus.REVIEW }
    val progress = if (cards.isEmpty()) 0f else knownCount.toFloat() / cards.size.toFloat()
    var showSubjectMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_course_${course.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard),
        border = BorderStroke(1.dp, MidnightBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = VioletContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = VioletBright
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${course.fileName} • ${course.pageCount} p." + if (course.usedOcr) " (OCR)" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Supprimer le cours",
                        tint = CoralError
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Surface(
                        color = MidnightCardElevated,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MidnightBorder),
                        onClick = { showSubjectMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = course.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = VioletBright
                            )
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Modifier matière",
                                tint = VioletBright,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSubjectMenu,
                        onDismissRequest = { showSubjectMenu = false },
                        containerColor = MidnightCardElevated
                    ) {
                        SUBJECT_PRESETS.filter { it != "Auto (IA)" }.forEach { subject ->
                            DropdownMenuItem(
                                text = { Text(subject, color = TextWhite) },
                                onClick = {
                                    showSubjectMenu = false
                                    onChangeSubject(subject)
                                }
                            )
                        }
                    }
                }

                Surface(color = MintContainer, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${cards.size} fiches",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (reviewCount > 0) {
                    Text(
                        text = "$reviewCount à revoir",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = MintGreen,
                trackColor = MidnightBorder
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onQuiz,
                    enabled = questionsCount > 0,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MidnightBorder)
                ) {
                    Icon(
                        Icons.Filled.Quiz,
                        contentDescription = null,
                        tint = VioletBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Quiz ($questionsCount)", color = TextWhite)
                }

                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuminousViolet,
                        contentColor = MidnightNavy
                    )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reprendre", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
