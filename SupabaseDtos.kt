package com.example.data.remote

import com.example.domain.model.AuthSession
import com.example.domain.model.Category
import com.example.domain.model.Courier
import com.example.domain.model.DeliveryZone
import com.example.domain.model.Order
import com.example.domain.model.OrderItem
import com.example.domain.model.OrderStatus
import com.example.domain.model.Product
import com.example.domain.model.ProductReview
import com.example.domain.model.UserRole
import com.squareup.moshi.Json

data class CategoryDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "sort_order") val sortOrder: Int = 0
) {
    fun toDomain() = Category(
        id = id,
        name = name,
        description = description,
        imageUrl = imageUrl,
        isActive = isActive,
        sortOrder = sortOrder
    )
}

data class UpsertCategoryRequest(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String?,
    @Json(name = "is_active") val isActive: Boolean,
    @Json(name = "sort_order") val sortOrder: Int
)

data class ProductDto(
    @Json(name = "id") val id: String,
    @Json(name = "category_id") val categoryId: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null,
    @Json(name = "price_iqd") val priceIqd: Long,
    @Json(name = "stock_quantity") val stockQuantity: Int = 0,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true
) {
    fun toDomain() = Product(
        id = id,
        categoryId = categoryId,
        name = name,
        description = description,
        priceIqd = priceIqd,
        stockQuantity = stockQuantity,
        imageUrl = imageUrl,
        isActive = isActive
    )
}

data class UpsertProductRequest(
    @Json(name = "category_id") val categoryId: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String?,
    @Json(name = "price_iqd") val priceIqd: Long,
    @Json(name = "stock_quantity") val stockQuantity: Int,
    @Json(name = "image_url") val imageUrl: String?,
    @Json(name = "is_active") val isActive: Boolean
)

data class UpdateProductPriceStockRequest(
    @Json(name = "price_iqd") val priceIqd: Long,
    @Json(name = "stock_quantity") val stockQuantity: Int
)

data class AssignOrderCourierRequest(
    @Json(name = "courier_id") val courierId: String,
    @Json(name = "status") val status: String
)

data class ProductReviewDto(
    @Json(name = "id") val id: String,
    @Json(name = "product_id") val productId: String,
    @Json(name = "customer_name") val customerName: String = "عميل غماس",
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
) {
    fun toDomain() = ProductReview(
        id = id,
        productId = productId,
        customerName = customerName.ifBlank { "عميل غماس" },
        rating = rating.coerceIn(1, 5),
        comment = comment,
        createdAt = createdAt
    )
}

data class CreateProductReviewRequest(
    @Json(name = "product_id") val productId: String,
    @Json(name = "customer_name") val customerName: String,
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String? = null
)

data class DeliveryZoneDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "fee_iqd") val feeIqd: Long,
    @Json(name = "is_active") val isActive: Boolean = true
) {
    fun toDomain() = DeliveryZone(
        id = id,
        name = name,
        feeIqd = feeIqd,
        isActive = isActive
    )
}

data class UpsertZoneRequest(
    @Json(name = "name") val name: String,
    @Json(name = "fee_iqd") val feeIqd: Long,
    @Json(name = "is_active") val isActive: Boolean
)

data class CheckoutItemInput(
    @Json(name = "product_id") val productId: String,
    @Json(name = "quantity") val quantity: Int
)

data class CustomerOrderItemInput(
    @Json(name = "product_id") val productId: Long,
    @Json(name = "quantity") val quantity: Int
)

/**
 * طلب إنشاء الطلب عبر دالة create_customer_order الفعلية في Supabase
 * (تأخذ معرفات bigint للمنطقة والمنتجات وإحداثيات الموقع).
 */
data class CreateCustomerOrderRpcRequest(
    @Json(name = "p_customer_name") val customerName: String,
    @Json(name = "p_customer_phone") val customerPhone: String,
    @Json(name = "p_delivery_address") val deliveryAddress: String,
    @Json(name = "p_customer_latitude") val customerLatitude: Double,
    @Json(name = "p_customer_longitude") val customerLongitude: Double,
    @Json(name = "p_zone_id") val zoneId: Long,
    @Json(name = "p_items") val items: List<CustomerOrderItemInput>
)

/**
 * يتم إرسال الكميات ومعرفات المنتجات فقط؛ الخادم هو المسؤول الحصري عن تسعير المنتجات وفحص المخزون وتعيين المندوب.
 */
data class CreateOrderRpcRequest(
    @Json(name = "p_customer_name") val customerName: String,
    @Json(name = "p_customer_phone") val customerPhone: String,
    @Json(name = "p_delivery_address") val deliveryAddress: String,
    @Json(name = "p_customer_lat") val customerLat: Double,
    @Json(name = "p_customer_lng") val customerLng: Double,
    @Json(name = "p_zone_id") val zoneId: String,
    @Json(name = "p_payment_method") val paymentMethod: String = "cash_on_delivery",
    @Json(name = "p_items") val items: List<CheckoutItemInput>
)

data class OrderItemDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "product_id") val productId: String,
    @Json(name = "product_name") val productName: String = "",
    @Json(name = "quantity") val quantity: Int,
    @Json(name = "unit_price_iqd") val unitPriceIqd: Long = 0L,
    @Json(name = "line_total_iqd") val lineTotalIqd: Long = 0L
) {
    fun toDomain() = OrderItem(
        id = id,
        productId = productId,
        productName = productName,
        quantity = quantity,
        unitPriceIqd = unitPriceIqd,
        lineTotalIqd = lineTotalIqd
    )
}

data class OrderCourierSummaryDto(
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "phone") val phone: String? = null
)

data class OrderZoneSummaryDto(
    @Json(name = "name") val name: String? = null
)

data class OrderDto(
    @Json(name = "id") val id: String,
    @Json(name = "order_number") val orderNumber: String? = null,
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customer_phone") val customerPhone: String = "",
    @Json(name = "delivery_address") val deliveryAddress: String = "",
    @Json(name = "customer_lat") val customerLat: Double? = null,
    @Json(name = "customer_lng") val customerLng: Double? = null,
    @Json(name = "zone_id") val zoneId: String? = null,
    @Json(name = "zone_name") val zoneName: String? = null,
    @Json(name = "delivery_zones") val zoneSummary: OrderZoneSummaryDto? = null,
    @Json(name = "delivery_fee_iqd") val deliveryFeeIqd: Long = 0L,
    @Json(name = "subtotal_iqd") val subtotalIqd: Long = 0L,
    @Json(name = "total_iqd") val totalIqd: Long = 0L,
    @Json(name = "payment_method") val paymentMethod: String = "cash_on_delivery",
    @Json(name = "status") val status: String? = null,
    @Json(name = "courier_id") val courierId: String? = null,
    @Json(name = "courier_name") val courierName: String? = null,
    @Json(name = "courier_phone") val courierPhone: String? = null,
    @Json(name = "couriers") val courierSummary: OrderCourierSummaryDto? = null,
    @Json(name = "order_items") val items: List<OrderItemDto>? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
) {
    fun toDomain() = Order(
        id = id,
        orderNumber = orderNumber,
        customerName = customerName,
        customerPhone = customerPhone,
        deliveryAddress = deliveryAddress,
        customerLat = customerLat,
        customerLng = customerLng,
        zoneId = zoneId,
        zoneName = zoneName ?: zoneSummary?.name,
        deliveryFeeIqd = deliveryFeeIqd,
        subtotalIqd = subtotalIqd,
        totalIqd = totalIqd,
        paymentMethod = paymentMethod,
        status = OrderStatus.fromApi(status),
        courierId = courierId,
        courierName = courierName ?: courierSummary?.fullName,
        courierPhone = courierPhone ?: courierSummary?.phone,
        items = items?.map { it.toDomain() }.orEmpty(),
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

data class CourierDto(
    @Json(name = "id") val id: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_sharing_location") val isSharingLocation: Boolean = false,
    @Json(name = "current_lat") val currentLat: Double? = null,
    @Json(name = "current_lng") val currentLng: Double? = null,
    @Json(name = "active_orders_count") val activeOrdersCount: Int = 0,
    @Json(name = "last_location_at") val lastLocationAt: String? = null
) {
    fun toDomain() = Courier(
        id = id,
        fullName = fullName,
        phone = phone,
        isAvailable = isAvailable,
        isSharingLocation = isSharingLocation,
        currentLat = currentLat,
        currentLng = currentLng,
        activeOrdersCount = activeOrdersCount,
        lastLocationAt = lastLocationAt
    )
}

data class LoginRpcRequest(
    @Json(name = "p_phone") val phone: String,
    @Json(name = "p_password") val password: String
)

data class LoginRpcResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "token") val token: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "courier_id") val courierId: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "phone") val phone: String? = null
) {
    fun toAuthSession(role: UserRole): AuthSession? {
        val jwt = accessToken ?: token
        val uid = userId ?: courierId
        if (jwt.isNullOrBlank() || uid.isNullOrBlank()) return null
        return AuthSession(
            role = role,
            accessToken = jwt,
            userId = uid,
            fullName = fullName ?: role.titleAr,
            phone = phone.orEmpty()
        )
    }
}

data class UpdateCourierStatusRequest(
    @Json(name = "p_courier_id") val courierId: String,
    @Json(name = "p_is_available") val isAvailable: Boolean,
    @Json(name = "p_is_sharing_location") val isSharingLocation: Boolean,
    @Json(name = "p_lat") val lat: Double?,
    @Json(name = "p_lng") val lng: Double?
)

data class UpdateOrderStatusRequest(
    @Json(name = "p_order_id") val orderId: String,
    @Json(name = "p_courier_id") val courierId: String,
    @Json(name = "p_status") val status: String
)

data class UpdateOrderStatusV2Request(
    @Json(name = "p_order_id") val orderId: String,
    @Json(name = "p_new_status") val newStatus: String
)

data class AdminCreateCourierRequest(
    @Json(name = "p_full_name") val fullName: String,
    @Json(name = "p_phone") val phone: String,
    @Json(name = "p_initial_password") val initialPassword: String
)

data class RetryAssignOrderRequest(
    @Json(name = "p_order_id") val orderId: String
)

data class SupabaseErrorDto(
    @Json(name = "message") val message: String? = null,
    @Json(name = "details") val details: String? = null,
    @Json(name = "hint") val hint: String? = null,
    @Json(name = "code") val code: String? = null
)

data class IdOnlyDto(
    @Json(name = "id") val id: String
)
