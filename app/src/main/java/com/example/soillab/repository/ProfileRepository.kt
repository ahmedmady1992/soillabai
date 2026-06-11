package com.example.soillab.repository

import com.example.soillab.data.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor() {
    private val auth = FirebaseAuth.getInstance()
    private val repositoryScope = CoroutineScope(Dispatchers.Main)

    // Use the explicitly configured "reports" instance as primary
    private val db by lazy {
        try {
            FirebaseFirestore.getInstance("reports")
        } catch (e: Exception) {
            Log.e("ProfileRepo", "Firestore initialization failed", e)
            FirebaseFirestore.getInstance()
        }
    }
    
    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile = _userProfile.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                fetchProfile(user.uid)
            } else {
                _userProfile.value = null
            }
        }
    }

    private fun fetchProfile(uid: String) {
        repositoryScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    db.collection("users").document(uid).get().await()
                }
                
                if (snapshot.exists()) {
                    _userProfile.value = snapshot.toObject(UserProfile::class.java)
                } else {
                    val user = auth.currentUser
                    _userProfile.value = UserProfile(
                        uid = uid,
                        displayName = user?.displayName ?: "",
                        email = user?.email ?: "",
                        photoUrl = user?.photoUrl?.toString()
                    )
                }
            } catch (e: Exception) {
                // Graceful handling for offline or connection issues
                if (_userProfile.value == null) {
                    val user = auth.currentUser
                    _userProfile.value = UserProfile(
                        uid = uid,
                        displayName = user?.displayName ?: "",
                        email = user?.email ?: "",
                        photoUrl = user?.photoUrl?.toString()
                    )
                }
                Log.w("ProfileRepo", "Note: Profile fetch from cloud skipped/failed (likely offline).")
            }
        }
    }

    suspend fun updateProfile(profile: UserProfile) {
        val user = auth.currentUser ?: return
        db.collection("users").document(user.uid).set(profile).await()
    }
}
