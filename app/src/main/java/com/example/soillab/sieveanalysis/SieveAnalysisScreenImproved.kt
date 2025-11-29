package com.example.soillab.sieveanalysis

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.theme.Green500
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

// دالة لتحويل الأرقام للعربية للانجليزية
fun String.toEnglishDigits(): String {
    return this.replace('٠', '0').replace('١', '1').replace('٢', '2')
        .replace('٣', '3').replace('٤', '4').replace('٥', '5')
        .replace('٦', '6').replace('٧', '7').replace('٨', '8')
        .replace('٩', '9').replace(',', '.')
}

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
    val scope = rememberCoroutineScope()
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // تحويل القائمة لخريطة لسرعة الوصول
    val calculatedResults = remember(uiState.result) {
        uiState.result?.sieves?.associateBy { it.id } ?: emptyMap()
    }

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { snackbarHostState.showSnackbar(it) }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, bh -> viewModel.onBoreholeSelected(bh); showBoreholeSelector = false },
            onBoreholeCreated = { bh -> viewModel.onBoreholeSelected(bh); showBoreholeSelector = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sieve Analysis", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = {
                    OutlinedButton(
                        onClick = {
                            if (uiState.result != null) {
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        try { context.startActivity(intent) } catch (e: Exception) { scope.launch { snackbarHostState.showSnackbar("No PDF Viewer") } }
                                    },
                                    onError = { scope.launch { snackbarHostState.showSnackbar(it) } }
                                )
                            } else scope.launch { snackbarHostState.showSnackbar("Calculate first") }
                        }, modifier = Modifier.padding(end = 8.dp)
                    ) { Icon(Icons.Default.PictureAsPdf, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("PDF") }
                    IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item { SampleTypeSelector(uiState.parameters.sampleType, viewModel::onSampleTypeChanged) }
            item { BoreholeLinkerCard(uiState.selectedBorehole, { viewModel.requestBoreholeLink() }, { viewModel.onBoreholeUnlink() }) }

            // 🟢 قسم الإعدادات (تمت إعادة إضافة أزرار اختيار طريقة الوزن)
            item {
                CardSection("Parameters", Icons.Default.Science) {
                    NeuralInput(value = uiState.parameters.initialWeight, onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(initialWeight = it)) }, label = "Total Weight (g)")

                    // --- أزرار اختيار طريقة الوزن ---
                    Text("Weighing Method:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isCumulative = uiState.parameters.weighingMethod == WeighingMethod.CUMULATIVE

                        // زر تراكمي
                        Button(
                            onClick = { viewModel.onParameterChange(uiState.parameters.copy(weighingMethod = WeighingMethod.CUMULATIVE)) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCumulative) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isCumulative) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Cumulative")
                        }

                        // زر فردي (محجوز)
                        Button(
                            onClick = { viewModel.onParameterChange(uiState.parameters.copy(weighingMethod = WeighingMethod.INDIVIDUAL)) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isCumulative) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (!isCumulative) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Individual")
                        }
                    }
                    // -----------------------------

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = uiState.parameters.isWashed, onCheckedChange = { viewModel.onParameterChange(uiState.parameters.copy(isWashed = it)) })
                        Text("Washed Sample?")
                    }
                    if(uiState.parameters.isWashed) NeuralInput(value = uiState.parameters.dryWeightAfterWash, onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(dryWeightAfterWash = it)) }, label = "Dry Wt. After Wash (g)")

                    if(uiState.parameters.sampleType == SampleType.SOIL) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) { NeuralInput(value = uiState.parameters.liquidLimit, onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(liquidLimit = it)) }, label = "LL") }
                            Box(Modifier.weight(1f)) { NeuralInput(value = uiState.parameters.plasticLimit, onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(plasticLimit = it)) }, label = "PL") }
                        }
                    }
                }
            }

            // جدول البيانات
            item {
                Card(elevation = CardDefaults.cardElevation(4.dp)) {
                    Column {
                        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)) {
                            Text("Sieve", Modifier.weight(0.7f), fontWeight = FontWeight.Bold)
                            // تغيير العنوان ديناميكياً
                            val weightTitle = if(uiState.parameters.weighingMethod == WeighingMethod.CUMULATIVE) "Cum. Wt" else "Ret. Wt"
                            Text(weightTitle, Modifier.weight(0.8f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("%Pass", Modifier.weight(0.6f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Spacer(Modifier.width(36.dp))
                        }
                        uiState.sieves.forEachIndexed { i, s ->
                            SieveRow(s, calculatedResults[s.id], { viewModel.onSieveWeightChange(s.id, it) }, { viewModel.removeSieve(s) }, i % 2 == 0)
                        }
                        TextButton(onClick = { viewModel.loadExampleData() }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Load Example") }
                    }
                }
            }

            if (uiState.parameters.sampleType == SampleType.AGGREGATE) {
                item { SpecificationSelector(uiState.availableSpecs, uiState.selectedSpec, viewModel::onSpecSelected, viewModel::createCustomSpec) }
            }

            if (uiState.result != null) {
                item { SieveResultSection(uiState.result!!, uiState.selectedSpec, uiState.parameters.sampleType) }
            }
        }
    }
}

// --- Helper Composables ---

@Composable
fun NeuralInput(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Number) {
    OutlinedTextField(
        value = value,
        onValueChange = {
            val en = it.toEnglishDigits()
            if(en.all { c -> c.isDigit() || c == '.' }) onValueChange(en)
        },
        label = { Text(label) }, modifier = modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
fun SieveRow(sieve: Sieve, calc: Sieve?, onChange: (String) -> Unit, onDelete: () -> Unit, isEven: Boolean) {
    Row(Modifier.fillMaxWidth().background(if(isEven) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(0.3f)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(0.7f)) { Text(sieve.name); Text("${sieve.sizeMm} mm", style = MaterialTheme.typography.bodySmall, color = Color.Gray) }

        OutlinedTextField(
            value = sieve.retainedWeight,
            onValueChange = {
                val en = it.toEnglishDigits()
                if(en.all { c -> c.isDigit() || c == '.' }) onChange(en)
            },
            modifier = Modifier.weight(0.8f).height(50.dp),
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        Text(
            text = calc?.let { String.format(Locale.US, "%.1f", it.percentPassing) } ?: "-",
            modifier = Modifier.weight(0.6f),
            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
        )
        IconButton(onClick = onDelete, Modifier.size(24.dp)) { if(!sieve.isPan) Icon(Icons.Default.Delete, null, tint = Color.Gray) }
    }
}

@Composable
fun SieveResultSection(result: SieveCalculationResult, spec: SieveSpecification?, sampleType: SampleType) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Results", fontWeight = FontWeight.Bold)
                if (sampleType == SampleType.AGGREGATE && spec != null && result.specCheck != null) Text(if(result.specCheck.isPassing) "PASS" else "FAIL", color = if(result.specCheck.isPassing) Green500 else Color.Red, fontWeight = FontWeight.Bold)
            }
            if (sampleType == SampleType.SOIL) { Text("USCS: ${result.classification?.uscs?.groupSymbol ?: "N/A"}", fontWeight = FontWeight.Bold); Text(result.classification?.customCommentary ?: "", style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(16.dp))
            AndroidView(factory = { ctx -> LineChart(ctx).apply { description.isEnabled = false; setTouchEnabled(true); xAxis.position = XAxis.XAxisPosition.BOTTOM; axisRight.isEnabled = false } }, update = { chart ->
                val entries = result.sieves.filter { it.sizeMm > 0 && !it.percentPassing.isNaN() }.map { Entry(log10(it.sizeMm).toFloat(), it.percentPassing.toFloat()) }.sortedBy { it.x }
                if (entries.isNotEmpty()) {
                    val set = LineDataSet(entries, "Passing %").apply { color = android.graphics.Color.BLUE; lineWidth = 2f; setDrawCircles(true); mode = LineDataSet.Mode.CUBIC_BEZIER }
                    chart.data = LineData(set); chart.xAxis.valueFormatter = object : ValueFormatter() { override fun getFormattedValue(value: Float): String = String.format(Locale.US, "%.1f", 10.0.pow(value.toDouble())) }; chart.invalidate()
                }
            }, modifier = Modifier.fillMaxWidth().height(250.dp))
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FractionCard("Gravel", result.percentGravel, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
                FractionCard("Sand", result.percentSand, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                FractionCard("Fines", result.percentFines, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun FractionCard(label: String, value: Double, bgColor: Color, textColor: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = bgColor)) { Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(label, style = MaterialTheme.typography.labelSmall); Text(String.format(Locale.US, "%.1f%%", value), fontWeight = FontWeight.Bold, color = textColor) } }
}

@Composable
fun SampleTypeSelector(selected: SampleType, onSelect: (SampleType) -> Unit) {
    var exp by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().clickable { exp = true }) { Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Type: ${if(selected == SampleType.SOIL) "Soil" else "Aggregate"}", fontWeight = FontWeight.Bold); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) { DropdownMenuItem(text = { Text("Soil") }, onClick = { onSelect(SampleType.SOIL); exp = false }); DropdownMenuItem(text = { Text("Aggregate") }, onClick = { onSelect(SampleType.AGGREGATE); exp = false }) } }
}
@Composable
fun BoreholeLinkerCard(selected: com.example.soillab.data.Borehole?, onLink: () -> Unit, onUnlink: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onLink() }) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.LocationOn, null); Spacer(Modifier.width(8.dp)); Text(if(selected != null) "Borehole: ${selected.name}" else "Link Borehole (Optional)", fontWeight = FontWeight.Bold); if(selected != null) IconButton(onClick = onUnlink) { Icon(Icons.Default.Close, null) } } }
}
@Composable
fun CardSection(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null); Spacer(Modifier.width(8.dp)); Text(title, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(8.dp)); content() } }
}
@Composable
fun SpecificationSelector(specs: List<SieveSpecification>, selected: SieveSpecification?, onSelect: (SieveSpecification?) -> Unit, onCreate: (String, List<SpecLimit>) -> Unit) {
    var exp by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    // (Dialog omitted for brevity - same logic)
    Card(Modifier.fillMaxWidth().padding(top = 16.dp)) { Column(Modifier.padding(16.dp)) { Text("Specification", fontWeight = FontWeight.Bold); Box(Modifier.fillMaxWidth().clickable { exp = true }.padding(top = 8.dp)) { Text(selected?.name ?: "Select Spec...", color = MaterialTheme.colorScheme.primary) }; DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) { DropdownMenuItem(text = { Text("None") }, onClick = { onSelect(null); exp = false }); specs.forEach { spec -> DropdownMenuItem(text = { Text(spec.name) }, onClick = { onSelect(spec); exp = false }) } } } }
}