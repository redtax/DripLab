package com.driplab.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.driplab.app.core.theme.DripLabTheme
import com.driplab.app.core.theme.ThemeManager
import com.driplab.app.data.ActiveMethodSession
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.ui.bean.BeanCellarScreen
import com.driplab.app.ui.bean.BeanEditScreen
import com.driplab.app.ui.frenchpress.FrenchPressBrewScreen
import com.driplab.app.ui.frenchpress.FrenchPressNoteEditScreen
import com.driplab.app.ui.frenchpress.FrenchPressRecipeEditScreen
import com.driplab.app.ui.frenchpress.FrenchPressRecipeScreen
import com.driplab.app.ui.home.HomeScreen
import com.driplab.app.ui.mokapot.MokaPotBrewScreen
import com.driplab.app.ui.mokapot.MokaPotNoteEditScreen
import com.driplab.app.ui.mokapot.MokaPotRecipeEditScreen
import com.driplab.app.ui.mokapot.MokaPotRecipeScreen
import com.driplab.app.ui.navigation.ROUTE_BEAN_CELLAR
import com.driplab.app.ui.navigation.ROUTE_BEAN_EDIT
import com.driplab.app.ui.navigation.ROUTE_FRENCH_PRESS_BREW
import com.driplab.app.ui.navigation.ROUTE_FRENCH_PRESS_NOTE_EDIT
import com.driplab.app.ui.navigation.ROUTE_FRENCH_PRESS_RECIPES
import com.driplab.app.ui.navigation.ROUTE_FRENCH_PRESS_RECIPE_EDIT
import com.driplab.app.ui.navigation.ROUTE_MOKA_POT_BREW
import com.driplab.app.ui.navigation.ROUTE_MOKA_POT_NOTE_EDIT
import com.driplab.app.ui.navigation.ROUTE_MOKA_POT_RECIPES
import com.driplab.app.ui.navigation.ROUTE_MOKA_POT_RECIPE_EDIT
import com.driplab.app.ui.navigation.ROUTE_PORTABLE_COFFEE_BREW
import com.driplab.app.ui.navigation.ROUTE_PORTABLE_COFFEE_NOTE_EDIT
import com.driplab.app.ui.navigation.ROUTE_PORTABLE_COFFEE_RECIPES
import com.driplab.app.ui.navigation.ROUTE_PORTABLE_COFFEE_RECIPE_EDIT
import com.driplab.app.ui.portable.PortableCoffeeBrewScreen
import com.driplab.app.ui.portable.PortableCoffeeNoteEditScreen
import com.driplab.app.ui.portable.PortableCoffeeRecipeEditScreen
import com.driplab.app.ui.portable.PortableCoffeeRecipeScreen
import com.driplab.app.ui.navigation.ROUTE_POUR_OVER_NOTE_EDIT
import com.driplab.app.ui.pourover.PourOverNoteEditScreen
import com.driplab.app.ui.navigation.ROUTE_VIETNAM_DRIP_BREW
import com.driplab.app.ui.navigation.ROUTE_VIETNAM_DRIP_NOTE_EDIT
import com.driplab.app.ui.navigation.ROUTE_VIETNAM_DRIP_RECIPES
import com.driplab.app.ui.navigation.ROUTE_VIETNAM_DRIP_RECIPE_EDIT
import com.driplab.app.ui.navigation.Screen
import com.driplab.app.ui.navigation.bottomNavItems
import com.driplab.app.ui.note.NoteScreen
import com.driplab.app.ui.pourover.PourOverScreen
import com.driplab.app.ui.recipe.RecipeEditScreen
import com.driplab.app.ui.recipe.RecipeScreen
import com.driplab.app.ui.settings.SettingsScreen
import com.driplab.app.ui.vietnamdrip.VietnameseDripBrewScreen
import com.driplab.app.ui.vietnamdrip.VietnameseDripNoteEditScreen
import com.driplab.app.ui.vietnamdrip.VietnameseDripRecipeEditScreen
import com.driplab.app.ui.vietnamdrip.VietnameseDripRecipeScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var activeMethodSession: ActiveMethodSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appTheme by themeManager.state.collectAsState()
            val activeMethod by activeMethodSession.activeMethod.collectAsState()
            val brewInProgress by activeMethodSession.brewInProgress.collectAsState()
            DripLabTheme(theme = appTheme.theme, darkTheme = appTheme.darkTheme) {
                DripLabApp(
                    activeMethod = activeMethod,
                    brewInProgress = brewInProgress,
                    onSwitchMethod = {
                        activeMethodSession.setBrewInProgress(false)
                        activeMethodSession.setActiveMethod(it)
                    }
                )
            }
        }
    }
}

@Composable
fun DripLabApp(
    activeMethod: BrewMethod = BrewMethod.POUR_OVER,
    brewInProgress: Boolean = false,
    onSwitchMethod: (BrewMethod) -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun recipeRouteFor(method: BrewMethod): String = when (method) {
        BrewMethod.FRENCH_PRESS -> ROUTE_FRENCH_PRESS_RECIPES
        BrewMethod.MOKA_POT -> ROUTE_MOKA_POT_RECIPES
        BrewMethod.VIETNAM_DRIP -> ROUTE_VIETNAM_DRIP_RECIPES
        BrewMethod.PORTABLE_COFFEE -> ROUTE_PORTABLE_COFFEE_RECIPES
        else -> Screen.Recipe.route
    }

    fun brewRouteFor(method: BrewMethod): String = when (method) {
        BrewMethod.FRENCH_PRESS -> ROUTE_FRENCH_PRESS_BREW
        BrewMethod.MOKA_POT -> ROUTE_MOKA_POT_BREW
        BrewMethod.VIETNAM_DRIP -> ROUTE_VIETNAM_DRIP_BREW
        BrewMethod.PORTABLE_COFFEE -> ROUTE_PORTABLE_COFFEE_BREW
        else -> Screen.Brew.route
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { screen ->
                    val selected = when (screen.route) {
                        Screen.Recipe.route -> currentRoute == Screen.Recipe.route ||
                            currentRoute == ROUTE_FRENCH_PRESS_RECIPES ||
                            currentRoute == ROUTE_MOKA_POT_RECIPES ||
                            currentRoute == ROUTE_VIETNAM_DRIP_RECIPES ||
                            currentRoute == ROUTE_PORTABLE_COFFEE_RECIPES
                        Screen.Brew.route -> currentRoute == Screen.Brew.route ||
                            currentRoute == ROUTE_FRENCH_PRESS_BREW ||
                            currentRoute == ROUTE_MOKA_POT_BREW ||
                            currentRoute == ROUTE_VIETNAM_DRIP_BREW ||
                            currentRoute == ROUTE_PORTABLE_COFFEE_BREW
                        else -> currentRoute == screen.route ||
                            (screen.route == Screen.Settings.route && (currentRoute == ROUTE_BEAN_CELLAR || currentRoute == ROUTE_BEAN_EDIT))
                    }
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = selected,
                        onClick = {
                            when (screen.route) {
                                Screen.Home.route -> navController.popBackStack(Screen.Home.route, inclusive = false)
                                Screen.Recipe.route -> navController.navigate(recipeRouteFor(activeMethod)) {
                                    popUpTo(Screen.Home.route) {
                                        inclusive = false
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                Screen.Brew.route -> navController.navigate(brewRouteFor(activeMethod)) {
                                    popUpTo(Screen.Home.route) {
                                        inclusive = false
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                else -> navController.navigate(screen.route) {
                                    popUpTo(Screen.Home.route) {
                                        inclusive = false
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    activeMethod = activeMethod,
                    brewInProgress = brewInProgress,
                    onSelectMethod = { method ->
                        val switching = method != activeMethod
                        onSwitchMethod(method)
                        navController.navigate(brewRouteFor(method)) {
                            popUpTo(Screen.Home.route) {
                                inclusive = false
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = !switching
                        }
                    }
                )
            }
            composable(Screen.Recipe.route) {
                RecipeScreen(
                    onBack = { navController.popBackStack() },
                    onEditRecipe = { recipeId -> navController.navigate("recipe_edit/$recipeId") },
                    onEditImported = { json -> navController.navigate("recipe_edit/0?importedJson=${Uri.encode(json)}") }
                )
            }
            composable(
                "recipe_edit/{recipeId}?importedJson={importedJson}",
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("importedJson") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
                val importedJson = backStackEntry.arguments?.getString("importedJson")
                RecipeEditScreen(
                    recipeId = recipeId,
                    importedJson = importedJson,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Brew.route) { PourOverScreen() }
            composable(ROUTE_FRENCH_PRESS_BREW) {
                FrenchPressBrewScreen(
                    onOpenRecipeLibrary = { navController.navigate(ROUTE_FRENCH_PRESS_RECIPES) }
                )
            }
            composable(ROUTE_MOKA_POT_BREW) {
                MokaPotBrewScreen(
                    onOpenRecipeLibrary = { navController.navigate(ROUTE_MOKA_POT_RECIPES) }
                )
            }
            composable(ROUTE_MOKA_POT_RECIPES) {
                MokaPotRecipeScreen(
                    onBack = { navController.popBackStack() },
                    onEditRecipe = { recipeId -> navController.navigate("moka_pot_recipe_edit/$recipeId") },
                    onEditImported = { json -> navController.navigate("moka_pot_recipe_edit/0?importedJson=${Uri.encode(json)}") }
                )
            }
            composable(
                ROUTE_MOKA_POT_RECIPE_EDIT,
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("importedJson") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
                val importedJson = backStackEntry.arguments?.getString("importedJson")
                MokaPotRecipeEditScreen(
                    recipeId = recipeId,
                    importedJson = importedJson,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                ROUTE_MOKA_POT_NOTE_EDIT,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                MokaPotNoteEditScreen(
                    noteId = noteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                ROUTE_POUR_OVER_NOTE_EDIT,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                PourOverNoteEditScreen(
                    noteId = noteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_PORTABLE_COFFEE_BREW) {
                PortableCoffeeBrewScreen(
                    onOpenRecipeLibrary = { navController.navigate(ROUTE_PORTABLE_COFFEE_RECIPES) }
                )
            }
            composable(ROUTE_PORTABLE_COFFEE_RECIPES) {
                PortableCoffeeRecipeScreen(
                    onBack = { navController.popBackStack() },
                    onEditRecipe = { recipeId -> navController.navigate("portable_coffee_recipe_edit/$recipeId") },
                    onEditImported = { json -> navController.navigate("portable_coffee_recipe_edit/0?importedJson=${Uri.encode(json)}") }
                )
            }
            composable(
                ROUTE_PORTABLE_COFFEE_RECIPE_EDIT,
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("importedJson") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
                val importedJson = backStackEntry.arguments?.getString("importedJson")
                PortableCoffeeRecipeEditScreen(
                    recipeId = recipeId,
                    importedJson = importedJson,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                ROUTE_PORTABLE_COFFEE_NOTE_EDIT,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                PortableCoffeeNoteEditScreen(
                    noteId = noteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_VIETNAM_DRIP_BREW) {
                VietnameseDripBrewScreen(
                    onOpenRecipeLibrary = { navController.navigate(ROUTE_VIETNAM_DRIP_RECIPES) }
                )
            }
            composable(ROUTE_VIETNAM_DRIP_RECIPES) {
                VietnameseDripRecipeScreen(
                    onBack = { navController.popBackStack() },
                    onEditRecipe = { recipeId -> navController.navigate("vietnamese_drip_recipe_edit/$recipeId") },
                    onEditImported = { json -> navController.navigate("vietnamese_drip_recipe_edit/0?importedJson=${Uri.encode(json)}") }
                )
            }
            composable(
                ROUTE_VIETNAM_DRIP_RECIPE_EDIT,
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("importedJson") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
                val importedJson = backStackEntry.arguments?.getString("importedJson")
                VietnameseDripRecipeEditScreen(
                    recipeId = recipeId,
                    importedJson = importedJson,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                ROUTE_VIETNAM_DRIP_NOTE_EDIT,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                VietnameseDripNoteEditScreen(
                    noteId = noteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_FRENCH_PRESS_RECIPES) {
                FrenchPressRecipeScreen(
                    onBack = { navController.popBackStack() },
                    onEditRecipe = { recipeId -> navController.navigate("french_press_recipe_edit/$recipeId") },
                    onEditImported = { json -> navController.navigate("french_press_recipe_edit/0?importedJson=${Uri.encode(json)}") }
                )
            }
            composable(
                ROUTE_FRENCH_PRESS_RECIPE_EDIT,
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("importedJson") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
                val importedJson = backStackEntry.arguments?.getString("importedJson")
                FrenchPressRecipeEditScreen(
                    recipeId = recipeId,
                    importedJson = importedJson,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                ROUTE_FRENCH_PRESS_NOTE_EDIT,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                FrenchPressNoteEditScreen(
                    noteId = noteId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Note.route) {
                NoteScreen(
                    onEditFrenchPressNote = { noteId ->
                        navController.navigate("french_press_note_edit/$noteId")
                    },
                    onEditVietnameseDripNote = { noteId ->
                        navController.navigate("vietnamese_drip_note_edit/$noteId")
                    },
                    onEditMokaPotNote = { noteId ->
                        navController.navigate("moka_pot_note_edit/$noteId")
                    },
                    onEditPortableCoffeeNote = { noteId ->
                        navController.navigate("portable_coffee_note_edit/$noteId")
                    },
                    onEditPourOverNote = { noteId ->
                        navController.navigate("pour_over_note_edit/$noteId")
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(onOpenBeanCellar = { navController.navigate(ROUTE_BEAN_CELLAR) })
            }
            composable(ROUTE_BEAN_CELLAR) {
                BeanCellarScreen(
                    onBack = { navController.popBackStack() },
                    onAddBean = { navController.navigate("bean_edit/0") },
                    onEditBean = { beanId -> navController.navigate("bean_edit/$beanId") }
                )
            }
            composable(
                ROUTE_BEAN_EDIT,
                arguments = listOf(
                    navArgument("beanId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val beanId = backStackEntry.arguments?.getLong("beanId") ?: 0L
                BeanEditScreen(
                    beanId = beanId,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}