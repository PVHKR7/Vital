package com.mavik.vital.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.body.BodyScreen
import com.mavik.vital.ui.body.CheckInScreen
import com.mavik.vital.ui.insights.InsightsScreen
import com.mavik.vital.ui.settings.SettingsScreen
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalMotion
import com.mavik.vital.ui.theme.rememberAnimatorScale
import com.mavik.vital.ui.today.TodayScreen
import kotlinx.coroutines.launch

private enum class PushScreen {
    Body,
    CheckIn,
}

@Composable
fun MainShell(uid: String, container: AppContainer) {
    val colors = LocalVitalColors.current
    val animScale = rememberAnimatorScale()
    val tabMs = if (animScale == 0f) 0 else VitalMotion.StandardMs
    val pushMs = if (animScale == 0f) 0 else VitalMotion.EmphasizedMs
    val slidePx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = MainTab.Today.ordinal,
        pageCount = { MainTab.entries.size },
    )
    var pushStack by remember { mutableStateOf<List<PushScreen>>(emptyList()) }
    val topPush = pushStack.lastOrNull()
    val selectedTab = MainTab.entries[pagerState.currentPage]

    fun goToTab(tab: MainTab) {
        pushStack = emptyList()
        scope.launch {
            if (tabMs == 0) {
                pagerState.scrollToPage(tab.ordinal)
            } else {
                pagerState.animateScrollToPage(
                    page = tab.ordinal,
                    animationSpec = tween(tabMs, easing = VitalMotion.standardEasing),
                )
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        bottomBar = {
            if (topPush != PushScreen.CheckIn) {
                VitalBottomBar(
                    selected = selectedTab,
                    onSelect = ::goToTab,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = pushStack.isEmpty(),
                beyondViewportPageCount = 1,
            ) { page ->
                when (MainTab.entries[page]) {
                    MainTab.Today -> {
                        val todayActive = pagerState.currentPage == MainTab.Today.ordinal
                        TodayScreen(
                            uid = uid,
                            container = container,
                            tabActive = todayActive,
                            onStartCheckIn = { pushStack = listOf(PushScreen.CheckIn) },
                        )
                    }
                    MainTab.Insights -> InsightsScreen(
                        uid = uid,
                        container = container,
                        onOpenBody = { pushStack = listOf(PushScreen.Body) },
                    )
                    MainTab.Settings -> SettingsScreen(uid = uid, container = container)
                }
            }

            // No fillMaxSize on the host — when stack is empty the content is zero-sized
            // so the pager underneath still receives touches.
            AnimatedContent(
                targetState = topPush,
                transitionSpec = {
                    val enter = fadeIn(tween(pushMs, easing = VitalMotion.enterEasing)) +
                        slideInVertically(tween(pushMs, easing = VitalMotion.enterEasing)) { slidePx }
                    val exit = fadeOut(tween(pushMs, easing = VitalMotion.exitEasing)) +
                        slideOutVertically(tween(pushMs, easing = VitalMotion.exitEasing)) { slidePx }
                    enter togetherWith exit
                },
                label = "push",
            ) { screen ->
                when (screen) {
                    PushScreen.Body -> Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.bg),
                    ) {
                        BodyScreen(
                            uid = uid,
                            container = container,
                            onBack = { pushStack = emptyList() },
                            onStartCheckIn = {
                                pushStack = listOf(PushScreen.Body, PushScreen.CheckIn)
                            },
                        )
                    }
                    PushScreen.CheckIn -> Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.bg),
                    ) {
                        CheckInScreen(
                            uid = uid,
                            container = container,
                            onDone = { pushStack = listOf(PushScreen.Body) },
                            onCancel = { pushStack = pushStack.dropLast(1) },
                        )
                    }
                    null -> Unit
                }
            }
        }
    }
}
