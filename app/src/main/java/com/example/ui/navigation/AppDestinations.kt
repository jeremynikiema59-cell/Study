package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SwipeVertical
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.SwipeVertical
import androidx.compose.ui.graphics.vector.ImageVector

enum class StudyTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Accueil", Icons.Filled.Home, Icons.Outlined.Home),
    SCROLL("scroll", "Scroll", Icons.Filled.SwipeVertical, Icons.Outlined.SwipeVertical),
    QUIZ("quiz", "Quiz", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    LIBRARY("library", "Cours", Icons.Filled.Folder, Icons.Outlined.Folder),
    DASHBOARD("dashboard", "Progrès", Icons.Filled.BarChart, Icons.Outlined.BarChart)
}

val SUBJECT_PRESETS = listOf(
    "Auto (IA)",
    "Mathématiques",
    "Physique",
    "Informatique",
    "SVT",
    "Histoire",
    "Droit",
    "Économie",
    "Langues",
    "Général"
)
