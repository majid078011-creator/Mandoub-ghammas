package com.example.domain.model

import java.text.NumberFormat
import java.util.Locale

enum class UserRole(val titleAr: String) {
    CUSTOMER("الزبون"),
    COURIER("المندوب"),
    ADMIN("المدير")
}

enum class OrderStatus(val apiValue: String, val labelAr: String) {
    PENDING_ASSIGNMENT("pending_assignment", "بانتظار التعيين"),
    ASSIGNED("assigned", "تم الإسناد"),
    PREPARING("preparing", "قيد التجهيز"),
    ON_THE_WAY("on_the_way", "في الطريق"),
    DELIVERED("delivered", "تم التوصيل"),
    CANCELLED("cancelled", "ملغي");

    companion object {
        fun fromApi(raw: String?): OrderStatus {
            val normalized = raw?.trim()?.lowercase(Locale.ROOT) ?: return PENDING_ASSIGNMENT
            return entries.firstOrNull {
                it.apiValue == normalized || it.labelAr == raw?.trim()
            } ?: when (normalized) {
                "pending", "waiting", "unassigned" -> PENDING_ASSIGNMENT
                "accepted" -> PREPARING
                "in_transit", "delivering" -> ON_THE_WAY
                "completed" -> DELIVERED
                else -> PENDING_ASSIGNMENT
            }
        }
    }
}

data class Category(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

data class Product(
    val id: String,
    val categoryId: String,
    val name: String,
    val description: String? = null,
    val priceIqd: Long,
    val stockQuantity: Int,
    val imageUrl: String? = null,
    val isActive: Boolean = true
)

data class ProductReview(
    val id: String,
    val productId: String,
    val customerName: String,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String? = null
)

data class ProductRatingSummary(
    val averageRating: Double,
    val reviewCount: Int
)

data class DeliveryZone(
    val id: String,
    val name: String,
    val feeIqd: Long,
    val isActive: Boolean = true
)

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val lineTotalIqd: Long
        get() = product.priceIqd * quantity.toLong()
}

data class OrderItem(
    val id: String? = null,
    val productId: String,
    val productName: String,
    val quantity: Int,
    val unitPriceIqd: Long,
    val lineTotalIqd: Long
)

data class Order(
    val id: String,
    val orderNumber: String? = null,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val customerLat: Double? = null,
    val customerLng: Double? = null,
    val zoneId: String? = null,
    val zoneName: String? = null,
    val deliveryFeeIqd: Long,
    val subtotalIqd: Long,
    val totalIqd: Long,
    val paymentMethod: String = "cash_on_delivery",
    val status: OrderStatus = OrderStatus.PENDING_ASSIGNMENT,
    val courierId: String? = null,
    val courierName: String? = null,
    val courierPhone: String? = null,
    val items: List<OrderItem> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class Courier(
    val id: String,
    val fullName: String,
    val phone: String,
    val isAvailable: Boolean = true,
    val isSharingLocation: Boolean = false,
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val activeOrdersCount: Int = 0,
    val lastLocationAt: String? = null
)

data class Coordinates(
    val latitude: Double,
    val longitude: Double
)

data class AuthSession(
    val role: UserRole,
    val accessToken: String,
    val userId: String,
    val fullName: String,
    val phone: String
)

object IqdFormatter {
    private val formatter: NumberFormat = NumberFormat.getIntegerInstance(Locale.US).apply {
        isGroupingUsed = true
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun format(amountIqd: Long): String {
        val safeValue = if (amountIqd < 0L) 0L else amountIqd
        return "${formatter.format(safeValue)} د.ع"
    }

    fun parsePositiveIntOrNull(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty() || !cleaned.all { it.isDigit() }) return null
        return cleaned.toLongOrNull()
    }
}
