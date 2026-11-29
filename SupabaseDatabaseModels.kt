package com.example.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * كلاسات البيانات (Data Classes) الممثلة لجداول قاعدة بيانات Supabase
 * مهيأة للعمل مباشرة مع مكتبة Supabase Postgrest و kotlinx.serialization.
 */

@Serializable
data class Category(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class Product(
    @SerialName("id") val id: String = "",
    @SerialName("category_id") val categoryId: String,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("price_iqd") val priceIqd: Long,
    @SerialName("stock_quantity") val stockQuantity: Int = 0,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class ProductReview(
    @SerialName("id") val id: String = "",
    @SerialName("product_id") val productId: String,
    @SerialName("customer_name") val customerName: String = "زبون",
    @SerialName("rating") val rating: Int,
    @SerialName("comment") val comment: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class NewProductReviewInsert(
    @SerialName("product_id") val productId: String,
    @SerialName("customer_name") val customerName: String,
    @SerialName("rating") val rating: Int,
    @SerialName("comment") val comment: String? = null
)

@Serializable
data class DeliveryZone(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String,
    @SerialName("fee_iqd") val feeIqd: Long,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class Order(
    @SerialName("id") val id: String = "",
    @SerialName("order_number") val orderNumber: String? = null,
    @SerialName("customer_name") val customerName: String,
    @SerialName("customer_phone") val customerPhone: String,
    @SerialName("delivery_address") val deliveryAddress: String,
    @SerialName("customer_lat") val customerLat: Double? = null,
    @SerialName("customer_lng") val customerLng: Double? = null,
    @SerialName("zone_id") val zoneId: String? = null,
    @SerialName("delivery_fee_iqd") val deliveryFeeIqd: Long = 0L,
    @SerialName("subtotal_iqd") val subtotalIqd: Long = 0L,
    @SerialName("total_iqd") val totalIqd: Long = 0L,
    @SerialName("payment_method") val paymentMethod: String = "cash_on_delivery",
    @SerialName("status") val status: String = "pending_assignment",
    @SerialName("courier_id") val courierId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class OrderItem(
    @SerialName("id") val id: String = "",
    @SerialName("order_id") val orderId: String = "",
    @SerialName("product_id") val productId: String,
    @SerialName("product_name") val productName: String = "",
    @SerialName("quantity") val quantity: Int,
    @SerialName("unit_price_iqd") val unitPriceIqd: Long = 0L,
    @SerialName("line_total_iqd") val lineTotalIqd: Long = 0L
)

@Serializable
data class NewOrderInsert(
    @SerialName("customer_name") val customerName: String,
    @SerialName("customer_phone") val customerPhone: String,
    @SerialName("delivery_address") val deliveryAddress: String,
    @SerialName("customer_lat") val customerLat: Double,
    @SerialName("customer_lng") val customerLng: Double,
    @SerialName("zone_id") val zoneId: String,
    @SerialName("delivery_fee_iqd") val deliveryFeeIqd: Long,
    @SerialName("subtotal_iqd") val subtotalIqd: Long,
    @SerialName("total_iqd") val totalIqd: Long,
    @SerialName("payment_method") val paymentMethod: String = "cash_on_delivery",
    @SerialName("status") val status: String = "pending_assignment",
    @SerialName("courier_id") val courierId: String? = null
)

@Serializable
data class NewOrderItemInsert(
    @SerialName("order_id") val orderId: String,
    @SerialName("product_id") val productId: String,
    @SerialName("product_name") val productName: String,
    @SerialName("quantity") val quantity: Int,
    @SerialName("unit_price_iqd") val unitPriceIqd: Long,
    @SerialName("line_total_iqd") val lineTotalIqd: Long
)

@Serializable
data class User(
    @SerialName("id") val id: String = "",
    @SerialName("full_name") val fullName: String,
    @SerialName("phone") val phone: String,
    @SerialName("role") val role: String = "courier",
    @SerialName("is_available") val isAvailable: Boolean = true,
    @SerialName("is_sharing_location") val isSharingLocation: Boolean = false,
    @SerialName("current_lat") val currentLat: Double? = null,
    @SerialName("current_lng") val currentLng: Double? = null,
    @SerialName("active_orders_count") val activeOrdersCount: Int = 0,
    @SerialName("last_location_at") val lastLocationAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class CourierAuthRow(
    @SerialName("id") val id: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("phone") val phone: String = "",
    @SerialName("password") val password: String? = null,
    @SerialName("password_hash") val passwordHash: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_available") val isAvailable: Boolean = true,
    @SerialName("is_sharing_location") val isSharingLocation: Boolean = false,
    @SerialName("current_lat") val currentLat: Double? = null,
    @SerialName("current_lng") val currentLng: Double? = null,
    @SerialName("active_orders_count") val activeOrdersCount: Int = 0
)
