package com.example.soillab.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.Google
import io.github.jan.supabase.gotrue.providers.builtin.IDToken
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.example.soillab.sync.SupabaseSyncManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    object PasswordResetSent : AuthState()
    data class Error(val message: String) : AuthState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val userManager: UserManager,
    private val syncManager: SupabaseSyncManager
) : ViewModel() {

    private val auth = supabaseClient.auth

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
                auth.signInWith(Email) {
                    this.email = email
                    this.password = pass
                }
                
                // Trigger initial data pull on login
                syncManager.pullInitialData(auth.currentSessionOrNull()?.user?.id ?: "")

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
                auth.signUpWith(Email) {
                    this.email = email
                    this.password = pass
                    data = buildJsonObject {
                        put("display_name", displayName)
                    }
                }
                _state.value = AuthState.Success
            } catch (e: Exception) {
                _state.value = AuthState.Error(e.localizedMessage ?: "Sign up failed")
            }
        }
    }

    fun signInWithGoogle(idToken: String, nonce: String? = null) {
        viewModelScope.launch {
            _state.value = AuthState.Loading
            Log.d("AuthVm", "Attempting Supabase sign-in with token...")
            try {
                supabaseClient.auth.signInWith(IDToken) {
                    this.idToken = idToken
                    provider = Google
                    this.nonce = nonce
                }
                
                Log.d("AuthVm", "Supabase sign-in SUCCESS")
                
                // الانتقال للنجاح فوراً دون انتظار سحب البيانات
                _state.value = AuthState.Success

                // تشغيل سحب البيانات في كوروتين منفصل (في الخلفية)
                val userId = supabaseClient.auth.currentSessionOrNull()?.user?.id ?: ""
                if (userId.isNotBlank()) {
                    launch {
                        try {
                            syncManager.pullInitialData(userId)
                            Log.d("AuthVm", "Background data pull finished")
                        } catch (e: Exception) {
                            Log.e("AuthVm", "Background sync failed", e)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("AuthVm", "Supabase sign-in FAILED", e)
                _state.value = AuthState.Error(e.localizedMessage ?: "Google sign in failed")
            }
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank()) {
            _state.value = AuthState.Error("Please enter your email")
            return
        }

        viewModelScope.launch {
            _state.value = AuthState.Loading
            try {
                supabaseClient.auth.resetPasswordForEmail(email)
                _state.value = AuthState.PasswordResetSent
            } catch (e: Exception) {
                _state.value = AuthState.Error(e.localizedMessage ?: "Failed to send reset email")
            }
        }
    }

    fun updatePassword(newPassword: String) {
        viewModelScope.launch {
            _state.value = AuthState.Loading
            try {
                supabaseClient.auth.updateUser {
                    password = newPassword
                }
                _state.value = AuthState.Success
            } catch (e: Exception) {
                _state.value = AuthState.Error(e.localizedMessage ?: "Failed to update password")
            }
        }
    }

    fun resetState() {
        _state.value = AuthState.Idle
    }
}
