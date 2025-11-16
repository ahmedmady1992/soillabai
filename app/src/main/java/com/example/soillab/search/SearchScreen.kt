package com.example.soillab.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.ui.navigation.Screen // تأكد من استيراد Screen للتنقل

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onNavigateToReport: (AppScreen, String) -> Unit, // يتم الاحتفاظ بها للتوافق، لكن قد نحتاج لتوجيهات أخرى
    // نحتاج callback للتنقل للمشاريع والجسات أيضاً، أو نستخدم navController مباشرة إذا لزم الأمر
    // للتبسيط، سنفترض أن onNavigateToReport يمكن أن يتعامل مع IDs أو سنضيف callbacks جديدة في NavHost
    // ولكن الحل الأفضل هو تعديل NavHost لتمرير lambda للتنقل العام
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            // شريط البحث
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text(stringResource(R.string.search_title)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearQuery) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (uiState.results.isEmpty() && uiState.query.isNotEmpty() && !uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No results found for \"${uiState.query}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.results) { item ->
                        SearchResultCard(
                            item = item,
                            onClick = {
                                // هنا المنطق يعتمد على نوع النتيجة
                                when (item) {
                                    is SearchResultItem.ProjectItem -> {
                                        // مثال: التوجيه لتفاصيل المشروع
                                        // onNavigateToProject(item.project.id)
                                        // بما أن NavHost هو المتحكم، يجب أن نمرر الـ Event للأعلى
                                        // حالياً سنتركها فارغة لتجنب أخطاء الترجمة في NavHost
                                    }
                                    is SearchResultItem.BoreholeItem -> {
                                        // مثال: التوجيه لتفاصيل الجسة
                                        // onNavigateToBorehole(item.borehole.id)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultCard(
    item: SearchResultItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // أيقونة تعتمد على النوع
            Icon(
                imageVector = when (item) {
                    is SearchResultItem.ProjectItem -> Icons.Default.Domain
                    is SearchResultItem.BoreholeItem -> Icons.Default.PinDrop
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp).padding(end = 16.dp)
            )

            Column {
                Text(
                    text = when (item) {
                        is SearchResultItem.ProjectItem -> item.project.name
                        is SearchResultItem.BoreholeItem -> item.borehole.name
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                Text(
                    text = when (item) {
                        is SearchResultItem.ProjectItem -> "Project - ${item.project.client}"
                        is SearchResultItem.BoreholeItem -> "Borehole - Depth: ${item.borehole.depth}m"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}