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
    val author: String? = "N/A",
    val category: String, // e.g., "SOIL", "AGGREGATE", "ASPHALT", "CONCRETE", "GENERAL"
    val description: String? = "",
    val fileUrl: String, // Google Drive or Web Link
    val public: Boolean = true,
    val isCloud: Boolean = true,
    val dateAdded: Long = System.currentTimeMillis(),
    val userId: String? = null
)

enum class BookCategory(val id: String, val displayName: String) {
    SOIL("SOIL", "التربة"),
    AGGREGATE("AGGREGATE", "الركام"),
    ASPHALT("ASPHALT", "الأسفلت"),
    CONCRETE("CONCRETE", "الخرسانة"),
    GENERAL("GENERAL", "كتب عامة");

    companion object {
        fun fromId(id: String): BookCategory = entries.find { it.id == id } ?: GENERAL
    }
}
