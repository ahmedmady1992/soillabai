package com.example.soillab.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.reports.repo.ReportsRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import javax.inject.Inject

// تعريف نوع النتيجة للبحث الموحد
sealed class SearchResultItem {
    data class ProjectItem(val project: Project) : SearchResultItem()
    data class BoreholeItem(val borehole: Borehole) : SearchResultItem()
    // يمكن إضافة ReportItem مستقبلاً
}

// حالة واجهة البحث
data class SearchUiState(
    val query: String = "",
    val results: List<SearchResultItem> = emptyList(),
    val isLoading: Boolean = false
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val reportsRepository: ReportsRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")

    // دمج حالة البحث والنتائج في تيار واحد
    val uiState: StateFlow<SearchUiState> = _searchQuery
        .debounce(300) // انتظار 300ms بعد توقف الكتابة لتقليل الطلبات
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(SearchUiState(query = query, results = emptyList()))
            } else {
                // دمج نتائج البحث من مصادر متعددة
                combine(
                    projectRepository.projects,
                    projectRepository.boreholes
                ) { projects, boreholes ->
                    val filteredProjects = projects.filter {
                        it.name.contains(query, ignoreCase = true) ||
                                it.client.contains(query, ignoreCase = true)
                    }.map { SearchResultItem.ProjectItem(it) }

                    val filteredBoreholes = boreholes.filter {
                        it.name.contains(query, ignoreCase = true)
                    }.map { SearchResultItem.BoreholeItem(it) }

                    SearchUiState(
                        query = query,
                        results = filteredProjects + filteredBoreholes, // دمج القوائم
                        isLoading = false
                    )
                }.onStart { emit(SearchUiState(query = query, isLoading = true)) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState()
        )

    fun onQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun clearQuery() {
        _searchQuery.value = ""
    }
}