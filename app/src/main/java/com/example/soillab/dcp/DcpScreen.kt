package com.example.soillab.dcp

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack // Corrected import
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.* // Removed unused imports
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
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcpScreen(
    viewModel: DcpViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String, // Added reportIdToLoad parameter
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }

    // Load report if reportIdToLoad is not "new"
    LaunchedEffect(reportIdToLoad) {
        if (reportIdToLoad != "new") {
            viewModel.loadReport(reportIdToLoad)
        }
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
     LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DcpDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { viewModel.requestBoreholeLink() },
                onUnlinkClick = { viewModel.onBoreholeUnlink() },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.dcp_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") // Corrected icon
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = "Edit Report Header")
                        }
                        IconButton(onClick = viewModel::saveReport) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                        IconButton(
                            onClick = {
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
                                        } catch (_: Exception) { // Corrected catch block
                                            Toast.makeText(context, "No PDF viewer found.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { error ->
                                        isExporting = false
                                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            enabled = !isExporting
                        ) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Readings (Cumulative)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(onClick = viewModel::addReading) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                itemsIndexed(uiState.readings) { index, reading ->
                    DcpReadingRow(
                        index = index,
                        reading = reading,
                        onBlowsChange = { viewModel.updateReading(index, it, reading.cumulativePenetration) },
                        onPenetrationChange = { viewModel.updateReading(index, reading.cumulativeBlows, it) },
                        onDelete = { viewModel.removeReading(index) }
                    )
                    if (index < uiState.readings.lastIndex) HorizontalDivider() // Corrected Divider
                }

                item {
                    Button(
                        onClick = viewModel::calculateResults,
                        modifier = Modifier.fillMaxWidth().padding(vertical=8.dp)
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription=null)
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Calculate Results")
                    }
                }

                if (uiState.result != null) {
                    item {
                        DcpResultSection(result = uiState.result!!)
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcpDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    selectedBorehole: com.example.soillab.project.Borehole?,
    onLinkClick: () -> Unit,
    onUnlinkClick: () -> Unit,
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
                Text("Report Header", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = "Close Drawer")
                }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            BoreholeLinker(
                selectedBorehole = selectedBorehole,
                onLinkClick = onLinkClick,
                onUnlinkClick = onUnlinkClick
            )

            OutlinedTextField(
                value = testInfo.sampleNo,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) },
                label = { Text("Sample No.") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.depth,
                onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) },
                label = { Text("Depth (m)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.sampleDescription,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) },
                label = { Text("Sample Description") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testDate,
                onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) },
                label = { Text("Test Date") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) },
                label = { Text("Tested By") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.checkedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) },
                label = { Text("Checked By") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


@Composable
fun DcpReadingRow(
    index: Int,
    reading: DcpReadingPoint,
    onBlowsChange: (String) -> Unit,
    onPenetrationChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("#$index", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(30.dp))
        OutlinedTextField(
            value = reading.cumulativeBlows,
            onValueChange = onBlowsChange,
            label = { Text("Cum. Blows") },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            value = reading.cumulativePenetration,
            onValueChange = onPenetrationChange,
            label = { Text("Cum. Pen (mm)") },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun DcpResultSection(result: DcpResult) {
    Card(
        modifier=Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Analysis Results", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Text("Total Depth: ${String.format(Locale.US, "%.1f", result.totalDepth)} mm", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            
            // Header
            Row(modifier=Modifier.padding(vertical=8.dp)){
                 Text("Layer", modifier=Modifier.weight(1f), style=MaterialTheme.typography.labelMedium)
                 Text("Depth (mm)", modifier=Modifier.weight(2f), style=MaterialTheme.typography.labelMedium)
                 Text("DCP Index", modifier=Modifier.weight(2f), style=MaterialTheme.typography.labelMedium)
                 Text("Est. CBR %", modifier=Modifier.weight(1.5f), style=MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
             HorizontalDivider()

            result.layers.forEachIndexed { index, layer ->
               Row(modifier=Modifier.padding(vertical=4.dp), verticalAlignment = Alignment.CenterVertically){
                    Text(
                        text = "${index + 1}",
                        modifier=Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                     Text(
                        text = "${String.format(Locale.US, "%.0f", layer.depthStart)} - ${String.format(Locale.US, "%.0f", layer.depthEnd)}",
                        modifier=Modifier.weight(2f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f", layer.avgDcpIndex),
                        modifier=Modifier.weight(2f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", layer.estimatedCbr),
                        modifier=Modifier.weight(1.5f),
                        style = MaterialTheme.typography.bodyMedium,
                         color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}