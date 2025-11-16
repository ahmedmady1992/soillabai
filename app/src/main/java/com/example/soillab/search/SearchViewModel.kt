package com.example.soillab.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.reports.repo.ReportsRepository
import com.example.soillab.ui.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val reportsRepository: ReportsRepository,
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // يمكن دمج نتائج البحث هنا
    // لتبسيط الكود، سنقوم بالبحث في المشاريع والجسات كمثال رئيسي
    // ويمكن توسيعه ليشمل التقارير

    val searchResults = _searchQuery
        .debounce(300) // انتظار 300ms بعد توقف الكتابة
        .combine(projectRepository.projects) { query, projects ->
            if (query.isBlank()) emptyList()
            else projects.filter {
                it.name.contains(query, ignoreCase = true) ||
                        it.client.contains(query, ignoreCase = true)
            }.map { SearchResultItem.ProjectItem(it) }
        }
        .combine(projectRepository.boreholes) { results, boreholes ->
            val query = _searchQuery.value
            if (query.isBlank()) results
            else results + boreholes.filter {
                it.name.contains(query, ignoreCase = true)
            }.map { SearchResultItem.BoreholeItem(it) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }
}

// تعريف عناصر نتائج البحث
sealed class SearchResultItem {
    data class ProjectItem(val project: Project) : SearchResultItem()
    data class BoreholeItem(val borehole: Borehole) : SearchResultItem()
    // data class ReportItem(...) : SearchResultItem()
}