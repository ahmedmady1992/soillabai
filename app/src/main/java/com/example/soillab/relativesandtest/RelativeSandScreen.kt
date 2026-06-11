package com.example.soillab.relativesandtest

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelativeSandScreen(
    viewModel: RelativeSandViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    var isExporting by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onBoreholeSelected(project, borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                // Handled in VM
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            RelativeDensityDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.isCalculated && uiState.result != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.result?.let { res ->
                    aiViewModel.sendMessage(
                        "تحليل نتائج اختبار الكثافة النسبية (Relative Density Test):\n" +
                        "محتوى الرطوبة: ${String.format(Locale.US, "%.1f", res.moistureContent)}%\n" +
                        "الكثافة الجافة: ${String.format(Locale.US, "%.3f", res.dryDensity)} g/cc\n" +
                        "الكثافة النسبية (Dr): ${String.format(Locale.US, "%.1f", res.relativeDensity)}%\n" +
                        "يرجى تقديم تقييم لدرجة رص التربة الرملية وتطبيقاتها."
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("Relative Density", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = onNavigateBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            val url = "https://drive.google.com/drive/folders/1wjPbyiu3judycveKSquFDHz7SEUpuLGR?usp=drive_link"
                            val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                tooltip = {
                                    PlainTooltip {
                                        Text("ASTM D4253 / D4254")
                                    }
                                },
                                state = rememberTooltipState()
                            ) {
                                TextButton(onClick = { context.startActivity(intent) }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.LibraryBooks,
                                        contentDescription = "Open Specification",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.specification))
                                }
                            }

                            IconButton(
                                onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        isExporting = true
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                isExporting = false
                                                val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(pdfIntent)
                                            },
                                            onError = { msg ->
                                                isExporting = false
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }
                                },
                                enabled = !isExporting && uiState.result != null
                            ) {
                                if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                else Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_to_pdf))
                            }
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                            }
                            IconButton(onClick = viewModel::saveReport) {
                                Icon(Icons.Default.Save, contentDescription = "Save")
                            }
                        }
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { paddingValues ->
                LazyColumn(
                    modifier = Modifier
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp)
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                                onAction = { showBoreholeSelector = true },
                                actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                            )
                        }
                    }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Example Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Simulate randomized sandy soil results", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Button(
                                onClick = { viewModel.loadExampleData() },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Randomize")
                            }
                        }
                    }
                }
                item {
                    RelativeDensityInputParameters(
                        data = uiState.data,
                        onDataChange = viewModel::onDataChange
                    )
                }

                    item {
                        AnimatedVisibility(visible = uiState.isCalculated && uiState.result != null) {
                            uiState.result?.let { result ->
                                RelativeDensityResultSection(result = result)
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelativeDensityDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun RelativeDensityInputParameters(
    data: RelativeDensityData,
    onDataChange: (RelativeDensityData) -> Unit
) {
    SectionCard(title = "Test Data", icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = data.wetSoilContainer, onValueChange = { onDataChange(data.copy(wetSoilContainer = it)) }, label = "Wet Soil + Container (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.containerWeight, onValueChange = { onDataChange(data.copy(containerWeight = it)) }, label = "Container (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.drySoilWeight, onValueChange = { onDataChange(data.copy(drySoilWeight = it)) }, label = "Dry Soil (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.volume, onValueChange = { onDataChange(data.copy(volume = it)) }, label = "Volume (cc)", keyboardType = KeyboardType.Decimal)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = data.maxDensity, onValueChange = { onDataChange(data.copy(maxDensity = it)) }, label = "Max Density (g/cc)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = data.minDensity, onValueChange = { onDataChange(data.copy(minDensity = it)) }, label = "Min Density (g/cc)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = data.requiredCompaction, onValueChange = { onDataChange(data.copy(requiredCompaction = it)) }, label = "Required Rel. Density (%)", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun RelativeDensityResultSection(result: RelativeDensityResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = "Moisture Content",
            value = "${String.format(Locale.US, "%.1f", result.moistureContent)}%"
        )
        ResultDisplay(
            title = "Dry Density",
            value = "${String.format(Locale.US, "%.3f", result.dryDensity)} g/cc"
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(
            title = "Relative Density (Dr)",
            value = "${String.format(Locale.US, "%.1f", result.relativeDensity)}%",
            isPrimary = true,
            valueColor = if (result.isPass) com.example.soillab.ui.theme.Green500 else MaterialTheme.colorScheme.error
        )
    }
}
