package com.mavik.vital.ui.signin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mavik.vital.data.AppContainer
import com.mavik.vital.data.auth.AuthRepository
import kotlinx.coroutines.launch

data class SignInUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
)

class SignInViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    var uiState by mutableStateOf(SignInUiState())
        private set

    fun signInWithGoogle() {
        if (uiState.isLoading) return
        viewModelScope.launch {
            uiState = SignInUiState(isLoading = true)
            authRepository.signInWithGoogle()
                .onSuccess { uiState = SignInUiState(isLoading = false) }
                .onFailure { e ->
                    uiState = if (e is GetCredentialCancellationException) {
                        SignInUiState(isLoading = false)
                    } else {
                        SignInUiState(isLoading = false, error = e.message ?: "Sign-in failed")
                    }
                }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { SignInViewModel(container.authRepository) }
        }
    }
}
