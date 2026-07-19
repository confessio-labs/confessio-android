package com.hdgdev.confession.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.hdgdev.confession.ui.screen.confession.AbsolutionScreen
import com.hdgdev.confession.ui.screen.confession.ConfessionGuideScreen
import com.hdgdev.confession.ui.screen.confession.ConfessionMenuScreen
import com.hdgdev.confession.ui.screen.confession.ConfessionScreen
import com.hdgdev.confession.ui.screen.confession.ContritionScreen
import com.hdgdev.confession.ui.screen.confession.ExaminationConscienceScreen
import com.hdgdev.confession.ui.screen.confession.SatisfactionScreen
import com.hdgdev.confession.ui.screen.detail.ChurchDetailScreen
import com.hdgdev.confession.ui.screen.map.MapFirstScreen
import com.hdgdev.confession.ui.screen.settings.SettingsScreen

const val MAP_FIRST_ROUTE = "map_first"
const val CHURCH_DETAIL_ROUTE = "church_detail/{churchId}"
const val SETTINGS_ROUTE = "settings"
const val CONFESSION_MENU_ROUTE = "confession_menu"
const val CONFESSION_GUIDE_ROUTE = "confession_guide"
const val EXAMINATION_CONSCIENCE_ROUTE = "examination_conscience"
const val DOSSIER_CONTRITION = "dossier_contrition"
const val DOSSIER_CONFESSION = "dossier_confession"
const val DOSSIER_ABSOLUTION = "dossier_absolution"
const val DOSSIER_SATISFACTION = "dossier_satisfaction"

@Composable
fun ConfessionNavGraph(
    navController: NavHostController
) {
    NavHost(navController = navController, startDestination = MAP_FIRST_ROUTE) {

        // Écran principal : Map First
        composable(MAP_FIRST_ROUTE) {
            MapFirstScreen(
                onChurchDetailClick = { churchId ->
                    navController.navigate("church_detail/$churchId") {
                        launchSingleTop = true
                    }
                },
                onSettingsClick = {
                    navController.navigate(SETTINGS_ROUTE)
                },
                onConfessionClick = {
                    navController.navigate(CONFESSION_MENU_ROUTE)
                }
            )
        }

        // Détail d'une église
        composable(
            route = CHURCH_DETAIL_ROUTE,
            arguments = listOf(
                navArgument("churchId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val churchId = backStackEntry.arguments?.getString("churchId")
            if (!churchId.isNullOrEmpty()) {
                ChurchDetailScreen(
                    churchId = churchId,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }

        // Paramètres
        composable(SETTINGS_ROUTE) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // Menu Confession
        composable(CONFESSION_MENU_ROUTE) {
            ConfessionMenuScreen(
                onConfessionGuideClick = { navController.navigate(CONFESSION_GUIDE_ROUTE) },
                onExaminationClick = { navController.navigate(EXAMINATION_CONSCIENCE_ROUTE) },
                onContritionClick = { navController.navigate(DOSSIER_CONTRITION) },
                onConfessionStepClick = { navController.navigate(DOSSIER_CONFESSION) },
                onAbsolutionClick = { navController.navigate(DOSSIER_ABSOLUTION) },
                onSatisfactionClick = { navController.navigate(DOSSIER_SATISFACTION) },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Guides de confession
        composable(CONFESSION_GUIDE_ROUTE) {
            ConfessionGuideScreen(onBackClick = { navController.popBackStack() })
        }
        composable(EXAMINATION_CONSCIENCE_ROUTE) {
            ExaminationConscienceScreen(onBackClick = { navController.popBackStack() })
        }
        composable(DOSSIER_CONTRITION) {
            ContritionScreen(onBackClick = { navController.popBackStack() })
        }
        composable(DOSSIER_CONFESSION) {
            ConfessionScreen(onBackClick = { navController.popBackStack() })
        }
        composable(DOSSIER_ABSOLUTION) {
            AbsolutionScreen(onBackClick = { navController.popBackStack() })
        }
        composable(DOSSIER_SATISFACTION) {
            SatisfactionScreen(onBackClick = { navController.popBackStack() })
        }
    }
}