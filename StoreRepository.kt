package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.local.CatalogLocalCache
import com.example.data.remote.AdminCreateCourierRequest
import com.example.data.remote.AssignOrderCourierRequest
import com.example.data.remote.CheckoutItemInput
import com.example.data.remote.CreateCustomerOrderRpcRequest
import com.example.data.remote.CreateOrderRpcRequest
import com.example.data.remote.CreateProductReviewRequest
import com.example.data.remote.CustomerOrderItemInput
import com.example.data.remote.LoginRpcRequest
import com.example.data.remote.OrderDto
import com.example.data.remote.RetryAssignOrderRequest
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseErrorDto
import com.example.data.remote.SupabaseSchema
import com.example.data.remote.SupabaseSessionTokenProvider
import com.example.data.remote.UpdateCourierStatusRequest
import com.example.data.remote.UpdateOrderStatusRequest
import com.example.data.remote.UpdateOrderStatusV2Request
import com.example.data.remote.UpdateProductPriceStockRequest
import com.example.data.remote.UpsertCategoryRequest
import com.example.data.remote.UpsertProductRequest
import com.example.data.remote.UpsertZoneRequest
import com.example.data.remote.model.CourierAuthRow
import com.example.data.remote.model.DeliveryZone as DbDeliveryZone
import com.example.data.remote.model.NewOrderInsert
import com.example.data.remote.model.NewOrderItemInsert
import com.example.data.remote.model.Order as DbOrder
import com.example.data.remote.model.OrderItem as DbOrderItem
import com.example.data.remote.model.Product as DbProduct
import com.example.data.remote.model.User as DbUser
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeOldRecord
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import org.json.JSONArray
import org.json.JSONObject
import com.example.domain.model.AuthSession
import com.example.domain.model.CartItem
import com.example.domain.model.Category
import com.example.domain.model.Coordinates
import com.example.domain.model.Courier
import com.example.domain.model.DeliveryZone
import com.example.domain.model.Order
import com.example.domain.model.OrderItem
import com.example.domain.model.OrderStatus
import com.example.domain.model.Product
import com.example.domain.model.ProductReview
import com.example.domain.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.security.MessageDigest
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface CourierRealtimeEvent {
    data class ConnectionChanged(val isConnected: Boolean, val statusText: String) : CourierRealtimeEvent
    data class OrderUpserted(val order: Order) : CourierRealtimeEvent
    data class OrderRemoved(val orderId: String) : CourierRealtimeEvent
    data object RefreshRequested : CourierRealtimeEvent
}

sealed interface CustomerRealtimeEvent {
    data class ConnectionChanged(val isConnected: Boolean, val statusText: String) : CustomerRealtimeEvent
    data class OrderUpdated(val order: Order) : CustomerRealtimeEvent
    data object RefreshRequested : CustomerRealtimeEvent
}

sealed interface OrderTrackingRealtimeEvent {
    data class ConnectionChanged(val isConnected: Boolean, val statusText: String) : OrderTrackingRealtimeEvent
    data class OrderUpdated(val order: Order) : OrderTrackingRealtimeEvent
    data class CourierLocationUpdated(val courier: Courier) : OrderTrackingRealtimeEvent
    data object RefreshRequested : OrderTrackingRealtimeEvent
}

data class CachedCatalogData(
    val categories: List<Category>,
    val products: List<Product>,
    val deliveryZones: List<DeliveryZone>,
    val cachedAtEpochMillis: Long
) {
    val hasCatalogContent: Boolean
        get() = categories.isNotEmpty() || products.isNotEmpty()
}

class StoreRepository(
    private val api: SupabaseApiService,
    private val tokenProvider: SupabaseSessionTokenProvider,
    private val preferences: AppPreferences,
    private val catalogCache: CatalogLocalCache
) {
    val savedOrderIdsFlow: Flow<Set<String>> = preferences.savedOrderIdsFlow
    val sessionFlow: Flow<AuthSession?> = preferences.sessionFlow

    fun isSupabaseConfigured(): Boolean = SupabaseConfig.isConfigured

    fun applySessionToken(session: AuthSession?) {
        tokenProvider.setToken(session?.accessToken)
    }

    suspend fun logout() {
        tokenProvider.setToken(null)
        preferences.clearSession()
    }

    // ---- Public Catalog & Zones (No Login Required for Customers) ----

    suspend fun loadCachedCatalog(): CachedCatalogData? {
        val snapshot = catalogCache.readSnapshot() ?: return null
        return CachedCatalogData(
            categories = snapshot.categories,
            products = snapshot.products,
            deliveryZones = snapshot.deliveryZones,
            cachedAtEpochMillis = snapshot.cachedAtEpochMillis
        )
    }

    suspend fun fetchCategories(activeOnly: Boolean): Result<List<Category>> = execute {
        val list = api.getCategories().unwrapOrThrow().map { it.toDomain() }
        val activeCategories = list.filter { it.isActive }
        runCatching { catalogCache.updateSnapshot(categories = activeCategories) }
        if (activeOnly) activeCategories else list
    }

    suspend fun fetchProducts(activeOnly: Boolean): Result<List<Product>> = execute {
        val list = api.getProducts().unwrapOrThrow().map { it.toDomain() }
        val activeProducts = list.filter { it.isActive }
        runCatching { catalogCache.updateSnapshot(products = activeProducts) }
        if (activeOnly) activeProducts else list
    }

    suspend fun fetchDeliveryZones(activeOnly: Boolean): Result<List<DeliveryZone>> = execute {
        val list = api.getDeliveryZones().unwrapOrThrow().map { it.toDomain() }
        val activeZones = list.filter { it.isActive }
        runCatching { catalogCache.updateSnapshot(deliveryZones = activeZones) }
        if (activeOnly) activeZones else list
    }

    // ---- Product Reviews (optional `reviews` table if deployed) ----

    suspend fun fetchAllReviews(): Result<List<ProductReview>> = execute {
        val response = api.getReviews()
        if (response.isSuccessful) {
            response.body().orEmpty().map { it.toDomain() }
        } else {
            val raw = response.errorBody()?.string()
            val parsed = parseSupabaseErrorDto(raw)
            if (response.code() == 404 || parsed?.code == "PGRST205" || parsed?.code == "42501") {
                emptyList()
            } else {
                throw IllegalStateException(parseErrorMessage(response.code(), raw))
            }
        }
    }

    suspend fun fetchProductReviews(productId: String): Result<List<ProductReview>> = execute {
        require(productId.isNotBlank()) { "معرف المنتج غير صالح" }
        val response = api.getReviewsForProduct(productFilter = "eq.$productId")
        if (response.isSuccessful) {
            response.body().orEmpty().map { it.toDomain() }
        } else {
            val raw = response.errorBody()?.string()
            val parsed = parseSupabaseErrorDto(raw)
            if (response.code() == 404 || parsed?.code == "PGRST205" || parsed?.code == "42501") {
                emptyList()
            } else {
                throw IllegalStateException(parseErrorMessage(response.code(), raw))
            }
        }
    }

    suspend fun submitProductReview(
        productId: String,
        customerName: String,
        rating: Int,
        comment: String?
    ): Result<ProductReview> = execute {
        require(productId.isNotBlank()) { "معرف المنتج غير صالح" }
        require(rating in 1..5) { "يرجى اختيار تقييم من 1 إلى 5 نجوم" }
        val cleanName = customerName.trim().ifBlank { "عميل غماس" }
        val cleanComment = comment?.trim()?.takeIf { it.isNotEmpty() }

        val createdList = api.createReview(
            CreateProductReviewRequest(
                productId = productId,
                customerName = cleanName,
                rating = rating,
                comment = cleanComment
            )
        ).unwrapOrThrow()

        createdList.firstOrNull()?.toDomain()
            ?: throw IllegalStateException("لم يُرجع الخادم بيانات التقييم")
    }

    // ---- Customer Checkout & Tracking ----

    suspend fun submitCustomerOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        coordinates: Coordinates,
        zoneId: String,
        cartItems: List<CartItem>
    ): Result<Order> = execute {
        val cleanName = customerName.trim()
        val cleanPhone = customerPhone.trim()
        val cleanAddress = deliveryAddress.trim()

        // 1) Try the live Supabase RPC `create_customer_order` first when IDs are numeric (bigint).
        val numericZoneId = zoneId.toLongOrNull()
        val numericItems = cartItems.mapNotNull { item ->
            item.product.id.toLongOrNull()?.let { pid ->
                CustomerOrderItemInput(productId = pid, quantity = item.quantity)
            }
        }
        if (numericZoneId != null && numericItems.size == cartItems.size) {
            val liveRpcResponse = api.createCustomerOrder(
                CreateCustomerOrderRpcRequest(
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    deliveryAddress = cleanAddress,
                    customerLatitude = coordinates.latitude,
                    customerLongitude = coordinates.longitude,
                    zoneId = numericZoneId,
                    items = numericItems
                )
            )
            if (liveRpcResponse.isSuccessful) {
                val rawBody = liveRpcResponse.body()?.string().orEmpty()
                val createdOrder = parseCreatedOrderResponse(
                    rawBody = rawBody,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    deliveryAddress = cleanAddress,
                    coordinates = coordinates,
                    zoneId = zoneId,
                    cartItems = cartItems
                )
                preferences.addSavedOrderId(createdOrder.id)
                return@execute createdOrder
            }

            val rawLiveError = liveRpcResponse.errorBody()?.string()
            val parsedLiveError = parseSupabaseErrorDto(rawLiveError)
            val isLiveRpcMissing = liveRpcResponse.code() == 404 ||
                parsedLiveError?.code == "PGRST202" ||
                parsedLiveError?.code == "42883"
            if (!isLiveRpcMissing) {
                throw IllegalStateException(parseErrorMessage(liveRpcResponse.code(), rawLiveError))
            }
        }

        // 2) Try secondary RPC `create_order_and_assign_nearest` if deployed.
        val rpcRequest = CreateOrderRpcRequest(
            customerName = cleanName,
            customerPhone = cleanPhone,
            deliveryAddress = cleanAddress,
            customerLat = coordinates.latitude,
            customerLng = coordinates.longitude,
            zoneId = zoneId,
            paymentMethod = "cash_on_delivery",
            items = cartItems.map { CheckoutItemInput(productId = it.product.id, quantity = it.quantity) }
        )
        val rpcResponse = api.createOrderAndAssign(rpcRequest)
        if (rpcResponse.isSuccessful) {
            val createdOrder = rpcResponse.unwrapOrThrow().toDomain()
            preferences.addSavedOrderId(createdOrder.id)
            return@execute createdOrder
        }

        val rawError = rpcResponse.errorBody()?.string()
        val parsedRpcError = parseSupabaseErrorDto(rawError)
        val isRpcMissing = rpcResponse.code() == 404 ||
            parsedRpcError?.code == "PGRST202" ||
            parsedRpcError?.code == "42883"

        if (!isRpcMissing) {
            throw IllegalStateException(parseErrorMessage(rpcResponse.code(), rawError))
        }

        // 2) Fallback: Insert directly into `orders` and `order_items` via Supabase Postgrest,
        // recalculating prices, stock, and delivery fee from authoritative server tables.
        val dbProducts = SupabaseClient.postgrest
            .from(SupabaseSchema.Tables.PRODUCTS)
            .select()
            .decodeList<DbProduct>()
            .associateBy { it.id }

        val dbZones = SupabaseClient.postgrest
            .from(SupabaseSchema.Tables.DELIVERY_ZONES)
            .select()
            .decodeList<DbDeliveryZone>()
            .associateBy { it.id }

        val selectedZone = dbZones[zoneId]?.takeIf { it.isActive }
            ?: throw IllegalStateException("منطقة التوصيل المختارة غير متوفرة حالياً")

        require(cartItems.isNotEmpty()) { "السلة فارغة" }

        val validatedItems = cartItems.map { item ->
            val authoritativeProduct = dbProducts[item.product.id]
                ?: throw IllegalStateException("المنتج «${item.product.name}» غير موجود حالياً")
            if (!authoritativeProduct.isActive) {
                throw IllegalStateException("المنتج «${authoritativeProduct.name}» غير متاح حالياً")
            }
            if (item.quantity <= 0 || authoritativeProduct.stockQuantity < item.quantity) {
                throw IllegalStateException(
                    "الكمية المطلوبة من «${authoritativeProduct.name}» غير متوفرة في المخزون (المتاح: ${authoritativeProduct.stockQuantity})"
                )
            }
            val unitPrice = authoritativeProduct.priceIqd
            val lineTotal = unitPrice * item.quantity.toLong()
            Triple(authoritativeProduct, item.quantity, lineTotal)
        }

        val subtotalIqd = validatedItems.sumOf { it.third }
        val deliveryFeeIqd = selectedZone.feeIqd
        val totalIqd = subtotalIqd + deliveryFeeIqd

        // Nearest available courier lookup (best-effort; order stays pending_assignment if none available or restricted by RLS)
        val nearestCourier = runCatching {
            SupabaseClient.postgrest
                .from(SupabaseSchema.Tables.COURIERS)
                .select()
                .decodeList<DbUser>()
                .filter {
                    it.isAvailable &&
                        it.isSharingLocation &&
                        it.currentLat != null &&
                        it.currentLng != null
                }
                .minByOrNull { courier ->
                    haversineKm(
                        lat1 = coordinates.latitude,
                        lon1 = coordinates.longitude,
                        lat2 = courier.currentLat ?: 0.0,
                        lon2 = courier.currentLng ?: 0.0
                    )
                }
        }.getOrNull()

        val initialStatus = if (nearestCourier != null) {
            OrderStatus.ASSIGNED.apiValue
        } else {
            OrderStatus.PENDING_ASSIGNMENT.apiValue
        }

        val insertedOrder = SupabaseClient.postgrest
            .from(SupabaseSchema.Tables.ORDERS)
            .insert(
                NewOrderInsert(
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    deliveryAddress = cleanAddress,
                    customerLat = coordinates.latitude,
                    customerLng = coordinates.longitude,
                    zoneId = selectedZone.id,
                    deliveryFeeIqd = deliveryFeeIqd,
                    subtotalIqd = subtotalIqd,
                    totalIqd = totalIqd,
                    paymentMethod = "cash_on_delivery",
                    status = initialStatus,
                    courierId = nearestCourier?.id
                )
            ) {
                select()
            }
            .decodeSingle<DbOrder>()

        val itemInserts = validatedItems.map { (product, qty, lineTotal) ->
            NewOrderItemInsert(
                orderId = insertedOrder.id,
                productId = product.id,
                productName = product.name,
                quantity = qty,
                unitPriceIqd = product.priceIqd,
                lineTotalIqd = lineTotal
            )
        }

        val insertedItems = runCatching {
            SupabaseClient.postgrest
                .from(SupabaseSchema.Tables.ORDER_ITEMS)
                .insert(itemInserts) {
                    select()
                }
                .decodeList<DbOrderItem>()
        }.getOrElse { emptyList() }

        val domainItems = if (insertedItems.isNotEmpty()) {
            insertedItems.map { dbItem ->
                OrderItem(
                    id = dbItem.id,
                    productId = dbItem.productId,
                    productName = dbItem.productName,
                    quantity = dbItem.quantity,
                    unitPriceIqd = dbItem.unitPriceIqd,
                    lineTotalIqd = dbItem.lineTotalIqd
                )
            }
        } else {
            itemInserts.map { item ->
                OrderItem(
                    id = null,
                    productId = item.productId,
                    productName = item.productName,
                    quantity = item.quantity,
                    unitPriceIqd = item.unitPriceIqd,
                    lineTotalIqd = item.lineTotalIqd
                )
            }
        }

        val createdOrder = Order(
            id = insertedOrder.id,
            orderNumber = insertedOrder.orderNumber,
            customerName = insertedOrder.customerName,
            customerPhone = insertedOrder.customerPhone,
            deliveryAddress = insertedOrder.deliveryAddress,
            customerLat = insertedOrder.customerLat,
            customerLng = insertedOrder.customerLng,
            zoneId = insertedOrder.zoneId,
            zoneName = selectedZone.name,
            deliveryFeeIqd = insertedOrder.deliveryFeeIqd,
            subtotalIqd = insertedOrder.subtotalIqd,
            totalIqd = insertedOrder.totalIqd,
            paymentMethod = insertedOrder.paymentMethod,
            status = OrderStatus.fromApi(insertedOrder.status),
            courierId = insertedOrder.courierId,
            courierName = nearestCourier?.fullName,
            courierPhone = nearestCourier?.phone,
            items = domainItems,
            createdAt = insertedOrder.createdAt,
            updatedAt = insertedOrder.updatedAt
        )

        preferences.addSavedOrderId(createdOrder.id)
        createdOrder
    }

    suspend fun fetchSavedCustomerOrders(): Result<List<Order>> = execute {
        val ids = preferences.getSavedOrderIds()
        if (ids.isEmpty()) return@execute emptyList()
        val filter = "in.(${ids.joinToString(",")})"
        fetchOrdersWithFallback(
            primary = { api.getOrdersByIds(idFilter = filter) },
            fallback = { api.getOrdersByIdsPlain(idFilter = filter) }
        )
    }

    suspend fun lookupOrdersByPhone(phone: String): Result<List<Order>> = execute {
        val cleanPhone = phone.trim()
        require(cleanPhone.isNotEmpty()) { "يرجى إدخال رقم الهاتف" }
        val orders = fetchOrdersWithFallback(
            primary = { api.getOrdersByPhone(phoneFilter = "eq.$cleanPhone") },
            fallback = { api.getOrdersByPhonePlain(phoneFilter = "eq.$cleanPhone") }
        )
        orders.forEach { preferences.addSavedOrderId(it.id) }
        orders
    }

    suspend fun getSavedOrderIds(): Set<String> = preferences.getSavedOrderIds()

    suspend fun getKnownOrderStatuses(): Map<String, OrderStatus> = preferences.getKnownOrderStatuses()

    suspend fun saveKnownOrderStatuses(statuses: Map<String, OrderStatus>) {
        preferences.saveKnownOrderStatuses(statuses)
    }

    fun observeCustomerOrdersRealtime(): Flow<CustomerRealtimeEvent> = callbackFlow {
        if (!SupabaseConfig.isConfigured) {
            trySend(CustomerRealtimeEvent.ConnectionChanged(false, "مفتاح Supabase غير مكتمل"))
            close()
            return@callbackFlow
        }

        applyRealtimeAuthTokenIfNeeded()
        if (!verifyOrdersRealtimeReadable()) {
            trySend(
                CustomerRealtimeEvent.ConnectionChanged(
                    false,
                    "البث اللحظي مقيد بصلاحيات الزبون — استخدم زر التحديث"
                )
            )
            close()
            return@callbackFlow
        }

        trySend(CustomerRealtimeEvent.ConnectionChanged(false, "جاري الاتصال بتحديثات الطلبات..."))

        val channel = SupabaseClient.realtime.channel("customer-orders-tracking")
        val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = SupabaseSchema.Tables.ORDERS
        }

        var sawSubscribing = false
        var hasSubscribed = false
        var failedHandshakeCount = 0

        val statusJob = launch {
            channel.status.collect { status ->
                when (status) {
                    RealtimeChannel.Status.SUBSCRIBED -> {
                        hasSubscribed = true
                        failedHandshakeCount = 0
                        trySend(CustomerRealtimeEvent.ConnectionChanged(true, "الإشعارات اللحظية مفعّلة"))
                        trySend(CustomerRealtimeEvent.RefreshRequested)
                    }
                    RealtimeChannel.Status.SUBSCRIBING -> {
                        sawSubscribing = true
                        trySend(CustomerRealtimeEvent.ConnectionChanged(false, "جاري الاتصال بتحديثات الطلبات..."))
                    }
                    else -> {
                        if (sawSubscribing && !hasSubscribed) {
                            failedHandshakeCount++
                            if (failedHandshakeCount >= 2) {
                                trySend(
                                    CustomerRealtimeEvent.ConnectionChanged(
                                        false,
                                        "البث المباشر غير مفعّل لجدول الطلبات — التحديث اليدوي متاح"
                                    )
                                )
                                runCatching { channel.unsubscribe() }
                                runCatching { SupabaseClient.realtime.removeChannel(channel) }
                                close()
                                return@collect
                            }
                        }
                        trySend(CustomerRealtimeEvent.ConnectionChanged(false, "بانتظار إعادة الاتصال"))
                    }
                }
            }
        }

        val watchdogJob = launch {
            delay(6_000L)
            if (!hasSubscribed) {
                trySend(
                    CustomerRealtimeEvent.ConnectionChanged(
                        false,
                        "البث المباشر غير مفعّل حالياً — استخدم زر التحديث"
                    )
                )
                runCatching { channel.unsubscribe() }
                runCatching { SupabaseClient.realtime.removeChannel(channel) }
                close()
            }
        }

        val changesJob = launch {
            changeFlow.collect { action ->
                when (action) {
                    is PostgresAction.Update -> {
                        val updated = runCatching { action.decodeRecord<DbOrder>() }.getOrNull()
                        if (updated != null) {
                            trySend(CustomerRealtimeEvent.OrderUpdated(updated.toPartialDomain()))
                        } else {
                            trySend(CustomerRealtimeEvent.RefreshRequested)
                        }
                    }
                    is PostgresAction.Insert -> {
                        val inserted = runCatching { action.decodeRecord<DbOrder>() }.getOrNull()
                        if (inserted != null) {
                            trySend(CustomerRealtimeEvent.OrderUpdated(inserted.toPartialDomain()))
                        }
                    }
                    else -> Unit
                }
            }
        }

        try {
            runCatching { SupabaseClient.realtime.connect() }
            channel.subscribe()
        } catch (_: Exception) {
            trySend(CustomerRealtimeEvent.ConnectionChanged(false, "تعذر تفعيل البث المباشر"))
        }

        awaitClose {
            watchdogJob.cancel()
            statusJob.cancel()
            changesJob.cancel()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { channel.unsubscribe() }
                runCatching { SupabaseClient.realtime.removeChannel(channel) }
            }
        }
    }

    suspend fun fetchOrderById(orderId: String): Result<Order?> = execute {
        require(orderId.isNotBlank()) { "معرف الطلب غير صالح" }
        fetchOrdersWithFallback(
            primary = { api.getOrdersByIds(idFilter = "eq.$orderId") },
            fallback = { api.getOrdersByIdsPlain(idFilter = "eq.$orderId") }
        ).firstOrNull()
    }

    fun observeOrderTrackingRealtime(
        orderId: String,
        initialCourierId: String?
    ): Flow<OrderTrackingRealtimeEvent> = callbackFlow {
        if (!SupabaseConfig.isConfigured || orderId.isBlank()) {
            trySend(OrderTrackingRealtimeEvent.ConnectionChanged(false, "مفتاح Supabase غير مكتمل"))
            close()
            return@callbackFlow
        }

        applyRealtimeAuthTokenIfNeeded()
        if (!verifyOrdersRealtimeReadable()) {
            trySend(
                OrderTrackingRealtimeEvent.ConnectionChanged(
                    false,
                    "البث اللحظي مقيد بصلاحيات القراءة — استخدم التحديث اليدوي"
                )
            )
            close()
            return@callbackFlow
        }

        val canReadCouriers = verifyCouriersRealtimeReadable()
        trySend(OrderTrackingRealtimeEvent.ConnectionChanged(false, "جاري الاتصال بالبث المباشر للطلب..."))

        var trackedCourierId = initialCourierId
        val channel = SupabaseClient.realtime.channel("live-order-tracking-$orderId")
        val orderChangesFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = SupabaseSchema.Tables.ORDERS
        }
        val courierChangesFlow = if (canReadCouriers) {
            channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = SupabaseSchema.Tables.COURIERS
            }
        } else {
            null
        }

        var sawSubscribing = false
        var hasSubscribed = false
        var failedHandshakeCount = 0

        val statusJob = launch {
            channel.status.collect { status ->
                when (status) {
                    RealtimeChannel.Status.SUBSCRIBED -> {
                        hasSubscribed = true
                        failedHandshakeCount = 0
                        trySend(OrderTrackingRealtimeEvent.ConnectionChanged(true, "بث مباشر متصل (Supabase Realtime)"))
                        trySend(OrderTrackingRealtimeEvent.RefreshRequested)
                    }
                    RealtimeChannel.Status.SUBSCRIBING -> {
                        sawSubscribing = true
                        trySend(OrderTrackingRealtimeEvent.ConnectionChanged(false, "جاري الاتصال بالبث المباشر للطلب..."))
                    }
                    else -> {
                        if (sawSubscribing && !hasSubscribed) {
                            failedHandshakeCount++
                            if (failedHandshakeCount >= 2) {
                                trySend(
                                    OrderTrackingRealtimeEvent.ConnectionChanged(
                                        false,
                                        "البث المباشر غير مفعّل لجدول الطلبات — التحديث اليدوي متاح"
                                    )
                                )
                                runCatching { channel.unsubscribe() }
                                runCatching { SupabaseClient.realtime.removeChannel(channel) }
                                close()
                                return@collect
                            }
                        }
                        trySend(OrderTrackingRealtimeEvent.ConnectionChanged(false, "بانتظار إعادة الاتصال المباشر"))
                    }
                }
            }
        }

        val watchdogJob = launch {
            delay(6_000L)
            if (!hasSubscribed) {
                trySend(
                    OrderTrackingRealtimeEvent.ConnectionChanged(
                        false,
                        "البث المباشر غير مفعّل حالياً — استخدم زر التحديث"
                    )
                )
                runCatching { channel.unsubscribe() }
                runCatching { SupabaseClient.realtime.removeChannel(channel) }
                close()
            }
        }

        val orderJob = launch {
            orderChangesFlow.collect { action ->
                when (action) {
                    is PostgresAction.Update -> {
                        val updated = runCatching { action.decodeRecord<DbOrder>() }.getOrNull()
                        if (updated != null && updated.id == orderId) {
                            trackedCourierId = updated.courierId ?: trackedCourierId
                            trySend(OrderTrackingRealtimeEvent.OrderUpdated(updated.toPartialDomain()))
                            trySend(OrderTrackingRealtimeEvent.RefreshRequested)
                        }
                    }
                    is PostgresAction.Insert -> {
                        val inserted = runCatching { action.decodeRecord<DbOrder>() }.getOrNull()
                        if (inserted != null && inserted.id == orderId) {
                            trackedCourierId = inserted.courierId ?: trackedCourierId
                            trySend(OrderTrackingRealtimeEvent.OrderUpdated(inserted.toPartialDomain()))
                        }
                    }
                    else -> Unit
                }
            }
        }

        val courierJob = courierChangesFlow?.let { flow ->
            launch {
                flow.collect { action ->
                    if (action is PostgresAction.Update) {
                        val updatedCourier = runCatching { action.decodeRecord<DbUser>() }.getOrNull()
                        if (updatedCourier != null &&
                            (trackedCourierId == null || updatedCourier.id == trackedCourierId)
                        ) {
                            if (trackedCourierId == updatedCourier.id) {
                                trySend(
                                    OrderTrackingRealtimeEvent.CourierLocationUpdated(
                                        Courier(
                                            id = updatedCourier.id,
                                            fullName = updatedCourier.fullName,
                                            phone = updatedCourier.phone,
                                            isAvailable = updatedCourier.isAvailable,
                                            isSharingLocation = updatedCourier.isSharingLocation,
                                            currentLat = updatedCourier.currentLat,
                                            currentLng = updatedCourier.currentLng,
                                            activeOrdersCount = updatedCourier.activeOrdersCount,
                                            lastLocationAt = updatedCourier.lastLocationAt
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        try {
            runCatching { SupabaseClient.realtime.connect() }
            channel.subscribe()
        } catch (_: Exception) {
            trySend(OrderTrackingRealtimeEvent.ConnectionChanged(false, "تعذر تفعيل البث المباشر"))
        }

        awaitClose {
            watchdogJob.cancel()
            statusJob.cancel()
            orderJob.cancel()
            courierJob?.cancel()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { channel.unsubscribe() }
                runCatching { SupabaseClient.realtime.removeChannel(channel) }
            }
        }
    }

    // ---- Courier Operations ----

    suspend fun loginCourier(phone: String, password: String): Result<AuthSession> = execute {
        val cleanInput = phone.trim()
        require(cleanInput.isNotEmpty() && password.isNotEmpty()) {
            "يرجى إدخال البريد الإلكتروني أو رقم الهاتف وكلمة المرور"
        }

        // 1) Try secure server-side RPC `courier_login` first if deployed.
        val rpcResponse = api.courierLogin(LoginRpcRequest(cleanInput, password))
        if (rpcResponse.isSuccessful) {
            val session = rpcResponse.unwrapOrThrow().toAuthSession(UserRole.COURIER)
                ?: throw IllegalStateException("استجابة تسجيل الدخول غير مكتملة من الخادم")
            tokenProvider.setToken(session.accessToken)
            preferences.saveSession(session)
            return@execute session
        }

        val rawError = rpcResponse.errorBody()?.string()
        val parsedRpcError = parseSupabaseErrorDto(rawError)
        val isRpcMissing = rpcResponse.code() == 404 ||
            parsedRpcError?.code == "PGRST202" ||
            parsedRpcError?.code == "42883"

        if (!isRpcMissing) {
            throw IllegalStateException(parseErrorMessage(rpcResponse.code(), rawError))
        }

        // 2) If user provided an email address, sign in via official Supabase Auth (`auth.users` + `profiles`).
        if (cleanInput.contains("@")) {
            return@execute signInWithSupabaseAuth(
                emailInput = cleanInput,
                passwordInput = password,
                expectedRole = UserRole.COURIER
            )
        }

        // 3) Fallback: Query `couriers` table via Supabase Postgrest when table SELECT is permitted.
        val matchedCouriers = SupabaseClient.postgrest
            .from(SupabaseSchema.Tables.COURIERS)
            .select {
                filter {
                    eq("phone", cleanInput)
                }
            }
            .decodeList<CourierAuthRow>()

        val courier = matchedCouriers.firstOrNull()
            ?: throw IllegalStateException("رقم الهاتف أو كلمة المرور غير صحيحة")

        if (!courier.isActive) {
            throw IllegalStateException("تم إيقاف حساب هذا المندوب، يرجى مراجعة المدير")
        }

        val passwordValid = verifyCourierPassword(
            inputPassword = password,
            storedPlainPassword = courier.password,
            storedPasswordHash = courier.passwordHash
        )
        if (!passwordValid) {
            throw IllegalStateException("رقم الهاتف أو كلمة المرور غير صحيحة")
        }

        val session = AuthSession(
            role = UserRole.COURIER,
            accessToken = SupabaseConfig.anonKey,
            userId = courier.id,
            fullName = courier.fullName.ifBlank { UserRole.COURIER.titleAr },
            phone = courier.phone
        )
        tokenProvider.setToken(session.accessToken)
        preferences.saveSession(session)
        session
    }

    suspend fun fetchCourierProfile(courierId: String): Result<Courier?> = execute {
        api.getCourierById(idFilter = "eq.$courierId").unwrapOrThrow().firstOrNull()?.toDomain()
    }

    suspend fun fetchCourierOrders(courierId: String): Result<List<Order>> = execute {
        fetchOrdersWithFallback(
            primary = { api.getOrdersForCourier(courierFilter = "eq.$courierId") },
            fallback = { api.getOrdersForCourierPlain(courierFilter = "eq.$courierId") }
        )
    }

    fun observeCourierOrdersRealtime(courierId: String): Flow<CourierRealtimeEvent> = callbackFlow {
        if (!SupabaseConfig.isConfigured || courierId.isBlank()) {
            trySend(CourierRealtimeEvent.ConnectionChanged(false, "مفتاح Supabase غير مكتمل"))
            close()
            return@callbackFlow
        }

        applyRealtimeAuthTokenIfNeeded()
        if (!verifyOrdersRealtimeReadable()) {
            trySend(
                CourierRealtimeEvent.ConnectionChanged(
                    false,
                    "البث المباشر غير متاح بصلاحيات الحساب الحالية"
                )
            )
            close()
            return@callbackFlow
        }

        trySend(CourierRealtimeEvent.ConnectionChanged(false, "جاري الاتصال المباشر..."))

        val channel = SupabaseClient.realtime.channel("courier-orders-$courierId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = SupabaseSchema.Tables.ORDERS
        }

        var sawSubscribing = false
        var hasSubscribed = false
        var failedHandshakeCount = 0

        val statusJob = launch {
            channel.status.collect { status ->
                when (status) {
                    RealtimeChannel.Status.SUBSCRIBED -> {
                        hasSubscribed = true
                        failedHandshakeCount = 0
                        trySend(CourierRealtimeEvent.ConnectionChanged(true, "متصل لحظياً (Realtime)"))
                    }
                    RealtimeChannel.Status.SUBSCRIBING -> {
                        sawSubscribing = true
                        trySend(CourierRealtimeEvent.ConnectionChanged(false, "جاري الاتصال المباشر..."))
                    }
                    else -> {
                        if (sawSubscribing && !hasSubscribed) {
                            failedHandshakeCount++
                            if (failedHandshakeCount >= 2) {
                                trySend(
                                    CourierRealtimeEvent.ConnectionChanged(
                                        false,
                                        "البث المباشر غير مفعّل لجدول الطلبات — استخدم التحديث اليدوي"
                                    )
                                )
                                runCatching { channel.unsubscribe() }
                                runCatching { SupabaseClient.realtime.removeChannel(channel) }
                                close()
                                return@collect
                            }
                        }
                        trySend(CourierRealtimeEvent.ConnectionChanged(false, "بانتظار إعادة الاتصال"))
                    }
                }
            }
        }

        val watchdogJob = launch {
            delay(6_000L)
            if (!hasSubscribed) {
                trySend(
                    CourierRealtimeEvent.ConnectionChanged(
                        false,
                        "البث المباشر غير مفعّل حالياً — التحديث اليدوي متاح"
                    )
                )
                runCatching { channel.unsubscribe() }
                runCatching { SupabaseClient.realtime.removeChannel(channel) }
                close()
            }
        }

        val changesJob = launch {
            changeFlow.collect { action ->
                when (action) {
                    is PostgresAction.Insert -> {
                        val inserted = runCatching { action.decodeRecord<DbOrder>() }.getOrNull()
                        if (inserted == null || inserted.courierId == courierId) {
                            if (inserted != null) {
                                trySend(CourierRealtimeEvent.OrderUpserted(inserted.toPartialDomain()))
                            }
                            trySend(CourierRealtimeEvent.RefreshRequested)
                        }
                    }
                    is PostgresAction.Update -> {
                        val updated = runCatching { action.decodeRecord<DbOrder>() }.getOrNull()
                        val old = runCatching { action.decodeOldRecord<DbOrder>() }.getOrNull()
                        when {
                            updated != null && updated.courierId == courierId -> {
                                trySend(CourierRealtimeEvent.OrderUpserted(updated.toPartialDomain()))
                                trySend(CourierRealtimeEvent.RefreshRequested)
                            }
                            old != null && old.courierId == courierId -> {
                                trySend(CourierRealtimeEvent.OrderRemoved(old.id))
                                trySend(CourierRealtimeEvent.RefreshRequested)
                            }
                            updated == null -> {
                                trySend(CourierRealtimeEvent.RefreshRequested)
                            }
                        }
                    }
                    is PostgresAction.Delete -> {
                        val deleted = runCatching { action.decodeOldRecord<DbOrder>() }.getOrNull()
                        if (deleted == null) {
                            trySend(CourierRealtimeEvent.RefreshRequested)
                        } else if (deleted.courierId == courierId) {
                            trySend(CourierRealtimeEvent.OrderRemoved(deleted.id))
                        }
                    }
                    else -> Unit
                }
            }
        }

        try {
            runCatching { SupabaseClient.realtime.connect() }
            channel.subscribe()
        } catch (_: Exception) {
            trySend(CourierRealtimeEvent.ConnectionChanged(false, "تعذر تفعيل البث المباشر"))
        }

        awaitClose {
            watchdogJob.cancel()
            statusJob.cancel()
            changesJob.cancel()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { channel.unsubscribe() }
                runCatching { SupabaseClient.realtime.removeChannel(channel) }
            }
        }
    }

    suspend fun updateCourierStatus(
        courierId: String,
        isAvailable: Boolean,
        isSharingLocation: Boolean,
        coordinates: Coordinates?
    ): Result<Courier> = execute {
        val rpcResponse = api.updateCourierStatus(
            UpdateCourierStatusRequest(
                courierId = courierId,
                isAvailable = isAvailable,
                isSharingLocation = isSharingLocation,
                lat = coordinates?.latitude,
                lng = coordinates?.longitude
            )
        )
        if (rpcResponse.isSuccessful) {
            return@execute rpcResponse.unwrapOrThrow().toDomain()
        }

        val rawError = rpcResponse.errorBody()?.string()
        val parsedRpcError = parseSupabaseErrorDto(rawError)
        val isRpcMissing = rpcResponse.code() == 404 ||
            parsedRpcError?.code == "PGRST202" ||
            parsedRpcError?.code == "42883"

        if (!isRpcMissing) {
            throw IllegalStateException(parseErrorMessage(rpcResponse.code(), rawError))
        }

        val updated = SupabaseClient.postgrest
            .from(SupabaseSchema.Tables.COURIERS)
            .update({
                set("is_available", isAvailable)
                set("is_sharing_location", isSharingLocation)
                if (coordinates != null) {
                    set("current_lat", coordinates.latitude)
                    set("current_lng", coordinates.longitude)
                }
            }) {
                filter {
                    eq("id", courierId)
                }
                select()
            }
            .decodeSingle<CourierAuthRow>()

        Courier(
            id = updated.id,
            fullName = updated.fullName,
            phone = updated.phone,
            isAvailable = updated.isAvailable,
            isSharingLocation = updated.isSharingLocation,
            currentLat = updated.currentLat,
            currentLng = updated.currentLng,
            activeOrdersCount = updated.activeOrdersCount
        )
    }

    suspend fun updateCourierOrderStatus(
        orderId: String,
        courierId: String,
        newStatus: OrderStatus
    ): Result<Order> = execute {
        // 1) Try the live Supabase RPC `update_order_status(p_order_id, p_new_status)` first.
        val liveRpcResponse = api.updateOrderStatus(
            UpdateOrderStatusV2Request(
                orderId = orderId,
                newStatus = newStatus.apiValue
            )
        )
        if (liveRpcResponse.isSuccessful) {
            val rawBody = liveRpcResponse.body()?.string().orEmpty()
            val parsedOrder = parseUpdatedOrderResponse(rawBody, orderId)
            if (parsedOrder != null) return@execute parsedOrder
            val fetched = runCatching { fetchOrderById(orderId).getOrNull() }.getOrNull()
            if (fetched != null) return@execute fetched
            return@execute Order(
                id = orderId,
                customerName = "",
                customerPhone = "",
                deliveryAddress = "",
                deliveryFeeIqd = 0L,
                subtotalIqd = 0L,
                totalIqd = 0L,
                status = newStatus,
                courierId = courierId
            )
        }

        val rawLiveError = liveRpcResponse.errorBody()?.string()
        val parsedLiveError = parseSupabaseErrorDto(rawLiveError)
        val isLiveRpcMissing = liveRpcResponse.code() == 404 ||
            parsedLiveError?.code == "PGRST202" ||
            parsedLiveError?.code == "42883"
        if (!isLiveRpcMissing) {
            throw IllegalStateException(parseErrorMessage(liveRpcResponse.code(), rawLiveError))
        }

        // 2) Fallback: Try secondary RPC `courier_update_order_status` or direct `orders` update.
        val rpcResponse = api.courierUpdateOrderStatus(
            UpdateOrderStatusRequest(
                orderId = orderId,
                courierId = courierId,
                status = newStatus.apiValue
            )
        )
        if (rpcResponse.isSuccessful) {
            return@execute rpcResponse.unwrapOrThrow().toDomain()
        }

        val rawError = rpcResponse.errorBody()?.string()
        val parsedRpcError = parseSupabaseErrorDto(rawError)
        val isRpcMissing = rpcResponse.code() == 404 ||
            parsedRpcError?.code == "PGRST202" ||
            parsedRpcError?.code == "42883"

        if (!isRpcMissing) {
            throw IllegalStateException(parseErrorMessage(rpcResponse.code(), rawError))
        }

        val updated = SupabaseClient.postgrest
            .from(SupabaseSchema.Tables.ORDERS)
            .update({
                set("status", newStatus.apiValue)
            }) {
                filter {
                    eq("id", orderId)
                    eq("courier_id", courierId)
                }
                select()
            }
            .decodeSingle<DbOrder>()

        updated.toPartialDomain()
    }

    // ---- Admin Operations ----

    suspend fun loginAdmin(phone: String, password: String): Result<AuthSession> = execute {
        val cleanInput = phone.trim()
        require(cleanInput.isNotEmpty() && password.isNotEmpty()) {
            "يرجى إدخال البريد الإلكتروني أو معرف المدير وكلمة المرور"
        }
        val response = api.adminLogin(LoginRpcRequest(cleanInput, password))
        if (response.isSuccessful) {
            val session = response.unwrapOrThrow().toAuthSession(UserRole.ADMIN)
                ?: throw IllegalStateException("استجابة تسجيل دخول المدير غير مكتملة من الخادم")
            tokenProvider.setToken(session.accessToken)
            preferences.saveSession(session)
            return@execute session
        }

        val rawError = response.errorBody()?.string()
        val parsedRpcError = parseSupabaseErrorDto(rawError)
        val isRpcMissing = response.code() == 404 ||
            parsedRpcError?.code == "PGRST202" ||
            parsedRpcError?.code == "42883"
        if (!isRpcMissing) {
            throw IllegalStateException(parseErrorMessage(response.code(), rawError))
        }

        if (cleanInput.contains("@")) {
            return@execute signInWithSupabaseAuth(
                emailInput = cleanInput,
                passwordInput = password,
                expectedRole = UserRole.ADMIN
            )
        }

        throw IllegalStateException(
            "يرجى إدخال البريد الإلكتروني المسجل في Supabase Auth لتسجيل دخول المدير."
        )
    }

    suspend fun fetchAllOrders(): Result<List<Order>> = execute {
        fetchOrdersWithFallback(
            primary = { api.getOrders() },
            fallback = { api.getOrdersPlain() }
        )
    }

    suspend fun fetchAllCouriers(): Result<List<Courier>> = execute {
        api.getCouriers().unwrapOrThrow().map { it.toDomain() }
    }

    suspend fun saveCategory(
        categoryId: String?,
        name: String,
        description: String?,
        isActive: Boolean,
        sortOrder: Int
    ): Result<Category> = execute {
        val body = UpsertCategoryRequest(
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            isActive = isActive,
            sortOrder = sortOrder
        )
        val resultList = if (categoryId == null) {
            api.createCategory(body).unwrapOrThrow()
        } else {
            api.updateCategory("eq.$categoryId", body).unwrapOrThrow()
        }
        resultList.firstOrNull()?.toDomain()
            ?: throw IllegalStateException("لم يُرجع الخادم بيانات القسم")
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> = execute {
        api.deleteCategory("eq.$categoryId").unwrapUnitOrThrow()
    }

    suspend fun saveProduct(
        productId: String?,
        categoryId: String,
        name: String,
        description: String?,
        priceIqd: Long,
        stockQuantity: Int,
        imageUrl: String?,
        isActive: Boolean
    ): Result<Product> = execute {
        require(priceIqd >= 0L) { "السعر يجب أن يكون عدداً صحيحاً غير سالب" }
        require(stockQuantity >= 0) { "المخزون يجب أن يكون عدداً صحيحاً غير سالب" }
        val body = UpsertProductRequest(
            categoryId = categoryId,
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            priceIqd = priceIqd,
            stockQuantity = stockQuantity,
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() },
            isActive = isActive
        )
        val resultList = if (productId == null) {
            api.createProduct(body).unwrapOrThrow()
        } else {
            api.updateProduct("eq.$productId", body).unwrapOrThrow()
        }
        resultList.firstOrNull()?.toDomain()
            ?: throw IllegalStateException("لم يُرجع الخادم بيانات المنتج")
    }

    suspend fun updateProductPriceAndStock(
        productId: String,
        priceIqd: Long,
        stockQuantity: Int
    ): Result<Product> = execute {
        require(priceIqd >= 0L) { "السعر يجب أن يكون عدداً صحيحاً غير سالب" }
        require(stockQuantity >= 0) { "المخزون يجب أن يكون عدداً صحيحاً غير سالب" }

        val updatedList = api.patchProductPriceAndStock(
            idFilter = "eq.$productId",
            body = UpdateProductPriceStockRequest(
                priceIqd = priceIqd,
                stockQuantity = stockQuantity
            )
        ).unwrapOrThrow()

        updatedList.firstOrNull()?.toDomain()
            ?: throw IllegalStateException("لم يُرجع الخادم بيانات المنتج المحدثة")
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = execute {
        api.deleteProduct("eq.$productId").unwrapUnitOrThrow()
    }

    suspend fun saveDeliveryZone(
        zoneId: String?,
        name: String,
        feeIqd: Long,
        isActive: Boolean
    ): Result<DeliveryZone> = execute {
        require(feeIqd >= 0L) { "أجرة التوصيل يجب أن تكون عدداً صحيحاً غير سالب" }
        val body = UpsertZoneRequest(
            name = name.trim(),
            feeIqd = feeIqd,
            isActive = isActive
        )
        val resultList = if (zoneId == null) {
            api.createDeliveryZone(body).unwrapOrThrow()
        } else {
            api.updateDeliveryZone("eq.$zoneId", body).unwrapOrThrow()
        }
        resultList.firstOrNull()?.toDomain()
            ?: throw IllegalStateException("لم يُرجع الخادم بيانات منطقة التوصيل")
    }

    suspend fun createCourierAccount(
        fullName: String,
        phone: String,
        initialPassword: String
    ): Result<Courier> = execute {
        require(fullName.trim().isNotEmpty()) { "يرجى إدخال اسم المندوب" }
        require(phone.trim().isNotEmpty()) { "يرجى إدخال رقم هاتف المندوب" }
        require(initialPassword.length >= 6) { "كلمة المرور الأولية يجب أن تكون 6 أحرف أو أرقام على الأقل" }
        api.adminCreateCourier(
            AdminCreateCourierRequest(
                fullName = fullName.trim(),
                phone = phone.trim(),
                initialPassword = initialPassword
            )
        ).unwrapOrThrow().toDomain()
    }

    suspend fun assignOrderToCourier(
        orderId: String,
        courierId: String,
        currentStatus: OrderStatus
    ): Result<Order> = execute {
        require(courierId.isNotBlank()) { "يرجى اختيار المندوب" }
        val nextStatus = if (currentStatus == OrderStatus.PENDING_ASSIGNMENT) {
            OrderStatus.ASSIGNED
        } else {
            currentStatus
        }

        val updatedList = api.assignOrderCourier(
            idFilter = "eq.$orderId",
            body = AssignOrderCourierRequest(
                courierId = courierId,
                status = nextStatus.apiValue
            )
        ).unwrapOrThrow()

        updatedList.firstOrNull()?.toDomain()
            ?: throw IllegalStateException("لم يُرجع الخادم بيانات الطلب بعد الإسناد")
    }

    suspend fun retryAutoAssignOrder(orderId: String): Result<Order> = execute {
        api.adminRetryAssignOrder(RetryAssignOrderRequest(orderId)).unwrapOrThrow().toDomain()
    }

    // ---- Helpers ----

    private suspend fun applyRealtimeAuthTokenIfNeeded() {
        val jwt = tokenProvider.getToken()
            ?.takeIf { it.startsWith("eyJ") && it != SupabaseConfig.anonKey }
            ?: return
        runCatching { SupabaseClient.realtime.setAuth(jwt) }
    }

    private suspend fun verifyOrdersRealtimeReadable(): Boolean = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext false
        val resp = runCatching { api.checkOrdersReadable() }.getOrNull() ?: return@withContext false
        resp.isSuccessful
    }

    private suspend fun verifyCouriersRealtimeReadable(): Boolean = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext false
        val resp = runCatching { api.checkCouriersReadable() }.getOrNull() ?: return@withContext false
        resp.isSuccessful
    }

    private suspend fun signInWithSupabaseAuth(
        emailInput: String,
        passwordInput: String,
        expectedRole: UserRole
    ): AuthSession {
        SupabaseClient.auth.signInWith(Email) {
            email = emailInput
            password = passwordInput
        }
        val authSession = SupabaseClient.auth.currentSessionOrNull()
            ?: throw IllegalStateException("تم تسجيل الدخول ولكن لم تُرجع الجلسة من Supabase Auth")
        val accessToken = authSession.accessToken
        val userId = authSession.user?.id
            ?: throw IllegalStateException("تعذر تحديد معرف المستخدم بعد تسجيل الدخول")

        tokenProvider.setToken(accessToken)

        var resolvedFullName = authSession.user?.email ?: expectedRole.titleAr
        var resolvedPhone = ""
        val profileResp = runCatching { api.getProfileRaw(idFilter = "eq.$userId") }.getOrNull()
        if (profileResp != null && profileResp.isSuccessful) {
            val raw = profileResp.body()?.string().orEmpty().trim()
            val rowObj = when {
                raw.startsWith("[") -> runCatching { JSONArray(raw).optJSONObject(0) }.getOrNull()
                raw.startsWith("{") -> runCatching { JSONObject(raw) }.getOrNull()
                else -> null
            }
            if (rowObj != null) {
                val roleStr = rowObj.optString("role").trim().lowercase()
                if (roleStr.isNotBlank()) {
                    val expectedStr = when (expectedRole) {
                        UserRole.ADMIN -> "admin"
                        UserRole.COURIER -> "courier"
                        UserRole.CUSTOMER -> "customer"
                    }
                    if (roleStr != expectedStr) {
                        tokenProvider.setToken(null)
                        runCatching { SupabaseClient.auth.signOut() }
                        throw IllegalStateException("هذا الحساب غير مصرح له بالدخول كبوابة ${expectedRole.titleAr}")
                    }
                }
                rowObj.optString("full_name").takeIf { it.isNotBlank() }?.let { resolvedFullName = it }
                rowObj.optString("phone").takeIf { it.isNotBlank() }?.let { resolvedPhone = it }
            }
        }

        val session = AuthSession(
            role = expectedRole,
            accessToken = accessToken,
            userId = userId,
            fullName = resolvedFullName,
            phone = resolvedPhone
        )
        preferences.saveSession(session)
        return session
    }

    private suspend inline fun fetchOrdersWithFallback(
        crossinline primary: suspend () -> Response<List<OrderDto>>,
        crossinline fallback: suspend () -> Response<List<OrderDto>>
    ): List<Order> {
        val primaryResp = primary()
        if (primaryResp.isSuccessful) {
            return primaryResp.body().orEmpty().map { it.toDomain() }
        }
        val rawErr = primaryResp.errorBody()?.string()
        val parsed = parseSupabaseErrorDto(rawErr)
        if (parsed?.code == "PGRST200" || primaryResp.code() == 400) {
            val plainResp = fallback()
            return plainResp.unwrapOrThrow().map { it.toDomain() }
        }
        throw IllegalStateException(parseErrorMessage(primaryResp.code(), rawErr))
    }

    private suspend fun parseCreatedOrderResponse(
        rawBody: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        coordinates: Coordinates,
        zoneId: String,
        cartItems: List<CartItem>
    ): Order {
        val trimmed = rawBody.trim()
        val dtoAdapter = SupabaseClient.moshi.adapter(OrderDto::class.java)
        val directOrder = when {
            trimmed.startsWith("{") -> {
                val jsonObj = runCatching { JSONObject(trimmed) }.getOrNull()
                if (jsonObj != null && jsonObj.has("customer_name") && jsonObj.has("id")) {
                    runCatching { dtoAdapter.fromJson(trimmed)?.toDomain() }.getOrNull()
                } else {
                    null
                }
            }
            trimmed.startsWith("[") -> {
                val arr = runCatching { JSONArray(trimmed) }.getOrNull()
                val first = arr?.optJSONObject(0)
                if (first != null && first.has("id")) {
                    runCatching { dtoAdapter.fromJson(first.toString())?.toDomain() }.getOrNull()
                } else {
                    null
                }
            }
            else -> null
        }
        if (directOrder != null) return directOrder

        val jsonObj = when {
            trimmed.startsWith("{") -> runCatching { JSONObject(trimmed) }.getOrNull()
            trimmed.startsWith("[") -> runCatching { JSONArray(trimmed).optJSONObject(0) }.getOrNull()
            else -> null
        }

        val extractedId = when {
            jsonObj != null -> {
                jsonObj.optString("order_id").takeIf { it.isNotBlank() }
                    ?: jsonObj.optString("id").takeIf { it.isNotBlank() }
            }
            else -> trimmed.trim('"', '\'')
        }?.takeIf { it.isNotBlank() && it != "null" }

        if (!extractedId.isNullOrBlank()) {
            val fetched = runCatching { fetchOrderById(extractedId).getOrNull() }.getOrNull()
            if (fetched != null) return fetched
        }

        val fallbackId = extractedId ?: System.currentTimeMillis().toString()
        val localSubtotal = cartItems.sumOf { it.lineTotalIqd }
        val serverSubtotal = jsonObj?.optLong("subtotal_iqd", -1L)?.takeIf { it >= 0L } ?: localSubtotal
        val serverDeliveryFee = jsonObj?.optLong("delivery_fee_iqd", -1L)?.takeIf { it >= 0L } ?: 0L
        val serverTotal = jsonObj?.optLong("total_iqd", -1L)?.takeIf { it >= 0L }
            ?: (serverSubtotal + serverDeliveryFee)
        val serverOrderNumber = jsonObj?.optString("order_number")?.takeIf { it.isNotBlank() && it != "null" }
            ?: fallbackId
        val serverStatus = jsonObj?.optString("status")?.takeIf { it.isNotBlank() && it != "null" }
            ?.let { OrderStatus.fromApi(it) }
            ?: OrderStatus.PENDING_ASSIGNMENT
        val serverCourierId = jsonObj?.optString("courier_id")?.takeIf { it.isNotBlank() && it != "null" }
        val serverCourierName = jsonObj?.optString("courier_name")?.takeIf { it.isNotBlank() && it != "null" }
        val serverCourierPhone = jsonObj?.optString("courier_phone")?.takeIf { it.isNotBlank() && it != "null" }
        val serverZoneName = jsonObj?.optString("zone_name")?.takeIf { it.isNotBlank() && it != "null" }

        return Order(
            id = fallbackId,
            orderNumber = serverOrderNumber,
            customerName = customerName,
            customerPhone = customerPhone,
            deliveryAddress = deliveryAddress,
            customerLat = coordinates.latitude,
            customerLng = coordinates.longitude,
            zoneId = zoneId,
            zoneName = serverZoneName,
            deliveryFeeIqd = serverDeliveryFee,
            subtotalIqd = serverSubtotal,
            totalIqd = serverTotal,
            status = serverStatus,
            courierId = serverCourierId,
            courierName = serverCourierName,
            courierPhone = serverCourierPhone,
            items = cartItems.map {
                OrderItem(
                    productId = it.product.id,
                    productName = it.product.name,
                    quantity = it.quantity,
                    unitPriceIqd = it.product.priceIqd,
                    lineTotalIqd = it.lineTotalIqd
                )
            }
        )
    }

    private fun parseUpdatedOrderResponse(rawBody: String, fallbackOrderId: String): Order? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "true" || trimmed == "false") {
            return null
        }
        val dtoAdapter = SupabaseClient.moshi.adapter(OrderDto::class.java)
        return when {
            trimmed.startsWith("{") -> runCatching { dtoAdapter.fromJson(trimmed)?.toDomain() }.getOrNull()
            trimmed.startsWith("[") -> {
                val first = runCatching { JSONArray(trimmed).optJSONObject(0) }.getOrNull()
                first?.let { runCatching { dtoAdapter.fromJson(it.toString())?.toDomain() }.getOrNull() }
            }
            else -> null
        }
    }

    private suspend inline fun <T> execute(crossinline block: suspend () -> T): Result<T> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(
                IllegalStateException(
                    SupabaseConfig.configurationIssueMessage.ifBlank {
                        "لم يتم ضبط مفاتيح الاتصال بـ Supabase بعد. أضف SUPABASE_URL و SUPABASE_ANON_KEY في لوحة الأسرار (Secrets)."
                    }
                )
            )
        }
        return try {
            Result.success(block())
        } catch (e: RestException) {
            Result.failure(IllegalStateException(parseErrorMessage(e.statusCode, e.description)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun <T> Response<T>.unwrapOrThrow(): T {
        if (isSuccessful) {
            return body() ?: throw IllegalStateException("استجابة فارغة من خادم Supabase")
        }
        throw IllegalStateException(parseErrorMessage(code(), errorBody()?.string()))
    }

    private fun Response<Unit>.unwrapUnitOrThrow() {
        if (isSuccessful) return
        throw IllegalStateException(parseErrorMessage(code(), errorBody()?.string()))
    }

    private fun parseSupabaseErrorDto(rawBody: String?): SupabaseErrorDto? {
        return runCatching {
            if (rawBody.isNullOrBlank()) null
            else SupabaseClient.moshi.adapter(SupabaseErrorDto::class.java).fromJson(rawBody)
        }.getOrNull()
    }

    private fun parseErrorMessage(httpCode: Int, rawBody: String?): String {
        val parsed = parseSupabaseErrorDto(rawBody)

        val serverMsg = parsed?.message?.takeIf { it.isNotBlank() }
        return when {
            parsed?.code == "42501" ->
                "صلاحيات الوصول مقيدة في Supabase (42501): يتطلب منح صلاحية القراءة/التنفيذ أو تسجيل الدخول بحساب مصرح له (${serverMsg ?: "permission denied"})"
            httpCode == 401 || httpCode == 403 ->
                serverMsg ?: "غير مصرح بالوصول أو انتهت الجلسة، يرجى التحقق من تسجيل الدخول وصلاحيات RLS"
            parsed?.code == "PGRST202" || parsed?.code == "42883" ->
                "الدالة المطلوبة غير موجودة في قاعدة بيانات Supabase (${serverMsg ?: parsed.code})"
            parsed?.code == "PGRST205" || parsed?.code == "42P01" ->
                "الجدول المطلوب غير موجود في قاعدة بيانات Supabase (${serverMsg ?: parsed.code})"
            !serverMsg.isNullOrBlank() -> serverMsg
            else -> "حدث خطأ في الاتصال بالخادم (رمز $httpCode)"
        }
    }

    private fun verifyCourierPassword(
        inputPassword: String,
        storedPlainPassword: String?,
        storedPasswordHash: String?
    ): Boolean {
        if (!storedPlainPassword.isNullOrEmpty()) {
            return MessageDigest.isEqual(
                inputPassword.toByteArray(Charsets.UTF_8),
                storedPlainPassword.toByteArray(Charsets.UTF_8)
            )
        }
        if (!storedPasswordHash.isNullOrBlank()) {
            val trimmedHash = storedPasswordHash.trim()
            if (trimmedHash.startsWith("$2")) {
                throw IllegalStateException(
                    "كلمة المرور مشفرة بصيغة خادمية تتطلب تفعيل دالة courier_login في Supabase"
                )
            }
            val sha256Hex = sha256Hex(inputPassword)
            return MessageDigest.isEqual(
                sha256Hex.lowercase().toByteArray(Charsets.UTF_8),
                trimmedHash.lowercase().toByteArray(Charsets.UTF_8)
            )
        }
        throw IllegalStateException(
            "تعذر التحقق من كلمة المرور من جدول المندوبين؛ تأكد من تفعيل دالة courier_login أو صلاحية الحقل في Supabase"
        )
    }

    private fun sha256Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun DbOrder.toPartialDomain(): Order = Order(
        id = id,
        orderNumber = orderNumber,
        customerName = customerName,
        customerPhone = customerPhone,
        deliveryAddress = deliveryAddress,
        customerLat = customerLat,
        customerLng = customerLng,
        zoneId = zoneId,
        deliveryFeeIqd = deliveryFeeIqd,
        subtotalIqd = subtotalIqd,
        totalIqd = totalIqd,
        paymentMethod = paymentMethod,
        status = OrderStatus.fromApi(status),
        courierId = courierId,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
