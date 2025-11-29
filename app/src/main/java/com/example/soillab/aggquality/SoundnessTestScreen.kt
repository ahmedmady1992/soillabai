package com.example.soillab.aggquality

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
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
import com.example.soillab.ui.theme.Green500
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessTestScreen(
    viewModel: SoundnessTestViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    var isExporting by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
     LaunchedEffect(Unit) {
        viewModel.userMessage.collect {
            it?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false },
            onBoreholeCreated = { borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false }
        )
    }

    LaunchedEffect(reportIdToLoad) { viewModel.loadReportForEditing(reportIdToLoad) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SoundnessDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Soundness Test", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1aMNub7zLDM9F6JU-8FPKE7iNr8TblIbF?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM C88")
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
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = "Edit Report Header")
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") }
                        IconButton(onClick = {
                            val activity = context as Activity
                            RewardedAdManager.showAd(activity) {
                                isExporting = true
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        isExporting = false
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(intent, "Open Report"))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "No PDF viewer found.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { error ->
                                        isExporting = false
                                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }, enabled = !isExporting && uiState.result != null) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export to PDF")
                        }
                    }
                )
            },
             snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = "Project Identifiers", icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = "Location/BH",
                            value = uiState.selectedBorehole?.boreholeName ?: "Not Linked",
                            onAction = { 
                                if (uiState.selectedBorehole == null) viewModel.requestBoreholeLink()
                                else viewModel.onBoreholeUnlink()
                            },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }
                item {
                    DataPanel(title = "Settings") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Solution:", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.width(8.dp))
                            FilterChip(
                                selected = uiState.data.solutionType == SoundnessSolutionType.SODIUM_SULFATE,
                                onClick = { viewModel.onSolutionTypeChange(SoundnessSolutionType.SODIUM_SULFATE) },
                                label = { Text("Sodium Sulfate") }
                            )
                            Spacer(Modifier.width(8.dp))
                            FilterChip(
                                selected = uiState.data.solutionType == SoundnessSolutionType.MAGNESIUM_SULFATE,
                                onClick = { viewModel.onSolutionTypeChange(SoundnessSolutionType.MAGNESIUM_SULFATE) },
                                label = { Text("Magnesium Sulfate") }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        NeuralInput(
                            value = uiState.data.specLimit,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(specLimit = it)) },
                            label = "Max Loss (%)",
                            keyboardType = KeyboardType.Number
                        )
                    }
                }
                item {
                    DataPanel(title = "Fractions Data") {
                        uiState.data.fractions.forEachIndexed { index, fraction ->
                            Text(fraction.sieveSize, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuralInput(
                                    value = fraction.initialWeight,
                                    onValueChange = { viewModel.onFractionDataChange(index, it, fraction.finalWeight) },
                                    label = "Initial (g)", modifier = Modifier.weight(1f)
                                )
                                NeuralInput(
                                    value = fraction.finalWeight,
                                    onValueChange = { viewModel.onFractionDataChange(index, fraction.initialWeight, it) },
                                    label = "Final (g)", modifier = Modifier.weight(1f)
                                )
                            }
                            if(index < uiState.data.fractions.lastIndex) Divider(Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
                item {
                    ActionButtons(onCompute = { viewModel.calculate() }, onLoadExample = viewModel::loadExampleData)
                }
                item {
                    if (uiState.result != null) {
                        SoundnessResultPanel(uiState.result!!, uiState.data.specLimit.toDoubleOrNull())
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessDrawerContent(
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
            OutlinedTextField(value = testInfo.sampleNo, onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) }, label = { Text(stringResource(R.string.sample_no)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.depth, onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) }, label = { Text(stringResource(R.string.borehole_depth_m_label)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.sampleDescription, onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) }, label = { Text(stringResource(R.string.sample_description)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.testDate, onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) }, label = { Text(stringResource(R.string.test_date)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.testedBy, onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) }, label = { Text(stringResource(R.string.tested_by)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.checkedBy, onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) }, label = { Text(stringResource(R.string.checked_by)) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SoundnessResultPanel(result: SoundnessTestResult, specLimit: Double?) {
    val isPass = specLimit == null || result.weightedAverageLoss <= specLimit
    DataPanel(title = "Results") {
        ResultDisplay(
            title = "Weighted Average Loss",
            value = String.format(Locale.US, "%.1f%%", result.weightedAverageLoss),
            isPrimary = true,
            valueColor = if (isPass) Green500 else MaterialTheme.colorScheme.error
        )
        if (specLimit != null) {
            Text(
                text = if (isPass) "PASS (Limit: ${String.format(Locale.US, "%.1f%%", specLimit)})"
                       else "FAIL (Limit: ${String.format(Locale.US, "%.1f%%", specLimit)})",
                color = if (isPass) Green500 else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
