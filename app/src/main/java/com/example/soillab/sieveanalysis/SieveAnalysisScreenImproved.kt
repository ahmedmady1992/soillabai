package com.example.soillab.sieveanalysis

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

// 🟢 قاموس الأسماء القياسية للمناخل (للظهور في Dialog)
private val standardSieveNames = mapOf(
    75.0 to "3\"",
    63.0 to "2 1/2\"",
    50.0 to "2\"",
    37.5 to "1 1/2\"",
    25.0 to "1\"",
    19.0 to "3/4\"",
    12.5 to "1/2\"",
    9.5 to "3/8\"",
    4.75 to "No. 4",
    2.36 to "No. 8",
    2.00 to "No. 10",
    1.18 to "No. 16",
    0.85 to "No. 20",
    0.60 to "No. 30",
    0.425 to "No. 40",
    0.30 to "No. 50",
    0.15 to "No. 100",
    0.075 to "No. 200"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope() // 🟢 Coroutine Scope for Snackbar

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val calculatedResults = remember(uiState.result) {
        uiState.result?.sieves?.associateBy { it.id } ?: emptyMap()
    }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.sieve_analysis_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // 🟢 زر تصدير PDF (تصميم احترافي)
                    OutlinedButton(
                        onClick = {
                            if (uiState.result != null) {
                                // هنا يتم استدعاء دالة التصدير من الفيو مودل مستقبلاً
                                // viewModel.exportPdf()
                                scope.launch { snackbarHostState.showSnackbar("جاري إنشاء ملف PDF... (Coming Soon)") }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("يرجى إدخال البيانات وحساب النتائج أولاً") }
                            }
                        },
                        modifier = Modifier.padding(end = 8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PDF", fontWeight = FontWeight.Bold)
                    }

                    // زر الحفظ
                    FilledTonalButton(
                        onClick = { viewModel.saveReport() },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item {
                    SampleTypeSelector(
                        selectedType = uiState.parameters.sampleType,
                        onTypeSelected = viewModel::onSampleTypeChanged
                    )
                }

                item {
                    BoreholeLinker(
                        selectedBorehole = uiState.selectedBorehole,
                        onLinkClick = { viewModel.requestBoreholeLink() },
                        onUnlinkClick = { viewModel.onBoreholeUnlink() }
                    )
                    Spacer(Modifier.height(8.dp))
                    TestInfoSection(
                        info = uiState.testInfo,
                        onInfoChange = viewModel::onTestInfoChange,
                        isEnabled = uiState.selectedBorehole == null
                    )
                }

                item {
                    CardSection(title = stringResource(R.string.parameters_label), icon = Icons.Default.Science) {
                        NeuralInput(
                            value = uiState.parameters.initialWeight,
                            onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(initialWeight = it)) },
                            label = stringResource(R.string.total_sample_weight_g),
                            keyboardType = KeyboardType.Number
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = uiState.parameters.isWashed,
                                onCheckedChange = { viewModel.onParameterChange(uiState.parameters.copy(isWashed = it)) },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Text(stringResource(R.string.washed_sample_question), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (uiState.parameters.isWashed) {
                            NeuralInput(
                                value = uiState.parameters.dryWeightAfterWash,
                                onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(dryWeightAfterWash = it)) },
                                label = stringResource(R.string.dry_weight_after_wash_g)
                            )
                        }
                        if (uiState.parameters.sampleType == SampleType.SOIL) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NeuralInput(
                                    value = uiState.parameters.liquidLimit,
                                    onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(liquidLimit = it)) },
                                    label = stringResource(R.string.liquid_limit_abbr),
                                    modifier = Modifier.weight(1f)
                                )
                                NeuralInput(
                                    value = uiState.parameters.plasticLimit,
                                    onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(plasticLimit = it)) },
                                    label = stringResource(R.string.plastic_limit_abbr),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.sieve_col), Modifier.weight(0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(stringResource(R.string.size_col), Modifier.weight(0.5f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(stringResource(R.string.weight_col), Modifier.weight(0.8f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, textAlign = TextAlign.Center)
                                Text(stringResource(R.string.pass_pct_col), Modifier.weight(0.6f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(stringResource(R.string.ret_pct_col), Modifier.weight(0.6f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(Modifier.width(36.dp))
                            }

                            uiState.sieves.forEachIndexed { index, sieve ->
                                val calculatedSieve = calculatedResults[sieve.id]
                                SieveRow(
                                    sieve = sieve,
                                    calculatedSieve = calculatedSieve,
                                    onWeightChange = { viewModel.onSieveWeightChange(sieve.id, it) },
                                    onDelete = { viewModel.removeSieve(sieve) },
                                    isEven = index % 2 == 0
                                )
                                if (index < uiState.sieves.lastIndex) {
                                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), thickness = 0.5.dp)
                                }
                            }

                            // Actions - Removed Add Button
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.Center // توسيط زر تحميل المثال
                            ) {
                                TextButton(onClick = { viewModel.loadExampleData() }) {
                                    Text(stringResource(R.string.load_example_btn))
                                }
                            }
                        }
                    }
                }

                if (uiState.parameters.sampleType == SampleType.AGGREGATE) {
                    item {
                        SpecificationSelector(
                            availableSpecs = uiState.availableSpecs,
                            selectedSpec = uiState.selectedSpec,
                            onSpecSelected = viewModel::onSpecSelected,
                            onCreateCustom = { name, limits -> viewModel.createCustomSpec(name, limits) }
                        )
                    }
                }

                if (uiState.result != null) {
                    item {
                        SieveResultSection(
                            result = uiState.result!!,
                            spec = uiState.selectedSpec,
                            sampleType = uiState.parameters.sampleType
                        )
                    }
                }
            }
        }
    }
}

// ... (باقي الكود كما هو من النسخ السابقة: SampleTypeSelector, SpecificationSelector, SieveRow, CenteredSieveInput, SieveResultSection, CardSection, FractionCard, CoefficientItem, ClassificationRow, Container)
// تأكد من نسخها كاملة كما في الردود السابقة لضمان عمل الملف. سأقوم بإدراج الأجزاء المساعدة الأساسية فقط لضمان التجميع.

@Composable
fun SampleTypeSelector(
    selectedType: SampleType,
    onTypeSelected: (SampleType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Sample Type", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (selectedType == SampleType.SOIL) "Soil (تربة)" else "Aggregate (ركام)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(Icons.Default.ArrowDropDown, null)
            }

            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Soil (تربة)") },
                    onClick = { onTypeSelected(SampleType.SOIL); expanded = false }
                )
                DropdownMenuItem(
                    text = { Text("Aggregate (ركام)") },
                    onClick = { onTypeSelected(SampleType.AGGREGATE); expanded = false }
                )
            }
        }
    }
}

@Composable
fun SpecificationSelector(
    availableSpecs: List<SieveSpecification>,
    selectedSpec: SieveSpecification?,
    onSpecSelected: (SieveSpecification?) -> Unit,
    onCreateCustom: (String, List<SpecLimit>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var newSpecName by remember { mutableStateOf("") }

    var limitInputs by remember { mutableStateOf(mapOf<Double, Pair<String, String>>()) }

    if (showDialog && limitInputs.isEmpty()) {
        val standardSizes = standardSieveNames.keys.toList().sortedDescending()
        limitInputs = standardSizes.associateWith { "" to "" }
    }

    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "New Specification",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = newSpecName,
                        onValueChange = { newSpecName = it },
                        label = { Text("Spec Name (e.g. Project A Base)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                    Text("Define Limits (Passing %):", style = MaterialTheme.typography.labelLarge)
                    Divider(Modifier.padding(vertical = 8.dp))

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        item {
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                Text("Sieve Name", Modifier.weight(1.2f), fontWeight = FontWeight.Bold)
                                Text("Min %", Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text("Max %", Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }

                        items(limitInputs.keys.toList().sortedDescending()) { size ->
                            val (minVal, maxVal) = limitInputs[size] ?: ("" to "")
                            val sieveName = standardSieveNames[size] ?: "$size mm"

                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sieveName, Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)

                                OutlinedTextField(
                                    value = minVal,
                                    onValueChange = {
                                        limitInputs = limitInputs.toMutableMap().apply { put(size, it to maxVal) }
                                    },
                                    placeholder = { Text("-") },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center)
                                )
                                Spacer(Modifier.width(8.dp))
                                OutlinedTextField(
                                    value = maxVal,
                                    onValueChange = {
                                        limitInputs = limitInputs.toMutableMap().apply { put(size, minVal to it) }
                                    },
                                    placeholder = { Text("-") },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            if (newSpecName.isNotBlank()) {
                                val limits = limitInputs.mapNotNull { (size, pair) ->
                                    val min = pair.first.toDoubleOrNull()
                                    val max = pair.second.toDoubleOrNull()
                                    if (min != null && max != null) SpecLimit(size, min, max) else null
                                }

                                if (limits.isNotEmpty()) {
                                    onCreateCustom(newSpecName, limits)
                                    showDialog = false
                                    newSpecName = ""
                                    limitInputs = emptyMap()
                                }
                            }
                        }) {
                            Text("Create & Select")
                        }
                    }
                }
            }
        }
    }

    CardSection(title = "Specification Limits (Aggregate)", icon = Icons.Default.Settings) {
        Box(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedSpec?.name ?: "Select Specification...",
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
            )

            Box(Modifier.matchParentSize().clickable { expanded = true })

            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("None (No Limits)") },
                    onClick = { onSpecSelected(null); expanded = false }
                )
                availableSpecs.forEach { spec ->
                    DropdownMenuItem(
                        text = { Text(spec.name) },
                        onClick = { onSpecSelected(spec); expanded = false }
                    )
                }
            }
        }

        Button(
            onClick = { showDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("Create Custom Specification")
        }
    }
}

@Composable
fun SieveRow(
    sieve: Sieve,
    calculatedSieve: Sieve?,
    onWeightChange: (String) -> Unit,
    onDelete: () -> Unit,
    isEven: Boolean
) {
    val bgColor = if (isEven) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

    Row(
        Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(sieve.name, Modifier.weight(0.7f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(sieve.sizeMm.toString(), Modifier.weight(0.5f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Box(Modifier.weight(0.8f)) {
            CenteredSieveInput(
                value = sieve.retainedWeight,
                onValueChange = onWeightChange,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val passText = calculatedSieve?.let { String.format(Locale.US, "%.1f", it.percentPassing) } ?: "-"
        val retText = calculatedSieve?.let { String.format(Locale.US, "%.1f", it.percentRetained) } ?: "-"

        Text(
            text = passText,
            modifier = Modifier.weight(0.6f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = if ((calculatedSieve?.percentPassing ?: 0.0) > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = retText,
            modifier = Modifier.weight(0.6f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Hide delete for standard sieves (no delete button for now as requested)
        Spacer(Modifier.width(36.dp))
    }
}

@Composable
private fun CenteredSieveInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { newText ->
            val filtered = newText
                .replace('٠', '0').replace('١', '1').replace('٢', '2')
                .replace('٣', '3').replace('٤', '4').replace('٥', '5')
                .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
                .replace(',', '.')
                .filter { it.isDigit() || it == '.' }

            if (filtered.count { it == '.' } <= 1) {
                onValueChange(filtered)
            }
        },
        modifier = modifier.height(56.dp),
        textStyle = LocalTextStyle.current.copy(
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
fun SieveResultSection(result: SieveCalculationResult, spec: SieveSpecification?, sampleType: SampleType) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.results_analysis_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (sampleType == SampleType.AGGREGATE && spec != null && result.specCheck != null) {
                    AssistChip(
                        onClick = {},
                        label = { Text(if (result.specCheck.isPassing) "PASSING" else "FAILING") },
                        leadingIcon = {
                            Icon(
                                if (result.specCheck.isPassing) Icons.Default.CheckCircle else Icons.Default.Error,
                                null,
                                tint = if (result.specCheck.isPassing) Green500 else MaterialTheme.colorScheme.error
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (result.specCheck.isPassing) Green500.copy(alpha = 0.1f) else MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                        )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            AndroidView(
                factory = { ctx ->
                    LineChart(ctx).apply {
                        description.isEnabled = false
                        setTouchEnabled(true)
                        isDragEnabled = true
                        setScaleEnabled(true)
                        setPinchZoom(true)
                        setDrawGridBackground(false)
                        xAxis.position = XAxis.XAxisPosition.BOTTOM
                        xAxis.setDrawGridLines(true)
                        axisRight.isEnabled = false
                        legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
                    }
                },
                update = { chart ->
                    val validEntries = result.sieves
                        .filter { it.sizeMm > 0 && it.retainedWeight.isNotBlank() && !it.percentPassing.isNaN() }
                        .map { Entry(log10(it.sizeMm).toFloat(), it.percentPassing.toFloat()) }
                        .sortedBy { it.x }

                    val dataSets = ArrayList<com.github.mikephil.charting.interfaces.datasets.ILineDataSet>()

                    if (spec != null) {
                        val upperEntries = spec.limits.map { Entry(log10(it.sizeMm).toFloat(), it.maxPassing.toFloat()) }.sortedBy { it.x }
                        val lowerEntries = spec.limits.map { Entry(log10(it.sizeMm).toFloat(), it.minPassing.toFloat()) }.sortedBy { it.x }

                        val upperSet = LineDataSet(upperEntries, "Max Limit").apply {
                            color = Color.Red.toArgb()
                            lineWidth = 2f
                            enableDashedLine(10f, 10f, 0f)
                            setDrawCircles(false)
                            setDrawValues(false)
                        }
                        val lowerSet = LineDataSet(lowerEntries, "Min Limit").apply {
                            color = Color.Red.toArgb()
                            lineWidth = 2f
                            enableDashedLine(10f, 10f, 0f)
                            setDrawCircles(false)
                            setDrawValues(false)
                        }
                        dataSets.add(upperSet)
                        dataSets.add(lowerSet)
                    }

                    if (validEntries.isNotEmpty()) {
                        val mainSet = LineDataSet(validEntries, "Passing %").apply {
                            color = Color.Blue.toArgb()
                            lineWidth = 3f
                            setDrawCircles(true)
                            setCircleColor(Color.Blue.toArgb())
                            circleRadius = 4f
                            setDrawValues(false)
                            mode = LineDataSet.Mode.CUBIC_BEZIER
                        }
                        dataSets.add(mainSet)
                    }

                    if (dataSets.isNotEmpty()) {
                        chart.data = LineData(dataSets)
                        chart.xAxis.valueFormatter = object : ValueFormatter() {
                            override fun getFormattedValue(value: Float): String {
                                val size = 10.0.pow(value.toDouble())
                                return if (size < 0.1) String.format(Locale.US, "%.3f", size)
                                else if (size < 1) String.format(Locale.US, "%.2f", size)
                                else String.format(Locale.US, "%.1f", size)
                            }
                        }
                        chart.axisLeft.valueFormatter = object : ValueFormatter() {
                            override fun getFormattedValue(value: Float): String = String.format(Locale.US, "%.0f", value)
                        }

                        chart.invalidate()
                    } else {
                        chart.clear()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FractionCard(stringResource(R.string.gravel_pct), result.percentGravel, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
        FractionCard(stringResource(R.string.sand_pct), result.percentSand, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
        FractionCard(stringResource(R.string.fines_pct), result.percentFines, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
    }

    if (sampleType == SampleType.SOIL) {
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CoefficientItem("D10", result.d10)
                    CoefficientItem("D30", result.d30)
                    CoefficientItem("D60", result.d60)
                }
                Divider(Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CoefficientItem("Cu", result.cu)
                    CoefficientItem("Cc", result.cc)
                    CoefficientItem("FM", result.finenessModulus)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        CardSection(title = stringResource(R.string.classification_label), icon = Icons.Default.AutoAwesome) {
            result.classification?.let {
                val uscsName = if (it.uscs.groupNameResId != 0) stringResource(it.uscs.groupNameResId) else it.uscs.groupNameFallback
                val aashtoName = if (it.aashto.descriptionResId != 0) stringResource(it.aashto.descriptionResId) else it.aashto.descriptionFallback

                Column(Modifier.fillMaxWidth()) {
                    ClassificationRow("USCS", "${it.uscs.groupSymbol} - $uscsName")
                    Spacer(Modifier.height(8.dp))
                    ClassificationRow("AASHTO", "${it.aashto.groupName} ($aashtoName)")
                }

                it.customCommentary.takeIf { c -> c.isNotBlank() }?.let { commentary ->
                    Spacer(Modifier.height(16.dp))
                    Container(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.smart_report_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(commentary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    } else {
        if (result.specCheck != null && !result.specCheck.isPassing) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Out of Spec Limits:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    result.specCheck.failedSieves.forEach { failure ->
                        Text("• $failure", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }
}

// ... (Helper Composables remain unchanged) ...
@Composable
fun CardSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Divider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun FractionCard(label: String, value: Double, bgColor: Color, textColor: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = MaterialTheme.shapes.small
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
            Text(
                String.format(Locale.US, "%.1f%%", value),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun CoefficientItem(label: String, value: Double?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(80.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value?.let { String.format(Locale.US, "%.3f", it) } ?: "-",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ClassificationRow(system: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = "$system:",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.width(70.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun Container(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier, content = content)
}