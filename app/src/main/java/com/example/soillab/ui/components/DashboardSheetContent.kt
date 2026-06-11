package com.example.soillab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.soillab.R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.ProjectItemUiState
import com.example.soillab.ui.SettingsViewModel
import com.example.soillab.ui.TestGridItem
import com.example.soillab.ui.TestItem
import com.example.soillab.ui.navigation.AppScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TestsHubContent(
    modifier: Modifier = Modifier,
    onTestClick: (String) -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    onAsphaltClick: () -> Unit,
    onSoilHubClick: () -> Unit = {},
    onAggregateHubClick: () -> Unit = {},
    onGeotechnicalHubClick: () -> Unit = {},
    onFieldHubClick: () -> Unit = {},
    onQuickTestClick: () -> Unit = {},
    onChronometerClick: () -> Unit = {}
) {
    val soilColor = Color(0xFF795548)
    val aggregateColor = Color(0xFF009688)
    val geotechnicalColor = Color(0xFF673AB7)
    val fieldColor = Color(0xFFE91E63)
    val asphaltColor = Color(0xFF212121)

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            DashboardQuickToolsRow(onChronometerClick, onQuickTestClick)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GenericHubGatewayCard(
                title = stringResource(R.string.soil_hub_title),
                description = stringResource(R.string.soil_hub_desc),
                icon = Icons.Default.Terrain,
                color = soilColor,
                onClick = onSoilHubClick
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GenericHubGatewayCard(
                title = stringResource(R.string.aggregate_hub_title),
                description = stringResource(R.string.aggregate_hub_desc),
                icon = Icons.Default.ScatterPlot,
                color = aggregateColor,
                onClick = onAggregateHubClick
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GenericHubGatewayCard(
                title = stringResource(R.string.geotechnical_hub_title),
                description = stringResource(R.string.geotechnical_hub_desc),
                icon = Icons.Default.Architecture,
                color = geotechnicalColor,
                onClick = onGeotechnicalHubClick
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GenericHubGatewayCard(
                title = stringResource(R.string.field_hub_title),
                description = stringResource(R.string.field_hub_desc),
                icon = Icons.Default.CellTower,
                color = fieldColor,
                onClick = onFieldHubClick
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GenericHubGatewayCard(
                title = stringResource(R.string.asphalt_tech_hub),
                description = stringResource(R.string.asphalt_tech_hub_desc),
                icon = Icons.Default.Layers,
                color = asphaltColor,
                onClick = onAsphaltClick
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun DashboardQuickToolsRow(onChronometerClick: () -> Unit, onQuickTestClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
    ) {
        // Professional Stopwatch Chip
        Surface(
            onClick = onChronometerClick,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Timer, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.stopwatch), style = MaterialTheme.typography.labelMedium)
            }
        }

        Surface(
            onClick = onQuickTestClick,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.WaterDrop, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.moisture_content_calc), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun GenericHubGatewayCard(
    title: String,
    description: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(100.dp)
                    .offset(x = 10.dp)
                    .graphicsLayer(alpha = 0.15f),
                tint = Color.White
            )

            Row(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(icon, null, Modifier.padding(12.dp), tint = Color.White)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = description,
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White)
            }
        }
    }
}

@Composable
fun DashboardSheetContent(
    uiState: DashboardUiState,
    onNavigateToProjectList: () -> Unit,
    onProjectClick: (String) -> Unit,
    onTestClick: (String) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    onToggleMapExpansion: () -> Unit,
    onLanguageClick: () -> Unit,
    onProfileClick: () -> Unit,
    onMenuClick: () -> Unit,
    onVoiceSearchClick: () -> Unit = {},
    onQuickTestClick: () -> Unit = {},
    onUpgradeClick: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val currentUser by settingsViewModel.currentUser.collectAsState()
    var showProfileMenu by remember { mutableStateOf(false) }

    val classificationColor = Color(0xFF795548)
    val strengthColor = Color(0xFF673AB7)
    val fieldColor = Color(0xFFE91E63)
    val aggregateColor = Color(0xFF009688)

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // Project Quick Summary
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // --- PRO AD BANNER ---
                SoilMasterAdBanner(
                    isPro = uiState.userProfile?.isProUser ?: false,
                    onUpgradeClick = onUpgradeClick
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Engineering,
                        count = uiState.projects.size.toString(),
                        label = stringResource(R.string.projects),
                        color = Color(0xFF2196F3)
                    )
                    SummaryCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Analytics,
                        count = uiState.totalBoreholes.toString(),
                        label = stringResource(R.string.tests_mapped_label),
                        color = Color(0xFF4CAF50)
                    )
                }
            }
        }

        // Recent Projects Section Header
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(stringResource(R.string.recent_projects_title), onNavigateToProjectList)
        }

        // Horizontal Project List
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (uiState.projectItems.isEmpty()) {
                EmptyRecentProjects(onNavigateToProjectList)
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(uiState.projectItems.take(5)) { itemState ->
                        ProjectSmallCard(itemState) { onProjectClick(itemState.project.id.toString()) }
                    }
                }
            }
        }

        // Engineering Library Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            EngineeringLibraryBanner(onNavigateToLibrary)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun ProjectQuickSummary(uiState: DashboardUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Folder,
            count = uiState.projects.size.toString(),
            label = stringResource(R.string.projects),
            color = Color(0xFF2196F3)
        )
        SummaryCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.LocationOn,
            count = uiState.totalBoreholes.toString(),
            label = stringResource(R.string.total_boreholes),
            color = Color(0xFF4CAF50)
        )
    }
}

@Composable
fun SummaryCard(modifier: Modifier, icon: ImageVector, count: String, label: String, color: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = color.copy(alpha = 0.1f),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(icon, null, modifier = Modifier.padding(8.dp), tint = color)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(count, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, onActionClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = onActionClick) {
            Text(stringResource(R.string.view_all) + " →")
        }
    }
}

@Composable
fun ProjectSmallCard(itemState: ProjectItemUiState, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                Modifier
                    .size(32.dp)
                    .background(Color(0xFFE3F2FD), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Folder, null, Modifier.size(16.dp), tint = Color(0xFF1976D2))
            }
            Spacer(Modifier.height(8.dp))
            Text(itemState.project.projectName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            Text("${itemState.boreholeCount} ${stringResource(R.string.boreholes_label)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}

@Composable
fun EmptyRecentProjects(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_projects_yet_msg), color = Color.Gray)
        }
    }
}

@Composable
fun EngineeringLibraryBanner(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A237E))
    ) {
        Box(Modifier.fillMaxSize()) {
            // Background Decoration
            Icon(
                Icons.AutoMirrored.Filled.LibraryBooks,
                null,
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(120.dp)
                    .offset(x = 20.dp)
                    .graphicsLayer(alpha = 0.1f)
            )

            Row(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.LibraryBooks, null, Modifier.padding(12.dp), tint = Color.White)
                }
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.engineering_library), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.library_subtitle), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White)
            }
        }
    }
}

@Composable
fun CategoryHeader(title: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Terrain, null, Modifier.size(16.dp), tint = color)
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
        Spacer(Modifier.width(12.dp))
        HorizontalDivider(Modifier.weight(1f), thickness = 0.5.dp, color = Color(0xFFE0E0E0))
    }
}
