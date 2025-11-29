package com.example.soillab.sieveanalysis

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.log10

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // --- 🖨️ مراقبة حالة الطباعة ---
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsState()
    val pdfFile by viewModel.pdfFile.collectAsState()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableStateOf(0) }
    var showMoistureDialog by remember { mutableStateOf(false) }

    // الاستماع لطلبات ربط الجسة
    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            snackbarHostState.showSnackbar("Opening Borehole Selection Dialog...")
            // TODO: هنا يتم استدعاء نافذة حقيقية لاختيار الجسة
        }
    }

    // الانتقال للنتائج عند الحساب
    LaunchedEffect(uiState.result) {
        if (uiState.result != null && !uiState.isLoading) selectedTab = 1
    }

    // 🖨️ فتح ملف PDF عند الجاهزية
    LaunchedEffect(pdfFile) {
        pdfFile?.let { file ->
            viewModel.openPdf(context, file)
        }
    }

    // 💧 نافذة حساب الرطوبة
    if (showMoistureDialog) {
        MoistureCalculatorDialog(
            onDismiss = { showMoistureDialog = false },
            onCalculate = { wet, moisture ->
                viewModel.calculateDryWeightFromMoisture(wet, moisture)
                showMoistureDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.sieve_analysis_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (uiState.testInfo.boreholeNo.isNotEmpty()) {
                            Text("BH: ${uiState.testInfo.boreholeNo} | Depth: ${uiState.testInfo.depth}m", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") }
                },
                actions = {
                    // 🧪 زر تحميل المثال
                    IconButton(onClick = { viewModel.loadExampleData() }) {
                        Icon(Icons.Outlined.Science, "Load Example", tint = MaterialTheme.colorScheme.primary)
                    }

                    // 🖨️ زر الطباعة الجديد
                    IconButton(
                        onClick = { viewModel.exportReport() },
                        enabled = !isGeneratingPdf
                    ) {
                        if (isGeneratingPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Print, "Print Report")
                        }
                    }

                    IconButton(onClick = { viewModel.saveReport() }) {
                        Icon(Icons.Default.Save, "Save")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.calculate() },
                    icon = { Icon(Icons.Default.Calculate, null) },
                    text = { Text("Calculate") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Data Entry") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Results & Chart") }, enabled = uiState.result != null)
            }

            when (selectedTab) {
                0 -> InputSection(
                    uiState = uiState,
                    onTestInfoUpdate = viewModel::updateTestInfo,
                    onParamsUpdate = viewModel::updateParameters,
                    onSieveWeightUpdate = viewModel::updateSieveWeight,
                    onRequestBoreholeLink = viewModel::requestBoreholeLink,
                    onOpenMoistureCalc = { showMoistureDialog = true },
                    viewModel = viewModel
                )
                1 -> ResultsSection(uiState.result)
            }
        }
    }
}

// ==========================================
// 📝 قسم الإدخال (Input Section)
// ==========================================

@Composable
fun InputSection(
    uiState: SieveUiState,
    onTestInfoUpdate: (TestInfo) -> Unit,
    onParamsUpdate: (ClassificationParameters) -> Unit,
    onSieveWeightUpdate: (Int, String) -> Unit,
    onRequestBoreholeLink: () -> Unit,
    onOpenMoistureCalc: () -> Unit,
    viewModel: SieveAnalysisViewModel
) {
    val scrollState = rememberScrollState()
    val currentTotalRetained = uiState.sieves.sumOf { it.retainedWeight.toDoubleOrNull() ?: 0.0 }
    val initialWeight = uiState.parameters.initialWeight.toDoubleOrNull() ?: 0.0
    val lossPercent = if (initialWeight > 0) ((initialWeight - currentTotalRetained) / initialWeight) * 100 else 0.0

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 🟢 1. معلومات العينة مع زر الربط النشط
        ExpandableCard(title = "Sample Information", icon = Icons.Outlined.Info) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // حقل الجسة
                    OutlinedTextField(
                        value = uiState.testInfo.boreholeNo,
                        onValueChange = { }, // Read-only
                        label = { Text("Borehole No") },
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onRequestBoreholeLink() },
                        readOnly = true,
                        enabled = true,
                        trailingIcon = {
                            IconButton(onClick = onRequestBoreholeLink) {
                                Icon(Icons.Default.Link, "Link", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    SimpleTextField(
                        title = "Sample No",
                        value = uiState.testInfo.sampleNo,
                        onValueChange = { onTestInfoUpdate(uiState.testInfo.copy(sampleNo = it)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                SimpleTextField("Description", uiState.testInfo.description) { onTestInfoUpdate(uiState.testInfo.copy(description = it)) }
            }
        }

        // 🟢 2. البارامترات مع زر الرطوبة
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.3f))) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Test Parameters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {

                    // حقل الوزن مع أيقونة الحاسبة
                    OutlinedTextField(
                        value = uiState.parameters.initialWeight,
                        onValueChange = { onParamsUpdate(uiState.parameters.copy(initialWeight = it)) },
                        label = { Text("Dry Wt (g)") },
                        modifier = Modifier.weight(1.2f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        trailingIcon = {
                            IconButton(onClick = onOpenMoistureCalc) {
                                Icon(Icons.Outlined.WaterDrop, "Calc Dry Wt", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    TitledNumberField("L.L (%)", uiState.parameters.liquidLimit, { onParamsUpdate(uiState.parameters.copy(liquidLimit = it)) }, Modifier.weight(1f))
                    TitledNumberField("P.L (%)", uiState.parameters.plasticLimit, { onParamsUpdate(uiState.parameters.copy(plasticLimit = it)) }, Modifier.weight(1f))
                }
            }
        }

        // 3. شريط الحالة (Loss%)
        if (initialWeight > 0) {
            Card(colors = CardDefaults.cardColors(containerColor = if(lossPercent > 2) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer)) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Retained: ${String.format("%.1f", currentTotalRetained)}g", style = MaterialTheme.typography.labelMedium)
                    Text("Loss: ${String.format("%.2f", lossPercent)}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 🟢 4. جدول المناخل مع عمود نسبة المحجوز (% Retained)
        Text("Sieve Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(elevation = CardDefaults.cardElevation(2.dp)) {
            Column {
                Row(Modifier.background(MaterialTheme.colorScheme.primaryContainer).padding(8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Size", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("Wt (g)", Modifier.weight(1.2f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text("% Ret", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text("% Pass", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                }
                uiState.sieves.forEachIndexed { index, sieve ->
                    SieveInputRow(sieve, index, onSieveWeightUpdate, initialWeight)
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                }
            }
        }

        // 🟢 5. واجهة الدمج (Aggregate Blending)
        ExpandableCard(title = "Aggregate Blending (Beta)", icon = Icons.Default.CompareArrows) {
            Column(Modifier.padding(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = uiState.isBlendingMode, onCheckedChange = { viewModel.setBlendingMode(it) })
                    Text("Enable Blending Mode")
                }

                if (uiState.isBlendingMode) {
                    Spacer(Modifier.height(8.dp))
                    Text("Mixing Ratio (Sample A : Sample B)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = uiState.blendingRatio,
                        onValueChange = { viewModel.setBlendingRatio(it) },
                        valueRange = 0f..1f
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Current: ${(uiState.blendingRatio * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("Other: ${(100 - uiState.blendingRatio * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { /* Open selection dialog */ }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Select Second Sample")
                    }
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
fun SieveInputRow(sieve: Sieve, index: Int, onUpdate: (Int, String) -> Unit, totalWt: Double) {
    val retainedVal = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
    val percentRetained = if (totalWt > 0) (retainedVal / totalWt) * 100 else 0.0

    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(sieve.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("${sieve.opening}mm", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        }

        OutlinedTextField(
            value = sieve.retainedWeight,
            onValueChange = { onUpdate(index, it) },
            modifier = Modifier.weight(1.2f).height(48.dp),
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontSize = 14.sp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.LightGray.copy(0.5f))
        )

        Text(
            text = if (percentRetained > 0) String.format("%.1f", percentRetained) else "-",
            modifier = Modifier.weight(0.8f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )

        Text(
            text = if (sieve.percentPassing > 0 || sieve.retainedWeight.isNotEmpty()) String.format("%.1f", sieve.percentPassing) else "-",
            modifier = Modifier.weight(0.8f),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// 🟢 حوار حساب الرطوبة
@Composable
fun MoistureCalculatorDialog(onDismiss: () -> Unit, onCalculate: (Double, Double) -> Unit) {
    var wetWeight by remember { mutableStateOf("") }
    var moistureContent by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Moisture Correction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter Wet Weight & Moisture % to calculate Initial Dry Weight.")
                OutlinedTextField(value = wetWeight, onValueChange = { wetWeight = it }, label = { Text("Total Wet Weight (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(value = moistureContent, onValueChange = { moistureContent = it }, label = { Text("Moisture Content (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = {
            Button(onClick = {
                val w = wetWeight.toDoubleOrNull()
                val m = moistureContent.toDoubleOrNull()
                if (w != null && m != null) onCalculate(w, m)
            }) { Text("Apply Dry Weight") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// --- Helpers ---
@Composable
fun SimpleTextField(title: String, value: String, modifier: Modifier = Modifier, trailingIcon: @Composable (() -> Unit)? = null, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(title) },
        modifier = modifier,
        singleLine = true,
        trailingIcon = trailingIcon
    )
}

@Composable
fun TitledNumberField(title: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) onValueChange(it) },
        label = { Text(title) },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
fun ExpandableCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable () -> Unit) {
    var expanded by remember { mutableStateOf(true) }
    Card(modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(if(expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
            }
            if (expanded) {
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

// --- Results Section ---
@Composable
fun ResultsSection(result: SieveAnalysisResult?) {
    if (result == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No results calculated yet.", color = Color.Gray) }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(300.dp)
            ) {
                Column(Modifier.padding(8.dp)) {
                    Text("Particle Size Distribution", Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelSmall)
                    SemiLogChart(result.sieves)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClassificationCard("AASHTO", result.classification?.aashto?.group ?: "-", result.classification?.aashto?.description ?: "", MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                ClassificationCard("USCS", result.classification?.uscs?.groupSymbol ?: "-", result.classification?.uscs?.groupName ?: "", MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f))
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text("Properties", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        PropertyItem("D10", result.d10, "mm")
                        PropertyItem("D30", result.d30, "mm")
                        PropertyItem("D60", result.d60, "mm")
                    }
                    Divider(Modifier.padding(vertical = 8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        PropertyItem("Cu", result.cu, "")
                        PropertyItem("Cc", result.cc, "")
                        PropertyItem("F.M.", result.finenessModulus.toDouble(), "")
                    }
                }
            }
        }
    }
}

@Composable
fun SemiLogChart(sieves: List<Sieve>) {
    Canvas(modifier = Modifier.fillMaxSize().padding(start = 30.dp, bottom = 20.dp, top = 10.dp, end = 10.dp)) {
        val width = size.width; val height = size.height
        drawLine(Color.Black, Offset(0f, 0f), Offset(0f, height), 2f)
        drawLine(Color.Black, Offset(0f, height), Offset(width, height), 2f)

        val logMin = -2.0; val logMax = 2.0
        fun getX(size: Double) = ((log10(size.coerceAtLeast(0.01)) - logMin) / (logMax - logMin) * width).toFloat()

        listOf(0.01, 0.1, 1.0, 10.0).forEach { base ->
            for(j in 1..9) {
                val value = base * j
                if(value > 100) break
                val x = getX(value)
                drawLine(if(j==1) Color.Gray else Color.LightGray.copy(0.3f), Offset(x, 0f), Offset(x, height), 1f)
                if(j==1) drawContext.canvas.nativeCanvas.drawText(if(value>=1) value.toInt().toString() else value.toString(), x-10f, height+25f, android.graphics.Paint().apply { textSize=24f })
            }
        }

        val path = Path()
        var first = true
        sieves.filter { it.opening in 0.01..100.0 }.sortedByDescending { it.opening }.forEach {
            val x = getX(it.opening)
            val y = height - (it.percentPassing.toFloat() / 100f * height)
            if(first) { path.moveTo(x,y); first=false } else path.lineTo(x,y)
            drawCircle(Color.Red, 5f, Offset(x,y))
        }
        drawPath(path, Color.Blue, style = Stroke(3f))
    }
}

@Composable
fun ClassificationCard(title: String, main: String, sub: String, color: Color, modifier: Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = color), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall)
            Text(main, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}

@Composable
fun PropertyItem(label: String, value: Double?, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(if (value != null && value > 0) String.format("%.3f %s", value, unit) else "-", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}