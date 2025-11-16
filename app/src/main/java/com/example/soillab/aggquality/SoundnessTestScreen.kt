package com.example.soillab.aggquality

import androidx.compose.animation.AnimatedVisibility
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

import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessTestScreen(
    viewModel: SoundnessTestViewModel, // 🟢 (تصحيح) استخدام الاسم الصحيح للكلاس
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String?,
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

    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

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

            SoundnessDataPanel(
                data = uiState.data,
                onSolutionChange = viewModel::onSolutionChange,
                onSpecLimitChange = viewModel::onSpecLimitChange,
                onFractionDataChange = viewModel::onFractionDataChange
            )

            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData
            )

            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    SoundnessResultPanel(
                        result = result,
                        specLimit = uiState.data.specLimit.toDoubleOrNull()
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }

        AnimatedVisibility(
            visible = uiState.isLoading,
            modifier = Modifier.align(Alignment.Center)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessDataPanel(
    data: SoundnessData,
    onSolutionChange: (SoundnessSolutionType) -> Unit,
    onSpecLimitChange: (String) -> Unit,
    onFractionDataChange: (Int, String, String) -> Unit
) {
    var solutionMenuExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.soundness_data_title)) {

        ExposedDropdownMenuBox(
            expanded = solutionMenuExpanded,
            onExpandedChange = { solutionMenuExpanded = !solutionMenuExpanded },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = stringResource(id = data.solutionType.displayResId),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.soundness_solution_type)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = solutionMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = solutionMenuExpanded,
                onDismissRequest = { solutionMenuExpanded = false }
            ) {
                SoundnessSolutionType.values().forEach { type ->
                    DropdownMenuItem(
                        text = { Text(stringResource(type.displayResId)) },
                        onClick = {
                            onSolutionChange(type)
                            solutionMenuExpanded = false
                        }
                    )
                }
            }
        }

        NeuralInput(
            value = data.specLimit,
            onValueChange = onSpecLimitChange,
            label = stringResource(R.string.soundness_spec_limit_percent)
        )

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        // نستخدم Column بدلاً من LazyColumn داخل Scrollable Column لتجنب مشاكل التداخل
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            data.fractions.forEachIndexed { index, fraction ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.soundness_fraction_label) + ": " + fraction.sieveSize,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuralInput(
                            value = fraction.initialWeight,
                            onValueChange = { onFractionDataChange(index, it, fraction.finalWeight) },
                            label = stringResource(R.string.agg_initial_weight_g),
                            modifier = Modifier.weight(1f)
                        )
                        NeuralInput(
                            value = fraction.finalWeight,
                            onValueChange = { onFractionDataChange(index, fraction.initialWeight, it) },
                            label = stringResource(R.string.agg_final_weight_g),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SoundnessResultPanel(
    result: SoundnessTestResult,
    specLimit: Double?
) {
    val isPass = specLimit != null && result.weightedAverageLoss <= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error

    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = stringResource(R.string.soundness_percent_loss),
            value = String.format(java.util.Locale.US, "%.1f%%", result.weightedAverageLoss),
            isPrimary = true,
            valueColor = resultColor
        )

        if (specLimit != null) {
            val (text, color) = if (isPass) {
                Pair(stringResource(R.string.pass), Green500)
            } else {
                Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
            }
            Text(
                text = text,
                color = color,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}