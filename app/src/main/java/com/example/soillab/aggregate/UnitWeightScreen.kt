package com.example.soillab.aggregate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitWeightScreen(
    modifier: Modifier = Modifier,
    viewModel: UnitWeightViewModel,
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?, // 🟢 (إضافة)
    // ❌ (حذف) boreholeId: String?,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // --- منطق ربط الجسّة ---
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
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

    // تحميل التقرير
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad) // 🟢 (تعديل)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 🟢 (إضافة) مكون ربط الجسّة
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { showBoreholeSelector = true },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            // 1. معلومات العينة
            // 🟢 (تعديل) تمرير isEnabled
            TestInfoSection(
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null
            )

            // --- 2. قسم الإدخال ---
            DataPanel(title = "Inputs (ASTM C29)") { // يمكن إضافة String resource لاحقاً
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Mass of Measure (M)",
                    value = uiState.measureMass,
                    onValueChange = { viewModel.onInputChanged(m = it) },
                    unit = "kg"
                )
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Mass of Measure + Aggregate (S)",
                    value = uiState.measurePlusAggMass,
                    onValueChange = { viewModel.onInputChanged(s = it) },
                    unit = "kg"
                )
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Volume of Measure (V)",
                    value = uiState.measureVolume,
                    onValueChange = { viewModel.onInputChanged(v = it) },
                    unit = "m³"
                )
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Bulk Dry Specific Gravity (Gs)",
                    value = uiState.bulkDrySpecificGravity,
                    onValueChange = { viewModel.onInputChanged(gs = it) },
                    placeholder = "(Required for Voids)"
                )
            }

            // --- 3. رسالة الخطأ ---
            if (uiState.error != null) {
                Text(
                    text = uiState.error!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // --- 4. أزرار الإجراءات ---
            ActionButtons(
                onCompute = viewModel::calculateResults,
                onLoadExample = viewModel::loadExampleData
            )

            // زر الحفظ والمسح
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = { viewModel.saveReport() },
                    enabled = uiState.isCalculated && uiState.unitWeight != null
                ) {
                    Text(stringResource(R.string.save))
                }
                OutlinedButton(onClick = { viewModel.clearData() }) {
                    Text(stringResource(R.string.clear))
                }
            }

            // --- 5. عرض النتائج ---
            AnimatedVisibility(visible = uiState.isCalculated) {
                UnitWeightResultCard(uiState)
            }

            Spacer(Modifier.height(32.dp))
        }

        // مؤشر التحميل
        AnimatedVisibility(
            visible = uiState.isLoading,
            modifier = Modifier.align(Alignment.Center)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}


@Composable
fun UnitWeightResultCard(uiState: UnitWeightUiState) {
    val df1 = DecimalFormat("#0.0")

    DataPanel(title = stringResource(R.string.analysis_results)) {
        // الوزن الحجمي
        if (uiState.unitWeight != null) {
            ResultDisplay(
                title = "Bulk Density (Unit Weight)",
                value = "${df1.format(uiState.unitWeight)} kg/m³",
                isPrimary = true
            )
        }

        Divider()

        // الفراغات
        if (uiState.voidsPercent != null) {
            ResultDisplay(
                title = "Voids in Aggregate",
                value = "${df1.format(uiState.voidsPercent)} %",
                isPrimary = true
            )
        } else {
            Text(
                text = "(Enter Gs to calculate Voids)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}