package com.example.soillab.util

import android.annotation.SuppressLint
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

/**
 * 🟢 حالة واجهة المستخدم لتتبع عملية جلب الموقع
 */
data class GpsUiState(
    val status: Status = Status.IDLE,
    val progress: Int = 0,
    val accuracy: Float = 0f,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isFetching: Boolean = false // 🟢 خاصية لتتبع عملية الجلب
) {
    enum class Status { IDLE, FETCHING, PROGRESS, COMPLETE, DENIED }
}

/**
 * دالة مساعدة لجلب الموقع الحالي.
 * تتطلب أن يتم التحقق من الإذن قبل الاستدعاء.
 */
@SuppressLint("MissingPermission")
fun fetchCurrentLocation(
    fusedLocationClient: FusedLocationProviderClient,
    cancellationTokenSource: CancellationTokenSource,
    onLocationFetched: (Double, Double) -> Unit
) {
    fusedLocationClient.getCurrentLocation(
        Priority.PRIORITY_HIGH_ACCURACY,
        cancellationTokenSource.token
    ).addOnSuccessListener { location ->
        location?.let {
            onLocationFetched(it.latitude, it.longitude)
        }
    }
}

/**
 * 🟢 دالة احترافية لجلب الموقع بدقة عبر أخذ 10 قراءات متتابعة.
 * ترجع Triple<Double, Double, Float> أو null إذا تم الإلغاء.
 */
@SuppressLint("MissingPermission")
suspend fun fetchPreciseLocationWithProgress(
    fusedLocationClient: FusedLocationProviderClient,
    cancellationTokenSource: CancellationTokenSource,
    onProgress: (progress: Int, accuracy: Float) -> Unit
): Triple<Double, Double, Float>? {
    val locations = mutableListOf<Location>()
    val totalReadings = 10
    try {
        for (i in 1..totalReadings) {
            val bestAccuracy = locations.minOfOrNull { it.accuracy } ?: 0f
            onProgress(i, bestAccuracy)

            val location = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            ).await()

            location?.let { locations.add(it) }
            if (i < totalReadings) delay(500)
        }

        if (locations.isEmpty()) return null

        val avgLat = locations.meanOf { it.latitude }
        val avgLon = locations.meanOf { it.longitude }
        val avgAcc = locations.meanOf { it.accuracy.toDouble() }.toFloat()

        return Triple(avgLat, avgLon, avgAcc)

    } catch (e: CancellationException) {
        return null
    } catch (e: Exception) {
        e.printStackTrace()
        return null
    }
}

// دالة مساعدة لحساب المتوسط
private inline fun <T> Iterable<T>.meanOf(selector: (T) -> Double): Double {
    var sum = 0.0
    var count = 0
    for (element in this) {
        sum += selector(element)
        count++
    }
    return if (count == 0) 0.0 else sum / count
}
