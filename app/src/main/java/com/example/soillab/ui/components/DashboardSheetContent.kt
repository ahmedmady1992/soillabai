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
    onQuickTestClick: () -> Unit = {},
    onChronometerClick: () -> Unit = {}
) {
    val classificationColor = Color(0xFF795548)
    val fieldColor = Color(0xFFE91E63)
    val strengthColor = Color(0xFF673AB7)
    val aggregateColor = Color(0xFF009688)
    val asphaltColor = Color(0xFF212121) // Professional Dark Gray for Asphalt

    val soilClassificationTestsList = listOf(
        TestItem(stringResource(R.string.sieve_title), Icons.Default.Grain, "SIEVE_ANALYSIS", classificationColor, stringResource(R.string.std_astm_d6913)),
        TestItem(stringResource(R.string.atterberg_title), Icons.Default.WaterDrop, "ATTERBERG_LIMITS_TEST", classificationColor, stringResource(R.string.std_astm_d4318)),
        TestItem(stringResource(R.string.hydrometer_title), Icons.Default.Science, "HYDROMETER", classificationColor, stringResource(R.string.std_astm_d7928)),
        TestItem(stringResource(R.string.gs_title), Icons.Default.Iso, "SPECIFIC_GRAVITY", classificationColor, stringResource(R.string.std_astm_d854)),
        TestItem(stringResource(R.string.permeability_title), Icons.Default.FilterAlt, "PERMEABILITY", classificationColor, stringResource(R.string.std_astm_d2434))
    )

    val fieldTestsList = listOf(
        TestItem(stringResource(R.string.sand_cone_title), Icons.Default.Grass, "FIELD_DENSITY", fieldColor, stringResource(R.string.std_astm_d1556)),
        TestItem(stringResource(R.string.dcp_title), Icons.AutoMirrored.Filled.TrendingDown, "DCP", fieldColor, stringResource(R.string.std_astm_d6951)),
        TestItem(stringResource(R.string.relative_density), Icons.Default.Compress, "RELATIVE_DENSITY", fieldColor, stringResource(R.string.std_astm_d4253))
    )

    val strengthCompactionTestsList = listOf(
        TestItem(stringResource(R.string.proctor_title), Icons.Default.LineWeight, "PROCTOR_TEST", strengthColor, stringResource(R.string.std_astm_d1557)),
        TestItem(stringResource(R.string.cbr_title), Icons.Default.Compress, "CBR_TEST", strengthColor, stringResource(R.string.std_astm_d1883)),
        TestItem(stringResource(R.string.unconfined_title), Icons.Default.VerticalAlignCenter, "UNCONFINED_TEST", strengthColor, stringResource(R.string.std_astm_d2166)),
        TestItem(stringResource(R.string.direct_shear_title), Icons.Default.ContentCut, "DIRECT_SHEAR", strengthColor, stringResource(R.string.std_astm_d3080)),
        TestItem(stringResource(R.string.triaxial_simple_title), Icons.Default.DonutLarge, "TRIAXIAL_TEST", strengthColor, stringResource(R.string.std_astm_d2850)),
        TestItem(stringResource(R.string.consolidation_title), Icons.Default.ArrowDownward, "CONSOLIDATION_TEST", strengthColor, stringResource(R.string.std_astm_d2435)),
        TestItem(stringResource(R.string.resilient_modulus_title), Icons.Default.Analytics, "RESILIENT_MODULUS", strengthColor, stringResource(R.string.std_aashto_t307))
    )

    val aggregateTestsList = listOf(
        TestItem(stringResource(R.string.la_abrasion_title), Icons.Default.Diamond, "LA_ABRAS_TEST", aggregateColor, stringResource(R.string.std_astm_c131)),
        TestItem(stringResource(R.string.soundness_title), Icons.Default.AcUnit, "SOUNDNESS_TEST", aggregateColor, stringResource(R.string.std_astm_c88)),
        TestItem(stringResource(R.string.agg_sg_title), Icons.Default.ScatterPlot, "AGGREGATE_SG", aggregateColor, stringResource(R.string.std_astm_c127)),
        TestItem(stringResource(R.string.agg_unit_weight_simple_title), Icons.Default.FitnessCenter, "AGGREGATE_UNIT_WEIGHT", aggregateColor, stringResource(R.string.std_astm_c29)),
        TestItem(stringResource(R.string.sand_equivalent_title), Icons.Default.HourglassEmpty, "SAND_EQUIVALENT_TEST", aggregateColor, stringResource(R.string.std_astm_d2419)),
        TestItem(stringResource(R.string.particle_shape_title), Icons.Default.AspectRatio, "PARTICLE_SHAPE_TEST", aggregateColor, stringResource(R.string.std_astm_d4791)),
        TestItem(stringResource(R.string.clay_lumps_title), Icons.Default.BubbleChart, "CLAY_LUMPS_TEST", aggregateColor, stringResource(R.string.std_astm_c142)),
        TestItem(stringResource(R.string.oversize_correction_title), Icons.Default.Calculate, "OVERSIZE_CORRECTION", aggregateColor, stringResource(R.string.std_astm_d4718))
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
            "CORE_DENSITY" -> onTestClick("CORE_DENSITY")
            "SPRAY_RATE" -> onTestClick("SPRAY_RATE")
            "EXTRACTED_SIEVE" -> onTestClick("EXTRACTED_SIEVE")
            "ASPHALT_HUB" -> onAsphaltClick()
            else -> onTestClick(test.route)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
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

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryHeader(stringResource(R.string.soil_classification), classificationColor)
        }
        items(soilClassificationTestsList) { test ->
            TestGridItemInternal(test) { handleTestClick(test) }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryHeader(stringResource(R.string.shear_strength_tests), strengthColor)
        }
        items(strengthCompactionTestsList) { test ->
            TestGridItemInternal(test) { handleTestClick(test) }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryHeader("Field Tests", fieldColor)
        }
        items(fieldTestsList) { test ->
            TestGridItemInternal(test) { handleTestClick(test) }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryHeader(stringResource(R.string.hub_aggregate_tests), aggregateColor)
        }
        items(aggregateTestsList) { test ->
            TestGridItemInternal(test) { handleTestClick(test) }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryHeader(stringResource(R.string.asphalt_title), asphaltColor)
        }
        item {
            val marshallDesign = TestItem(
                stringResource(R.string.hub_marshall_design),
                Icons.Default.AutoGraph,
                "MARSHALL_DESIGN",
                asphaltColor,
                "OAC Analysis"
            )
            TestGridItemInternal(marshallDesign) { onTestClick("MARSHALL_DESIGN") }
        }
        item {
            val marshallStability = TestItem(
                stringResource(R.string.marshall_title),
                Icons.Default.Compress,
                "MARSHALL_TEST",
                asphaltColor,
                "ASTM D6927"
            )
            TestGridItemInternal(marshallStability) { onTestClick("MARSHALL_TEST") }
        }
        item {
            val bitumenExtraction = TestItem(
                stringResource(R.string.extraction_title),
                Icons.Default.FilterAlt,
                "EXTRACTION_TEST",
                asphaltColor,
                "ASTM D2172/D6307"
            )
            TestGridItemInternal(bitumenExtraction) { onTestClick("EXTRACTION_TEST") }
        }
        item {
            val extractedGradation = TestItem(
                stringResource(R.string.ext_gradation_title),
                Icons.Default.BlurCircular,
                "EXTRACTED_SIEVE",
                asphaltColor,
                "ASTM D5444"
            )
            TestGridItemInternal(extractedGradation) { onTestClick("EXTRACTED_SIEVE") }
        }
        item {
            val aggregateBlend = TestItem(
                stringResource(R.string.hub_aggregate_blend),
                Icons.Default.PieChart,
                "AGGREGATE_BLEND",
                asphaltColor,
                "Combined SG"
            )
            TestGridItemInternal(aggregateBlend) { onTestClick("AGGREGATE_BLEND") }
        }
        item {
            val asphaltHub = TestItem(
                stringResource(R.string.asphalt_tech_hub),
                Icons.Default.Layers,
                "ASPHALT_HUB",
                asphaltColor,
                "All QC Tests"
            )
            TestGridItemInternal(asphaltHub) { onAsphaltClick() }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(80.dp))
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
fun TestGridItemInternal(test: TestItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(115.dp) // Fixed height for consistency
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Surface(
                shape = CircleShape,
                color = (test.color ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.1f),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = test.icon,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp),
                    tint = test.color ?: MaterialTheme.colorScheme.primary
                )
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = test.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 14.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                if (test.standard.isNotEmpty()) {
                    Text(
                        text = test.standard,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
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
