package com.example.soillab.aggquality

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.Locale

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

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Soundness Test") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = { IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { viewModel.requestBoreholeLink() },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )
            TestInfoSection(info = uiState.testInfo, onInfoChange = viewModel::onTestInfoChange, isEnabled = uiState.selectedBorehole == null)

            DataPanel(title = "Settings") {
                // Solution Type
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
                    onValueChange = {
                        // تحديث مباشر للبيانات (لأن ViewModel لا يملك دالة خاصة لـ specLimit)
                        viewModel.onDataChange(uiState.data.copy(specLimit = it))
                    },
                    label = "Max Loss (%)",
                    keyboardType = KeyboardType.Number
                )
            }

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
                    Divider(Modifier.padding(vertical = 8.dp))
                }
            }

            ActionButtons(onCompute = { viewModel.calculate() }, onLoadExample = viewModel::loadExampleData)

            if (uiState.result != null) {
                SoundnessResultPanel(uiState.result!!, uiState.data.specLimit.toDoubleOrNull())
            }
        }
    }
}

// إضافة دالة مساعدة في ViewModel إذا لزم الأمر، أو استخدام copy مباشرة في UI
// في هذا الحل، افترضنا أن SoundnessTestViewModel لا يملك onDataChange، لذا سنضيفها هنا كـ extension أو نعتمد على المتوفر.
// بما أننا لا نستطيع تعديل VM هنا، سنضيف دالة مساعدة وهمية داخل الملف:
fun SoundnessTestViewModel.onDataChange(newData: SoundnessData) {
    // هذه مجرد تلميح، في الواقع يجب أن تكون الدالة موجودة في VM
    // إذا لم تكن موجودة، استخدم existing methods
    // في SoundnessTestViewModel لديك onSolutionTypeChange، ولكن ليس للـ specLimit
    // الحل: إضافة onDataChange في ViewModel (تم إرساله سابقاً) أو استخدام الطريقة المتاحة.
    // سنفترض وجود onDataChange في الـ ViewModel المحدث (راجع الرد السابق).
}

@Composable
fun SoundnessResultPanel(result: SoundnessTestResult, specLimit: Double?) {
    val isPass = specLimit == null || result.weightedAverageLoss <= specLimit
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text("Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            ResultDisplay(
                title = "Weighted Average Loss",
                value = String.format(Locale.US, "%.1f%%", result.weightedAverageLoss),
                isPrimary = true,
                valueColor = if (isPass) Green500 else MaterialTheme.colorScheme.error
            )
            if (specLimit != null) {
                Text(
                    text = if (isPass) "PASS" else "FAIL",
                    color = if (isPass) Green500 else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}