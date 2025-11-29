package com.example.soillab.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    // 🟢 Callback يتوقع (ScreenType, ReportId)
    onNavigateToTest: (AppScreen, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            SearchBar(
                query = uiState.query,
                onQueryChange = viewModel::onQueryChange,
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.results) { report ->
                    SearchItemCard(
                        report = report,
                        onClick = {
                            // 🟢 تصحيح جذري: تحويل String من قاعدة البيانات إلى AppScreen Enum
                            try {
                                // نحاول مطابقة الاسم المخزن مع قيم الـ Enum
                                val screen = AppScreen.valueOf(report.testType)
                                onNavigateToTest(screen, report.reportId)
                            } catch (e: Exception) {
                                // في حالة وجود اسم قديم أو غير معروف، نتجاهل الخطأ لمنع الانهيار
                                e.printStackTrace()
                            }
                        },
                        onDelete = { viewModel.deleteReport(report) }
                    )
                }
            }

            if (uiState.isEmpty && uiState.query.isNotEmpty()) {
                Text(
                    text = "No results found",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, onNavigateBack: () -> Unit) {
    TopAppBar(
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search projects & samples...") },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") }
        },
        actions = {
            Icon(Icons.Default.Search, "Search", modifier = Modifier.padding(end = 16.dp))
        }
    )
}

@Composable
fun SearchItemCard(report: ReportSummary, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // 🟢 تصحيح: report.testType هو String، نستخدمه مباشرة
                // لا نستخدم .name لأن المتغير ليس Enum هنا
                val displayType = report.testType.replace("_", " ").replace("TEST", "").trim()

                Text(
                    text = displayType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text("Sample: ${report.sampleNo}", style = MaterialTheme.typography.titleMedium)
                Text(report.summaryText, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(report.testDate, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}