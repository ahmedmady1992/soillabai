package com.example.soillab.sieveanalysis

import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.* // افترض وجود مكونات مشتركة هنا
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(), // لحقن بيانات المشروع
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState(initial = null)

    // مراقبة رسائل المستخدم (Toasts)
    val context = LocalContext.current
    LaunchedEffect(userMessage) {
        userMessage?.let {
            android.widget.Toast.makeText(context, context.getString(it), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // Scroll State
    val scrollState = rememberScrollState()

    // Bottom Sheet for Borehole Selection
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Listen for Borehole Link Request
    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
        }
    }

    if (showBoreholeSelector) {
        ModalBottomSheet(
            onDismissRequest = { showBoreholeSelector = false },
            sheetState = sheetState
        ) {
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
    }

    // Custom Specification Dialog
    if (uiState.showingCustomSpecDialog) {
        CustomSpecDialog(
            sieves = uiState.sieves.filter { it.opening > 0 },
            onDismiss = { viewModel.showCustomSpecDialog(false) },
            onSave = { name, limits -> viewModel.saveCustomSpec(name, limits) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sieve Analysis", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // زر الحفظ
                    IconButton(onClick = { viewModel.saveReport() }) {
                        Icon(Icons.Default.Save, contentDescription = "Save Report", tint = MaterialTheme.colorScheme.primary)
                    }
                    // زر القائمة (تصدير، مثال، الخ)
                    var menuExpanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Load Example Data") },
                            onClick = { viewModel.loadExampleData(); menuExpanded = false },
                            leadingIcon = { Icon(Icons.Default.Science, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export to PDF") },
                            onClick = { viewModel.exportReport(); menuExpanded = false },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Borehole Linker Header
            BoreholeHeader(
                borehole = uiState.selectedBorehole,
                onLinkClick = { showBoreholeSelector = true },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            // 2. Test Info & Parameters
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Test Parameters", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                    // Sample Type Dropdown
                    var typeExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                        OutlinedTextField(
                            value = stringResource(uiState.sampleType.displayNameResId),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sample Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            SampleType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(type.displayNameResId)) },
                                    onClick = {
                                        viewModel.onSampleTypeChange(type)
                                        typeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Initial Weight
                    OutlinedTextField(
                        value = uiState.parameters.initialWeight,
                        onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(initialWeight = it)) },
                        label = { Text("Total Dry Weight (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Atterberg Limits (Only for Soil)
                    if (uiState.sampleType == SampleType.SOIL) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = uiState.parameters.liquidLimit,
                                onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(liquidLimit = it)) },
                                label = { Text("Liquid Limit (LL)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = uiState.parameters.plasticLimit,
                                onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(plasticLimit = it)) },
                                label = { Text("Plastic Limit (PL)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Data Entry Grid
            Card(elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sieve Size", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("Cum. Ret. (g)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text("% Passing", modifier = Modifier.weight(0.8f), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    }
                    HorizontalDivider()

                    uiState.sieves.forEachIndexed { index, sieve ->
                        SieveRowItem(
                            sieve = sieve,
                            onWeightChanged = { viewModel.updateSieveWeight(index, it) }
                        )
                        HorizontalDivider(modifier = Modifier.alpha(0.5f))
                    }
                }
            }

            // 4. Results Section (Chart & Classification)
            AnimatedVisibility(
                visible = uiState.result != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                uiState.result?.let { result ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

                        // Specification Selector
                        SpecificationSelector(
                            selectedSpec = uiState.selectedSpec,
                            customSpecs = uiState.customSpecs,
                            onSpecSelected = { viewModel.updateSpec(it) },
                            onCreateCustom = { viewModel.showCustomSpecDialog(true) }
                        )

                        // The Chart
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier.height(350.dp)
                        ) {
                            GradationChart(
                                sieves = result.sieves,
                                spec = uiState.selectedSpec
                            )
                        }

                        // Classification Results
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Classification Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ResultItem("AASHTO", "${result.classification?.aashto?.groupName} (${result.classification?.aashto?.groupIndex})")
                                    ResultItem("USCS", "${result.classification?.uscs?.groupSymbol}")
                                }
                                Spacer(Modifier.height(8.dp))
                                Divider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ResultItem("Gravel", "${String.format(Locale.US, "%.1f", result.percentGravel)}%")
                                    ResultItem("Sand", "${String.format(Locale.US, "%.1f", result.percentSand)}%")
                                    ResultItem("Fines", "${String.format(Locale.US, "%.1f", result.percentFines)}%")
                                }
                            }
                        }

                        // Soil Constants (D-Values)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoilConstantCard("D10", result.d10, Modifier.weight(1f))
                            SoilConstantCard("D30", result.d30, Modifier.weight(1f))
                            SoilConstantCard("D60", result.d60, Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoilConstantCard("Cu", result.cu, Modifier.weight(1f))
                            SoilConstantCard("Cc", result.cc, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Calculate Button (if result is null or dirty)
            if (uiState.result == null) {
                Button(
                    onClick = { viewModel.calculate() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("CALCULATE RESULTS")
                    }
                }
            }

            Spacer(Modifier.height(50.dp)) // Padding for bottom
        }
    }
}

// ----------------------------------------------------------------------
// 🧩 Sub-Components
// ----------------------------------------------------------------------

@Composable
fun BoreholeHeader(
    borehole: Borehole?,
    onLinkClick: () -> Unit,
    onUnlinkClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Project / Borehole", style = MaterialTheme.typography.labelSmall)
                Text(
                    text = borehole?.let { "${it.projectId} / ${it.name}" } ?: "Not Linked",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (borehole == null) {
                Button(onClick = onLinkClick, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Link")
                }
            } else {
                IconButton(onClick = onUnlinkClick) {
                    Icon(Icons.Default.LinkOff, null, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun SieveRowItem(sieve: Sieve, onWeightChanged: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(sieve.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            if (sieve.opening > 0) {
                Text("${sieve.opening} mm", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        }

        OutlinedTextField(
            value = sieve.retainedWeight,
            onValueChange = onWeightChanged,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            )
        )

        Text(
            text = String.format(Locale.US, "%.1f", sieve.percentPassing),
            modifier = Modifier.weight(0.8f),
            textAlign = TextAlign.End,
            fontWeight = FontWeight.Bold,
            color = if (sieve.percentPassing > 0) MaterialTheme.colorScheme.primary else Color.Gray
        )
    }
}

@Composable
fun ResultItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(0.7f))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun SoilConstantCard(label: String, value: Double?, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = value?.let { String.format(Locale.US, "%.3f", it) } ?: "-",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationSelector(
    selectedSpec: Specification?,
    customSpecs: List<Specification>,
    onSpecSelected: (Specification?) -> Unit,
    onCreateCustom: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    // Default Specs (Hardcoded Examples + Custom)
    val allSpecs = listOf(
        Specification("1", "AASHTO M147 Grade A", 0, listOf(
            SpecificationLimit(25.0, 25.0, 100f, 100f),
            SpecificationLimit(9.5, 9.5, 30f, 65f),
            SpecificationLimit(4.75, 4.75, 25f, 55f),
            SpecificationLimit(2.0, 2.0, 15f, 40f),
            SpecificationLimit(0.425, 0.425, 8f, 20f),
            SpecificationLimit(0.075, 0.075, 2f, 8f)
        )),
        Specification("2", "AASHTO M147 Grade B", 0, emptyList()) // Placeholder
    ) + customSpecs

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedSpec?.name ?: "Select Specification (Optional)",
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                focusedLabelColor = MaterialTheme.colorScheme.secondary
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("None") },
                onClick = { onSpecSelected(null); expanded = false }
            )
            allSpecs.forEach { spec ->
                DropdownMenuItem(
                    text = { Text(spec.name) },
                    onClick = { onSpecSelected(spec); expanded = false }
                )
            }
            Divider()
            DropdownMenuItem(
                text = { Text("Create Custom...", color = MaterialTheme.colorScheme.primary) },
                onClick = { onCreateCustom(); expanded = false },
                leadingIcon = { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary) }
            )
        }
    }
}

// ----------------------------------------------------------------------
// 📊 MPAndroidChart Integration (The Cool Part)
// ----------------------------------------------------------------------

@Composable
fun GradationChart(sieves: List<Sieve>, spec: Specification?) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val errorColor = MaterialTheme.colorScheme.error.toArgb()
    val surfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()

    AndroidView(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                setTouchEnabled(true)
                setPinchZoom(true)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)

                // X-Axis (Logarithmic Scale)
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = surfaceColor
                    setDrawGridLines(true)
                    // Custom Formatter to show 0.01, 0.1, 1, 10, 100
                    valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            // Value is log10(size)
                            val actualSize = 10.0.pow(value.toDouble())
                            return if (actualSize >= 1) String.format("%.0f", actualSize)
                            else String.format("%.2f", actualSize)
                        }
                    }
                    axisMinimum = -2f // 0.01 mm
                    axisMaximum = 2.3f // ~200 mm
                }

                // Left Axis (% Passing)
                axisLeft.apply {
                    textColor = surfaceColor
                    axisMinimum = 0f
                    axisMaximum = 100f
                    setDrawGridLines(true)
                }

                axisRight.isEnabled = false
                legend.textColor = surfaceColor
            }
        },
        update = { chart ->
            // Prepare Data Points
            // We use log10(opening) for X-axis to simulate semi-log scale
            val entries = sieves
                .filter { it.opening > 0.001 } // Filter out pan or invalid
                .map {
                    Entry(log10(it.opening).toFloat(), it.percentPassing.toFloat())
                }
                .sortedBy { it.x } // Sort by size

            val dataSet = LineDataSet(entries, "Gradation Curve").apply {
                color = primaryColor
                setCircleColor(primaryColor)
                lineWidth = 2.5f
                circleRadius = 4f
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER // Smooth curve
            }

            val dataSets = mutableListOf<ILineDataSet>(dataSet)

            // Add Specs Limits if available
            spec?.limits?.let { limits ->
                val minEntries = limits.map { Entry(log10(it.sieveOpening).toFloat(), it.minPassing) }.sortedBy { it.x }
                val maxEntries = limits.map { Entry(log10(it.sieveOpening).toFloat(), it.maxPassing) }.sortedBy { it.x }

                val minSet = LineDataSet(minEntries, "Lower Limit").apply {
                    color = errorColor
                    lineWidth = 1.5f
                    enableDashedLine(10f, 5f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                }

                val maxSet = LineDataSet(maxEntries, "Upper Limit").apply {
                    color = errorColor
                    lineWidth = 1.5f
                    enableDashedLine(10f, 5f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                }

                dataSets.add(minSet)
                dataSets.add(maxSet)
            }

            chart.data = LineData(dataSets)
            chart.invalidate() // Refresh
        }
    )
}

// ----------------------------------------------------------------------
// 🛠️ Custom Dialogs
// ----------------------------------------------------------------------

@Composable
fun CustomSpecDialog(
    sieves: List<Sieve>,
    onDismiss: () -> Unit,
    onSave: (String, List<SpecificationLimit>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    // Map of Size -> (Min String, Max String)
    val limitsState = remember { mutableStateMapOf<Double, Pair<String, String>>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Create Custom Specification", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Spec Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                Text("Enter Limits:", fontWeight = FontWeight.Bold)

                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    sieves.forEach { sieve ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(sieve.name, Modifier.width(60.dp), style = MaterialTheme.typography.bodySmall)

                            val current = limitsState[sieve.opening] ?: ("" to "")

                            OutlinedTextField(
                                value = current.first,
                                onValueChange = { limitsState[sieve.opening] = it to current.second },
                                placeholder = { Text("Min") },
                                modifier = Modifier.weight(1f).padding(end = 4.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )

                            OutlinedTextField(
                                value = current.second,
                                onValueChange = { limitsState[sieve.opening] = current.first to it },
                                placeholder = { Text("Max") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val limits = limitsState.mapNotNull { (size, pair) ->
                                val min = pair.first.toFloatOrNull()
                                val max = pair.second.toFloatOrNull()
                                if (min != null || max != null) {
                                    SpecificationLimit(
                                        sieveOpening = size,
                                        minPassing = min ?: 0f,
                                        maxPassing = max ?: 100f
                                    )
                                } else null
                            }
                            onSave(name, limits)
                        },
                        enabled = name.isNotEmpty()
                    ) { Text("Save") }
                }
            }
        }
    }
}