package com.example.soillab.library

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_books WHERE userId IS NULL OR userId = :userId ORDER BY dateAdded DESC")
    fun getAllBooks(userId: String): Flow<List<LibraryBook>>

    @Query("SELECT * FROM library_books WHERE category = :category AND (userId IS NULL OR userId = :userId)")
    fun getBooksByCategory(category: String, userId: String): Flow<List<LibraryBook>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: LibraryBook)

    @Delete
    suspend fun deleteBook(book: LibraryBook)

    @Query("SELECT * FROM library_books WHERE id = :id")
    suspend fun getBookById(id: String): LibraryBook?

    @Query("UPDATE library_books SET isDownloaded = :downloaded, localFilePath = :path WHERE id = :id")
    suspend fun updateDownloadStatus(id: String, downloaded: Boolean, path: String?)
}
