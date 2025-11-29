package com.example.soillab.ui.map.offline

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.LatLngBounds
import kotlinx.coroutines.launch

@Composable
fun OfflineDownloadDialog(
    bounds: LatLngBounds,
    onDismiss: () -> Unit,
    viewModel: OfflineMapViewModel = hiltViewModel()
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var isDownloading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = { Text("تحميل الخريطة للاستخدام Offline") },
        text = {
            Column {
                Text("سيتم تحميل المنطقة الحالية للاستخدام بدون إنترنت.")
                Text("مستويات التقريب: 10 - 16", style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(16.dp))

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        },
        confirmButton = {
            if (!isDownloading) {
                Button(
                    onClick = {
                        isDownloading = true
                        scope.launch {
                            viewModel.downloadRegion(bounds).collect {
                                progress = it
                                if (it >= 1f) {
                                    isDownloading = false
                                    onDismiss()
                                }
                            }
                        }
                    }
                ) {
                    Text("بدء التحميل")
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("إلغاء")
                }
            }
        }
    )
}