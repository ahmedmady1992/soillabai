package com.example.soillab.kml

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object KmlFileRepository {

    private const val KML_FILE_NAME = "saved_kml.kmz"

    fun saveKmlFile(context: Context, sourceUri: Uri) {
        val inputStream = context.contentResolver.openInputStream(sourceUri)
        val outputFile = File(context.filesDir, KML_FILE_NAME)
        val outputStream = FileOutputStream(outputFile)

        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
    }

    fun getSavedKmlFile(context: Context): File? {
        val file = File(context.filesDir, KML_FILE_NAME)
        return if (file.exists()) {
            file
        } else {
            null
        }
    }
}
