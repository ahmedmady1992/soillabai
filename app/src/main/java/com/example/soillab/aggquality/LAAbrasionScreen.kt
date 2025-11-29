package com.example.soillab.aggquality

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LAAbrasionScreen(
    viewModel: LAAbrasionViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(it.toString()) } // تحويل المعرف لنص مؤقتًا لتجنب الخطأ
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LA Abrasion") }, // نص ثابت
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveReport() }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { viewModel.requestBoreholeLink() },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            TestInfoSection(
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null
            )

            DataPanel(title = "Measurements") {
                NeuralInput(
                    value = uiState.laAbrasionData.grading,
                    onValueChange = {
                        viewModel.onDataChange(uiState.laAbrasionData.copy(grading = it))
                    },
                    label = "Grading Class (A, B, C, D)", // نص ثابت
                    keyboardType = KeyboardType.Text
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeuralInput(
                        value = uiState.laAbrasionData.initialWeight,
                        onValueChange = {
                            viewModel.onDataChange(uiState.laAbrasionData.copy(initialWeight = it))
                        },
                        label = "Initial Weight (g)", // نص ثابت
                        modifier = Modifier.weight(1f)
                    )
                    NeuralInput(
                        value = uiState.laAbrasionData.finalWeight,
                        onValueChange = {
                            viewModel.onDataChange(uiState.laAbrasionData.copy(finalWeight = it))
                        },
                        label = "Final Weight (g)", // نص ثابت
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                NeuralInput(
                    value = uiState.laAbrasionData.specLimit,
                    onValueChange = {
                        viewModel.onDataChange(uiState.laAbrasionData.copy(specLimit = it))
                    },
                    label = "Spec Limit (%)" // نص ثابت
                )
            }

            ActionButtons(
                onCompute = { viewModel.calculate() },
                onLoadExample = viewModel::loadExampleData
            )

            if (uiState.laAbrasionResult != null) {
                LAResultPanel(
                    data = uiState.laAbrasionData,
                    result = uiState.laAbrasionResult!!
                )
            }
        }
    }
}

@Composable
fun LAResultPanel(
    data: LAAbrasionData,
    result: LAAbrasionResult
) {
    val specLimitValue = data.specLimit.toDoubleOrNull()
    val isPass = specLimitValue == null || result.percentLoss <= specLimitValue

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Results",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (specLimitValue != null) {
                    val text = if (isPass) "PASS" else "FAIL"
                    val color = if (isPass) Green500 else MaterialTheme.colorScheme.error
                    Text(
                        text = text,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(color, MaterialTheme.shapes.medium)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            ResultDisplay(title = "Initial Weight", value = "${data.initialWeight} g")
            ResultDisplay(title = "Final Weight", value = "${data.finalWeight} g")
            ResultDisplay(title = "Loss Weight", value = String.format(Locale.US, "%.1f g", result.lossWeight))

            Spacer(modifier = Modifier.height(8.dp))

            ResultDisplay(
                title = "L.A. Abrasion Loss",
                value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if(isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}