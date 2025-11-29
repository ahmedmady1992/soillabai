package com.example.soillab.ui.components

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
    val classificationColor = Color(0xFF795548) // Brown
    val fieldColor = Color(0xFFE91E63) // Pink
    val strengthColor = Color(0xFF673AB7) // Deep Purple
    val aggregateColor = Color(0xFF009688) // Teal

    // Define Test Categories
    val soilClassificationTests = listOf(
        TestItem(stringResource(R.string.sieve_title), Icons.Default.Grain, "SIEVE_ANALYSIS", classificationColor, AppScreen.SIEVE_ANALYSIS.standard),
        TestItem(stringResource(R.string.atterberg_title), Icons.Default.WaterDrop, "ATTERBERG_LIMITS_TEST", classificationColor, AppScreen.ATTERBERG_LIMITS_TEST.standard),
        TestItem(stringResource(R.string.hydrometer_title), Icons.Default.Science, "HYDROMETER", classificationColor, AppScreen.HYDROMETER.standard),
        TestItem(stringResource(R.string.gs_title), Icons.Default.Iso, "SPECIFIC_GRAVITY", classificationColor, AppScreen.SPECIFIC_GRAVITY.standard),
        TestItem(stringResource(R.string.permeability_title), Icons.Default.FilterAlt, "PERMEABILITY", classificationColor, AppScreen.PERMEABILITY.standard)
    )

    val fieldTests = listOf(
        TestItem(stringResource(R.string.sand_cone_title), Icons.Default.Grass, "FIELD_DENSITY", fieldColor, AppScreen.FIELD_DENSITY.standard),
        TestItem(stringResource(R.string.dcp_title), Icons.AutoMirrored.Filled.TrendingDown, "DCP", fieldColor, AppScreen.DCP.standard),
        TestItem(stringResource(R.string.relative_density), Icons.Default.Compress, "RELATIVE_DENSITY", fieldColor, AppScreen.RELATIVE_DENSITY.standard)
    )

    val strengthCompactionTests = listOf(
        TestItem(stringResource(R.string.proctor_title), Icons.Default.LineWeight, "PROCTOR_TEST", strengthColor, AppScreen.PROCTOR_TEST.standard),
        TestItem(stringResource(R.string.cbr_title), Icons.Default.Compress, "CBR_TEST", strengthColor, AppScreen.CBR_TEST.standard),
        TestItem(stringResource(R.string.unconfined_title), Icons.Default.VerticalAlignCenter, "UNCONFINED_TEST", strengthColor, AppScreen.UNCONFINED_TEST.standard),
        TestItem(stringResource(R.string.direct_shear_title), Icons.Default.ContentCut, "DIRECT_SHEAR", strengthColor, AppScreen.DIRECT_SHEAR.standard),
        TestItem(stringResource(R.string.triaxial_simple_title), Icons.Default.DonutLarge, "TRIAXIAL_TEST", strengthColor, AppScreen.TRIAXIAL_TEST.standard),
        TestItem(stringResource(R.string.consolidation_title), Icons.Default.ArrowDownward, "CONSOLIDATION_TEST", strengthColor, AppScreen.CONSOLIDATION_TEST.standard),
        TestItem(stringResource(R.string.resilient_modulus_title), Icons.Default.Analytics, "RESILIENT_MODULUS", strengthColor, AppScreen.RESILIENT_MODULUS.standard)
    )

    val aggregateTests = listOf(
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
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Drag Handle and Language Button
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Box( // Drag Handle
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(48.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                )
                OutlinedButton( // Language Button
                    onClick = onLanguageClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = stringResource(R.string.change_language),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.change_language),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Map Preview Card
        item(span = { GridItemSpan(maxLineSpan) }) {
            MapPreviewCard(onClick = onToggleMapExpansion)
        }

        // Stats Header
        item(span = { GridItemSpan(maxLineSpan) }) {
            StatsHeader(totalProjects = uiState.projectCount, totalBoreholes = uiState.totalBoreholes)
        }

        // Engineering Library Section (Prominent)
        item(span = { GridItemSpan(maxLineSpan) }) {
            EngineeringLibraryCard(onClick = onNavigateToLibrary)
        }

        // Recent Projects Section
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.recent_projects_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onNavigateToProjectList) {
                        Text(stringResource(R.string.view_all))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                    }
                }
                uiState.projectItems.take(3).forEach { projectItem ->
                    ModernProjectCardInternal(projectItem = projectItem, onClick = { onProjectClick(projectItem.project.id.toString()) })
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // Soil Classification Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Soil Classification", icon = Icons.Default.Landscape, color = classificationColor)
        }
        items(soilClassificationTests) { test ->
            CategoryTestCard(testItem = test, onClick = { handleTestClick(test) })
        }

        // Field Tests Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Field Tests", icon = Icons.Default.Construction, color = fieldColor)
        }
        items(fieldTests) { test ->
            CategoryTestCard(testItem = test, onClick = { handleTestClick(test) })
        }

        // Strength & Compaction Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Strength & Compaction", icon = Icons.Default.Compress, color = strengthColor)
        }
        items(strengthCompactionTests) { test ->
            CategoryTestCard(testItem = test, onClick = { handleTestClick(test) })
        }

        // Aggregates Category
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(title = "Aggregates", icon = Icons.Default.Terrain, color = aggregateColor)
        }
        items(aggregateTests) { test ->
            CategoryTestCard(testItem = test, onClick = { handleTestClick(test) })
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
fun MapPreviewCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الخريطة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "عرض واستكشاف مواقع المشاريع",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = stringResource(R.string.toggle_map_view),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}


@Composable
fun EngineeringLibraryCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Engineering Library",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Standards, Guides & References",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, icon: ImageVector, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CategoryTestCard(testItem: TestItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.9f) // Slightly taller to fit standard
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .padding(4.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Icon(
                imageVector = testItem.icon,
                contentDescription = null,
                tint = testItem.color ?: MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp)
            )
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = testItem.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    lineHeight = 12.sp
                )
                
                if (testItem.standard.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        color = (testItem.color ?: MaterialTheme.colorScheme.secondary).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = testItem.standard,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                            color = testItem.color ?: MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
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
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = count,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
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
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = projectItem.project.projectName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = projectItem.project.projectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = projectItem.project.location ?: "N/A", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                Text(text = "${projectItem.boreholeCount} BH", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}
