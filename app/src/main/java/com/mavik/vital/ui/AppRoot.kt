package com.mavik.vital.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.main.MainShell
import com.mavik.vital.ui.signin.SignInScreen

/**
 * Root of the app: shows the sign-in screen when signed out,
 * otherwise the main shell (Today · History · Insights · Settings).
 */
@Composable
fun AppRoot(container: AppContainer) {
    val currentUser = container.authRepository.currentUser.collectAsState().value

    if (currentUser == null) {
        SignInScreen(container = container)
    } else {
        MainShell(uid = currentUser.uid, container = container)
    }
}
