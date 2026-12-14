package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.StudyCardEntity
import com.example.ui.navigation.SUBJECT_PRESETS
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
import com.example.ui.viewmodel.ImportUiState

@Composable
fun HomeScreen(
    courses: List<CourseEntity>,
    allCards: List<StudyCardEntity>,
    importState: ImportUiState,
    isOnline: Boolean,
    onPickPdfClick: () -> Unit,
    onReRunOcrClick: () -> Unit,
    onSubjectSelected: (String) -> Unit,
    onGenerateCardsClick: () -> Unit,
    onOpenCourseInScroll: (Long) -> Unit,
    onResetImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCardsCount = allCards.size
    val masteredCardsCount = allCards.count { it.masteryStatus == MasteryStatus.KNOWN }
    val learningProgress = if (totalCardsCount == 0) 0 else (masteredCardsCount * 100) / totalCardsCount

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header with Study Scroll Logo & Connectivity Status
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_study_scroll_logo_1797281613313),
                            contentDescription = "Logo Study Scroll",
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                text = "STUDY SCROLL",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ton cours devient un fil de révision",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VioletBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = if (isOnline) MintContainer else AmberContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (isOnline) MintGreen.copy(alpha = 0.4f) else AmberReview.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.CloudOff,
                                contentDescription = if (isOnline) "En ligne" else "Hors connexion",
                                tint = if (isOnline) MintGreen else AmberReview,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isOnline) "En ligne" else "Hors ligne",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOnline) MintGreen else AmberReview
                            )
                        }
                    }
                }
            }

            // 2. Hero Import Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightCard),
                    border = BorderStroke(1.dp, MidnightBorder)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_study_hero_1797281615900),
                                contentDescription = "Illustration Study Scroll",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MidnightNavy.copy(alpha = 0.15f),
                                                MidnightCard
                                            )
                                        )
                                    )
                            )
                            Surface(
                                color = VioletContainer.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = VioletBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "PDFBox + OCR + Gemini",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VioletBright
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Transforme un cours PDF en fiches & quiz",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Importe ton support scolaire (texte ou PDF scanné). L'IA extrait chapitres, définitions, formules et QCM sans jamais rien inventer.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )

                            Button(
                                onClick = onPickPdfClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("import_pdf_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminousViolet,
                                    contentColor = MidnightNavy
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Importer un PDF",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Dynamic Import / Extraction / Generation Panel
            item {
                AnimatedVisibility(
                    visible = importState !is ImportUiState.Idle,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ImportStatusSection(
                        importState = importState,
                        isOnline = isOnline,
                        onReRunOcrClick = onReRunOcrClick,
                        onSubjectSelected = onSubjectSelected,
                        onGenerateCardsClick = onGenerateCardsClick,
                        onOpenCourseInScroll = onOpenCourseInScroll,
                        onResetImport = onResetImport
                    )
                }
            }

            // 4. Quick Stats Row (Nombre de fiches créées & Progression d'apprentissage)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Style,
                        iconTint = VioletBright,
                        containerColor = VioletContainer,
                        label = "Fiches créées",
                        value = totalCardsCount.toString(),
                        subtitle = "${courses.size} cours enregistrés"
                    )
                    QuickStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.TrendingUp,
                        iconTint = MintGreen,
                        containerColor = MintContainer,
                        label = "Progression",
                        value = "$learningProgress%",
                        subtitle = "$masteredCardsCount maîtrisées"
                    )
                }
            }

            // 5. Dernières révisions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dernières révisions",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextWhite
                    )
                    if (courses.isNotEmpty()) {
                        Text(
                            text = "${courses.size} disponible(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                }
            }

            if (courses.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightCard),
                        border = BorderStroke(1.dp, MidnightBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Aucun cours importé pour l'instant",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Appuie sur « Importer un PDF » pour créer ton premier fil de révision Study Scroll.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(courses.take(5), key = { it.id }) { course ->
                    val courseCards = allCards.filter { it.courseId == course.id }
                    val knownCount = courseCards.count { it.masteryStatus == MasteryStatus.KNOWN }
                    RecentCourseCard(
                        course = course,
                        cardCount = courseCards.size,
                        knownCount = knownCount,
                        onClick = { onOpenCourseInScroll(course.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportStatusSection(
    importState: ImportUiState,
    isOnline: Boolean,
    onReRunOcrClick: () -> Unit,
    onSubjectSelected: (String) -> Unit,
    onGenerateCardsClick: () -> Unit,
    onOpenCourseInScroll: (Long) -> Unit,
    onResetImport: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCardElevated),
        border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (importState) {
                ImportUiState.Idle -> Unit

                is ImportUiState.ExtractingPdf -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = LuminousViolet,
                            strokeWidth = 2.5.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Analyse du document PDF",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = importState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    val progress = if (importState.totalPages > 0) {
                        importState.currentPage.toFloat() / importState.totalPages.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = LuminousViolet,
                        trackColor = MidnightBorder
                    )
                }

                is ImportUiState.PdfReady -> {
                    val ext = importState.extraction
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = VioletContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = VioletBright
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ext.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val ocrSuffix = if (ext.usedOcr) " • OCR sur ${ext.ocrPagesCount} p." else ""
                            Text(
                                text = "${ext.pageCount} page(s)$ocrSuffix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MintGreen
                            )
                        }
                    }

                    // Structural cues found in PDF
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniBadge("${ext.detectedHeadings.size} chapitres")
                        MiniBadge("${ext.detectedDefinitionsCount} déf.")
                        MiniBadge("${ext.detectedFormulasCount} formules")
                        MiniBadge("${ext.detectedDatesCount} dates")
                    }

                    Text(
                        text = "Matière du cours :",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SUBJECT_PRESETS) { subject ->
                            val selected = importState.selectedSubject == subject
                            FilterChip(
                                selected = selected,
                                onClick = { onSubjectSelected(subject) },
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReRunOcrClick,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MidnightBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = "Forcer OCR",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("OCR", color = TextSecondary)
                        }

                        Button(
                            onClick = onGenerateCardsClick,
                            enabled = isOnline,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generate_cards_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintGreen,
                                contentColor = MidnightNavy,
                                disabledContainerColor = MidnightBorder,
                                disabledContentColor = TextMuted
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isOnline) "Générer mes fiches" else "Hors ligne",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                is ImportUiState.GeneratingAi -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = MintGreen,
                            strokeWidth = 2.5.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Création du fil Study Scroll",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = importState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MintGreen
                            )
                        }
                    }
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MintGreen,
                        trackColor = MidnightBorder
                    )
                }

                is ImportUiState.GeneratedSuccess -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MintGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${importState.courseTitle} prêt !",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "${importState.cardCount} fiches • ${importState.quizCount} questions de quiz sauvegardées hors ligne",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MintGreen
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetImport,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MidnightBorder)
                        ) {
                            Text("Fermer", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                onOpenCourseInScroll(importState.courseId)
                                onResetImport()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_generated_scroll_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LuminousViolet,
                                contentColor = MidnightNavy
                            )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lancer Study Scroll", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is ImportUiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = CoralError,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Impossible de finaliser",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoralError
                            )
                            Text(
                                text = importState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetImport,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MidnightBorder)
                        ) {
                            Text("Fermer", color = TextSecondary)
                        }
                        if (importState.lastExtraction != null) {
                            Button(
                                onClick = onGenerateCardsClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminousViolet,
                                    contentColor = MidnightNavy
                                )
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Réessayer l'IA", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String) {
    Surface(
        color = MidnightCard,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MidnightBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard),
        border = BorderStroke(1.dp, MidnightBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = containerColor,
                shape = CircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextWhite
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun RecentCourseCard(
    course: CourseEntity,
    cardCount: Int,
    knownCount: Int,
    onClick: () -> Unit
) {
    val progress = if (cardCount == 0) 0f else knownCount.toFloat() / cardCount.toFloat()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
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
                color = VioletContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = VioletBright
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${course.subject} • $cardCount fiches • ${(progress * 100).toInt()}% maîtrisé",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MintGreen,
                    trackColor = MidnightBorder
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Ouvrir la révision",
                tint = LuminousViolet
            )
        }
    }
}
