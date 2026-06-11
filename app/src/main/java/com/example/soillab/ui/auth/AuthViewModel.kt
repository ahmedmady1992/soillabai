package com.example.soillab.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.example.soillab.sync.FirestoreSyncManager
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    data class Error(val message: String) : AuthState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val userManager: UserManager,
    private val syncManager: FirestoreSyncManager
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state = _state.asStateFlow()

    fun signIn(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _state.value = AuthState.Error("Please fill all fields")
            return
        }
        
        viewModelScope.launch {
            _state.value = AuthState.Loading
            try {
                auth.signInWithEmailAndPassword(email, pass).await()
                
                // Trigger initial data pull on login
                syncManager.pullInitialData(auth.currentUser?.uid ?: "")

                _state.value = AuthState.Success
            } catch (e: Exception) {
                _state.value = AuthState.Error(e.localizedMessage ?: "Login failed")
            }
        }
    }

    fun signUp(email: String, pass: String, displayName: String) {
        if (email.isBlank() || pass.isBlank() || displayName.isBlank()) {
            _state.value = AuthState.Error("Please fill all fields")
            return
        }

        viewModelScope.launch {
            _state.value = AuthState.Loading
            try {
                val result = auth.createUserWithEmailAndPassword(email, pass).await()
                // Set the display name immediately after account creation
                result.user?.updateProfile(userProfileChangeRequest {
                    this.displayName = displayName
                })?.await()
                _state.value = AuthState.Success
            } catch (e: Exception) {
                _state.value = AuthState.Error(e.localizedMessage ?: "Sign up failed")
            }
        }
    }

    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _state.value = AuthState.Loading
            try {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val result = auth.signInWithCredential(credential).await()
                
                // Trigger initial data pull on successful Google login
                syncManager.pullInitialData(result.user?.uid ?: "")

                _state.value = AuthState.Success
            } catch (e: Exception) {
                _state.value = AuthState.Error(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    fun resetState() {
        _state.value = AuthState.Idle
    }
}
