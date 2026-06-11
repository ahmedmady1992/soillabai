



package com.soilmaster.lab.asphalt.batching

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.soilmaster.lab.ui.components.CategoryHeader
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsphaltBatchFractionScreen(
    onNavigateBack: () -> Unit,
    viewModel: AsphaltBatchFractionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    val asphaltThemeColor = Color(0xFF212121)

    // Add Sieve Dialog State
    var showAddSieveDialog by remember { mutableStateOf(false) }
    var newSieveName by remember { mutableStateOf("") }
    var newSieveSize by remember { mutableStateOf("") }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearUserMessage()
        }
    }

    if (showAddSieveDialog) {
        AlertDialog(
            onDismissRequest = { showAddSieveDialog = false },
            title = { Text("إضافة منخل جديد", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newSieveName,
                        onValueChange = { newSieveName = it },
                        label = { Text("اسم المنخل (مثال: No. 10 أو 3/4\")") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newSieveSize,
                        onValueChange = { newSieveSize = it },
                        label = { Text("فتحة المنخل بالمللي (mm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val size = newSieveSize.toDoubleOrNull() ?: 0.0
                        val name = newSieveName.trim().ifBlank { "${size} mm" }
                        viewModel.addSieve(name, size)
                        newSieveName = ""
                        newSieveSize = ""
                        showAddSieveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = asphaltThemeColor)
                ) {
                    Text("إضافة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSieveDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تقسيم وأوزان مناخل الخلطة", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveTest() }) {
                        Icon(Icons.Default.Save, contentDescription = "حفظ")
                    }
                    IconButton(
                        onClick = { activity?.let { viewModel.exportPdf(it) } }
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "تصدير PDF")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = asphaltThemeColor)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Presets & Mold Parameters
                item {
                    CategoryHeader("1. اختيار القالب والأوزان المستهدفة", asphaltThemeColor)
                }

                // Professional Presets Selector Card Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("نماذج اختبار وقوالب معتمدة:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetCardItem(
                                title = "مارشال 4\"",
                                subtitle = "1200 g",
                                selected = uiState.presetType == "MARSHALL_4",
                                onClick = { viewModel.selectPreset("MARSHALL_4") },
                                modifier = Modifier.weight(1f)
                            )
                            PresetCardItem(
                                title = "مارشال 6\"",
                                subtitle = "4050 g",
                                selected = uiState.presetType == "MARSHALL_6",
                                onClick = { viewModel.selectPreset("MARSHALL_6") },
                                modifier = Modifier.weight(1f)
                            )
                            PresetCardItem(
                                title = "Rice Gmm",
                                subtitle = "2000 g",
                                selected = uiState.presetType == "RICE_GMM",
                                onClick = { viewModel.selectPreset("RICE_GMM") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetCardItem(
                                title = "استخلاص",
                                subtitle = "1500 g",
                                selected = uiState.presetType == "EXTRACTION",
                                onClick = { viewModel.selectPreset("EXTRACTION") },
                                modifier = Modifier.weight(1f)
                            )
                            PresetCardItem(
                                title = "وزن مخصص",
                                subtitle = "تحديد يدوي",
                                selected = uiState.presetType == "CUSTOM",
                                onClick = { viewModel.selectPreset("CUSTOM") },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = uiState.singleSpecimenWeightG,
                                    onValueChange = { viewModel.updateSingleWeight(it) },
                                    label = { Text("وزن القالب الواحد (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                OutlinedTextField(
                                    value = uiState.numberOfSpecimens,
                                    onValueChange = { viewModel.updateNumberOfSpecimens(it) },
                                    label = { Text("عدد القوالب/العينات") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }

                            OutlinedTextField(
                                value = uiState.bitumenPercent,
                                onValueChange = { viewModel.updateBitumenPercent(it) },
                                label = { Text("نسبة البيتومين المستهدفة (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // Batch Summary Cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMiniCard("وزن الركام الصافي", String.format(Locale.US, "%.1f g", uiState.totalAggregateG), Modifier.weight(1f))
                        SummaryMiniCard("وزن البيتومين", String.format(Locale.US, "%.1f g", uiState.totalBitumenG), Modifier.weight(1f))
                        SummaryMiniCard("الوزن الإجمالي الكلي", String.format(Locale.US, "%.1f g", uiState.totalBatchWeightG), Modifier.weight(1f))
                    }
                }

                // Section 2: Sieve Fractions Table & Actions Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryHeader("2. نسب المناخل والأوزان التراكمية على الميزان", asphaltThemeColor)
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { showAddSieveDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة منخل", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.resetToDefaultSieves() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("الافتراضي", fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Sum Validator Banner
                item {
                    val isValid = uiState.isValidSum
                    val sumText = String.format(Locale.US, "%.1f %%", uiState.sumPercentRetained)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (isValid) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isValid) "مجموع نسب المحجوز متزن (100%)" else "تنبيه: مجموع نسب المحجوز يجب أن يساوي 100%",
                                color = if (isValid) Color(0xFF2E7D32) else Color(0xFFC62828),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(text = "المجموع: $sumText", fontWeight = FontWeight.Bold, color = if (isValid) Color(0xFF2E7D32) else Color(0xFFC62828))
                        }
                    }
                }

                // Table Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(asphaltThemeColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("المنخل", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f), fontSize = 12.sp)
                        Text("% محجوز", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), fontSize = 12.sp)
                        Text("وزن القالب (g)", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), fontSize = 12.sp)
                        Text("تراكمي الميزان (g)", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f), fontSize = 12.sp)
                        Box(modifier = Modifier.width(32.dp)) // Delete action column space
                    }
                }

                // Sieve Rows
                itemsIndexed(uiState.fractions) { idx, frac ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, Color.LightGray)
                            .background(if (idx % 2 == 0) Color.White else Color(0xFFF9F9F9))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(frac.sieveName, modifier = Modifier.weight(1.2f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                        OutlinedTextField(
                            value = if (frac.percentRetained == 0.0) "" else frac.percentRetained.toString(),
                            onValueChange = { viewModel.updateFractionRetained(frac.sieveId, it) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .padding(end = 4.dp)
                        )

                        Text(String.format(Locale.US, "%.1f", frac.individualWeightG), modifier = Modifier.weight(0.9f), fontSize = 12.sp)
                        Text(
                            String.format(Locale.US, "%.1f", frac.totalBatchCumulativeWeightG),
                            modifier = Modifier.weight(1.1f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        IconButton(
                            onClick = { viewModel.removeSieve(frac.sieveId) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف المنخل", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Section 3: Notes & Action Buttons
                item {
                    OutlinedTextField(
                        value = uiState.notes,
                        onValueChange = { viewModel.updateNotes(it) },
                        label = { Text("ملاحظات المعمل / مصدر العينة") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                item {
                    Button(
                        onClick = { viewModel.saveTest { onNavigateBack() } },
                        colors = ButtonDefaults.buttonColors(containerColor = asphaltThemeColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حفظ الأوزان والعودة", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PresetCardItem(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray
    val bgColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface

    Card(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SummaryMiniCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 11.sp, color = Color.Gray)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
