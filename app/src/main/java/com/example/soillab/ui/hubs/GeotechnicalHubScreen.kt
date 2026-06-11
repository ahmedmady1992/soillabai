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
fun GeotechnicalHubScreen(
    onNavigateBack: () -> Unit,
    onTestClick: (String) -> Unit
) {
    val themeColor = Color(0xFF673AB7) // Geotechnical Purple

    val compactionTests = listOf(
        TestItem(stringResource(R.string.proctor_title), Icons.Default.LineWeight, "PROCTOR_TEST", themeColor, stringResource(R.string.std_astm_d1557)),
        TestItem(stringResource(R.string.cbr_title), Icons.Default.Compress, "CBR_TEST", themeColor, stringResource(R.string.std_astm_d1883))
    )

    val strengthTests = listOf(
        TestItem(stringResource(R.string.unconfined_title), Icons.Default.VerticalAlignCenter, "UNCONFINED_TEST", themeColor, stringResource(R.string.std_astm_d2166)),
        TestItem(stringResource(R.string.direct_shear_title), Icons.Default.ContentCut, "DIRECT_SHEAR", themeColor, stringResource(R.string.std_astm_d3080)),
        TestItem(stringResource(R.string.triaxial_simple_title), Icons.Default.DonutLarge, "TRIAXIAL_TEST", themeColor, stringResource(R.string.std_astm_d2850)),
        TestItem(stringResource(R.string.consolidation_title), Icons.Default.ArrowDownward, "CONSOLIDATION_TEST", themeColor, stringResource(R.string.std_astm_d2435)),
        TestItem(stringResource(R.string.resilient_modulus_title), Icons.Default.Analytics, "RESILIENT_MODULUS", themeColor, stringResource(R.string.std_aashto_t307))
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.geotechnical_hub_title), fontWeight = FontWeight.Bold) },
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
                CategoryHeader("Compaction & Bearing", themeColor)
            }
            items(compactionTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryHeader(stringResource(R.string.shear_strength_tests), themeColor)
            }
            items(strengthTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }
        }
    }
}
