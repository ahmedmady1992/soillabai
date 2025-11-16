package com.example.soillab.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.ui.AppScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsHubScreen(
    viewModel: ReportsViewModel,
    // callbacks لكل نوع تقرير
    onLoadAtterbergReport: (String) -> Unit,
    onLoadCBRReport: (String) -> Unit,
    onLoadSieveReport: (String) -> Unit,
    onLoadProctorReport: (String) -> Unit,
    onLoadSpecificGravityReport: (String) -> Unit,
    onLoadFieldDensityReport: (String) -> Unit,
    onLoadLAAbrasionReport: (String) -> Unit,
    onLoadParticleShapeReport: (String) -> Unit,
    onLoadSoundnessReport: (String) -> Unit,
    onLoadClayLumpsReport: (String) -> Unit,
    onLoadSandEquivalentReport: (String) -> Unit,
    onLoadResilientModulusReport: (String) -> Unit,
    onLoadOversizeCorrectionReport: (String) -> Unit,
    onLoadDirectShearReport: (String) -> Unit,
    onLoadUnconfinedReport: (String) -> Unit,
    onLoadTriaxialReport: (String) -> Unit,
    onLoadConsolidationReport: (String) -> Unit,
    onLoadHydrometerReport: (String) -> Unit,
    onLoadPermeabilityReport: (String) -> Unit,
    onLoadDcpReport: (String) -> Unit,
    onLoadMaterialStrengthReport: (String) -> Unit,
    onLoadFwdReport: (String) -> Unit,
    onLoadAggregateSgReport: (String) -> Unit,
    onLoadUnitWeightReport: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reports_hub)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            // --- شريط البحث والفلترة ---
            SearchBar(
                searchTerm = uiState.searchTerm,
                onSearchChange = viewModel::onSearchTermChange
            )

            FilterSortBar(
                currentFilter = uiState.filterType,
                onFilterChange = viewModel::onFilterChange,
                currentSort = uiState.sortOption,
                sortDirection = uiState.sortDirection,
                onSortChange = viewModel::onSortChange
            )

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.displayedReports) { item ->
                        ReportItemCard(
                            item = item,
                            onClick = {
                                // توجيه بناءً على النوع
                                when (item.type) {
                                    AppScreen.ATTERBERG_LIMITS_TEST -> onLoadAtterbergReport(item.id)
                                    AppScreen.SIEVE_ANALYSIS -> onLoadSieveReport(item.id)
                                    AppScreen.CBR_TEST -> onLoadCBRReport(item.id)
                                    AppScreen.PROCTOR_TEST -> onLoadProctorReport(item.id)
                                    AppScreen.SPECIFIC_GRAVITY -> onLoadSpecificGravityReport(item.id)
                                    AppScreen.FIELD_DENSITY -> onLoadFieldDensityReport(item.id)
                                    AppScreen.HYDROMETER -> onLoadHydrometerReport(item.id)
                                    AppScreen.PERMEABILITY -> onLoadPermeabilityReport(item.id)
                                    AppScreen.DCP -> onLoadDcpReport(item.id)
                                    AppScreen.MATERIAL_STRENGTH -> onLoadMaterialStrengthReport(item.id)
                                    AppScreen.FWD -> onLoadFwdReport(item.id)
                                    AppScreen.AGGREGATE_SG -> onLoadAggregateSgReport(item.id)
                                    AppScreen.AGGREGATE_UNIT_WEIGHT -> onLoadUnitWeightReport(item.id)
                                    AppScreen.LA_ABRASION_TEST -> onLoadLAAbrasionReport(item.id)
                                    AppScreen.PARTICLE_SHAPE_TEST -> onLoadParticleShapeReport(item.id)
                                    AppScreen.SOUNDNESS_TEST -> onLoadSoundnessReport(item.id)
                                    AppScreen.CLAY_LUMPS_TEST -> onLoadClayLumpsReport(item.id)
                                    AppScreen.SAND_EQUIVALENT_TEST -> onLoadSandEquivalentReport(item.id)
                                    AppScreen.RESILIENT_MODULUS -> onLoadResilientModulusReport(item.id)
                                    AppScreen.OVERSIZE_CORRECTION -> onLoadOversizeCorrectionReport(item.id)
                                    AppScreen.DIRECT_SHEAR -> onLoadDirectShearReport(item.id)
                                    AppScreen.UNCONFINED_TEST -> onLoadUnconfinedReport(item.id)
                                    AppScreen.TRIAXIAL_TEST -> onLoadTriaxialReport(item.id)
                                    AppScreen.CONSOLIDATION_TEST -> onLoadConsolidationReport(item.id)
                                    else -> {}
                                }
                            },
                            onDelete = { viewModel.deleteReport(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReportItemCard(
    item: ReportItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = item.subtitle, style = MaterialTheme.typography.bodyMedium)
                Text(text = item.date, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(searchTerm: String, onSearchChange: (String) -> Unit) {
    OutlinedTextField(
        value = searchTerm,
        onValueChange = onSearchChange,
        label = { Text("Search Reports") },
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
    )
}

@Composable
fun FilterSortBar(
    currentFilter: FilterType,
    onFilterChange: (FilterType) -> Unit,
    currentSort: SortOption,
    sortDirection: SortDirection,
    onSortChange: (SortOption, SortDirection) -> Unit
) {
    // هنا يمكنك إضافة Chips للفلترة أو قائمة منسدلة
    // للتبسيط:
    Row(modifier = Modifier.padding(horizontal = 16.dp)) {
        // Implement filter chips here
    }
}