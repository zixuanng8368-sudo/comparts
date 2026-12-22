package com.example.comparts.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.comparts.data.repository.AuthRepository
import com.example.comparts.util.loginValidationError
import com.example.comparts.util.mapAuthThrowableToMessage
import com.example.comparts.util.passwordValidationError
import com.example.comparts.util.signupValidationError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    private val repository = AuthRepository()
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState

    private val _profileState = MutableStateFlow<AuthState>(AuthState.Idle)
    val profileState: StateFlow<AuthState> = _profileState

    private val _passwordState = MutableStateFlow<AuthState>(AuthState.Idle)
    val passwordState: StateFlow<AuthState> = _passwordState

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
    }

    fun signUp(email: String, password: String, username: String) {
        if (_authState.value is AuthState.Loading) return
        signupValidationError(email, password, username)?.let {
            _authState.value = AuthState.Error(it)
            return
        }
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                repository.signUp(email.trim(), password, username.trim())
                _authState.value = if (repository.getCurrentUser() == null) {
                    AuthState.ConfirmationRequired
                } else {
                    AuthState.Success
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _authState.value = AuthState.Error(mapAuthThrowableToMessage(e))
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (_authState.value is AuthState.Loading) return
        loginValidationError(email, password)?.let {
            _authState.value = AuthState.Error(it)
            return
        }
        runOperation(_authState) { repository.signIn(email.trim(), password) }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                repository.signOut()
                _authState.value = AuthState.Idle
                _profileState.value = AuthState.Idle
                _passwordState.value = AuthState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _authState.value = AuthState.Error(mapAuthThrowableToMessage(e))
            }
        }
    }

    fun currentUser() = repository.getCurrentUser()

    fun updateUsername(username: String) {
        if (_profileState.value is AuthState.Loading) return
        if (username.isBlank()) {
            _profileState.value = AuthState.Error("Username cannot be empty.")
            return
        }
        runOperation(_profileState) { repository.updateUsername(username.trim()) }
    }

    fun resetProfileState() {
        if (_profileState.value !is AuthState.Loading) _profileState.value = AuthState.Idle
    }

    fun updatePassword(current: String, new: String, confirmation: String) {
        if (_passwordState.value is AuthState.Loading) return
        passwordValidationError(current, new, confirmation)?.let {
            _passwordState.value = AuthState.Error(it)
            return
        }
        runOperation(_passwordState) { repository.updatePassword(current, new) }
    }

    fun resetPasswordState() {
        if (_passwordState.value !is AuthState.Loading) _passwordState.value = AuthState.Idle
    }

    private fun runOperation(state: MutableStateFlow<AuthState>, action: suspend () -> Unit) {
        if (state.value is AuthState.Loading) return
        state.value = AuthState.Loading
        viewModelScope.launch {
            try {
                action()
                state.value = AuthState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.value = AuthState.Error(mapAuthThrowableToMessage(e))
            }
        }
    }

    suspend fun getFullUser() = repository.retrieveUser()
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    object ConfirmationRequired : AuthState()
    data class Error(val message: String) : AuthState()
}
