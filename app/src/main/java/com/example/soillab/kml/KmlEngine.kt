package com.example.soillab.kml

import android.content.Context
import android.net.Uri
import android.util.Log
import android.util.Xml
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import java.io.FileInputStream

// --- نماذج البيانات المستخرجة من KML ---
data class KmlDocument(
    val placemarks: List<KmlPlacemarkData> = emptyList(),
    val styles: Map<String, KmlStyle> = emptyMap(),
    val errors: List<String> = emptyList()
)

data class KmlPlacemarkData(
    val name: String? = null,
    val description: String? = null,
    val styleUrl: String? = null,
    val geometry: KmlGeometry? = null
)

sealed class KmlGeometry {
    data class Point(val coordinate: LatLng) : KmlGeometry()
    data class LineString(val coordinates: List<LatLng>) : KmlGeometry()
    data class Polygon(val outerBoundary: List<LatLng>, val innerBoundaries: List<List<LatLng>> = emptyList()) : KmlGeometry()
    data class MultiGeometry(val geometries: List<KmlGeometry>) : KmlGeometry()
}

data class KmlStyle(
    val id: String,
    val polyColor: String? = null, // Hex ARGB
    val lineColor: String? = null,
    val lineWidth: Float = 1.0f
)

/**
 * محرك KML المتطور.
 * يستخدم XmlPullParser لقراءة الملفات بكفاءة عالية (Streaming).
 */
object AdvancedKmlParser {

    suspend fun parse(context: Context, uri: Uri? = null): KmlDocument = withContext(Dispatchers.IO) {
        if (uri != null) {
            KmlFileRepository.saveKmlFile(context, uri)
        }

        val savedFile = KmlFileRepository.getSavedKmlFile(context)
            ?: return@withContext KmlDocument(errors = listOf("No saved KML file found."))

        val inputStream = FileInputStream(savedFile)
        return@withContext parseStream(inputStream)
    }

    private suspend fun parseStream(inputStream: InputStream): KmlDocument = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        val placemarks = mutableListOf<KmlPlacemarkData>()
        val styles = mutableMapOf<String, KmlStyle>()

        try {
            // نستخدم BufferedInputStream لدعم mark/reset
            val bufferedStream = BufferedInputStream(inputStream)
            var kmlStream: InputStream = bufferedStream

            // 2. التحقق مما إذا كان KMZ (مضغوط) باستخدام "Magic Numbers"
            // ملفات Zip تبدأ بـ PK (0x50 0x4B)
            try {
                if (bufferedStream.markSupported()) {
                    bufferedStream.mark(4)
                    val header = ByteArray(4)
                    val read = bufferedStream.read(header)
                    bufferedStream.reset()

                    val isZip = read >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()

                    if (isZip) {
                        val zipStream = ZipInputStream(bufferedStream)
                        var entry = zipStream.nextEntry
                        while (entry != null) {
                            // البحث عن ملف kml الرئيسي داخل الأرشيف
                            if (entry.name.endsWith(".kml", true) || entry.name.endsWith(".KML", true) || entry.name == "doc.kml") {
                                kmlStream = zipStream // وجدنا ملف KML الرئيسي
                                break
                            }
                            entry = zipStream.nextEntry
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("KmlParser", "Failed to detect KMZ via magic numbers, falling back to raw stream", e)
            }

            // 3. التحليل باستخدام XmlPullParser
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(kmlStream, null)

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "Placemark" -> {
                            parsePlacemark(parser)?.let { placemarks.add(it) }
                        }
                        "Style" -> {
                            parseStyle(parser)?.let { styles[it.id] = it }
                        }
                    }
                }
                eventType = parser.next()
            }

            inputStream.close()

        } catch (e: Exception) {
            Log.e("KmlParser", "Parsing error", e)
            errors.add("Error parsing file: ${e.localizedMessage}")
        }

        KmlDocument(placemarks, styles, errors)
    }

    // --- دوال التحليل الفرعية ---

    private fun parsePlacemark(parser: XmlPullParser): KmlPlacemarkData? {
        var name: String? = null
        var description: String? = null
        var styleUrl: String? = null
        var geometry: KmlGeometry? = null

        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue

            when (parser.name) {
                "name" -> name = readText(parser)
                "description" -> description = readText(parser)
                "styleUrl" -> styleUrl = readText(parser)
                "Point" -> geometry = parsePoint(parser)
                "LineString" -> geometry = parseLineString(parser)
                "Polygon" -> geometry = parsePolygon(parser)
                "MultiGeometry" -> geometry = parseMultiGeometry(parser)
                else -> skip(parser)
            }
        }
        return if (geometry != null) KmlPlacemarkData(name, description, styleUrl, geometry) else null
    }

    private fun parsePoint(parser: XmlPullParser): KmlGeometry.Point? {
        var latLng: LatLng? = null
        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name == "coordinates") {
                latLng = parseCoordinates(readText(parser)).firstOrNull()
            } else {
                skip(parser)
            }
        }
        return latLng?.let { KmlGeometry.Point(it) }
    }

    private fun parseLineString(parser: XmlPullParser): KmlGeometry.LineString? {
        var coordinates: List<LatLng> = emptyList()
        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name == "coordinates") {
                coordinates = parseCoordinates(readText(parser))
            } else {
                skip(parser)
            }
        }
        return if (coordinates.isNotEmpty()) KmlGeometry.LineString(coordinates) else null
    }

    private fun parsePolygon(parser: XmlPullParser): KmlGeometry.Polygon? {
        var outerBoundary: List<LatLng> = emptyList()
        val innerBoundaries = mutableListOf<List<LatLng>>()

        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "outerBoundaryIs" -> outerBoundary = parseBoundary(parser)
                "innerBoundaryIs" -> innerBoundaries.add(parseBoundary(parser))
                else -> skip(parser)
            }
        }
        return if (outerBoundary.isNotEmpty()) KmlGeometry.Polygon(outerBoundary, innerBoundaries) else null
    }

    private fun parseBoundary(parser: XmlPullParser): List<LatLng> {
        var coordinates: List<LatLng> = emptyList()
        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name == "LinearRing") {
                // LinearRing contains coordinates
                val ringDepth = parser.depth
                while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == ringDepth)) {
                    if (parser.eventType != XmlPullParser.START_TAG) continue
                    if (parser.name == "coordinates") {
                        coordinates = parseCoordinates(readText(parser))
                    } else {
                        skip(parser)
                    }
                }
            } else {
                skip(parser)
            }
        }
        return coordinates
    }

    private fun parseMultiGeometry(parser: XmlPullParser): KmlGeometry.MultiGeometry {
        val geometries = mutableListOf<KmlGeometry>()
        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "Point" -> parsePoint(parser)?.let { geometries.add(it) }
                "LineString" -> parseLineString(parser)?.let { geometries.add(it) }
                "Polygon" -> parsePolygon(parser)?.let { geometries.add(it) }
                "MultiGeometry" -> geometries.add(parseMultiGeometry(parser)) // Recursive
                else -> skip(parser)
            }
        }
        return KmlGeometry.MultiGeometry(geometries)
    }

    private fun parseStyle(parser: XmlPullParser): KmlStyle? {
        val id = parser.getAttributeValue(null, "id") ?: return null
        var polyColor: String? = null
        var lineColor: String? = null
        var lineWidth = 1.0f

        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "LineStyle" -> {
                    // Parse LineStyle
                    val lsDepth = parser.depth
                    while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == lsDepth)) {
                        if (parser.eventType != XmlPullParser.START_TAG) continue
                        when (parser.name) {
                            "color" -> lineColor = convertKmlColor(readText(parser))
                            "width" -> lineWidth = readText(parser).toFloatOrNull() ?: 1.0f
                            else -> skip(parser)
                        }
                    }
                }
                "PolyStyle" -> {
                    // Parse PolyStyle
                    val psDepth = parser.depth
                    while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == psDepth)) {
                        if (parser.eventType != XmlPullParser.START_TAG) continue
                        when (parser.name) {
                            "color" -> polyColor = convertKmlColor(readText(parser))
                            else -> skip(parser)
                        }
                    }
                }
                else -> skip(parser)
            }
        }
        return KmlStyle(id, polyColor, lineColor, lineWidth)
    }

    // تحويل ألوان KML (AABBGGRR) إلى Android Color (AARRGGBB)
    private fun convertKmlColor(kmlColor: String): String {
        if (kmlColor.length < 8) return "#FF000000" // افتراضي
        // KML: AABBGGRR -> Android: #AARRGGBB
        val a = kmlColor.substring(0, 2)
        val b = kmlColor.substring(2, 4)
        val g = kmlColor.substring(4, 6)
        val r = kmlColor.substring(6, 8)
        return "#$a$r$g$b"
    }

    private fun parseCoordinates(text: String): List<LatLng> {
        val list = mutableListOf<LatLng>()
        // الإحداثيات مفصولة بمسافات أو أسطر جديدة
        // كل إحداثية: lon,lat,alt
        val tuples = text.trim().split(Regex("\\s+"))
        for (tuple in tuples) {
            val parts = tuple.split(",")
            if (parts.size >= 2) {
                try {
                    val lon = parts[0].toDouble()
                    val lat = parts[1].toDouble()
                    list.add(LatLng(lat, lon))
                } catch (e: NumberFormatException) {
                    // تجاهل الإحداثيات غير الصالحة
                }
            }
        }
        return list
    }

    private fun readText(parser: XmlPullParser): String {
        var result = ""
        if (parser.next() == XmlPullParser.TEXT) {
            result = parser.text
            parser.nextTag()
        }
        return result
    }

    private fun skip(parser: XmlPullParser) {
        if (parser.eventType != XmlPullParser.START_TAG) {
            throw IllegalStateException()
        }
        var depth = 1
        while (depth != 0) {
            when (parser.next()) {
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.START_TAG -> depth++
            }
        }
    }

    /**
     * حساب حدود الخريطة (Bounds) لجميع العناصر
     */
    fun getBounds(document: KmlDocument): LatLngBounds? {
        val builder = LatLngBounds.builder()
        var hasPoints = false

        fun includeGeometry(geometry: KmlGeometry) {
            when (geometry) {
                is KmlGeometry.Point -> { builder.include(geometry.coordinate); hasPoints = true }
                is KmlGeometry.LineString -> geometry.coordinates.forEach { builder.include(it); hasPoints = true }
                is KmlGeometry.Polygon -> {
                    geometry.outerBoundary.forEach { builder.include(it); hasPoints = true }
                }
                is KmlGeometry.MultiGeometry -> geometry.geometries.forEach { includeGeometry(it) }
            }
        }

        document.placemarks.forEach { placemark ->
            placemark.geometry?.let { includeGeometry(it) }
        }

        return if (hasPoints) builder.build() else null
    }
}
