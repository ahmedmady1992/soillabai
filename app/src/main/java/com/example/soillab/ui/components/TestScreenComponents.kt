package com.example.soillab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole

/**
 * مكون جديد لإدارة ربط الجسّات (Boreholes) بشكل اختياري.
 * يعرض إما حالة "غير مرتبط" مع زر للربط، أو حالة "مرتبط" مع زر لإلغاء الربط.
 * يتحكم أيضاً في إمكانية تحرير `TestInfoSection`.
 */
@Composable
fun BoreholeLinker(
    selectedBorehole: Borehole?,
    onLinkClick: () -> Unit,
    onUnlinkClick: () -> Unit
) {
    val isLinked = selectedBorehole != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isLinked) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
        ),
        border = BorderStroke(
            1.dp,
            if (isLinked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLinked) stringResource(R.string.borehole_linked)
                    else stringResource(R.string.borehole_not_linked),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isLinked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
                Text(
                    text = if (isLinked) "${selectedBorehole?.name} (Project ID: ...${selectedBorehole?.projectId?.takeLast(6)})"
                    else stringResource(R.string.borehole_link_optional_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = { if (isLinked) onUnlinkClick() else onLinkClick() }
            ) {
                Icon(
                    imageVector = if (isLinked) Icons.Default.LinkOff else Icons.Default.Link,
                    contentDescription = if (isLinked) stringResource(R.string.borehole_unlink)
                    else stringResource(R.string.borehole_link),
                    tint = if (isLinked) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

/**
 * تم نقل هذا المكون من SharedComponents.kt
 * تمت إضافة معلمة `isEnabled` للتحكم في الحقول عند ربط الجسّة.
 */
@Composable
fun TestInfoSection(
    info: TestInfo,
    onInfoChange: (TestInfo) -> Unit,
    isEnabled: Boolean = true // 🟢 جديد: للتحكم في التحرير
) {
    DataPanel(
        title = stringResource(R.string.project_identifiers),
        // 🟢 جديد: تطبيق Alpha لجعلها تبدو معطلة
        modifier = Modifier.alpha(if (isEnabled) 1.0f else 0.6f)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(
                value = info.boreholeNo,
                onValueChange = { onInfoChange(info.copy(boreholeNo = it)) },
                label = stringResource(R.string.location_bh),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Text,
                isEnabled = isEnabled // 🟢 جديد
            )
            NeuralInput(
                value = info.sampleNo,
                onValueChange = { onInfoChange(info.copy(sampleNo = it)) },
                label = stringResource(R.string.sample_no),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Text,
                isEnabled = isEnabled // 🟢 جديد
            )
        }
        NeuralInput(
            info.sampleDescription,
            { onInfoChange(info.copy(sampleDescription = it)) },
            stringResource(R.string.sample_description),
            Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Text,
            isEnabled = true // 🟢 هذا الحقل يبقى مفعلاً دائماً
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(
                info.testedBy,
                { onInfoChange(info.copy(testedBy = it)) },
                stringResource(R.string.tested_by),
                Modifier.weight(1f),
                keyboardType = KeyboardType.Text,
                isEnabled = true // 🟢 هذا الحقل يبقى مفعلاً دائماً
            )
            NeuralInput(
                info.checkedBy,
                { onInfoChange(info.copy(checkedBy = it)) },
                stringResource(R.string.checked_by),
                Modifier.weight(1f),
                keyboardType = KeyboardType.Text,
                isEnabled = true // 🟢 هذا الحقل يبقى مفعلاً دائماً
            )
        }
    }
}