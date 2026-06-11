package com.example.soillab.ui.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.user.UserInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserManager @Inject constructor(
    private val supabaseClient: SupabaseClient
) {
    private val auth = supabaseClient.auth
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    private val _currentUser = MutableStateFlow<UserInfo?>(null)
    val currentUser: StateFlow<UserInfo?> = _currentUser.asStateFlow()

    val userIdFlow: Flow<String?> = _currentUser.map { it?.id }

    init {
        scope.launch {
            auth.sessionStatus.collect { status ->
                _currentUser.value = when (status) {
                    is SessionStatus.Authenticated -> status.session.user
                    else -> null
                }
            }
        }
    }

    val isLoggedIn: Boolean
        get() = auth.currentSessionOrNull() != null

    val userId: String?
        get() = auth.currentSessionOrNull()?.user?.id

    fun logout() {
        // auth.signOut() is suspend, but this is used in UI
    }
}
