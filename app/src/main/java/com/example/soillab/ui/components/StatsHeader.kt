package com.example.soillab.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R

/**
 * مكون لعرض إحصائيات سريعة (عدد المشاريع، عدد الجسّات).
 * تم فصله عن أي ViewModels أو States محددة لسهولة إعادة الاستخدام.
 */
@Composable
fun StatsHeader(
    totalProjects: Int,
    totalBoreholes: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // عنصر عدد المشاريع
        StatItem(
            count = totalProjects.toString(),
            label = stringResource(R.string.projects_title), // "Projects"
            icon = Icons.Default.Domain,
            contentColor = contentColor
        )

        // فاصل عمودي
        Divider(
            modifier = Modifier
                .height(40.dp)
                .width(1.dp),
            color = contentColor.copy(alpha = 0.2f)
        )

        // عنصر عدد الجسّات
        StatItem(
            count = totalBoreholes.toString(),
            label = stringResource(R.string.total_boreholes), // "Total Boreholes"
            icon = Icons.Default.Science, // أيقونة معبرة عن الاختبارات/الجسات
            contentColor = contentColor
        )
    }
}

@Composable
private fun StatItem(
    count: String,
    label: String,
    icon: ImageVector,
    contentColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor.copy(alpha = 0.8f),
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = count,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.8f)
        )
    }
}