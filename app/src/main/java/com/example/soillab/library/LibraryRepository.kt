package com.example.soillab.library

import android.util.Log
import com.example.soillab.sync.SupabaseSyncManager
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val libraryDao: LibraryDao,
    private val syncManager: SupabaseSyncManager
) {
    private val libraryJson = Json { 
        ignoreUnknownKeys = true
        coerceInputValues = true // يحول الـ null إلى القيمة الافتراضية للحقل
    }

    /**
     * Get books from local database (cached for offline)
     */
    fun getBooks(userId: String): Flow<List<LibraryBook>> = libraryDao.getAllBooks(userId)

    /**
     * Sync books from Supabase to local Room
     */
    suspend fun syncCloudBooks(userId: String) = withContext(Dispatchers.IO) {
        try {
            Log.d("LibraryRepo", "Syncing engineering library. UserId provided: '$userId'")
            
            val response = syncManager.supabase.postgrest["library"].select {
                filter {
                    if (userId.isNotBlank() && userId.length > 5) {
                        or {
                            eq("public", true)
                            eq("userId", userId)
                        }
                    } else {
                        eq("public", true)
                    }
                }
            }
            
            // نستخدم محول البيانات الخاص بنا لمعالجة الـ nulls
            val books = libraryJson.decodeFromString<List<LibraryBook>>(response.data)
            
            Log.d("LibraryRepo", "Fetched ${books.size} books from Supabase.")
            
            // Update local cache
            books.forEach { book ->
                libraryDao.insertBook(book)
            }
            Log.d("LibraryRepo", "Library local cache updated.")
        } catch (e: Exception) {
            Log.e("LibraryRepo", "Library Sync Error: ${e.localizedMessage}", e)
        }
    }

    suspend fun deleteBook(book: LibraryBook) {
        libraryDao.deleteBook(book)
    }
}
