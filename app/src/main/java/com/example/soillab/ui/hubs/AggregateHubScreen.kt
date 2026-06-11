package com.example.soillab.ui.hubs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
fun AggregateHubScreen(
    onNavigateBack: () -> Unit,
    onTestClick: (String) -> Unit
) {
    val themeColor = Color(0xFF009688) // Aggregate Teal

    val tests = listOf(
        TestItem(stringResource(R.string.la_abrasion_title), Icons.Default.Diamond, "LA_ABRAS_TEST", themeColor, stringResource(R.string.std_astm_c131)),
        TestItem(stringResource(R.string.soundness_title), Icons.Default.AcUnit, "SOUNDNESS_TEST", themeColor, stringResource(R.string.std_astm_c88)),
        TestItem(stringResource(R.string.agg_sg_title), Icons.Default.ScatterPlot, "AGGREGATE_SG", themeColor, stringResource(R.string.std_astm_c127)),
        TestItem(stringResource(R.string.agg_unit_weight_simple_title), Icons.Default.FitnessCenter, "AGGREGATE_UNIT_WEIGHT", themeColor, stringResource(R.string.std_astm_c29)),
        TestItem(stringResource(R.string.sand_equivalent_title), Icons.Default.HourglassEmpty, "SAND_EQUIVALENT_TEST", themeColor, stringResource(R.string.std_astm_d2419)),
        TestItem(stringResource(R.string.particle_shape_title), Icons.Default.AspectRatio, "PARTICLE_SHAPE_TEST", themeColor, stringResource(R.string.std_astm_d4791)),
        TestItem(stringResource(R.string.clay_lumps_title), Icons.Default.BubbleChart, "CLAY_LUMPS_TEST", themeColor, stringResource(R.string.std_astm_c142)),
        TestItem(stringResource(R.string.oversize_correction_title), Icons.Default.Calculate, "OVERSIZE_CORRECTION", themeColor, stringResource(R.string.std_astm_d4718))
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.aggregate_hub_title), fontWeight = FontWeight.Bold) },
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
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryHeader(stringResource(R.string.hub_aggregate_tests), themeColor)
            }
            items(tests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }
        }
    }
}
