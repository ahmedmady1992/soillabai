package com.example.soillab.kml

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.maps.android.data.kml.KmlLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.util.zip.ZipInputStream

enum class KmlFileStatus { READY, NEEDS_CLEANUP, INVALID }

data class AdvancedKmlAnalysis(
    val status: KmlFileStatus,
    val cleanedKmlStream: InputStream? = null,
    val errors: List<String> = emptyList()
)

/**
 * يصلح إحداثيات داخل <coordinates>
 */
private fun fixKmlCoordinates(kml: String): String {
    val regex = Regex("(<coordinates>)(.*?)(</coordinates>)", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    return regex.replace(kml) { matchResult ->
        val (open, content, close) = matchResult.destructured
        val fixed = content.trim().replace(Regex("\\s+"), ",")
        "$open$fixed$close"
    }
}

/**
 * ينظف HTML المعقد داخل <description> مع الاحتفاظ بالنصوص الأساسية
 */
private fun sanitizeHtmlForKml(kml: String): String {
    val regex = Regex("(<description>)(.*?)(</description>)", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    return regex.replace(kml) { matchResult ->
        val (open, content, close) = matchResult.destructured
        val cleaned = content
            .replace(Regex("<script.*?>.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("<style.*?>.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("<.*?>", setOf(RegexOption.DOT_MATCHES_ALL)), "")
            .replace("&nbsp;", " ")
            .trim()
        "$open$cleaned$close"
    }
}

/**
 * تحليل ملفات KML/KMZ بشكل آمن مع دعم HTML
 */
suspend fun analyzeAdvancedKmzSafe(context: Context, uri: Uri): AdvancedKmlAnalysis {
    return withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext AdvancedKmlAnalysis(KmlFileStatus.INVALID, null, listOf("Cannot open file"))

            val kmlText: String? = if (uri.toString().endsWith(".kmz", true)) {
                // التعامل مع KMZ
                ZipInputStream(inputStream).use { zipStream ->
                    var entry = zipStream.nextEntry
                    var text: String? = null
                    while (entry != null) {
                        if (entry.name.endsWith(".kml", true)) {
                            text = BufferedReader(InputStreamReader(zipStream, Charsets.UTF_8)).readText()
                            break
                        }
                        entry = zipStream.nextEntry
                    }
                    text
                }
            } else {
                // KML عادي
                inputStream.bufferedReader(Charsets.UTF_8).readText()
            }

            inputStream.close()

            val finalKmlText = kmlText ?: return@withContext AdvancedKmlAnalysis(
                KmlFileStatus.INVALID,
                null,
                listOf("No KML found inside KMZ")
            )

            // إصلاح الإحداثيات وتنظيف HTML
            val fixedCoordinates = fixKmlCoordinates(finalKmlText)
            val fullyCleaned = sanitizeHtmlForKml(fixedCoordinates)
            val cleanedStream = fullyCleaned.byteInputStream(Charsets.UTF_8)

            AdvancedKmlAnalysis(KmlFileStatus.READY, cleanedStream)

        } catch (e: Exception) {
            errors.add(e.message ?: "Unknown error")
            Log.e("KmlEngineSafe", "Error analyzing KMZ/KML", e)
            AdvancedKmlAnalysis(KmlFileStatus.INVALID, null, errors)
        }
    }
}

/**
 * إضافة KML/KMZ إلى الخريطة بأمان مع دعم HTML
 */
suspend fun addKmlToMapSafe(context: Context, uri: Uri, googleMap: com.google.android.gms.maps.GoogleMap) {
    val analysis = analyzeAdvancedKmzSafe(context, uri)
    if (analysis.status == KmlFileStatus.READY && analysis.cleanedKmlStream != null) {
        try {
            val kmlLayer = KmlLayer(googleMap, analysis.cleanedKmlStream, context)
            kmlLayer.addLayerToMap()
            Log.i("KmlEngineSafe", "KML added to map successfully")
        } catch (e: Exception) {
            Log.e("KmlEngineSafe", "Failed to add KML to map", e)
        }
    } else {
        Log.e("KmlEngineSafe", "Invalid KML: ${analysis.errors.joinToString()}")
    }
}
