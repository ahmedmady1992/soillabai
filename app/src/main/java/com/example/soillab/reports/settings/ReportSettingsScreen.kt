package com.example.soillab.reports.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSettingsScreen(
    viewModel: ReportSettingsViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    // Launchers for image selection
    val clientLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { viewModel.updateLogo(it, LogoType.CLIENT) }
    val consultantLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { viewModel.updateLogo(it, LogoType.CONSULTANT) }
    val contractorLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { viewModel.updateLogo(it, LogoType.CONTRACTOR) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعدادات الهوية والتقارير") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = { IconButton(onClick = { viewModel.saveSettings() }) { Icon(Icons.Default.Save, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("العناوين الرئيسية للتقرير", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(value = state.reportMainTitle, onValueChange = { viewModel.updateInfo(reportTitle = it) }, label = { Text("العنوان الرئيسي (مثال: MRTDM 204)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = state.reportSubTitle, onValueChange = { viewModel.updateInfo(reportSubTitle = it) }, label = { Text("العنوان الفرعي") }, modifier = Modifier.fillMaxWidth())

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Client Section
            HeaderEditSection(
                sectionLabel = "المالك (جهة اليسار)",
                role = state.clientTitle,
                onRoleChange = { viewModel.updateInfo(clientTitle = it) },
                name = state.clientName,
                onNameChange = { viewModel.updateInfo(clientName = it) },
                logoUri = state.clientLogoUri,
                onLogoClick = { clientLauncher.launch("image/*") }
            )

            // Consultant Section
            HeaderEditSection(
                sectionLabel = "الاستشاري (الوسط)",
                role = state.consultantTitle,
                onRoleChange = { viewModel.updateInfo(consultantTitle = it) },
                name = state.consultantName,
                onNameChange = { viewModel.updateInfo(consultantName = it) },
                logoUri = state.consultantLogoUri,
                onLogoClick = { consultantLauncher.launch("image/*") }
            )

            // Contractor Section
            HeaderEditSection(
                sectionLabel = "المقاول (جهة اليمين)",
                role = state.contractorTitle,
                onRoleChange = { viewModel.updateInfo(contractorTitle = it) },
                name = state.contractorName,
                onNameChange = { viewModel.updateInfo(contractorName = it) },
                logoUri = state.contractorLogoUri,
                onLogoClick = { contractorLauncher.launch("image/*") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = { viewModel.saveSettings() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ كافة الإعدادات")
            }
        }
    }
}

@Composable
fun HeaderEditSection(
    sectionLabel: String,
    role: String,
    onRoleChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    logoUri: String?,
    onLogoClick: () -> Unit
) {
    Card(elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sectionLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.LightGray.copy(0.3f))
                        .clickable { onLogoClick() },
                    contentAlignment = Alignment.Center
                ) {
                    if (logoUri != null && logoUri.isNotEmpty()) {
                        Image(
                            painter = rememberAsyncImagePainter(logoUri),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddPhotoAlternate, null, tint = Color.Gray)
                            Text("شعار", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = role,
                        onValueChange = onRoleChange,
                        label = { Text("المسمى (e.g., Client)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = onNameChange,
                        label = { Text("الجهة (e.g., Company Name)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}