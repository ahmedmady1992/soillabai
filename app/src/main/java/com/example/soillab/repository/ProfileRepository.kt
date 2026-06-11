package com.example.soillab.repository

import com.example.soillab.data.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val supabase: SupabaseClient
) {
    private val auth = supabase.auth
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile = _userProfile.asStateFlow()

    init {
        repositoryScope.launch {
            auth.sessionStatus.collect { status ->
                val user = (status as? SessionStatus.Authenticated)?.session?.user
                if (user != null) {
                    fetchProfile(user.id)
                } else {
                    _userProfile.value = null
                }
            }
        }
    }

    private fun fetchProfile(uid: String) {
        repositoryScope.launch {
            try {
                val profile = withContext(Dispatchers.IO) {
                    supabase.postgrest["user_profiles"]
                        .select { filter { eq("uid", uid) } }
                        .decodeSingleOrNull<UserProfile>()
                }
                
                if (profile != null) {
                    _userProfile.value = profile
                } else {
                    val user = auth.currentSessionOrNull()?.user
                    _userProfile.value = UserProfile(
                        uid = uid,
                        displayName = user?.userMetadata?.get("display_name")?.toString() ?: "",
                        email = user?.email ?: ""
                    )
                }
            } catch (e: Exception) {
                // Graceful handling for offline or connection issues
                if (_userProfile.value == null) {
                    val user = auth.currentSessionOrNull()?.user
                    _userProfile.value = UserProfile(
                        uid = uid,
                        displayName = user?.userMetadata?.get("display_name")?.toString() ?: "",
                        email = user?.email ?: ""
                    )
                }
                Log.w("ProfileRepo", "Note: Profile fetch from cloud failed.", e)
            }
        }
    }

    suspend fun updateProfile(profile: UserProfile) {
        if (auth.currentSessionOrNull()?.user == null) return
        supabase.postgrest["user_profiles"].upsert(profile)
    }
}
