package com.example.soillab.aggquality

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
// 🟢 إضافة الاستيراد المفقود للـ Enum
import com.example.soillab.aggquality.ParticleShapeType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleShapeScreen(
    viewModel: ParticleShapeViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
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
                title = { Text(stringResource(R.string.particle_shape_title)) },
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

            // Data Input
            DataPanel(title = stringResource(R.string.measurements)) {
                // Particle Type Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 🟢 استخدام نص ثابت بدلاً من R.string غير الموجود
                    Text("Particle Type", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = uiState.particleShapeData.particleType == ParticleShapeType.FLAKY,
                        onClick = {
                            viewModel.onDataChange(uiState.particleShapeData.copy(particleType = ParticleShapeType.FLAKY))
                        },
                        label = { Text("Flaky") }
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = uiState.particleShapeData.particleType == ParticleShapeType.ELONGATED,
                        onClick = {
                            viewModel.onDataChange(uiState.particleShapeData.copy(particleType = ParticleShapeType.ELONGATED))
                        },
                        label = { Text("Elongated") }
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Weights
                NeuralInput(
                    value = uiState.particleShapeData.initialWeight,
                    onValueChange = { newValue ->
                        viewModel.onDataChange(uiState.particleShapeData.copy(initialWeight = newValue))
                    },
                    label = "Total Weight of Test Fraction (g)", // 🟢 نص ثابت
                    keyboardType = KeyboardType.Number
                )

                NeuralInput(
                    value = uiState.particleShapeData.weightExceedingRatio,
                    onValueChange = { newValue ->
                        viewModel.onDataChange(uiState.particleShapeData.copy(weightExceedingRatio = newValue))
                    },
                    label = "Weight Exceeding Ratio (g)", // 🟢 نص ثابت
                    keyboardType = KeyboardType.Number
                )

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeuralInput(
                        value = uiState.particleShapeData.ratio,
                        onValueChange = { newValue ->
                            viewModel.onDataChange(uiState.particleShapeData.copy(ratio = newValue))
                        },
                        label = "Ratio (e.g. 1:3)", // 🟢 نص ثابت
                        modifier = Modifier.weight(1f)
                    )
                    NeuralInput(
                        value = uiState.particleShapeData.specLimit,
                        onValueChange = { newValue ->
                            viewModel.onDataChange(uiState.particleShapeData.copy(specLimit = newValue))
                        },
                        label = "Max Limit (%)", // 🟢 نص ثابت
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            ActionButtons(
                onCompute = { viewModel.calculate() },
                onLoadExample = viewModel::loadExampleData
            )

            if (uiState.particleShapeResult != null) {
                ParticleShapeResultPanel(
                    data = uiState.particleShapeData,
                    result = uiState.particleShapeResult!! // 🟢 اسم المعامل صحيح
                )
            }

            Spacer(Modifier.height(32.dp))
        }

        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
fun ParticleShapeResultPanel(
    data: ParticleShapeData,
    result: ParticleShapeResult // 🟢 تم توحيد الاسم ليكون result
) {
    val specLimitValue = data.specLimit.toDoubleOrNull()
    val isPass = specLimitValue == null || result.percentExceedingRatio <= specLimitValue
    val particleTypeText = if (data.particleType == ParticleShapeType.FLAKY) "Flaky" else "Elongated"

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
                    text = stringResource(R.string.analysis_results),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (specLimitValue != null) {
                    val (text, color) = if (isPass) {
                        Pair(stringResource(R.string.pass), Green500)
                    } else {
                        Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
                    }
                    Text(
                        text = text,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(color, MaterialTheme.shapes.medium)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // عرض النتيجة باستخدام نصوص ثابتة لتجنب الأخطاء
            ResultDisplay(
                title = "Percent $particleTypeText (Ratio ${data.ratio})",
                value = "${String.format(Locale.US, "%.1f", result.percentExceedingRatio)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if(isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}