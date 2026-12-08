package com.mavik.vital.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.history.HistoryScreen
import com.mavik.vital.ui.insights.InsightsScreen
import com.mavik.vital.ui.settings.SettingsScreen
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.today.TodayScreen

private object Routes {
    const val Today = "today"
    const val Day = "day/{dayKey}"
    const val History = "history"
    const val Insights = "insights"
    const val Settings = "settings"

    fun day(dayKey: String) = "day/$dayKey"
}

@Composable
fun MainShell(uid: String, container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val selected = when {
        route == Routes.Today || route.startsWith("day/") -> MainTab.Today
        route == Routes.History -> MainTab.History
        route == Routes.Insights -> MainTab.Insights
        else -> MainTab.Settings
    }
    val colors = LocalVitalColors.current

    Scaffold(
        containerColor = colors.bg,
        bottomBar = {
            VitalBottomBar(
                selected = selected,
                onSelect = { tab ->
                    val dest = when (tab) {
                        MainTab.Today -> Routes.Today
                        MainTab.History -> Routes.History
                        MainTab.Insights -> Routes.Insights
                        MainTab.Settings -> Routes.Settings
                    }
                    nav.navigate(dest) {
                        popUpTo(Routes.Today) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.Today,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.Today) {
                TodayScreen(uid = uid, container = container)
            }
            composable(
                route = Routes.Day,
                arguments = listOf(navArgument("dayKey") { type = NavType.StringType }),
            ) { entry ->
                TodayScreen(
                    uid = uid,
                    container = container,
                    initialDayKey = entry.arguments?.getString("dayKey"),
                )
            }
            composable(Routes.History) {
                HistoryScreen(
                    uid = uid,
                    container = container,
                    onOpenDay = { dayKey ->
                        nav.navigate(Routes.day(dayKey)) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Routes.Insights) {
                InsightsScreen(uid = uid, container = container)
            }
            composable(Routes.Settings) {
                SettingsScreen(uid = uid, container = container)
            }
        }
    }
}
