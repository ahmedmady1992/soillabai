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
fun SoilHubScreen(
    onNavigateBack: () -> Unit,
    onTestClick: (String) -> Unit
) {
    val themeColor = Color(0xFF795548) // Soil Brown

    val tests = listOf(
        TestItem(stringResource(R.string.sieve_title), Icons.Default.Grain, "SIEVE_ANALYSIS", themeColor, stringResource(R.string.std_astm_d6913)),
        TestItem(stringResource(R.string.atterberg_title), Icons.Default.WaterDrop, "ATTERBERG_LIMITS_TEST", themeColor, stringResource(R.string.std_astm_d4318)),
        TestItem(stringResource(R.string.hydrometer_title), Icons.Default.Science, "HYDROMETER", themeColor, stringResource(R.string.std_astm_d7928)),
        TestItem(stringResource(R.string.gs_title), Icons.Default.Iso, "SPECIFIC_GRAVITY", themeColor, stringResource(R.string.std_astm_d854)),
        TestItem(stringResource(R.string.permeability_title), Icons.Default.FilterAlt, "PERMEABILITY", themeColor, stringResource(R.string.std_astm_d2434))
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.soil_hub_title), fontWeight = FontWeight.Bold) },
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
                CategoryHeader(stringResource(R.string.soil_classification), themeColor)
            }
            items(tests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }
        }
    }
}
