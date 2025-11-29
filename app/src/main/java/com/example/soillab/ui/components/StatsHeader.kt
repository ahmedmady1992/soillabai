package com.example.soillab.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * مكون لعرض إحصائيات سريعة في الجزء العلوي من لوحة التحكم.
 * يعرض عدد المشاريع النشطة وإجمالي عدد الجسات المسجلة.
 */
@Composable
fun StatsHeader(
    totalProjects: Int,
    totalBoreholes: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large, // حواف دائرية كبيرة
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh // لون خلفية مميز قليلاً عن السطح
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            // القسم الأول: إحصائية المشاريع
            StatItem(
                count = totalProjects,
                label = "Active Projects",
                color = MaterialTheme.colorScheme.primary
            )

            // فاصل عمودي بين الإحصائيتين
            VerticalDivider(
                modifier = Modifier
                    .height(40.dp)
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // القسم الثاني: إحصائية الجسات
            StatItem(
                count = totalBoreholes,
                label = "Total Boreholes",
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

/**
 * عنصر داخلي لعرض رقم وعنوان الإحصائية بشكل عمودي.
 */
@Composable
private fun StatItem(
    count: Int,
    label: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}