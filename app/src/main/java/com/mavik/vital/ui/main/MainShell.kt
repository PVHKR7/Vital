package com.mavik.vital.ui.main

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.body.BodyScreen
import com.mavik.vital.ui.body.CheckInScreen
import com.mavik.vital.ui.insights.InsightsScreen
import com.mavik.vital.ui.settings.SettingsScreen
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalMotion
import com.mavik.vital.ui.theme.rememberAnimatorScale
import com.mavik.vital.ui.today.TodayScreen

private object Routes {
    const val Today = "today"
    const val Insights = "insights"
    const val Settings = "settings"
    const val Body = "body"
    const val CheckIn = "checkIn"
}

@Composable
fun MainShell(uid: String, container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val hideBottomBar = route == Routes.CheckIn
    val selected = when {
        route == Routes.Today || route == Routes.CheckIn -> MainTab.Today
        route == Routes.Insights || route == Routes.Body -> MainTab.Insights
        else -> MainTab.Settings
    }
    val colors = LocalVitalColors.current
    val animScale = rememberAnimatorScale()
    val tabMs = if (animScale == 0f) 0 else VitalMotion.StandardMs
    val pushMs = if (animScale == 0f) 0 else VitalMotion.EmphasizedMs
    val slidePx = with(LocalDensity.current) { 24.dp.roundToPx() }

    Scaffold(
        containerColor = colors.bg,
        bottomBar = {
            if (!hideBottomBar) {
                VitalBottomBar(
                    selected = selected,
                    onSelect = { tab ->
                        val dest = when (tab) {
                            MainTab.Today -> Routes.Today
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
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.Today,
            modifier = Modifier.padding(padding),
            enterTransition = {
                fadeIn(tween(tabMs, easing = VitalMotion.standardEasing))
            },
            exitTransition = {
                fadeOut(tween(tabMs, easing = VitalMotion.standardEasing))
            },
            popEnterTransition = {
                fadeIn(tween(tabMs, easing = VitalMotion.standardEasing))
            },
            popExitTransition = {
                fadeOut(tween(tabMs, easing = VitalMotion.standardEasing))
            },
        ) {
            composable(Routes.Today) {
                TodayScreen(
                    uid = uid,
                    container = container,
                    onStartCheckIn = { nav.navigate(Routes.CheckIn) },
                )
            }
            composable(Routes.Insights) {
                InsightsScreen(
                    uid = uid,
                    container = container,
                    onOpenBody = { nav.navigate(Routes.Body) },
                )
            }
            composable(
                Routes.Body,
                enterTransition = {
                    fadeIn(tween(pushMs, easing = VitalMotion.enterEasing)) +
                        slideInVertically(tween(pushMs, easing = VitalMotion.enterEasing)) { slidePx }
                },
                exitTransition = {
                    fadeOut(tween(pushMs, easing = VitalMotion.exitEasing)) +
                        slideOutVertically(tween(pushMs, easing = VitalMotion.exitEasing)) { slidePx }
                },
                popEnterTransition = {
                    fadeIn(tween(pushMs, easing = VitalMotion.enterEasing))
                },
                popExitTransition = {
                    fadeOut(tween(pushMs, easing = VitalMotion.exitEasing)) +
                        slideOutVertically(tween(pushMs, easing = VitalMotion.exitEasing)) { slidePx }
                },
            ) {
                BodyScreen(
                    uid = uid,
                    container = container,
                    onBack = { nav.popBackStack() },
                    onStartCheckIn = { nav.navigate(Routes.CheckIn) },
                )
            }
            composable(
                Routes.CheckIn,
                enterTransition = {
                    fadeIn(tween(pushMs, easing = VitalMotion.enterEasing)) +
                        slideInVertically(tween(pushMs, easing = VitalMotion.enterEasing)) { slidePx }
                },
                exitTransition = {
                    fadeOut(tween(pushMs, easing = VitalMotion.exitEasing)) +
                        slideOutVertically(tween(pushMs, easing = VitalMotion.exitEasing)) { slidePx }
                },
            ) {
                CheckInScreen(
                    uid = uid,
                    container = container,
                    onDone = {
                        nav.popBackStack()
                        nav.navigate(Routes.Body) {
                            launchSingleTop = true
                        }
                    },
                    onCancel = { nav.popBackStack() },
                )
            }
            composable(Routes.Settings) {
                SettingsScreen(uid = uid, container = container)
            }
        }
    }
}
