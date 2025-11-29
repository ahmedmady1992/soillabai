package com.example.soillab.ui

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.ui.components.TitledTextField

// -------------------- Data Models --------------------

enum class ResourceType(@StringRes val labelRes: Int) {
    PDF(R.string.type_pdf),
    WEBSITE(R.string.type_website),
    NATIVE_GUIDE(R.string.type_native_guide),
    VIDEO(R.string.type_video)
}

enum class EngineeringCategory(
    @StringRes val titleRes: Int,
    val color: Color
) {
    ALL(R.string.category_all, Color.Gray),
    SOIL(R.string.category_soil, Color(0xFF795548)),
    CONCRETE(R.string.category_concrete, Color(0xFF607D8B)),
    ASPHALT(R.string.category_asphalt, Color(0xFF424242)),
    CODES(R.string.category_codes, Color(0xFF673AB7))
}

data class LibraryItem(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val authorRes: Int,
    @StringRes val descriptionRes: Int,
    val category: EngineeringCategory,
    val type: ResourceType,
    val link: String
)

// -------------------- Mock Data --------------------

fun getMockLibraryItems(): List<LibraryItem> {
    return listOf(
        LibraryItem(
            "1",
            R.string.mock_soil_guide_title,
            R.string.mock_soil_guide_author,
            R.string.mock_soil_guide_desc,
            EngineeringCategory.SOIL,
            ResourceType.NATIVE_GUIDE,
            ""
        ),
        LibraryItem(
            "2",
            R.string.mock_proctor_title,
            R.string.mock_proctor_author,
            R.string.mock_proctor_desc,
            EngineeringCategory.CODES,
            ResourceType.PDF,
            "https://www.astm.org/d1557-12r21.html"
        ),
        LibraryItem(
            "3",
            R.string.mock_aci_title,
            R.string.mock_aci_author,
            R.string.mock_aci_desc,
            EngineeringCategory.CONCRETE,
            ResourceType.PDF,
            "https://example.com/aci.pdf"
        ),
        LibraryItem(
            "4",
            R.string.mock_asphalt_title,
            R.string.mock_asphalt_author,
            R.string.mock_asphalt_desc,
            EngineeringCategory.ASPHALT,
            ResourceType.PDF,
            "https://example.com/asphalt.pdf"
        ),
        LibraryItem(
            "5",
            R.string.mock_atterberg_title,
            R.string.mock_atterberg_author,
            R.string.mock_atterberg_desc,
            EngineeringCategory.SOIL,
            ResourceType.VIDEO,
            "https://youtube.com/example"
        ),
        LibraryItem(
            "6",
            R.string.mock_ecp_title,
            R.string.mock_ecp_author,
            R.string.mock_ecp_desc,
            EngineeringCategory.CODES,
            ResourceType.PDF,
            "https://example.com/ecp.pdf"
        ),
        LibraryItem(
            "7",
            R.string.mock_site_title,
            R.string.mock_site_author,
            R.string.mock_site_desc,
            EngineeringCategory.CONCRETE,
            ResourceType.NATIVE_GUIDE,
            ""
        )
    )
}

// -------------------- Main Screen --------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicalLibraryScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val allItems = remember { getMockLibraryItems() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(EngineeringCategory.ALL) }

    val filteredItems = remember(searchQuery, selectedCategory) {
        allItems.filter { item ->
            (selectedCategory == EngineeringCategory.ALL || item.category == selectedCategory) &&
                    (context.resources.getString(item.titleRes).contains(searchQuery, true) ||
                            context.resources.getString(item.descriptionRes).contains(searchQuery, true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.technical_library_title_ar),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.technical_library_title_en),
                            fontSize = 12.sp,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {

            TitledTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                title = stringResource(R.string.search_library_hint),
                modifier = Modifier.padding(16.dp),
                trailingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                }
            )

            ScrollableTabRow(
                selectedTabIndex = selectedCategory.ordinal,
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                divider = {},
                indicator = {}
            ) {
                EngineeringCategory.values().forEach { category ->
                    LibraryCategoryChip(
                        category = category,
                        isSelected = category == selectedCategory,
                        onClick = { selectedCategory = category }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.LibraryBooks,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.no_results),
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredItems) { item ->
                        LibraryItemCard(item = item) {
                            if (item.type == ResourceType.NATIVE_GUIDE) return@LibraryItemCard

                            if (item.link.isNotEmpty()) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.link))
                                context.startActivity(intent)
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------- Components --------------------

@Composable
fun LibraryCategoryChip(
    category: EngineeringCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .padding(end = 8.dp)
            .height(36.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) category.color else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f)),
        onClick = onClick
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(category.titleRes),
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun LibraryItemCard(
    item: LibraryItem,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                item.category.color.copy(alpha = 0.8f),
                                item.category.color
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (item.type) {
                        ResourceType.PDF -> Icons.Default.PictureAsPdf
                        ResourceType.WEBSITE -> Icons.Default.Language
                        ResourceType.VIDEO -> Icons.Default.PlayCircle
                        ResourceType.NATIVE_GUIDE -> Icons.Default.Article
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(item.type.labelRes),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(item.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(item.authorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                }

                Text(
                    text = stringResource(item.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}
