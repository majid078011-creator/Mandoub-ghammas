package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CatalogLocalCache
import com.example.data.remote.CategoryDto
import com.example.data.remote.DeliveryZoneDto
import com.example.data.remote.OrderDto
import com.example.data.remote.ProductDto
import com.example.data.remote.SupabaseClient
import com.example.domain.model.Category
import com.example.domain.model.DeliveryZone
import com.example.domain.model.Product
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("مندوب غماس", appName)
  }

  @Test
  fun `catalog local cache stores and restores categories products and zones`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cache = CatalogLocalCache(context)
    cache.clear()

    val categories = listOf(Category(id = "cat-1", name = "المشروبات", sortOrder = 1))
    val products = listOf(
      Product(
        id = "prod-1",
        categoryId = "cat-1",
        name = "عصير طبيعي",
        priceIqd = 3000L,
        stockQuantity = 12
      )
    )
    val zones = listOf(DeliveryZone(id = "zone-1", name = "مركز غماس", feeIqd = 2000L))

    cache.updateSnapshot(categories = categories, products = products, deliveryZones = zones, cachedAtEpochMillis = 123456L)
    val restored = cache.readSnapshot()

    assertNotNull(restored)
    assertEquals(1, restored?.categories?.size)
    assertEquals("المشروبات", restored?.categories?.first()?.name)
    assertEquals(1, restored?.products?.size)
    assertEquals(3000L, restored?.products?.first()?.priceIqd)
    assertEquals(1, restored?.deliveryZones?.size)
    assertEquals(123456L, restored?.cachedAtEpochMillis)
  }

  @Test
  fun `moshi decodes bigint ids into string dto fields`() {
    val category = SupabaseClient.moshi.adapter(CategoryDto::class.java)
      .fromJson("""{"id":1,"name":"مشروبات","is_active":true,"sort_order":1}""")
    val product = SupabaseClient.moshi.adapter(ProductDto::class.java)
      .fromJson("""{"id":15,"category_id":1,"name":"ماء","price_iqd":500,"stock_quantity":20}""")
    val zone = SupabaseClient.moshi.adapter(DeliveryZoneDto::class.java)
      .fromJson("""{"id":3,"name":"مركز غماس","fee_iqd":2000,"is_active":true}""")
    val order = SupabaseClient.moshi.adapter(OrderDto::class.java)
      .fromJson("""{"id":101,"customer_name":"أحمد","customer_phone":"07801112233","delivery_address":"غماس","zone_id":3,"delivery_fee_iqd":2000,"subtotal_iqd":5000,"total_iqd":7000,"status":"assigned"}""")

    assertEquals("1", category?.id)
    assertEquals("15", product?.id)
    assertEquals("1", product?.categoryId)
    assertEquals("3", zone?.id)
    assertEquals("101", order?.id)
    assertEquals("3", order?.zoneId)
  }
}
