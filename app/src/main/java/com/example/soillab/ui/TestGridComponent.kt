package com.example.soillab.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.GsTestType
import com.example.soillab.data.SampleType
import com.example.soillab.ui.AppScreen

/**
 * 🟢 (ملف مصحح ومطور)
 * تم تحديث هذا الملف بالكامل ليتوافق مع DashboardScreen.kt.
 * لم نعد نستخدم HubRepository، بل نستقبل قائمة TestItem جاهزة.
 * تم استبدال LazyVerticalGrid بـ FlowRow لحل مشكلة التمرير المتداخل.
 */

// 1. نموذج بيانات موحد لجميع إجراءات الاختبار
// (تم نقله هنا من DashboardScreen ليكون المكون مكتفياً ذاتياً)
data class TestItem(val title: String, val icon: ImageVector, val route: String)


/**
 * 2. مكون شبكة الاختبارات القابل لإعادة الاستخدام (يستخدم FlowRow)
 */
@OptIn(ExperimentalLayoutApi::class) // 🟢 مطلوب لـ FlowRow
@Composable
fun TestGridComponent(
    modifier: Modifier = Modifier,
    testItems: List<TestItem>, // 🟢 (تعديل) استقبال القائمة كمعامل
    onTestClick: (TestItem) -> Unit // 🟢 (تعديل) استقبال دالة النقر
) {
    // 🟢 (تصحيح) استخدام FlowRow بدلاً من LazyVerticalGrid لمنع التمرير المتداخل
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        // تحديد الحد الأقصى للأعمدة (3)
        maxItemsInEachRow = 3,
        // التباعد بين العناصر
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        testItems.forEach { item ->
            // 🟢 (تصحيح) كل بطاقة تأخذ ثلث العرض
            TestProcedureCard(
                modifier = Modifier.weight(1f),
                item = item,
                onNavigate = { onTestClick(item) }
            )
        }
    }
}

/**
 * 3. بطاقة الاختبار (Composable) (محدثة لاستقبال TestItem)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestProcedureCard(
    modifier: Modifier = Modifier, // 🟢 (إضافة)
    item: TestItem, // 🟢 (تعديل)
    onNavigate: () -> Unit,
    isEnabled: Boolean = true // 🟢 (تعديل) افتراضي إلى true
) {
    Card(
        onClick = { if (isEnabled) onNavigate() },
        enabled = isEnabled,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier // 🟢 (تعديل) تطبيق الـ modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp) // تحديد ارتفاع ثابت
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title, // 🟢 (تعديل)
                modifier = Modifier.size(28.dp),
                tint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title, // 🟢 (تعديل)
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isEnabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                lineHeight = MaterialTheme.typography.labelMedium.lineHeight * 0.9
            )
        }
    }
}