package com.mavik.vital.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.mavik.vital.data.AppContainer
import com.mavik.vital.ui.signin.SignInScreen
import com.mavik.vital.ui.signedin.SignedInScreen

/**
 * Root of the app: shows the sign-in screen when signed out,
 * otherwise the signed-in screen.
 */
@Composable
fun AppRoot(container: AppContainer) {
    val currentUser = container.authRepository.currentUser.collectAsState().value

    if (currentUser == null) {
        SignInScreen(container = container)
    } else {
        SignedInScreen(
            user = currentUser,
            onSignOut = { container.authRepository.signOut() },
        )
    }
}
