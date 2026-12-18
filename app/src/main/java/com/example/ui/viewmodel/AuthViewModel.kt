package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.KlsRepository
import com.example.model.AppUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: AppUser) : AuthSessionState
}

class AuthViewModel(private val repository: KlsRepository) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private var lastSyncedUid: String? = null
    private var signInInProgress = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionState: StateFlow<AuthSessionState> = repository.authStateFlow()
        .flatMapLatest { firebaseUser ->
            if (firebaseUser == null) {
                lastSyncedUid = null
                flowOf(AuthSessionState.Unauthenticated)
            } else {
                if (!signInInProgress && lastSyncedUid != firebaseUser.uid) {
                    lastSyncedUid = firebaseUser.uid
                    viewModelScope.launch {
                        repository.syncSignedInUser(firebaseUser)
                    }
                }
                repository.observeUserSessionProfile(
                    uid = firebaseUser.uid,
                    email = firebaseUser.email,
                    fallbackName = firebaseUser.displayName
                ).map { appUser ->
                    AuthSessionState.Authenticated(appUser)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AuthSessionState.Loading
        )

    fun clearMessage() {
        _authMessage.value = null
    }

    fun showError(message: String) {
        _authMessage.value = message
    }

    fun setBusy(busy: Boolean) {
        _isBusy.value = busy
    }

    fun signInWithGoogleIdToken(idToken: String) {
        viewModelScope.launch {
            signInInProgress = true
            _isBusy.value = true
            _authMessage.value = null
            try {
                repository.signInWithGoogleIdToken(idToken)
                    .onSuccess { user ->
                        lastSyncedUid = user.uid
                    }
                    .onFailure {
                        _authMessage.value = it.localizedMessage ?: "Google sign-in failed"
                    }
            } finally {
                signInInProgress = false
                _isBusy.value = false
            }
        }
    }

    fun signOut() {
        lastSyncedUid = null
        repository.signOut()
    }

    class Factory(private val repository: KlsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository) as T
        }
    }
}
