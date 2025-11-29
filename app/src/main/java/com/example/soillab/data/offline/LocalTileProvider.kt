package com.example.soillab.ui.map.offline

import com.example.soillab.data.offline.OfflineMapDao
import com.google.android.gms.maps.model.Tile
import com.google.android.gms.maps.model.TileProvider
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/**
 * مزود خرائط مخصص لـ Google Maps.
 * يحاول جلب الصورة من قاعدة البيانات المحلية أولاً.
 * إذا لم يجدها، يعيد NO_TILE (مما يجعل خرائط جوجل تعرض الطبقة الأساسية أو الشبكة).
 */
class LocalTileProvider @Inject constructor(
    private val offlineMapDao: OfflineMapDao
) : TileProvider {

    override fun getTile(x: Int, y: Int, zoom: Int): Tile? {
        // نستخدم runBlocking لأن دالة getTile تعمل في Thread خاص بالخرائط ولا تدعم suspend مباشرة
        val tileEntity = runBlocking {
            offlineMapDao.getTile(x, y, zoom)
        }

        return if (tileEntity != null) {
            Tile(256, 256, tileEntity.data)
        } else {
            // يمكننا هنا إرجاع null للسماح لجوجل بمحاولة التحميل (إذا كان هناك إنترنت)
            // أو إرجاع NO_TILE إذا كنا نريد وضع "أوفلاين صارم"
            TileProvider.NO_TILE
        }
    }
}