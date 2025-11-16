package com.example.soillab.correction

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.OversizeCorrectionData
import com.example.soillab.data.OversizeCorrectionResult
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OversizeCorrectionScreen(
    viewModel: OversizeCorrectionViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // --- منطق ربط الجسّة ---
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }
    // --- نهاية منطق الربط ---

    // تحميل التقرير (يتم تمريره من MainActivity)
    // (يتم التعامل معه الآن في ViewModel)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { showBoreholeSelector = true },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            TestInfoSection(
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null
            )

            // --- لوحة إدخال البيانات ---
            OversizeInputPanel(
                data = uiState.data,
                onDataChange = viewModel::onDataChange
            )

            // --- أزرار الإجراءات ---
            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData
            )

            // --- عرض النتائج ---
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let {
                    OversizeResultsPanel(result = it)
                }
            }

            Spacer(Modifier.height(32.dp))
        }

        // مؤشر التحميل
        AnimatedVisibility(
            visible = uiState.isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun OversizeInputPanel(
    data: OversizeCorrectionData,
    onDataChange: (OversizeCorrectionData) -> Unit
) {
    // حساب النسبة المئوية للجزء الخشن تلقائياً
    val percentFineNum = data.percentFine.toDoubleOrNull()
    val percentCoarse = if (percentFineNum != null && percentFineNum in 0.0..100.0) {
        (100.0 - percentFineNum).toString()
    } else {
        ""
    }

    Column {
        // --- الجزء الناعم ---
        DataPanel(title = stringResource(R.string.oversize_fine_fraction)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = data.percentFine,
                    onValueChange = { onDataChange(data.copy(percentFine = it)) },
                    label = stringResource(R.string.oversize_percent_fine), // "Pf %"
                    modifier = Modifier.weight(1f)
                )
                NeuralInput(
                    value = data.fineWaterContent,
                    onValueChange = { onDataChange(data.copy(fineWaterContent = it)) },
                    label = stringResource(R.string.oversize_fine_water_content), // "wf %"
                    modifier = Modifier.weight(1f)
                )
            }
            NeuralInput(
                value = data.fineDryDensity,
                onValueChange = { onDataChange(data.copy(fineDryDensity = it)) },
                label = stringResource(R.string.oversize_fine_dry_density), // "γd,f"
            )
        }

        // --- الجزء الخشن (ذو الحجم الزائد) ---
        DataPanel(title = stringResource(R.string.oversize_coarse_fraction)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // نسبة الجزء الخشن (للقراءة فقط، محسوبة)
                OutlinedTextField(
                    value = percentCoarse,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text(stringResource(R.string.oversize_percent_coarse)) }, // "Pc %"
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        disabledLabelColor = MaterialTheme.colorScheme.primary,
                        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    enabled = false
                )
                NeuralInput(
                    value = data.coarseWaterContent,
                    onValueChange = { onDataChange(data.copy(coarseWaterContent = it)) },
                    label = stringResource(R.string.oversize_coarse_water_content), // "wc %"
                    modifier = Modifier.weight(1f)
                )
            }
            NeuralInput(
                value = data.coarseSpecGravity,
                onValueChange = { onDataChange(data.copy(coarseSpecGravity = it)) },
                label = stringResource(R.string.oversize_coarse_spec_gravity), // "Gs,c"
            )
            NeuralInput(
                value = data.unitWeightWater,
                onValueChange = { onDataChange(data.copy(unitWeightWater = it)) },
                label = stringResource(R.string.oversize_unit_weight_water), // "γw"
            )
        }
    }
}

@Composable
fun OversizeResultsPanel(result: OversizeCorrectionResult) {
    DataPanel(title = stringResource(R.string.oversize_results)) {
        ResultDisplay(
            title = stringResource(R.string.oversize_corrected_density), // "γd,T"
            value = String.format(Locale.US, "%.3f", result.correctedDryDensity),
            isPrimary = true
        )
        ResultDisplay(
            title = stringResource(R.string.oversize_corrected_water_content), // "wT %"
            value = String.format(Locale.US, "%.2f %%", result.correctedWaterContent),
            isPrimary = true
        )

        Divider(modifier = Modifier.padding(vertical = 8.dp))

        ResultDisplay(
            title = stringResource(R.string.oversize_percent_fine),
            value = String.format(Locale.US, "%.1f %%", result.percentFine * 100)
        )
        ResultDisplay(
            title = stringResource(R.string.oversize_percent_coarse),
            value = String.format(Locale.US, "%.1f %%", result.percentCoarse * 100)
        )
    }
}