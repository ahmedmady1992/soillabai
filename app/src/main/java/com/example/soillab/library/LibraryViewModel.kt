package com.example.soillab.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class LibraryUiState(
    val books: List<LibraryBook> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: String? = null
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: LibraryRepository,
    private val userManager: UserManager
) : ViewModel() {

    private val currentUserId: String
        get() = userManager.userId ?: ""

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.getBooks(currentUserId),
        _searchQuery,
        _selectedCategory,
        _isRefreshing
    ) { books, query, category, refreshing ->
        val filtered = books.filter { book ->
            (category == null || book.category == category) &&
            (query.isEmpty() || book.title.contains(query, ignoreCase = true))
        }
        LibraryUiState(
            books = filtered,
            searchQuery = query,
            selectedCategory = category,
            isLoading = refreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState(isLoading = true))

    init {
        refreshCloudBooks()
    }

    fun refreshCloudBooks() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.syncCloudBooks(currentUserId)
            _isRefreshing.value = false
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelect(category: String?) {
        _selectedCategory.value = category
    }

    fun openBook(context: android.content.Context, book: LibraryBook) {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(book.fileUrl))
            context.startActivity(intent)
        } catch (e: Exception) {
            // Log error
        }
    }

    fun deleteBook(book: LibraryBook) {
        viewModelScope.launch {
            repository.deleteBook(book)
        }
    }
}
