package com.example.soillab.ui.map.offline

import androidx.lifecycle.ViewModel
import com.google.android.gms.maps.model.LatLngBounds
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class OfflineMapViewModel @Inject constructor(
    private val repository: OfflineMapRepository,
    val localTileProvider: LocalTileProvider // <-- هذا المتغير ضروري جداً
) : ViewModel() {

    suspend fun downloadRegion(bounds: LatLngBounds): Flow<Float> {
        return repository.downloadArea(bounds, minZoom = 12, maxZoom = 16)
    }
}