package com.example.soillab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.ProjectItemUiState
import com.example.soillab.ui.TestItem
import com.example.soillab.ui.navigation.AppScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onLanguageClick: () -> Unit
) {
    // Define Colors for Categories
    val classificationColor = Color(0xFF795548)
    val fieldColor = Color(0xFFE91E63)
    val strengthColor = Color(0xFF673AB7)
    val aggregateColor = Color(0xFF009688)

    // Define Test Categories
    val soilClassificationTestsList = listOf(
        TestItem(stringResource(R.string.sieve_title), Icons.Default.Grain, "SIEVE_ANALYSIS", classificationColor, AppScreen.SIEVE_ANALYSIS.standard),
        TestItem(stringResource(R.string.atterberg_title), Icons.Default.WaterDrop, "ATTERBERG_LIMITS_TEST", classificationColor, AppScreen.ATTERBERG_LIMITS_TEST.standard),
        TestItem(stringResource(R.string.hydrometer_title), Icons.Default.Science, "HYDROMETER", classificationColor, AppScreen.HYDROMETER.standard),
        TestItem(stringResource(R.string.gs_title), Icons.Default.Iso, "SPECIFIC_GRAVITY", classificationColor, AppScreen.SPECIFIC_GRAVITY.standard),
        TestItem(stringResource(R.string.permeability_title), Icons.Default.FilterAlt, "PERMEABILITY", classificationColor, AppScreen.PERMEABILITY.standard)
    )

    val fieldTestsList = listOf(
        TestItem(stringResource(R.string.sand_cone_title), Icons.Default.Grass, "FIELD_DENSITY", fieldColor, AppScreen.FIELD_DENSITY.standard),
        TestItem(stringResource(R.string.dcp_title), Icons.AutoMirrored.Filled.TrendingDown, "DCP", fieldColor, AppScreen.DCP.standard),
        TestItem(stringResource(R.string.relative_density), Icons.Default.Compress, "RELATIVE_DENSITY", fieldColor, AppScreen.RELATIVE_DENSITY.standard)
    )

    val strengthCompactionTestsList = listOf(
        TestItem(stringResource(R.string.proctor_title), Icons.Default.LineWeight, "PROCTOR_TEST", strengthColor, AppScreen.PROCTOR_TEST.standard),
        TestItem(stringResource(R.string.cbr_title), Icons.Default.Compress, "CBR_TEST", strengthColor, AppScreen.CBR_TEST.standard),
        TestItem(stringResource(R.string.unconfined_title), Icons.Default.VerticalAlignCenter, "UNCONFINED_TEST", strengthColor, AppScreen.UNCONFINED_TEST.standard),
        TestItem(stringResource(R.string.direct_shear_title), Icons.Default.ContentCut, "DIRECT_SHEAR", strengthColor, AppScreen.DIRECT_SHEAR.standard),
        TestItem(stringResource(R.string.triaxial_simple_title), Icons.Default.DonutLarge, "TRIAXIAL_TEST", strengthColor, AppScreen.TRIAXIAL_TEST.standard),
        TestItem(stringResource(R.string.consolidation_title), Icons.Default.ArrowDownward, "CONSOLIDATION_TEST", strengthColor, AppScreen.CONSOLIDATION_TEST.standard),
        TestItem(stringResource(R.string.resilient_modulus_title), Icons.Default.Analytics, "RESILIENT_MODULUS", strengthColor, AppScreen.RESILIENT_MODULUS.standard)
    )

    val aggregateTestsList = listOf(
        TestItem(stringResource(R.string.la_abrasion_title), Icons.Default.Diamond, "LA_ABRASION_TEST", aggregateColor, AppScreen.LA_ABRASION_TEST.standard),
        TestItem(stringResource(R.string.soundness_title), Icons.Default.AcUnit, "SOUNDNESS_TEST", aggregateColor, AppScreen.SOUNDNESS_TEST.standard),
        TestItem(stringResource(R.string.agg_sg_title), Icons.Default.ScatterPlot, "AGGREGATE_SG", aggregateColor, AppScreen.AGGREGATE_SG.standard),
        TestItem(stringResource(R.string.agg_unit_weight_simple_title), Icons.Default.FitnessCenter, "AGGREGATE_UNIT_WEIGHT", aggregateColor, AppScreen.AGGREGATE_UNIT_WEIGHT.standard),
        TestItem(stringResource(R.string.sand_equivalent_title), Icons.Default.HourglassEmpty, "SAND_EQUIVALENT_TEST", aggregateColor, AppScreen.SAND_EQUIVALENT_TEST.standard),
        TestItem(stringResource(R.string.particle_shape_title), Icons.Default.AspectRatio, "PARTICLE_SHAPE_TEST", aggregateColor, AppScreen.PARTICLE_SHAPE_TEST.standard),
        TestItem(stringResource(R.string.clay_lumps_title), Icons.Default.BubbleChart, "CLAY_LUMPS_TEST", aggregateColor, AppScreen.CLAY_LUMPS_TEST.standard),
        TestItem(stringResource(R.string.oversize_correction_title), Icons.Default.Calculate, "OVERSIZE_CORRECTION", aggregateColor, AppScreen.OVERSIZE_CORRECTION.standard)
    )

    val handleTestClick: (TestItem) -> Unit = { test ->
        when (test.route) {
            "SIEVE_ANALYSIS" -> onTestClick("SIEVE_ANALYSIS")
            "ATTERBERG_LIMITS_TEST" -> onTestClick("ATTERBERG_LIMITS_TEST")
            "HYDROMETER" -> onHydrometerClick()
            "SPECIFIC_GRAVITY" -> onTestClick("SPECIFIC_GRAVITY")
            "PERMEABILITY" -> onPermeabilityClick()
            "PROCTOR_TEST" -> onTestClick("PROCTOR_TEST")
            "CBR_TEST" -> onTestClick("CBR_TEST")
            "FIELD_DENSITY" -> onTestClick("FIELD_DENSITY")
            "DCP" -> onDcpClick()
            "FWD" -> onFwdClick()
            "MATERIAL_STRENGTH" -> onMaterialStrengthClick()
            "AGGREGATE_UNIT_WEIGHT" -> onUnitWeightClick()
            "AGGREGATE_SG" -> onAggregateSgClick()
            "BOREHOLE_LOGGING" -> { /* Placeholder */ }
            else -> onTestClick(test.route)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().background(Color(0xFFF8F9FA))
    ) {
        // Header Row: Welcome Text + Language Chip
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Greeting / Title
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SoilMaster Lab",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Professional Language Chip
                    Surface(
                        onClick = onLanguageClick,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.change_language),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Map Action Banner
                MapActionBanner(onClick = onToggleMapExpansion)
            }
        }

        // Stats Header (MOVED UP for priority)
        item(span = { GridItemSpan(maxLineSpan) }) {
            StatsHeader(totalProjects = uiState.projectCount, totalBoreholes = uiState.totalBoreholes)
        }

        // Recent Projects Section
        item(span = { GridItemSpan(maxLineSpan) }) {
            RecentProjectsSection(
                uiState = uiState,
                onNavigateToProjectList = onNavigateToProjectList,
                onProjectClick = onProjectClick
            )
        }

        // Engineering Library Section (Moved after Recent Projects, Designed as Pro Banner)
        item(span = { GridItemSpan(maxLineSpan) }) {
            EngineeringLibraryBanner(onClick = onNavigateToLibrary)
        }

        // Soil Classification Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Soil Classification", icon = Icons.Default.Landscape, color = classificationColor)
        }
        items(
            items = soilClassificationTestsList,
            key = { it.route }
        ) { test ->
            CategoryTestCardCompact(testItem = test, onClick = { handleTestClick(test) })
        }

        // Field Tests Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Field Tests", icon = Icons.Default.Construction, color = fieldColor)
        }
        items(
            items = fieldTestsList,
            key = { it.route }
        ) { test ->
            CategoryTestCardCompact(testItem = test, onClick = { handleTestClick(test) })
        }

        // Strength & Compaction Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Strength & Compaction", icon = Icons.Default.Compress, color = strengthColor)
        }
        items(
            items = strengthCompactionTestsList,
            key = { it.route }
        ) { test ->
            CategoryTestCardCompact(testItem = test, onClick = { handleTestClick(test) })
        }

        // Aggregates Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Aggregates", icon = Icons.Default.Terrain, color = aggregateColor)
        }
        items(
            items = aggregateTestsList,
            key = { it.route }
        ) { test ->
            CategoryTestCardCompact(testItem = test, onClick = { handleTestClick(test) })
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String, icon: ImageVector, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.weight(1f))
        Divider(
            modifier = Modifier.weight(4f).padding(start = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
            thickness = 1.dp
        )
    }
}

@Composable
fun CategoryTestCardCompact(testItem: TestItem, onClick: () -> Unit) {
    val itemColor = testItem.color ?: MaterialTheme.colorScheme.primary

    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.aspectRatio(0.85f)
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(itemColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = testItem.icon,
                    contentDescription = null,
                    tint = itemColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = testItem.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun RecentProjectsSection(
    uiState: DashboardUiState,
    onNavigateToProjectList: () -> Unit,
    onProjectClick: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.recent_projects_title),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            )
            TextButton(onClick = onNavigateToProjectList) {
                Text(stringResource(R.string.view_all), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(14.dp))
            }
        }
        
        uiState.projectItems.take(3).forEach { projectItem ->
            ModernProjectCardInternal(projectItem = projectItem, onClick = { onProjectClick(projectItem.project.id.toString()) })
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun MapActionBanner(onClick: () -> Unit) {
    val mapThemeColor = Color(0xFF00838F)
    val mapContainerColor = Color(0xFFE0F7FA)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = mapContainerColor,
            contentColor = mapThemeColor
        ),
        border = null
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = mapThemeColor,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.map_banner_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = mapThemeColor
                )
                Text(
                    text = stringResource(R.string.map_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = mapThemeColor.copy(alpha = 0.8f)
                )
            }
            
            Surface(
                shape = CircleShape,
                color = mapThemeColor.copy(alpha = 0.1f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.open_map),
                        tint = mapThemeColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}


@Composable
fun EngineeringLibraryBanner(onClick: () -> Unit) {
    // Professional Gradient Background
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF1A237E), Color(0xFF283593)) // Deep Indigo
    )

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .background(gradientBrush)
                .fillMaxWidth()
        ) {
            // Background Watermark Icon (Subtle)
            Icon(
                imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.05f),
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 20.dp, y = 10.dp)
            )

            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Engineering Library",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "ASTM Standards • Soil Classification • Guides",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun StatsHeader(totalProjects: Int, totalBoreholes: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatsCard(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.projects),
            count = totalProjects.toString(),
            icon = Icons.Default.Folder,
            color = Color(0xFF2196F3)
        )
        StatsCard(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.total_boreholes),
            count = totalBoreholes.toString(),
            icon = Icons.Default.LocationOn,
            color = Color(0xFF4CAF50)
        )
    }
}

@Composable
fun StatsCard(
    modifier: Modifier = Modifier,
    title: String,
    count: String,
    icon: ImageVector,
    color: Color
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = count,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ModernProjectCardInternal(
    projectItem: ProjectItemUiState,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp), 
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = projectItem.project.projectName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = projectItem.project.projectName, 
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), 
                    maxLines = 1, 
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn, 
                        null, 
                        modifier = Modifier.size(12.dp), 
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = projectItem.project.location ?: "N/A", 
                        style = MaterialTheme.typography.bodySmall, 
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f), 
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "${projectItem.boreholeCount} BH", 
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), 
                    style = MaterialTheme.typography.labelSmall, 
                    fontWeight = FontWeight.Bold, 
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}
