package com.driplab.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Screen("home", "首页", Icons.Default.Home)
    data object Recipe : Screen("recipe", "配方", Icons.AutoMirrored.Filled.LibraryBooks)
    data object Brew : Screen("brew", "冲煮", Icons.Default.Timer)
    data object Note : Screen("note", "笔记", Icons.Default.Coffee)
    data object Settings : Screen("settings", "我的", Icons.Default.Person)
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Recipe,
    Screen.Brew,
    Screen.Note,
    Screen.Settings
)

const val ROUTE_FRENCH_PRESS_BREW = "french_press_brew"
const val ROUTE_FRENCH_PRESS_RECIPES = "french_press_recipes"
const val ROUTE_FRENCH_PRESS_RECIPE_EDIT = "french_press_recipe_edit/{recipeId}?importedJson={importedJson}"
const val ROUTE_FRENCH_PRESS_NOTE_EDIT = "french_press_note_edit/{noteId}"

const val ROUTE_VIETNAM_DRIP_BREW = "vietnamese_drip_brew"
const val ROUTE_VIETNAM_DRIP_RECIPES = "vietnamese_drip_recipes"
const val ROUTE_VIETNAM_DRIP_RECIPE_EDIT = "vietnamese_drip_recipe_edit/{recipeId}?importedJson={importedJson}"
const val ROUTE_VIETNAM_DRIP_NOTE_EDIT = "vietnamese_drip_note_edit/{noteId}"

const val ROUTE_MOKA_POT_BREW = "moka_pot_brew"
const val ROUTE_MOKA_POT_RECIPES = "moka_pot_recipes"
const val ROUTE_MOKA_POT_RECIPE_EDIT = "moka_pot_recipe_edit/{recipeId}?importedJson={importedJson}"
const val ROUTE_MOKA_POT_NOTE_EDIT = "moka_pot_note_edit/{noteId}"

const val ROUTE_PORTABLE_COFFEE_BREW = "portable_coffee_brew"
const val ROUTE_PORTABLE_COFFEE_RECIPES = "portable_coffee_recipes"
const val ROUTE_PORTABLE_COFFEE_RECIPE_EDIT = "portable_coffee_recipe_edit/{recipeId}?importedJson={importedJson}"
const val ROUTE_PORTABLE_COFFEE_NOTE_EDIT = "portable_coffee_note_edit/{noteId}"

const val ROUTE_POUR_OVER_NOTE_EDIT = "pour_over_note_edit/{noteId}"

const val ROUTE_BEAN_CELLAR = "bean_cellar"
const val ROUTE_BEAN_EDIT = "bean_edit/{beanId}"