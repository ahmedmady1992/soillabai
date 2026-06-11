package com.example.soillab.ui

import android.media.RingtoneManager
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronometerScreen(onNavigateBack: () -> Unit) {
    var timeMillis by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    var isCountdown by remember { mutableStateOf(false) }
    var initialCountdownMillis by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }
    val context = LocalContext.current
    var showAlarmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            val startTime = System.currentTimeMillis()
            val startValue = timeMillis
            while (isRunning) {
                val elapsed = System.currentTimeMillis() - startTime
                if (isCountdown) {
                    timeMillis = (startValue - elapsed).coerceAtLeast(0)
                    if (timeMillis == 0L) {
                        isRunning = false
                        triggerAlarm(context)
                        showAlarmDialog = true
                    }
                } else {
                    timeMillis = startValue + elapsed
                }
                delay(10)
            }
        }
    }

    val formatTime = { ms: Long ->
        val hundredths = (ms % 1000) / 10
        val seconds = (ms / 1000) % 60
        val minutes = (ms / 60000) % 60
        val hours = (ms / 3600000)
        if (hours > 0) String.format(Locale.US, "%02d:%02d:%02d.%02d", hours, minutes, seconds, hundredths)
        else String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, hundredths)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Engineering Chronometer") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            // 1. Digital Display
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(32.dp)),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ) {
                Column(Modifier.padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isCountdown) "COUNTDOWN" else "STOPWATCH",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = formatTime(timeMillis),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        ),
                        color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 2. Controls
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                // Reset / Lap
                FilledTonalIconButton(
                    onClick = {
                        if (isRunning && !isCountdown) {
                            laps.add(0, timeMillis)
                        } else {
                            timeMillis = 0L
                            isRunning = false
                            isCountdown = false
                            laps.clear()
                        }
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(if (isRunning && !isCountdown) Icons.Default.OutlinedFlag else Icons.Default.Refresh, null, modifier = Modifier.size(28.dp))
                }

                // Start / Stop
                LargeFloatingActionButton(
                    onClick = { isRunning = !isRunning },
                    containerColor = if (isRunning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary,
                    contentColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(96.dp)
                ) {
                    Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(48.dp))
                }

                // Presets
                var showPresets by remember { mutableStateOf(false) }
                FilledTonalIconButton(onClick = { showPresets = true }, modifier = Modifier.size(64.dp)) {
                    Icon(Icons.Default.Timer, null, modifier = Modifier.size(28.dp))
                }

                if (showPresets) {
                    AlertDialog(
                        onDismissRequest = { showPresets = false },
                        title = { Text("Laboratory Presets") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PresetItem("Sand Equivalent (Shaking)", "45 Seconds") { 
                                    timeMillis = 45000L; isCountdown = true; showPresets = false 
                                }
                                PresetItem("Sand Equivalent (Sediment)", "20 Minutes") { 
                                    timeMillis = 20 * 60000L; isCountdown = true; showPresets = false 
                                }
                                PresetItem("Hydrometer (First Reading)", "30 Seconds") { 
                                    timeMillis = 30000L; isCountdown = true; showPresets = false 
                                }
                                PresetItem("Custom Manual Stopwatch", "Start from Zero") { 
                                    timeMillis = 0L; isCountdown = false; showPresets = false 
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { showPresets = false }) { Text("Close") } }
                    )
                }
            }

            // 3. Laps Display
            if (laps.isNotEmpty() && !isCountdown) {
                Card(modifier = Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
                    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(laps) { lapTime ->
                            ListItem(
                                headlineContent = { Text(formatTime(lapTime), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                                leadingContent = { Text("#${laps.size - laps.indexOf(lapTime)}", style = MaterialTheme.typography.labelSmall) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }

    if (showAlarmDialog) {
        AlertDialog(
            onDismissRequest = { /* Force action */ },
            icon = { Icon(Icons.Default.NotificationsActive, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp)) },
            title = { Text(stringResource(R.string.test_complete_title), fontWeight = FontWeight.Black) },
            text = { Text(stringResource(R.string.test_complete_msg), textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = { showAlarmDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.i_am_present), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun triggerAlarm(context: Context) {
    try {
        val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val r = RingtoneManager.getRingtone(context, notification)
        r.play()
        
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(1000, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(1000)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

@Composable
private fun PresetItem(title: String, duration: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.clip(RoundedCornerShape(12.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.History, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(duration, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
