package com.example.soillab.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowForward // Corrected import
import androidx.compose.material.icons.automirrored.filled.TrendingDown // Corrected import
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource // Import stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.soillab.R // Import R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.ProjectItemUiState
import com.example.soillab.ui.TestGridComponent
import com.example.soillab.ui.TestItem

@Composable
fun DashboardSheetContent(
    uiState: DashboardUiState,
    onNavigateToProjectList: () -> Unit,
    onProjectClick: (String) -> Unit,
    onTestClick: (String) -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(48.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)))
            }
        }
        item {
            StatsHeader(totalProjects = uiState.projectCount, totalBoreholes = uiState.totalBoreholes)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Science, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.laboratory_tests_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            DashboardQuickServices(onTestClick, onHydrometerClick, onPermeabilityClick, onDcpClick, onMaterialStrengthClick, onFwdClick, onAggregateSgClick, onUnitWeightClick)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.recent_projects_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onNavigateToProjectList) { Text(stringResource(R.string.view_all)); Spacer(Modifier.width(4.dp)); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp)) }
            }
        }
        items(uiState.projectItems.take(3)) { projectItem ->
            ModernProjectCardInternal(projectItem = projectItem, onClick = { onProjectClick(projectItem.project.id.toString()) })
            Spacer(Modifier.height(8.dp))
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
fun DashboardQuickServices(
    onTestClick: (String) -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soilColor = Color(0xFF795548)
    val aggColor = Color(0xFF607D8B)
    val fieldColor = Color(0xFFE91E63)
    val concreteColor = Color(0xFF673AB7)
    val specialColor = Color(0xFF009688)

    val testItems = listOf(
        TestItem(stringResource(R.string.proctor_title), Icons.Default.LineWeight, "PROCTOR_TEST", soilColor),
        TestItem(stringResource(R.string.cbr_title), Icons.Default.Compress, "CBR_TEST", soilColor),
        TestItem(stringResource(R.string.sieve_title), Icons.Default.Grain, "SIEVE_ANALYSIS", soilColor),
        TestItem(stringResource(R.string.atterberg_title), Icons.Default.WaterDrop, "ATTERBERG_LIMITS_TEST", soilColor),
        TestItem(stringResource(R.string.sand_cone_title), Icons.Default.Grass, "FIELD_DENSITY", fieldColor),
        TestItem(stringResource(R.string.gs_title), Icons.Default.Iso, "SPECIFIC_GRAVITY", soilColor),
        TestItem(stringResource(R.string.la_abrasion_title), Icons.Default.Diamond, "LA_ABRASION_TEST", aggColor),
        TestItem(stringResource(R.string.sand_equivalent_title), Icons.Default.HourglassEmpty, "SAND_EQUIVALENT_TEST", aggColor),
        TestItem(stringResource(R.string.soundness_title), Icons.Default.AcUnit, "SOUNDNESS_TEST", aggColor),
        TestItem(stringResource(R.string.particle_shape_title), Icons.Default.AspectRatio, "PARTICLE_SHAPE_TEST", aggColor),
        TestItem(stringResource(R.string.agg_sg_title), Icons.Default.ScatterPlot, "AGGREGATE_SG", aggColor),
        TestItem(stringResource(R.string.agg_unit_weight_simple_title), Icons.Default.FitnessCenter, "AGGREGATE_UNIT_WEIGHT", aggColor),
        TestItem(stringResource(R.string.dcp_title), Icons.AutoMirrored.Filled.TrendingDown, "DCP", fieldColor),
        TestItem(stringResource(R.string.unconfined_title), Icons.Default.VerticalAlignCenter, "UNCONFINED_TEST", soilColor),
        TestItem(stringResource(R.string.direct_shear_title), Icons.Default.ContentCut, "DIRECT_SHEAR", soilColor),
        TestItem(stringResource(R.string.triaxial_simple_title), Icons.Default.DonutLarge, "TRIAXIAL_TEST", soilColor),
        TestItem(stringResource(R.string.consolidation_title), Icons.Default.ArrowDownward, "CONSOLIDATION_TEST", soilColor),
        TestItem(stringResource(R.string.hydrometer_title), Icons.Default.Science, "HYDROMETER", soilColor),
        TestItem(stringResource(R.string.permeability_title), Icons.Default.FilterAlt, "PERMEABILITY", soilColor),
        TestItem(stringResource(R.string.clay_lumps_title), Icons.Default.BubbleChart, "CLAY_LUMPS_TEST", aggColor),
        TestItem(stringResource(R.string.fwd_title), Icons.Default.Waves, "FWD", fieldColor),
        TestItem(stringResource(R.string.strength_title), Icons.Default.Bolt, "MATERIAL_STRENGTH", concreteColor),
        TestItem(stringResource(R.string.oversize_correction_title), Icons.Default.Calculate, "OVERSIZE_CORRECTION", aggColor),
        TestItem(stringResource(R.string.resilient_modulus_title), Icons.Default.Analytics, "RESILIENT_MODULUS", specialColor)
    )

    TestGridComponent(
        testItems = testItems,
        modifier = modifier,
        onTestClick = { test ->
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
                else -> onTestClick(test.route)
            }
        }
    )
}

// 🟢 الدالة التي تستخدم ProjectItemUiState الصحيح
@Composable
fun ModernProjectCardInternal(
    projectItem: ProjectItemUiState, // com.example.soillab.project.ProjectItemUiState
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
                    text = projectItem.project.projectName.take(1).uppercase(), // Corrected .name to .projectName
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = projectItem.project.projectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) // Corrected .name to .projectName
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = projectItem.project.location ?: "N/A", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) // Handled nullability
                }
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                Text(text = "${projectItem.boreholeCount} BH", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}