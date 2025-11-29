package com.example.soillab.reports.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter
import com.example.soillab.ui.components.TitledTextField // تأكد أن هذا المكون موجود أو استبدله بـ OutlinedTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSettingsScreen(
    viewModel: ReportSettingsViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Launchers
    val clientLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        viewModel.updateLogo(it, LogoType.CLIENT)
    }
    val consultantLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        viewModel.updateLogo(it, LogoType.CONSULTANT)
    }
    val contractorLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        viewModel.updateLogo(it, LogoType.CONTRACTOR)
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Report Header Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveSettings() }) {
                        Icon(Icons.Default.Save, "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. قسم العميل (Client)
            HeaderSection(
                title = "Left Column (Client/Owner)",
                roleTitle = state.clientTitle,
                name = state.clientName,
                logoUri = state.clientLogoUri,
                onTextChange = { n, t -> viewModel.updateClientInfo(n, t) },
                onLogoClick = { clientLauncher.launch("image/*") }
            )

            Divider()

            // 2. قسم الاستشاري (Consultant)
            HeaderSection(
                title = "Center Column (Consultant)",
                roleTitle = state.consultantTitle,
                name = state.consultantName,
                logoUri = state.consultantLogoUri,
                onTextChange = { n, t -> viewModel.updateConsultantInfo(n, t) },
                onLogoClick = { consultantLauncher.launch("image/*") }
            )

            Divider()

            // 3. قسم المقاول (Contractor)
            HeaderSection(
                title = "Right Column (Contractor/Lab)",
                roleTitle = state.contractorTitle,
                name = state.contractorName,
                logoUri = state.contractorLogoUri,
                onTextChange = { n, t -> viewModel.updateContractorInfo(n, t) },
                onLogoClick = { contractorLauncher.launch("image/*") }
            )

            Spacer(Modifier.height(30.dp))

            Button(
                onClick = { viewModel.saveSettings() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("SAVE SETTINGS")
            }
        }
    }
}

@Composable
fun HeaderSection(
    title: String,
    roleTitle: String,
    name: String,
    logoUri: String?,
    onTextChange: (name: String, title: String) -> Unit,
    onLogoClick: () -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                        .clickable { onLogoClick() }
                        .background(Color.LightGray.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoUri != null) {
                        Image(
                            painter = rememberAsyncImagePainter(logoUri),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(Icons.Default.AddPhotoAlternate, null, tint = Color.Gray)
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column {
                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { onTextChange(name, it) },
                        label = { Text("Role Title (e.g. Consultant)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { onTextChange(it, roleTitle) },
                        label = { Text("Entity Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}