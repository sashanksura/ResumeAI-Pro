package com.resumeai.pro.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resumeai.pro.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // ── Email Auth ────────────────────────────────────────────────────────────

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Please enter your email and password.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _authState.value = AuthState.Loading
            authRepository.signInWithEmail(email, password)
                .onSuccess { _authState.value = AuthState.Authenticated }
                .onFailure { e -> _authState.value = AuthState.Error(e.message ?: "Sign-in failed") }
            _isLoading.value = false
        }
    }

    fun signUpWithEmail(email: String, password: String) {
        if (email.isBlank()) {
            _authState.value = AuthState.Error("Please enter your email address.")
            return
        }
        if (password.length < 6) {
            _authState.value = AuthState.Error("Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _authState.value = AuthState.Loading
            authRepository.signUpWithEmail(email, password)
                .onSuccess {
                    _authState.value = AuthState.Authenticated
                }
                .onFailure { e ->
                    val msg = e.message ?: ""
                    if (msg.startsWith("VERIFY:")) {
                        // Email verification required — show OTP dialog
                        val pendingEmail = msg.removePrefix("VERIFY:")
                        _authState.value = AuthState.AwaitingOtp(pendingEmail)
                    } else {
                        _authState.value = AuthState.Error(msg)
                    }
                }
            _isLoading.value = false
        }
    }

    fun verifyEmailOtp(email: String, otp: String) {
        if (otp.length != 6) {
            _authState.value = AuthState.Error("Please enter the 6-digit code from your email.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            authRepository.verifyEmailOtp(email, otp)
                .onSuccess { _authState.value = AuthState.Authenticated }
                .onFailure { e -> _authState.value = AuthState.Error(e.message ?: "Invalid code.") }
            _isLoading.value = false
        }
    }

    // ── Google OAuth (Firebase Provider flow) ──────────────────────────────────

    /**
     * Start the native Firebase Google sign in flow by opening Chrome Custom Tabs.
     */
    fun startGoogleSignIn(activity: android.app.Activity) {
        viewModelScope.launch {
            _isLoading.value = true
            _authState.value = AuthState.Loading
            authRepository.startGoogleSignIn(activity)
                .onSuccess { _authState.value = AuthState.Authenticated }
                .onFailure { e -> _authState.value = AuthState.Error(e.message ?: "Google sign-in failed.") }
            _isLoading.value = false
        }
    }

    fun sendPasswordResetEmail(email: String) {
        if (email.isBlank()) {
            _authState.value = AuthState.Error("Please enter your email address.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _authState.value = AuthState.Loading
            authRepository.sendPasswordResetEmail(email)
                .onSuccess {
                    _authState.value = AuthState.PasswordResetSent(email)
                }
                .onFailure { e ->
                    _authState.value = AuthState.Error(e.message ?: "Failed to send reset email.")
                }
            _isLoading.value = false
        }
    }

    // ── Misc ──────────────────────────────────────────────────────────────────

    fun signOut() {
        _authState.value = AuthState.SignedOut
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    fun clearError() {
        _authState.value = AuthState.Idle
    }

    fun backToIdle() {
        _authState.value = AuthState.Idle
    }
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Authenticated : AuthState()
    object SignedOut : AuthState()
    /** Email verification OTP was sent — show OTP dialog with this email. */
    data class AwaitingOtp(val email: String) : AuthState()
    /** Open this Google auth URL in Chrome Custom Tabs. */
    data class GoogleOAuthUrl(val url: String) : AuthState()
    data class PasswordResetSent(val email: String) : AuthState()
    data class Error(val message: String) : AuthState()
}
