package com.example.soillab.kml

import com.example.soillab.data.Borehole
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.map.ExportFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MapExporter {
    fun generateExportContent(
        boreholes: List<Borehole>,
        areas: List<NamedArea>,
        format: ExportFormat
    ): String {
        return when (format) {
            ExportFormat.KML, ExportFormat.KMZ -> generateKml(boreholes, areas)
            ExportFormat.GEOJSON -> generateGeoJson(boreholes, areas)
            ExportFormat.CSV -> generateCsv(boreholes)
        }
    }

    fun getFileExtension(format: ExportFormat): String {
        return when (format) {
            ExportFormat.KML -> "kml"
            ExportFormat.KMZ -> "kml" // KMZ هو عادة مضغوط، ولكن للملف النصي البسيط نستخدم kml هنا
            ExportFormat.GEOJSON -> "geojson"
            ExportFormat.CSV -> "csv"
        }
    }

    private fun generateKml(boreholes: List<Borehole>, areas: List<NamedArea>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n")
        sb.append("<Document>\n")
        sb.append("  <name>Soil Lab Export ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}</name>\n")

        // تعريف الأنماط (Styles)
        sb.append("""
          <Style id="borehole_style">
            <IconStyle>
              <scale>1.1</scale>
              <Icon><href>http://maps.google.com/mapfiles/kml/pushpin/red-pushpin.png</href></Icon>
            </IconStyle>
            <LabelStyle><scale>0.8</scale></LabelStyle>
          </Style>
          <Style id="area_style">
            <LineStyle><color>ff0000ff</color><width>2</width></LineStyle>
            <PolyStyle><color>400000ff</color></PolyStyle>
          </Style>
        """.trimIndent())
        sb.append("\n")

        // إضافة الجسات
        boreholes.forEach { b ->
            sb.append("  <Placemark>\n")
            sb.append("    <name>${escapeXml(b.name)}</name>\n")
            sb.append("    <description>Depth: ${b.depth}m</description>\n")
            sb.append("    <styleUrl>#borehole_style</styleUrl>\n")
            sb.append("    <Point><coordinates>${b.longitude},${b.latitude},0</coordinates></Point>\n")
            sb.append("  </Placemark>\n")
        }

        // إضافة المناطق
        areas.forEach { area ->
            sb.append("  <Placemark>\n")
            sb.append("    <name>${escapeXml(area.name)}</name>\n")
            sb.append("    <description>Area: ${String.format(Locale.US, "%.2f", area.areaHectares)} ha</description>\n")
            sb.append("    <styleUrl>#area_style</styleUrl>\n")
            sb.append("    <Polygon><outerBoundaryIs><LinearRing><coordinates>\n")
            area.points.forEach { p ->
                sb.append("      ${p.longitude},${p.latitude},0\n")
            }
            // إغلاق الحلقة إذا لم تكن مغلقة
            if (area.points.isNotEmpty() && area.points.first() != area.points.last()) {
                sb.append("      ${area.points[0].longitude},${area.points[0].latitude},0\n")
            }
            sb.append("    </coordinates></LinearRing></outerBoundaryIs></Polygon>\n")
            sb.append("  </Placemark>\n")
        }

        sb.append("</Document>\n")
        sb.append("</kml>")
        return sb.toString()
    }

    private fun generateGeoJson(boreholes: List<Borehole>, areas: List<NamedArea>): String {
        val features = mutableListOf<String>()

        boreholes.forEach { b ->
            features.add("""
                {
                  "type": "Feature",
                  "properties": {
                    "name": "${escapeJson(b.name)}",
                    "depth": ${b.depth},
                    "type": "Borehole"
                  },
                  "geometry": {
                    "type": "Point",
                    "coordinates": [${b.longitude}, ${b.latitude}]
                  }
                }
            """.trimIndent())
        }

        areas.forEach { a ->
            val coords = a.points.joinToString(",") { "[${it.longitude}, ${it.latitude}]" }
            // إغلاق المضلع
            val closedCoords = if(a.points.isNotEmpty()) "$coords, [${a.points[0].longitude}, ${a.points[0].latitude}]" else coords

            features.add("""
                {
                  "type": "Feature",
                  "properties": {
                    "name": "${escapeJson(a.name)}",
                    "area_ha": ${a.areaHectares},
                    "type": "Area"
                  },
                  "geometry": {
                    "type": "Polygon",
                    "coordinates": [[$closedCoords]]
                  }
                }
            """.trimIndent())
        }

        return """
            {
              "type": "FeatureCollection",
              "features": [
                ${features.joinToString(",\n")}
              ]
            }
        """.trimIndent()
    }

    private fun generateCsv(boreholes: List<Borehole>): String {
        val header = "Name,Latitude,Longitude,Depth_m\n"
        val rows = boreholes.joinToString("\n") {
            "${escapeCsv(it.name)},${it.latitude},${it.longitude},${it.depth}"
        }
        return header + rows
    }

    private fun escapeXml(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    private fun escapeJson(s: String): String = s.replace("\"", "\\\"").replace("\n", "\\n")
    private fun escapeCsv(s: String): String = if (s.contains(",")) "\"$s\"" else s
}