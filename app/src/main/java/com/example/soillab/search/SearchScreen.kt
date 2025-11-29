package com.example.soillab.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onNavigateToReport: (AppScreen, String, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val query by viewModel.query.collectAsState()
    val pagingItems = viewModel.searchResults.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            SearchBar(
                query = query,
                onQueryChange = viewModel::onQueryChange,
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (pagingItems.loadState.refresh is LoadState.Loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    count = pagingItems.itemCount,
                    key = { index -> 
                        val item = pagingItems.peek(index)
                        item?.reportId ?: "placeholder_$index"
                    }
                ) { index ->
                    val report = pagingItems[index]
                    report?.let {
                        SearchItemCard(
                            report = it,
                            onClick = {
                                try {
                                    val screen = AppScreen.valueOf(it.testType)
                                    onNavigateToReport(screen, it.boreholeId ?: "unlinked", it.reportId)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            onDelete = { viewModel.deleteReport(it) }
                        )
                    }
                }

                if (pagingItems.loadState.append is LoadState.Loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }

            if (pagingItems.itemCount == 0 && pagingItems.loadState.refresh is LoadState.NotLoading && query.isNotEmpty()) {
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
            IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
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
