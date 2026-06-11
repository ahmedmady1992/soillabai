package com.example.soillab.asphalt

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.ui.TestGridItem
import com.example.soillab.ui.TestItem
import com.example.soillab.ui.components.CategoryHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsphaltHubScreen(
    onNavigateBack: () -> Unit,
    onTestClick: (String) -> Unit
) {
    val asphaltColor = Color(0xFF212121)

    val designTests = listOf(
        TestItem(stringResource(R.string.hub_marshall_design), Icons.Default.AutoGraph, "MARSHALL_DESIGN", asphaltColor, "OAC Analysis"),
        TestItem(stringResource(R.string.hub_aggregate_blend), Icons.Default.PieChart, "AGGREGATE_BLEND", asphaltColor, "Combined SG"),
        TestItem(stringResource(R.string.hub_gmm_rice), Icons.Default.Waves, "GMM_TEST", asphaltColor, stringResource(R.string.std_aashto_t209)),
        TestItem(stringResource(R.string.hub_superpave_sgc), Icons.Default.RotateRight, "SGC_TEST", asphaltColor, "AASHTO T312")
    )

    val laboratoryTests = listOf(
        TestItem(stringResource(R.string.extraction_title), Icons.Default.FilterAlt, "EXTRACTION_TEST", asphaltColor, stringResource(R.string.std_astm_d2172)),
        TestItem(stringResource(R.string.ext_gradation_title), Icons.Default.BlurCircular, "EXTRACTED_SIEVE", asphaltColor, stringResource(R.string.std_astm_c136)),
        TestItem(stringResource(R.string.marshall_title), Icons.Default.Compress, "MARSHALL_TEST", asphaltColor, "ASTM D6927")
    )

    val fieldControlTests = listOf(
        TestItem(stringResource(R.string.core_density_title), Icons.Default.Streetview, "CORE_DENSITY", asphaltColor, stringResource(R.string.std_astm_d2726)),
        TestItem(stringResource(R.string.spray_rate_title), Icons.Default.FormatPaint, "SPRAY_RATE", asphaltColor, stringResource(R.string.std_astm_d2995)),
        TestItem(stringResource(R.string.tsr_title), Icons.Default.Opacity, "TSR_TEST", asphaltColor, "ASTM D4867"),
        TestItem("Plant Batching", Icons.Default.Tune, "BATCHING_CORRECTION", asphaltColor, "Moisture Adj.")
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.asphalt_tech_hub), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryHeader(stringResource(R.string.design_gmm_category), asphaltColor)
            }
            items(designTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryHeader(stringResource(R.string.laboratory_tests_title), asphaltColor)
            }
            items(laboratoryTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryHeader(stringResource(R.string.field_qc_category), asphaltColor)
            }
            items(fieldControlTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }
        }
    }
}
