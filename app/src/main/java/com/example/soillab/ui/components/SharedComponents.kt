package com.example.soillab.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.data.ValidationResult
import com.example.soillab.ui.theme.Green500
import com.example.soillab.ui.theme.Yellow500
import java.util.Locale

/**
 * دالة ملحقة لتحويل الأرقام العربية-الهندية في نص إلى أرقام لاتينية (إنجليزية).
 */
private fun String.toEnglishNumerals(): String {
    return this
        .replace('٠', '0').replace('١', '1').replace('٢', '2').replace('٣', '3').replace('٤', '4')
        .replace('٥', '5').replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
}

@Composable
fun DataPanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(12.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = title.uppercase(),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        content()
    }
}

@Composable
fun InfoPanel(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .border(1.dp, Yellow500.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .background(Yellow500.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.Info, contentDescription = null, tint = Yellow500)
        Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Yellow500)
    }
}

@Composable
fun NeuralInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    isError: Boolean = false,
    isEnabled: Boolean = true,
    infoTitleResId: Int? = null,
    infoContentResId: Int? = null
) {
    val onFilteredValueChange: (String) -> Unit = { newText ->
        val englishNumeralsText = newText.toEnglishNumerals()
        if (keyboardType == KeyboardType.Decimal) {
            val filteredText = englishNumeralsText.filter { it.isDigit() || it == '.' || it == '-' }
            if (filteredText.count { it == '.' } <= 1 &&
                filteredText.count { it == '-' } <= 1 &&
                (filteredText.startsWith('-') || !filteredText.contains('-'))
            ) {
                onValueChange(filteredText)
            }
        } else {
            onValueChange(englishNumeralsText)
        }
    }

    var showInfoDialog by remember { mutableStateOf(false) }
    if (showInfoDialog && infoTitleResId != null && infoContentResId != null) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(stringResource(infoTitleResId), color = MaterialTheme.colorScheme.primary) },
            text = { Text(stringResource(infoContentResId), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(stringResource(R.string.ok), color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    OutlinedTextField(
        value = value,
        onValueChange = onFilteredValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        singleLine = true,
        isError = isError,
        enabled = isEnabled,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            unfocusedLabelColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            cursorColor = MaterialTheme.colorScheme.primary,

            // 🟢 تصحيح جذري: استخدام onSurface لضمان ظهور الأرقام بوضوح (أسود/أبيض)
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,

            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,

            disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
            disabledLabelColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        trailingIcon = {
            if (infoTitleResId != null) {
                IconButton(onClick = { showInfoDialog = true }) {
                    Icon(
                        Icons.Default.HelpOutline,
                        contentDescription = stringResource(R.string.more_info),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    )
}

@Composable
fun ResultDisplay(
    title: String,
    value: String,
    isPrimary: Boolean = false,
    valueColor: Color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = if (isPrimary) 20.sp else 16.sp)
    }
}

@Composable
fun ResultDisplayWithInfo(
    title: String,
    value: String,
    infoTitleResId: Int?,
    infoContentResId: Int?,
    isPrimary: Boolean = false,
    valueColor: Color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
) {
    var showInfoDialog by remember { mutableStateOf(false) }

    if (showInfoDialog && infoTitleResId != null && infoContentResId != null) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(stringResource(infoTitleResId), color = MaterialTheme.colorScheme.primary) },
            text = { Text(stringResource(infoContentResId), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(stringResource(R.string.ok), color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            if (infoContentResId != null) {
                IconButton(onClick = { showInfoDialog = true }, modifier = Modifier.size(20.dp)) {
                    Icon(
                        Icons.Default.HelpOutline,
                        contentDescription = stringResource(R.string.more_info),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = if (isPrimary) 20.sp else 16.sp)
    }
}

@Composable
fun ValidationIndicator(validation: ValidationResult?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val (icon: ImageVector, color: Color) = when {
            validation == null -> Icons.Default.HelpOutline to MaterialTheme.colorScheme.onSurfaceVariant
            validation.isValid -> Icons.Default.CheckCircle to Green500
            else -> Icons.Default.Error to MaterialTheme.colorScheme.error
        }
        Icon(icon, stringResource(id = R.string.validation_status), tint = color)
    }
}

@Composable
fun InsightCard(icon: ImageVector, title: String, content: String) {
    Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Icon(
            icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier
                .padding(end = 12.dp)
                .size(20.dp)
        )
        Column {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            Text(content, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 13.sp)
        }
    }
}

@Composable
fun ActionButtons(onCompute: () -> Unit, onLoadExample: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedButton(
            onClick = onLoadExample,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.load_example))
        }

        Button(
            onClick = onCompute,
            modifier = Modifier.weight(1.5f),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.compute))
        }
    }
}

@Composable
fun MoistureContentCalculatorDialog(onDismiss: () -> Unit, onCalculate: (String) -> Unit) {
    var canWetSoil by remember { mutableStateOf("") }
    var canDrySoil by remember { mutableStateOf("") }
    var canWeight by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val errorCalculationText = stringResource(R.string.error_mc_calculation)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(stringResource(R.string.proctor_mc_calculator_title), color = MaterialTheme.colorScheme.onSurfaceVariant) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = canWetSoil, onValueChange = { canWetSoil = it; result = null; error = null }, label = stringResource(R.string.proctor_mc_can_wet))
                NeuralInput(value = canDrySoil, onValueChange = { canDrySoil = it; result = null; error = null }, label = stringResource(R.string.proctor_mc_can_dry))
                NeuralInput(value = canWeight, onValueChange = { canWeight = it; result = null; error = null }, label = stringResource(R.string.proctor_mc_can_weight))
                result?.let {
                    Text(stringResource(R.string.result_prefix, it), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val m1 = canWetSoil.toDoubleOrNull()
                val m2 = canDrySoil.toDoubleOrNull()
                val mc = canWeight.toDoubleOrNull()
                if (m1 != null && m2 != null && mc != null && m2 > mc && m1 >= m2) {
                    val moisture = ((m1 - m2) / (m2 - mc)) * 100
                    val resultString = String.format(Locale.US, "%.2f", moisture)
                    result = resultString
                    error = null
                    onCalculate(resultString)
                } else {
                    error = errorCalculationText
                }
            },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.compute))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
fun ExpandableInfoCard(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) stringResource(id = R.string.collapse) else stringResource(id = R.string.expand),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    content()
                }
            }
            if (expanded) {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ReadOnlyTextField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        modifier = modifier,
        readOnly = true,
        enabled = false,
        colors = OutlinedTextFieldDefaults.colors(
            disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            disabledTextColor = MaterialTheme.colorScheme.onSurface
        )
    )
}