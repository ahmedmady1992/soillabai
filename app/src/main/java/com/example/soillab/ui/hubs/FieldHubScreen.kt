package com.example.soillab.ui.hubs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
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
fun FieldHubScreen(
    onNavigateBack: () -> Unit,
    onTestClick: (String) -> Unit
) {
    val themeColor = Color(0xFFE91E63) // Field Pink

    val tests = listOf(
        TestItem(stringResource(R.string.sand_cone_title), Icons.Default.Grass, "FIELD_DENSITY", themeColor, stringResource(R.string.std_astm_d1556)),
        TestItem(stringResource(R.string.dcp_title), Icons.AutoMirrored.Filled.TrendingDown, "DCP", themeColor, stringResource(R.string.std_astm_d6951)),
        TestItem(stringResource(R.string.relative_density), Icons.Default.Compress, "RELATIVE_DENSITY", themeColor, stringResource(R.string.std_astm_d4253)),
        TestItem("FWD Analysis", Icons.Default.VerticalAlignBottom, "FWD", themeColor, "ASTM D4694"),
        TestItem(stringResource(R.string.strength_title), Icons.Default.Straighten, "MATERIAL_STRENGTH", themeColor, "Site General")
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.field_hub_title), fontWeight = FontWeight.Bold) },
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
                CategoryHeader(stringResource(R.string.site_monitoring_category), themeColor)
            }
            items(tests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }
        }
    }
}
