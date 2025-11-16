package com.example.soillab.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.ui.navigation.AppScreen

@Composable
fun TestGridComponent(
    onTestClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // 🟢 القائمة المتوافقة تماماً مع AppScreen Enum في Screen.kt
    val tests = listOf(
        TestItem(AppScreen.ATTERBERG_LIMITS_TEST, R.string.atterberg_title, R.mipmap.icon01),
        TestItem(AppScreen.CBR_TEST, R.string.cbr_title, R.mipmap.icon01),
        TestItem(AppScreen.SIEVE_ANALYSIS, R.string.sieve_title, R.mipmap.icon01),
        TestItem(AppScreen.PROCTOR_TEST, R.string.proctor_title, R.mipmap.icon01),
        TestItem(AppScreen.SPECIFIC_GRAVITY, R.string.gs_title, R.mipmap.icon01),
        TestItem(AppScreen.FIELD_DENSITY, R.string.sand_cone_title, R.mipmap.icon01), // كان SAND_CONE
        TestItem(AppScreen.HYDROMETER, R.string.hydrometer_title, R.mipmap.icon01),
        TestItem(AppScreen.PERMEABILITY, R.string.permeability_title, R.mipmap.icon01),
        TestItem(AppScreen.DCP, R.string.dcp_title, R.mipmap.icon01),
        TestItem(AppScreen.MATERIAL_STRENGTH, R.string.strength_title, R.mipmap.icon01),
        TestItem(AppScreen.FWD, R.string.fwd_title, R.mipmap.icon01),
        TestItem(AppScreen.AGGREGATE_SG, R.string.agg_sg_title, R.mipmap.icon01),
        TestItem(AppScreen.AGGREGATE_UNIT_WEIGHT, R.string.unit_weight_title, R.mipmap.icon01), // كان UNIT_WEIGHT
        TestItem(AppScreen.LA_ABRASION_TEST, R.string.la_abrasion_title, R.mipmap.icon01),
        TestItem(AppScreen.PARTICLE_SHAPE_TEST, R.string.particle_shape_title, R.mipmap.icon01),
        TestItem(AppScreen.SOUNDNESS_TEST, R.string.soundness_title, R.mipmap.icon01),
        TestItem(AppScreen.CLAY_LUMPS_TEST, R.string.clay_lumps_title, R.mipmap.icon01),
        TestItem(AppScreen.SAND_EQUIVALENT_TEST, R.string.sand_equivalent_title, R.mipmap.icon01),
        TestItem(AppScreen.RESILIENT_MODULUS, R.string.resilient_modulus_title, R.mipmap.icon01),
        TestItem(AppScreen.OVERSIZE_CORRECTION, R.string.oversize_correction_title, R.mipmap.icon01),
        TestItem(AppScreen.DIRECT_SHEAR, R.string.direct_shear_title, R.mipmap.icon01),
        TestItem(AppScreen.UNCONFINED_TEST, R.string.unconfined_title, R.mipmap.icon01), // كان UNCONFINED_COMPRESSION
        TestItem(AppScreen.TRIAXIAL_TEST, R.string.triaxial_title, R.mipmap.icon01), // كان TRIAXIAL
        TestItem(AppScreen.CONSOLIDATION_TEST, R.string.consolidation_title, R.mipmap.icon01) // كان CONSOLIDATION
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        items(tests) { test ->
            TestGridItem(test, onTestClick)
        }
    }
}

@Composable
fun TestGridItem(test: TestItem, onClick: (String) -> Unit) {
    val context = LocalContext.current

    // استخراج العنوان بأمان لتجنب الكراش إذا لم يكن النص موجوداً
    val titleText = try {
        context.getString(test.titleRes)
    } catch (e: Exception) {
        test.screen.name // Fallback
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clickable { onClick(test.screen.name) }, // إرسال اسم الـ Enum كنص
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = test.iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = titleText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

data class TestItem(
    val screen: AppScreen,
    val titleRes: Int,
    val iconRes: Int
)