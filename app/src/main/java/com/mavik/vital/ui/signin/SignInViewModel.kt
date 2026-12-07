package com.mavik.vital.ui.signin

import android.util.Log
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
import com.mavik.vital.data.days.DayRepository
import kotlinx.coroutines.launch

data class SignInUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
)

class SignInViewModel(
    private val authRepository: AuthRepository,
    private val dayRepository: DayRepository,
) : ViewModel() {

    var uiState by mutableStateOf(SignInUiState())
        private set

    fun signInWithGoogle() {
        if (uiState.isLoading) return
        viewModelScope.launch {
            uiState = SignInUiState(isLoading = true)
            authRepository.signInWithGoogle()
                .onSuccess { user ->
                    uiState = SignInUiState(isLoading = false)
                    writeTestDay(user.uid)
                }
                .onFailure { e ->
                    uiState = if (e is GetCredentialCancellationException) {
                        SignInUiState(isLoading = false)
                    } else {
                        SignInUiState(isLoading = false, error = e.message ?: "Sign-in failed")
                    }
                }
        }
    }

    private suspend fun writeTestDay(uid: String) {
        dayRepository.writeTestDay(uid)
            .onFailure { e -> Log.w(TAG, "Test day document write failed", e) }
    }

    companion object {
        private const val TAG = "Vital"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SignInViewModel(
                    authRepository = container.authRepository,
                    dayRepository = container.dayRepository,
                )
            }
        }
    }
}
