package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CardType
import com.example.data.local.ChapterEntity
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.StudyCardEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberReview
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanFormula
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoSummary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGreen
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseExercise
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletContainer
import com.example.ui.viewmodel.ExplanationSheetState
import com.example.ui.viewmodel.ScrollFilter
import kotlinx.coroutines.launch
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScrollScreen(
    courses: List<CourseEntity>,
    activeCourse: CourseEntity?,
    chapters: List<ChapterEntity>,
    allCourseCards: List<StudyCardEntity>,
    scrollFilter: ScrollFilter,
    selectedChapterId: Long?,
    autoAdvanceOnKnown: Boolean,
    isOnline: Boolean,
    isGeneratingExtra: Boolean,
    explanationSheet: ExplanationSheetState?,
    onSelectCourse: (Long) -> Unit,
    onFilterChanged: (ScrollFilter) -> Unit,
    onChapterSelected: (Long?) -> Unit,
    onMarkCardMastery: (StudyCardEntity, MasteryStatus) -> Unit,
    onUpdateProgress: (Long, Int) -> Unit,
    onOpenExplanation: (StudyCardEntity) -> Unit,
    onCloseExplanation: () -> Unit,
    onRequestDeepExplanation: () -> Unit,
    onGenerateMoreCards: () -> Unit,
    onGoToImport: () -> Unit,
    onLaunchQuizForCourse: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeCourse == null) {
        EmptyScrollState(
            onGoToImport = onGoToImport,
            modifier = modifier
        )
        return
    }

    val filteredCards = remember(allCourseCards, scrollFilter, selectedChapterId) {
        when {
            scrollFilter == ScrollFilter.TO_REVIEW ->
                allCourseCards.filter { it.masteryStatus == MasteryStatus.REVIEW }
            selectedChapterId != null ->
                allCourseCards.filter { it.chapterId == selectedChapterId }
            else -> allCourseCards
        }
    }

    val initialPage = remember(activeCourse.id, filteredCards.size, scrollFilter, selectedChapterId) {
        if (scrollFilter == ScrollFilter.ALL && selectedChapterId == null && filteredCards.isNotEmpty()) {
            activeCourse.lastCardIndex.coerceIn(0, filteredCards.lastIndex)
        } else {
            0
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { maxOf(1, filteredCards.size) }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(activeCourse.id, filteredCards.size, scrollFilter, selectedChapterId) {
        if (filteredCards.isNotEmpty()) {
            val target = if (scrollFilter == ScrollFilter.ALL && selectedChapterId == null) {
                activeCourse.lastCardIndex.coerceIn(0, filteredCards.lastIndex)
            } else {
                0
            }
            if (pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, filteredCards.size, activeCourse.id) {
        if (filteredCards.isNotEmpty() && scrollFilter == ScrollFilter.ALL && selectedChapterId == null) {
            onUpdateProgress(activeCourse.id, pagerState.currentPage)
        }
    }

    val masteredCount = allCourseCards.count { it.masteryStatus == MasteryStatus.KNOWN }
    val reviewCount = allCourseCards.count { it.masteryStatus == MasteryStatus.REVIEW }
    val currentCardNum = if (filteredCards.isEmpty()) 0 else pagerState.currentPage + 1
    val progressRatio by animateFloatAsState(
        targetValue = if (filteredCards.isEmpty()) 0f else currentCardNum.toFloat() / filteredCards.size.toFloat(),
        animationSpec = spring(),
        label = "scroll_progress"
    )

    var showCourseDropdown by remember { mutableStateOf(false) }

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
        ) {
            // Compact Top Controls: Course Picker + Chapter Filter + Progress Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MidnightSurface.copy(alpha = 0.95f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = MidnightCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MidnightBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCourseDropdown = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        tint = VioletBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = activeCourse.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ExpandMore,
                                    contentDescription = "Changer de cours",
                                    tint = TextMuted
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showCourseDropdown,
                            onDismissRequest = { showCourseDropdown = false },
                            containerColor = MidnightCardElevated
                        ) {
                            courses.forEach { course ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${course.title} (${course.subject})",
                                            color = TextWhite
                                        )
                                    },
                                    onClick = {
                                        showCourseDropdown = false
                                        onSelectCourse(course.id)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = VioletContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(onClick = onLaunchQuizForCourse)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = "Lancer quiz",
                                tint = VioletBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Quiz",
                                style = MaterialTheme.typography.labelMedium,
                                color = VioletBright
                            )
                        }
                    }
                }

                // Chapter & Review Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = scrollFilter == ScrollFilter.ALL && selectedChapterId == null,
                            onClick = {
                                onFilterChanged(ScrollFilter.ALL)
                                onChapterSelected(null)
                            },
                            label = { Text("Toutes (${allCourseCards.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuminousViolet,
                                selectedLabelColor = MidnightNavy,
                                containerColor = MidnightCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = scrollFilter == ScrollFilter.TO_REVIEW,
                            onClick = { onFilterChanged(ScrollFilter.TO_REVIEW) },
                            label = { Text("À revoir ($reviewCount)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberReview,
                                selectedLabelColor = MidnightNavy,
                                containerColor = MidnightCard,
                                labelColor = AmberReview
                            )
                        )
                    }
                    items(chapters, key = { it.id }) { chapter ->
                        val isSelected = selectedChapterId == chapter.id && scrollFilter == ScrollFilter.ALL
                        FilterChip(
                            selected = isSelected,
                            onClick = { onChapterSelected(chapter.id) },
                            label = {
                                Text(
                                    text = chapter.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanFormula,
                                selectedLabelColor = MidnightNavy,
                                containerColor = MidnightCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                // Progress indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MintGreen,
                        trackColor = MidnightBorder
                    )
                    Text(
                        text = "$currentCardNum/${filteredCards.size} • $masteredCount ✓",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintGreen
                    )
                }
            }

            // Main TikTok-style Vertical Pager
            if (filteredCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightCard),
                        border = BorderStroke(1.dp, MidnightBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MintGreen,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (scrollFilter == ScrollFilter.TO_REVIEW) {
                                    "Aucune fiche marquée « À revoir »"
                                } else {
                                    "Aucune fiche dans ce filtre"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Button(
                                onClick = {
                                    onFilterChanged(ScrollFilter.ALL)
                                    onChapterSelected(null)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminousViolet,
                                    contentColor = MidnightNavy
                                )
                            ) {
                                Text("Afficher toutes les fiches", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .testTag("study_vertical_pager"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    pageSpacing = 14.dp
                ) { pageIndex ->
                    val card = filteredCards[pageIndex]
                    val isLastPage = pageIndex == filteredCards.lastIndex
                    StudyScrollCardPage(
                        card = card,
                        pageIndex = pageIndex,
                        totalPages = filteredCards.size,
                        isLastPage = isLastPage,
                        isOnline = isOnline,
                        isGeneratingExtra = isGeneratingExtra,
                        onMarkKnown = {
                            onMarkCardMastery(card, MasteryStatus.KNOWN)
                            if (autoAdvanceOnKnown && pageIndex < filteredCards.lastIndex) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pageIndex + 1)
                                }
                            }
                        },
                        onMarkReview = {
                            onMarkCardMastery(card, MasteryStatus.REVIEW)
                            if (pageIndex < filteredCards.lastIndex) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pageIndex + 1)
                                }
                            }
                        },
                        onOpenExplanation = { onOpenExplanation(card) },
                        onGenerateMoreCards = onGenerateMoreCards
                    )
                }
            }
        }
    }

    if (explanationSheet != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseExplanation,
            sheetState = sheetState,
            containerColor = MidnightSurface,
            contentColor = TextWhite
        ) {
            ExplanationSheetContent(
                state = explanationSheet,
                isOnline = isOnline,
                onRequestDeepExplanation = onRequestDeepExplanation,
                onClose = onCloseExplanation
            )
        }
    }
}

@Composable
private fun StudyScrollCardPage(
    card: StudyCardEntity,
    pageIndex: Int,
    totalPages: Int,
    isLastPage: Boolean,
    isOnline: Boolean,
    isGeneratingExtra: Boolean,
    onMarkKnown: () -> Unit,
    onMarkReview: () -> Unit,
    onOpenExplanation: () -> Unit,
    onGenerateMoreCards: () -> Unit
) {
    val (accentColor, badgeBg, typeIcon) = remember(card.type) {
        when (card.type) {
            CardType.DEFINITION -> Triple(LuminousViolet, VioletContainer, Icons.Filled.MenuBook)
            CardType.SUMMARY -> Triple(IndigoSummary, IndigoContainer, Icons.Filled.School)
            CardType.QUESTION -> Triple(AmberReview, AmberContainer, Icons.Filled.HelpOutline)
            CardType.MCQ -> Triple(MintGreen, MintContainer, Icons.Filled.Quiz)
            CardType.FORMULA -> Triple(CyanFormula, CyanContainer, Icons.Filled.Functions)
            CardType.EXERCISE -> Triple(RoseExercise, RoseContainer, Icons.Filled.AutoAwesome)
            CardType.CORRECTION -> Triple(MintGreen, MintContainer, Icons.Filled.TaskAlt)
        }
    }

    var revealBack by remember(card.id) { mutableStateOf(false) }
    var selectedMcqIndex by remember(card.id) { mutableIntStateOf(-1) }
    val mcqOptions = remember(card.id, card.mcqOptionsJson) {
        if (card.mcqOptionsJson.isBlank()) emptyList()
        else runCatching {
            val arr = JSONArray(card.mcqOptionsJson)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag("study_card_${card.id}"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.12f),
                            MidnightCard,
                            MidnightSurface
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Card Header: Type badge + Chapter + Mastery badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = card.type.labelFr,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = card.type.labelFr.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (card.masteryStatus) {
                            MasteryStatus.KNOWN -> StatusPill("Maîtrisée", MintGreen, MintContainer)
                            MasteryStatus.REVIEW -> StatusPill("À revoir", AmberReview, AmberContainer)
                            MasteryStatus.NEW -> StatusPill("Nouvelle", TextSecondary, MidnightCardElevated)
                        }
                    }
                }

                // Scrollable middle content (responsive for any phone height!)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = card.chapterTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )

                    if (card.type == CardType.FORMULA) {
                        Surface(
                            color = MidnightNavy,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CyanFormula.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = card.frontContent,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMono
                                ),
                                color = CyanFormula,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        Text(
                            text = card.frontContent,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextWhite
                        )
                    }

                    // Interactive MCQ inside the feed
                    if (card.type == CardType.MCQ && mcqOptions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            mcqOptions.forEachIndexed { idx, optionText ->
                                val isChosen = selectedMcqIndex == idx
                                val isRight = idx == card.mcqCorrectIndex
                                val hasAnswered = selectedMcqIndex >= 0

                                val borderColor = when {
                                    !hasAnswered -> MidnightBorder
                                    isRight -> MintGreen
                                    isChosen -> CoralError
                                    else -> MidnightBorder
                                }
                                val bgColor = when {
                                    !hasAnswered -> MidnightCardElevated
                                    isRight -> MintContainer
                                    isChosen -> CoralContainer
                                    else -> MidnightCardElevated
                                }

                                Surface(
                                    color = bgColor,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !hasAnswered) {
                                            selectedMcqIndex = idx
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "${'A' + idx}.",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accentColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextWhite,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasAnswered && isRight) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Bonne réponse",
                                                tint = MintGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else if (hasAnswered && isChosen && !isRight) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Mauvaise réponse",
                                                tint = CoralError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (card.backContent.isNotBlank() && card.backContent != card.frontContent) {
                        // Revealable answer / solution / key takeaway
                        val needsToggle = card.type == CardType.QUESTION || card.type == CardType.EXERCISE
                        if (!needsToggle || revealBack) {
                            Surface(
                                color = MidnightCardElevated,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = when (card.type) {
                                            CardType.QUESTION -> "RÉPONSE"
                                            CardType.EXERCISE -> "MÉTHODE / PISTE"
                                            CardType.CORRECTION -> "SOLUTION DÉTAILLÉE"
                                            CardType.FORMULA -> "VARIABLES & APPLICATION"
                                            else -> "À RETENIR"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = card.backContent,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { revealBack = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accentColor)
                            ) {
                                Text(
                                    text = if (card.type == CardType.QUESTION) "Afficher la réponse" else "Voir la piste de résolution",
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (card.sourceExcerpt.isNotBlank()) {
                        Text(
                            text = "Source PDF : « ${card.sourceExcerpt} »",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    if (isLastPage && isOnline) {
                        OutlinedButton(
                            onClick = onGenerateMoreCards,
                            enabled = !isGeneratingExtra,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LuminousViolet)
                        ) {
                            if (isGeneratingExtra) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = LuminousViolet,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Génération en cours...", color = VioletBright)
                            } else {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = VioletBright)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Générer +5 fiches sur ce chapitre", color = VioletBright)
                            }
                        }
                    }
                }

                // Bottom Action Dock: Je connais / À revoir / Explication + swipe hint
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onMarkKnown,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("know_card_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintContainer,
                                contentColor = MintGreen
                            ),
                            border = BorderStroke(1.dp, MintGreen.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Je connais",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onMarkReview,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("review_card_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberReview
                            ),
                            border = BorderStroke(1.dp, AmberReview.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "À revoir",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onOpenExplanation,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("explanation_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VioletContainer,
                                contentColor = VioletBright
                            ),
                            border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.65f))
                        ) {
                            Icon(
                                Icons.Filled.Lightbulb,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Explication",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (pageIndex < totalPages - 1) {
                                "Glisse vers le haut pour la fiche suivante"
                            } else {
                                "Dernière fiche du fil (${pageIndex + 1}/$totalPages)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, tint: Color, bg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ExplanationSheetContent(
    state: ExplanationSheetState,
    isOnline: Boolean,
    onRequestDeepExplanation: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = VioletContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = null,
                        tint = VioletBright
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Explication pédagogique",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextWhite
                )
                Text(
                    text = state.card.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VioletBright
                )
            }
        }

        Surface(
            color = MidnightCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MidnightBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.card.explanation,
                style = MaterialTheme.typography.bodyLarge,
                color = TextWhite,
                modifier = Modifier.padding(16.dp)
            )
        }

        if (state.card.sourceExcerpt.isNotBlank()) {
            Surface(
                color = MidnightCardElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Extrait du document PDF",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "« ${state.card.sourceExcerpt} »",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.deepExplanation != null) {
            Surface(
                color = VioletContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LuminousViolet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Approfondissement Gemini",
                        style = MaterialTheme.typography.labelLarge,
                        color = VioletBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.deepExplanation.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextWhite
                    )
                }
            }
        }

        if (state.deepError != null) {
            Text(
                text = state.deepError,
                style = MaterialTheme.typography.bodyMedium,
                color = CoralError
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MidnightBorder)
            ) {
                Text("Fermer", color = TextSecondary)
            }
            Button(
                onClick = onRequestDeepExplanation,
                enabled = isOnline && !state.isLoadingDeep,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuminousViolet,
                    contentColor = MidnightNavy
                )
            ) {
                if (state.isLoadingDeep) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MidnightNavy,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyse...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isOnline) "Approfondir avec l'IA" else "Hors ligne",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyScrollState(
    onGoToImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MidnightCard),
            border = BorderStroke(1.dp, MidnightBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = null,
                    tint = LuminousViolet,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Ton fil Study Scroll est prêt",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextWhite
                )
                Text(
                    text = "Importe un PDF de cours depuis l'accueil pour faire défiler tes fiches verticalement comme sur TikTok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Button(
                    onClick = onGoToImport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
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
}
