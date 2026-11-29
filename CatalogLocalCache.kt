package com.example.data.local

import android.content.Context
import com.example.domain.model.Category
import com.example.domain.model.DeliveryZone
import com.example.domain.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

data class CatalogCacheSnapshot(
    val categories: List<Category>,
    val products: List<Product>,
    val deliveryZones: List<DeliveryZone>,
    val cachedAtEpochMillis: Long
) {
    val hasCatalogContent: Boolean
        get() = categories.isNotEmpty() || products.isNotEmpty()
}

@Serializable
private data class CachedCategoryDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

@Serializable
private data class CachedProductDto(
    val id: String,
    val categoryId: String,
    val name: String,
    val description: String? = null,
    val priceIqd: Long,
    val stockQuantity: Int,
    val imageUrl: String? = null,
    val isActive: Boolean = true
)

@Serializable
private data class CachedDeliveryZoneDto(
    val id: String,
    val name: String,
    val feeIqd: Long,
    val isActive: Boolean = true
)

@Serializable
private data class CatalogCacheSnapshotDto(
    val categories: List<CachedCategoryDto> = emptyList(),
    val products: List<CachedProductDto> = emptyList(),
    val deliveryZones: List<CachedDeliveryZoneDto> = emptyList(),
    val cachedAtEpochMillis: Long = 0L
)

class CatalogLocalCache(private val context: Context) {

    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    private val tempFile: File
        get() = File(context.filesDir, "$CACHE_FILE_NAME.tmp")

    suspend fun readSnapshot(): CatalogCacheSnapshot? = withContext(Dispatchers.IO) {
        mutex.withLock {
            readSnapshotUnlocked()?.toDomain()
        }
    }

    suspend fun updateSnapshot(
        categories: List<Category>? = null,
        products: List<Product>? = null,
        deliveryZones: List<DeliveryZone>? = null,
        cachedAtEpochMillis: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = readSnapshotUnlocked() ?: CatalogCacheSnapshotDto()
            val updated = current.copy(
                categories = categories?.map { it.toDto() } ?: current.categories,
                products = products?.map { it.toDto() } ?: current.products,
                deliveryZones = deliveryZones?.map { it.toDto() } ?: current.deliveryZones,
                cachedAtEpochMillis = cachedAtEpochMillis
            )
            writeSnapshotUnlocked(updated)
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                if (tempFile.exists()) tempFile.delete()
                if (cacheFile.exists()) cacheFile.delete()
            }
        }
    }

    private fun readSnapshotUnlocked(): CatalogCacheSnapshotDto? {
        val file = cacheFile
        if (!file.exists() || !file.isFile) return null
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        if (raw.isBlank()) return null
        return runCatching {
            json.decodeFromString(CatalogCacheSnapshotDto.serializer(), raw)
        }.onFailure {
            runCatching { file.delete() }
        }.getOrNull()
    }

    private fun writeSnapshotUnlocked(snapshot: CatalogCacheSnapshotDto) {
        runCatching {
            val parent = cacheFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val encoded = json.encodeToString(CatalogCacheSnapshotDto.serializer(), snapshot)
            val tmp = tempFile
            tmp.writeText(encoded, Charsets.UTF_8)
            if (cacheFile.exists() && !tmp.renameTo(cacheFile)) {
                cacheFile.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            } else if (!cacheFile.exists() && !tmp.renameTo(cacheFile)) {
                cacheFile.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    private fun CatalogCacheSnapshotDto.toDomain(): CatalogCacheSnapshot = CatalogCacheSnapshot(
        categories = categories.map {
            Category(
                id = it.id,
                name = it.name,
                description = it.description,
                imageUrl = it.imageUrl,
                isActive = it.isActive,
                sortOrder = it.sortOrder
            )
        },
        products = products.map {
            Product(
                id = it.id,
                categoryId = it.categoryId,
                name = it.name,
                description = it.description,
                priceIqd = it.priceIqd,
                stockQuantity = it.stockQuantity,
                imageUrl = it.imageUrl,
                isActive = it.isActive
            )
        },
        deliveryZones = deliveryZones.map {
            DeliveryZone(
                id = it.id,
                name = it.name,
                feeIqd = it.feeIqd,
                isActive = it.isActive
            )
        },
        cachedAtEpochMillis = cachedAtEpochMillis
    )

    private fun Category.toDto() = CachedCategoryDto(
        id = id,
        name = name,
        description = description,
        imageUrl = imageUrl,
        isActive = isActive,
        sortOrder = sortOrder
    )

    private fun Product.toDto() = CachedProductDto(
        id = id,
        categoryId = categoryId,
        name = name,
        description = description,
        priceIqd = priceIqd,
        stockQuantity = stockQuantity,
        imageUrl = imageUrl,
        isActive = isActive
    )

    private fun DeliveryZone.toDto() = CachedDeliveryZoneDto(
        id = id,
        name = name,
        feeIqd = feeIqd,
        isActive = isActive
    )

    private companion object {
        const val CACHE_FILE_NAME = "mandoob_catalog_cache.json"
    }
}
