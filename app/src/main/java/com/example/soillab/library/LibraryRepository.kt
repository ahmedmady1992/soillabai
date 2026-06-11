package com.example.soillab.library

import android.content.Context
import android.net.Uri
import com.example.soillab.sync.FirestoreSyncManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FileDownloadTask
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val libraryDao: LibraryDao,
    private val syncManager: FirestoreSyncManager,
    @ApplicationContext private val context: Context
) {
    private val storage = FirebaseStorage.getInstance()
    // Explicitly use the "reports" database instance
    private val firestore = FirebaseFirestore.getInstance("reports")

    fun getBooks(userId: String): Flow<List<LibraryBook>> = libraryDao.getAllBooks(userId)

    suspend fun importLocalBook(uri: Uri, title: String, category: String, userId: String) {
        val fileName = "book_${System.currentTimeMillis()}.pdf"
        val localFile = File(context.filesDir, "library/$fileName")
        localFile.parentFile?.mkdirs()

        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(localFile).use { output ->
                    input.copyTo(output)
                }
            }
        }

        val book = LibraryBook(
            title = title,
            category = category,
            fileUrl = localFile.absolutePath,
            isCloud = false,
            isDownloaded = true,
            localFilePath = localFile.absolutePath,
            fileSize = localFile.length(),
            userId = userId
        )
        libraryDao.insertBook(book)
    }

    suspend fun syncCloudBooks(userId: String) {
        try {
            // 1. Get Global Public Books
            val publicSnapshot = firestore.collection("library")
                .whereEqualTo("public", true)
                .get()
                .await()

            // 2. Get User-specific Books (Private Uploads)
            val userSnapshot = firestore.collection("library")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            
            val allDocs = publicSnapshot.documents + userSnapshot.documents
            
            allDocs.distinctBy { it.id }.forEach { doc ->
                val book = doc.toObject(LibraryBook::class.java)
                if (book != null) {
                    val existing = libraryDao.getBookById(book.id)
                    if (existing == null) {
                        libraryDao.insertBook(book.copy(isCloud = true, isDownloaded = false))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun downloadCloudBook(book: LibraryBook): File? {
        val fileName = "${book.id}.pdf"
        val localFile = File(context.filesDir, "library/$fileName")
        localFile.parentFile?.mkdirs()

        return try {
            val ref = storage.getReferenceFromUrl(book.fileUrl)
            ref.getFile(localFile).await() as FileDownloadTask.TaskSnapshot
            libraryDao.updateDownloadStatus(book.id, true, localFile.absolutePath)
            localFile
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteBook(book: LibraryBook) {
        book.localFilePath?.let { File(it).delete() }
        libraryDao.deleteBook(book)
    }
}
