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
        TestItem(stringResource(R.string.jmf_library_title), Icons.Default.HistoryEdu, "JMF_LIBRARY", asphaltColor, stringResource(R.string.jmf_setup)),
        TestItem(stringResource(R.string.gmm_rice_title), Icons.Default.Waves, "GMM_TEST", asphaltColor, stringResource(R.string.std_aashto_t209)),
        TestItem("Superpave SGC", Icons.Default.RotateRight, "SGC_TEST", asphaltColor, "AASHTO T312"),
        TestItem(stringResource(R.string.ext_gradation_title), Icons.Default.BlurCircular, "EXTRACTED_SIEVE", asphaltColor, stringResource(R.string.std_astm_c136))
    )

    val marshallTests = listOf(
        TestItem(stringResource(R.string.marshall_title), Icons.Default.Compress, "MARSHALL_TEST", asphaltColor, stringResource(R.string.std_astm_d6927)),
        TestItem("Marshall Design", Icons.Default.Timeline, "MARSHALL_DESIGN", asphaltColor, "OAC System"),
        TestItem(stringResource(R.string.core_density_title), Icons.Default.PinDrop, "CORE_DENSITY", asphaltColor, stringResource(R.string.field_qc_category))
    )

    val extractionTests = listOf(
        TestItem(stringResource(R.string.extraction_title), Icons.Default.FilterAlt, "EXTRACTION_TEST", asphaltColor, stringResource(R.string.std_astm_d2172)),
        TestItem(stringResource(R.string.spray_rate_title), Icons.Default.FormatPaint, "SPRAY_RATE", asphaltColor, stringResource(R.string.std_astm_d2995)),
        TestItem(stringResource(R.string.tsr_title), Icons.Default.Opacity, "TSR_TEST", asphaltColor, "Stripping"),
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
                CategoryHeader(stringResource(R.string.marshall_title), asphaltColor)
            }
            items(marshallTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CategoryHeader(stringResource(R.string.field_qc_category), asphaltColor)
            }
            items(extractionTests) { item ->
                TestGridItem(item = item, onClick = { onTestClick(item.route) })
            }
        }
    }
}
