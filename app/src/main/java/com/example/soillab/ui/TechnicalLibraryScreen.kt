package com.example.soillab.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.ui.components.TitledTextField

// --- 1. Data Models (هيكل البيانات) ---
enum class ResourceType {
    PDF, WEBSITE, NATIVE_GUIDE, VIDEO
}

enum class EngineeringCategory(val title: String, val color: Color) {
    ALL("الكل", Color.Gray),
    SOIL("التربة", Color(0xFF795548)), // Brown
    CONCRETE("الخرسانة", Color(0xFF607D8B)), // Blue Grey
    ASPHALT("الأسفلت", Color(0xFF424242)), // Dark Grey
    CODES("الكودات", Color(0xFF673AB7)) // Changed to a direct Color value, as MaterialTheme.colorScheme is not available here
}

data class LibraryItem(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val category: EngineeringCategory,
    val type: ResourceType,
    val link: String // رابط الملف أو الموقع
)

// --- 2. Fake Data Source (مكتبة تجريبية) ---
// في المستقبل، هذه البيانات تأتي من Firebase أو Room Database
fun getMockLibraryItems(): List<LibraryItem> {
    return listOf(
        LibraryItem("1", "دليل اختبارات التربة الشامل", "Soil Master Team", "شرح تفصيلي لجميع اختبارات التربة.", EngineeringCategory.SOIL, ResourceType.NATIVE_GUIDE, ""),
        LibraryItem("2", "ASTM D1557 - Proctor", "ASTM International", "المواصفة القياسية لاختبار البروكتور المعدل.", EngineeringCategory.CODES, ResourceType.PDF, "https://www.astm.org/d1557-12r21.html"),
        LibraryItem("3", "تصميم الخلطات الخرسانية", "ACI Committee", "طريقة ACI لتصميم الخلطة.", EngineeringCategory.CONCRETE, ResourceType.PDF, "https://example.com/aci.pdf"),
        LibraryItem("4", "عيوب الأسفلت وطرق المعالجة", "وزارة النقل", "دليل مصور لعيوب الرصف.", EngineeringCategory.ASPHALT, ResourceType.PDF, "https://example.com/asphalt.pdf"),
        LibraryItem("5", "حدود أتربرغ (Atterberg)", "شرح عملي", "كيفية تحديد حد السيولة واللدونة.", EngineeringCategory.SOIL, ResourceType.VIDEO, "https://youtube.com/example"),
        LibraryItem("6", "الكود المصري للخرسانة", "مركز بحوث البناء", "الكود المصري لتصميم وتنفيذ المنشآت الخرسانية.", EngineeringCategory.CODES, ResourceType.PDF, "https://example.com/ecp.pdf"),
        LibraryItem("7", "اشتراطات استلام الموقع", "Quality Control", "قائمة التحقق (Checklist) قبل الصب.", EngineeringCategory.CONCRETE, ResourceType.NATIVE_GUIDE, "")
    )
}

// --- 3. Main Screen UI ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicalLibraryScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val allItems = remember { getMockLibraryItems() }

    // State for filtering and searching
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(EngineeringCategory.ALL) }

    // Filter Logic
    val filteredItems = remember(searchQuery, selectedCategory) {
        allItems.filter { item ->
            (selectedCategory == EngineeringCategory.ALL || item.category == selectedCategory) &&
                    (item.title.contains(searchQuery, ignoreCase = true) || item.description.contains(searchQuery, ignoreCase = true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("المكتبة الهندسية", fontWeight = FontWeight.Bold)
                        Text("Technical Library", fontSize = 12.sp, style = MaterialTheme.typography.bodySmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // --- Search Bar ---
            TitledTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                title = "ابحث عن كتاب، مواصفة، أو اختبار...",
                modifier = Modifier.padding(16.dp),
                trailingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )

            // --- Category Chips ---
            ScrollableTabRow(
                selectedTabIndex = selectedCategory.ordinal,
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                divider = {},
                indicator = {} // Hide default indicator for custom chip look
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

            // --- Books Grid ---
            if (filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("لا توجد نتائج مطابقة", color = Color.Gray)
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
                            // Handle Click: Open Link or Navigate
                            if (item.type == ResourceType.NATIVE_GUIDE) {
                                // TODO: Navigate to internal guide screen
                            } else if (item.link.isNotEmpty()) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.link)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    // Handle error (no browser/pdf viewer)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 4. Helper Composables ---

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
                text = category.title,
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().height(220.dp)
    ) {
        Column {
            // Header Image / Icon Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(item.category.color.copy(alpha = 0.8f), item.category.color)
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

                // Type Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.type.name.replace("_", " "),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Content Area
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                }

                Text(
                    text = item.description,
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
