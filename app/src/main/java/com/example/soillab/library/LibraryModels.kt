@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.library

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(tableName = "library_books")
@Serializable
data class LibraryBook(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String = "N/A",
    val category: String, // e.g., "ASTM", "AASHTO", "Geotechnical", "Codes"
    val description: String = "",
    val thumbnailUrl: String? = null,
    val fileUrl: String, // Local path or Firebase Storage URL
    val isCloud: Boolean = false, // True if hosted on Firebase
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
    val fileSize: Long = 0,
    val dateAdded: Long = System.currentTimeMillis(),
    val userId: String? = null // For user-specific books
)

enum class BookCategory(val displayName: String) {
    STANDARDS("Standards & Codes"),
    GEOTECHNICAL("Geotechnical Engineering"),
    MATERIALS("Materials Testing"),
    PROJECT_DOCS("Project Documents"),
    OTHER("Other")
}
