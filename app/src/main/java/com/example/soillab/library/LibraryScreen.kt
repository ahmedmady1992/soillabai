package com.example.soillab.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.FiberNew
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import com.example.soillab.R
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Engineering Library", fontWeight = FontWeight.Black)
                        Text(
                            "Technical Codes & Manuals", 
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, null) }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshCloudBooks() }) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, "Refresh")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SearchBar(
                query = uiState.searchQuery,
                onQueryChange = viewModel::onSearchQueryChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            CategoryTabs(
                selectedCategory = uiState.selectedCategory,
                onCategorySelect = viewModel::onCategorySelect
            )

            if (uiState.books.isEmpty()) {
                EmptyLibrary()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2), // 2 columns for better readability
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.books) { book ->
                        BookCard(
                            book = book,
                            onClick = {
                                viewModel.openBook(context, book)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookCard(book: LibraryBook, onClick: () -> Unit) {
    val category = BookCategory.fromId(book.category)
    val color = when(category) {
        BookCategory.SOIL -> Color(0xFF795548)
        BookCategory.AGGREGATE -> Color(0xFF607D8B)
        BookCategory.ASPHALT -> Color(0xFF263238)
        BookCategory.CONCRETE -> Color(0xFF1976D2)
        BookCategory.GENERAL -> Color(0xFF455A64)
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = when(category) {
                            BookCategory.SOIL -> Icons.Default.Terrain
                            BookCategory.AGGREGATE -> Icons.Default.Grain
                            BookCategory.ASPHALT -> Icons.Default.Layers
                            BookCategory.CONCRETE -> Icons.Default.Architecture
                            else -> Icons.Default.MenuBook
                        },
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = color
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = color,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            category.displayName,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontSize = 9.sp
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )
            
            Text(
                text = book.author ?: "N/A",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search resources...") },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        )
    )
}

@Composable
fun CategoryTabs(selectedCategory: String?, onCategorySelect: (String?) -> Unit) {
    ScrollableTabRow(
        selectedTabIndex = if (selectedCategory == null) 0 else BookCategory.entries.indexOfFirst { it.name == selectedCategory } + 1,
        edgePadding = 16.dp,
        containerColor = Color.Transparent,
        divider = {},
        indicator = {}
    ) {
        val allCats = listOf(null) + BookCategory.entries.map { it.id }
        
        allCats.forEach { catId ->
            val isSelected = selectedCategory == catId
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelect(catId) },
                label = { Text(if (catId == null) "الكل" else BookCategory.fromId(catId).displayName) },
                modifier = Modifier.padding(end = 8.dp),
                shape = RoundedCornerShape(50)
            )
        }
    }
}

@Composable
fun EmptyLibrary() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Default.CloudQueue, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(16.dp))
            Text("Library Sync Needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Add books to Supabase or tap the sync icon to fetch the latest resources.", 
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
