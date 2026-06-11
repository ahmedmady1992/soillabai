package com.example.soillab.kml

import com.example.soillab.project.Borehole // Corrected import
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.map.ExportFormat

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
        sb.append("  <name>Soil Lab Export</name>\n")

        // Boreholes
        boreholes.forEach { b ->
            if (b.latitude != null && b.longitude != null) {
                sb.append("  <Placemark>\n")
                sb.append("    <name>${escapeXml(b.boreholeName)}</name>\n") // Corrected b.name
                sb.append("    <description>Depth: ${b.depth}m</description>\n") // Corrected b.depth
                sb.append("    <Point>\n")
                sb.append("      <coordinates>${b.longitude},${b.latitude},0</coordinates>\n") // Corrected b.longitude, b.latitude
                sb.append("    </Point>\n")
                sb.append("  </Placemark>\n")
            }
        }

        // Areas
        areas.forEach { a ->
            sb.append("  <Placemark>\n")
            sb.append("    <name>${escapeXml(a.name)}</name>\n")
            // 🟢 التحديث هنا: استخدام areaKm2 بدلاً من areaHectares
            sb.append("    <description>Area: ${a.areaKm2} km²</description>\n")
            sb.append("    <Polygon>\n")
            sb.append("      <outerBoundaryIs>\n")
            sb.append("        <LinearRing>\n")
            sb.append("          <coordinates>\n")

            val coordsString = a.points.joinToString(" ") {
                "${it.longitude},${it.latitude},0"
            }
            sb.append("            $coordsString\n")

            // إغلاق المضلع (تكرار أول نقطة إذا لم تكن موجودة)
            if (a.points.isNotEmpty() && a.points.first() != a.points.last()) {
                sb.append("            ${a.points[0].longitude},${a.points[0].latitude},0\n")
            }

            sb.append("          </coordinates>\n")
            sb.append("        </LinearRing>\n")
            sb.append("      </outerBoundaryIs>\n")
            sb.append("    </Polygon>\n")
            sb.append("  </Placemark>\n")
        }

        sb.append("</Document>\n")
        sb.append("</kml>")
        return sb.toString()
    }

    private fun generateGeoJson(boreholes: List<Borehole>, areas: List<NamedArea>): String {
        val features = mutableListOf<String>()

        // Boreholes
        boreholes.forEach { b ->
            if (b.latitude != null && b.longitude != null) {
                features.add("""
                    {
                      "type": "Feature",
                      "properties": {
                        "name": "${escapeJson(b.boreholeName)}", // Corrected b.name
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
        }

        // Areas
        areas.forEach { a ->
            val coords = a.points.joinToString(",") { "[${it.longitude}, ${it.latitude}]" }
            // إغلاق المضلع
            val closedCoords = if(a.points.isNotEmpty()) "$coords, [${a.points[0].longitude}, ${a.points[0].latitude}]" else coords

            features.add("""
                {
                  "type": "Feature",
                  "properties": {
                    "name": "${escapeJson(a.name)}",
                    "area_km2": ${a.areaKm2}, 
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
            "${escapeCsv(it.boreholeName)},${it.latitude},${it.longitude},${it.depth}" // Corrected it.name, it.latitude, it.longitude, it.depth
        }
        return header + rows
    }

    private fun escapeXml(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    private fun escapeJson(s: String): String = s.replace("\"", "\\\"").replace("\n", "\\n")
    private fun escapeCsv(s: String): String = if (s.contains(",")) "\"$s\"" else s
}