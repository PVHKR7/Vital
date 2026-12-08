package com.mavik.vital.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.main.MainShell
import com.mavik.vital.ui.signin.SignInScreen

/**
 * Root of the app: shows the sign-in screen when signed out,
 * otherwise the main shell (Today · Insights · Settings).
 */
@Composable
fun AppRoot(container: AppContainer) {
    val currentUser by container.authRepository.currentUser.collectAsStateWithLifecycle()

    if (currentUser == null) {
        SignInScreen(container = container)
    } else {
        MainShell(uid = currentUser!!.uid, container = container)
    }
}
