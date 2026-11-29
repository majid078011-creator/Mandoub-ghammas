package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.StoreRepository
import com.example.domain.model.AuthSession
import com.example.domain.model.Category
import com.example.domain.model.Courier
import com.example.domain.model.DeliveryZone
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.Product
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

enum class AdminSection(val titleAr: String) {
    ORDERS("الطلبات"),
    ANALYTICS("الإحصائيات"),
    PRODUCTS("المنتجات"),
    CATEGORIES("الأقسام"),
    ZONES("مناطق التوصيل"),
    COURIERS("المندوبون")
}

data class DailyOrderMetric(
    val dateKey: String,
    val displayLabel: String,
    val orderCount: Int,
    val totalSalesIqd: Long,
    val deliveredSalesIqd: Long
)

data class WeeklySalesMetric(
    val weekKey: String,
    val displayLabel: String,
    val rangeLabel: String,
    val orderCount: Int,
    val totalSalesIqd: Long,
    val deliveredSalesIqd: Long
)

data class SalesStatusMetric(
    val status: OrderStatus,
    val count: Int,
    val totalIqd: Long
)

data class AdminAnalyticsSummary(
    val dailyMetrics: List<DailyOrderMetric> = emptyList(),
    val weeklyMetrics: List<WeeklySalesMetric> = emptyList(),
    val statusBreakdown: List<SalesStatusMetric> = emptyList(),
    val todaySalesIqd: Long = 0L,
    val thisWeekSalesIqd: Long = 0L,
    val weeklyGrowthPercent: Int? = null,
    val totalCompletedSalesIqd: Long = 0L,
    val totalActiveSalesIqd: Long = 0L,
    val totalCancelledSalesIqd: Long = 0L,
    val averageOrderValueIqd: Long = 0L,
    val completionRatePercent: Int = 0
)

data class AdminUiState(
    val isSupabaseConfigured: Boolean = true,
    val session: AuthSession? = null,
    val phoneInput: String = "",
    val passwordInput: String = "",
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val selectedSection: AdminSection = AdminSection.ORDERS,
    val orderStatusFilter: OrderStatus? = null,
    val orderSearchQuery: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val categories: List<Category> = emptyList(),
    val products: List<Product> = emptyList(),
    val zones: List<DeliveryZone> = emptyList(),
    val orders: List<Order> = emptyList(),
    val couriers: List<Courier> = emptyList(),
    val errorMessage: String? = null,
    val bannerMessage: String? = null
) {
    val filteredOrders: List<Order>
        get() {
            val query = orderSearchQuery.trim()
            return orders.filter { order ->
                val matchesStatus = orderStatusFilter == null || order.status == orderStatusFilter
                val matchesQuery = query.isEmpty() ||
                    order.customerName.contains(query, ignoreCase = true) ||
                    order.customerPhone.contains(query, ignoreCase = true) ||
                    (order.orderNumber?.contains(query, ignoreCase = true) == true) ||
                    (order.courierName?.contains(query, ignoreCase = true) == true) ||
                    order.id.contains(query, ignoreCase = true)
                matchesStatus && matchesQuery
            }
        }

    val analyticsSummary: AdminAnalyticsSummary
        get() = computeAnalytics(orders)

    private fun computeAnalytics(allOrders: List<Order>): AdminAnalyticsSummary {
        if (allOrders.isEmpty()) return AdminAnalyticsSummary()

        val labelFormatter = DateTimeFormatter.ofPattern("MM/dd")
        val parsedOrders = allOrders.mapNotNull { order ->
            parseOrderDate(order.createdAt)?.let { date -> date to order }
        }

        val dailyMetrics = if (parsedOrders.isNotEmpty()) {
            val today = LocalDate.now()
            val latestDate = parsedOrders.maxOf { it.first }
            val endDate = if (latestDate.isAfter(today)) latestDate else today
            val startDate = endDate.minusDays(6)
            val grouped = parsedOrders.groupBy { it.first }

            (0L..6L).map { offset ->
                val day = startDate.plusDays(offset)
                val dayOrders = grouped[day].orEmpty().map { it.second }
                val nonCancelled = dayOrders.filter { it.status != OrderStatus.CANCELLED }
                val delivered = dayOrders.filter { it.status == OrderStatus.DELIVERED }
                DailyOrderMetric(
                    dateKey = day.toString(),
                    displayLabel = day.format(labelFormatter),
                    orderCount = nonCancelled.size,
                    totalSalesIqd = nonCancelled.sumOf { it.totalIqd },
                    deliveredSalesIqd = delivered.sumOf { it.totalIqd }
                )
            }
        } else {
            emptyList()
        }

        val weeklyMetrics = if (parsedOrders.isNotEmpty()) {
            val today = LocalDate.now()
            val latestDate = parsedOrders.maxOf { it.first }
            val referenceDate = if (latestDate.isAfter(today)) latestDate else today
            // Iraqi business week starts on Saturday
            val currentWeekStart = referenceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
            val groupedByWeekStart = parsedOrders.groupBy { (date, _) ->
                date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
            }

            (3L downTo 0L).map { weeksAgo ->
                val weekStart = currentWeekStart.minusWeeks(weeksAgo)
                val weekEnd = weekStart.plusDays(6)
                val weekOrders = groupedByWeekStart[weekStart].orEmpty().map { it.second }
                val nonCancelled = weekOrders.filter { it.status != OrderStatus.CANCELLED }
                val delivered = weekOrders.filter { it.status == OrderStatus.DELIVERED }
                val shortLabel = when (weeksAgo) {
                    0L -> "الحالي"
                    1L -> "السابق"
                    else -> weekStart.format(labelFormatter)
                }
                WeeklySalesMetric(
                    weekKey = weekStart.toString(),
                    displayLabel = shortLabel,
                    rangeLabel = "${weekStart.format(labelFormatter)} - ${weekEnd.format(labelFormatter)}",
                    orderCount = nonCancelled.size,
                    totalSalesIqd = nonCancelled.sumOf { it.totalIqd },
                    deliveredSalesIqd = delivered.sumOf { it.totalIqd }
                )
            }
        } else {
            emptyList()
        }

        val todaySalesIqd = dailyMetrics.lastOrNull()?.totalSalesIqd ?: 0L
        val thisWeekSalesIqd = weeklyMetrics.lastOrNull()?.totalSalesIqd ?: 0L
        val prevWeekSalesIqd = weeklyMetrics.getOrNull(weeklyMetrics.size - 2)?.totalSalesIqd ?: 0L
        val weeklyGrowthPercent = if (prevWeekSalesIqd > 0L) {
            (((thisWeekSalesIqd - prevWeekSalesIqd) * 100.0) / prevWeekSalesIqd).toInt()
        } else {
            null
        }

        val statusBreakdown = OrderStatus.entries.map { status ->
            val matching = allOrders.filter { it.status == status }
            SalesStatusMetric(
                status = status,
                count = matching.size,
                totalIqd = matching.sumOf { it.totalIqd }
            )
        }

        val deliveredOrders = allOrders.filter { it.status == OrderStatus.DELIVERED }
        val cancelledOrders = allOrders.filter { it.status == OrderStatus.CANCELLED }
        val activeOrders = allOrders.filter {
            it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED
        }
        val nonCancelledOrders = allOrders.filter { it.status != OrderStatus.CANCELLED }
        val avgOrderValue = if (nonCancelledOrders.isNotEmpty()) {
            nonCancelledOrders.sumOf { it.totalIqd } / nonCancelledOrders.size.toLong()
        } else 0L
        val completionRate = if (nonCancelledOrders.isNotEmpty()) {
            ((deliveredOrders.size * 100.0) / nonCancelledOrders.size).toInt()
        } else 0

        return AdminAnalyticsSummary(
            dailyMetrics = dailyMetrics,
            weeklyMetrics = weeklyMetrics,
            statusBreakdown = statusBreakdown,
            todaySalesIqd = todaySalesIqd,
            thisWeekSalesIqd = thisWeekSalesIqd,
            weeklyGrowthPercent = weeklyGrowthPercent,
            totalCompletedSalesIqd = deliveredOrders.sumOf { it.totalIqd },
            totalActiveSalesIqd = activeOrders.sumOf { it.totalIqd },
            totalCancelledSalesIqd = cancelledOrders.sumOf { it.totalIqd },
            averageOrderValueIqd = avgOrderValue,
            completionRatePercent = completionRate
        )
    }

    private fun parseOrderDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return runCatching { OffsetDateTime.parse(trimmed).toLocalDate() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(trimmed).toLocalDate() }.getOrNull()
            ?: runCatching { LocalDate.parse(trimmed.take(10)) }.getOrNull()
    }
}

class AdminViewModel(
    private val repository: StoreRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminUiState(isSupabaseConfigured = repository.isSupabaseConfigured())
    )
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sessionFlow.collect { session ->
                if (session?.role == UserRole.ADMIN) {
                    repository.applySessionToken(session)
                    _uiState.update { it.copy(session = session, loginError = null) }
                    refreshAll()
                } else if (_uiState.value.session != null) {
                    _uiState.update {
                        AdminUiState(isSupabaseConfigured = repository.isSupabaseConfigured())
                    }
                }
            }
        }
    }

    fun updatePhoneInput(value: String) {
        _uiState.update { it.copy(phoneInput = value, loginError = null) }
    }

    fun updatePasswordInput(value: String) {
        _uiState.update { it.copy(passwordInput = value, loginError = null) }
    }

    fun selectSection(section: AdminSection) {
        _uiState.update { it.copy(selectedSection = section) }
    }

    fun selectOrderFilter(status: OrderStatus?) {
        _uiState.update { it.copy(orderStatusFilter = status) }
    }

    fun updateOrderSearchQuery(query: String) {
        _uiState.update { it.copy(orderSearchQuery = query) }
    }

    fun login() {
        val state = _uiState.value
        if (state.phoneInput.isBlank() || state.passwordInput.isBlank()) {
            _uiState.update { it.copy(loginError = "يرجى إدخال معرف المدير وكلمة المرور") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            repository.loginAdmin(state.phoneInput, state.passwordInput).fold(
                onSuccess = { session ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            session = session,
                            passwordInput = "",
                            loginError = null
                        )
                    }
                    refreshAll()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = err.message ?: "تعذر تسجيل دخول المدير"
                        )
                    }
                }
            )
        }
    }

    fun refreshAll() {
        if (_uiState.value.session?.role != UserRole.ADMIN) return
        _uiState.update { it.copy(isSupabaseConfigured = repository.isSupabaseConfigured()) }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val catRes = repository.fetchCategories(activeOnly = false)
            val prodRes = repository.fetchProducts(activeOnly = false)
            val zoneRes = repository.fetchDeliveryZones(activeOnly = false)
            val orderRes = repository.fetchAllOrders()
            val courierRes = repository.fetchAllCouriers()

            val firstErr = catRes.exceptionOrNull()?.message
                ?: prodRes.exceptionOrNull()?.message
                ?: zoneRes.exceptionOrNull()?.message
                ?: orderRes.exceptionOrNull()?.message
                ?: courierRes.exceptionOrNull()?.message

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    categories = catRes.getOrDefault(state.categories),
                    products = prodRes.getOrDefault(state.products),
                    zones = zoneRes.getOrDefault(state.zones),
                    orders = orderRes.getOrDefault(state.orders),
                    couriers = courierRes.getOrDefault(state.couriers),
                    errorMessage = firstErr
                )
            }
        }
    }

    fun saveCategory(
        id: String?,
        name: String,
        description: String?,
        isActive: Boolean,
        sortOrderText: String,
        onDone: () -> Unit
    ) {
        if (name.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "يرجى إدخال اسم القسم") }
            return
        }
        val sortOrder = sortOrderText.trim().toIntOrNull() ?: 0
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.saveCategory(id, name, description, isActive, sortOrder).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, bannerMessage = "تم حفظ القسم بنجاح")
                    }
                    refreshAll()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.deleteCategory(categoryId).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, bannerMessage = "تم حذف القسم") }
                    refreshAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun saveProduct(
        id: String?,
        categoryId: String,
        name: String,
        description: String?,
        priceIqdText: String,
        stockText: String,
        imageUrl: String?,
        isActive: Boolean,
        onDone: () -> Unit
    ) {
        val price = IqdFormatter.parsePositiveIntOrNull(priceIqdText)
        val stock = stockText.trim().toIntOrNull()
        val validationError = when {
            name.trim().isEmpty() -> "يرجى إدخال اسم المنتج"
            categoryId.isBlank() -> "يرجى اختيار القسم"
            price == null -> "السعر بالدينار العراقي يجب أن يكون عدداً صحيحاً بدون كسور"
            stock == null || stock < 0 -> "المخزون يجب أن يكون عدداً صحيحاً غير سالب"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.saveProduct(
                productId = id,
                categoryId = categoryId,
                name = name,
                description = description,
                priceIqd = price!!,
                stockQuantity = stock!!,
                imageUrl = imageUrl,
                isActive = isActive
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, bannerMessage = "تم حفظ المنتج بنجاح")
                    }
                    refreshAll()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun updateProductPriceAndStock(
        productId: String,
        priceIqdText: String,
        stockText: String,
        onDone: () -> Unit
    ) {
        val price = IqdFormatter.parsePositiveIntOrNull(priceIqdText)
        val stock = stockText.trim().toIntOrNull()
        val validationError = when {
            price == null -> "السعر بالدينار العراقي يجب أن يكون عدداً صحيحاً بدون كسور"
            stock == null || stock < 0 -> "المخزون يجب أن يكون عدداً صحيحاً غير سالب"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.updateProductPriceAndStock(
                productId = productId,
                priceIqd = price!!,
                stockQuantity = stock!!
            ).fold(
                onSuccess = { updated ->
                    _uiState.update { state ->
                        state.copy(
                            isSaving = false,
                            products = state.products.map { if (it.id == updated.id) updated else it },
                            bannerMessage = "تم تحديث السعر والمخزون لـ «${updated.name}»"
                        )
                    }
                    refreshAll()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.deleteProduct(productId).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, bannerMessage = "تم حذف المنتج") }
                    refreshAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun saveDeliveryZone(
        id: String?,
        name: String,
        feeIqdText: String,
        isActive: Boolean,
        onDone: () -> Unit
    ) {
        val fee = IqdFormatter.parsePositiveIntOrNull(feeIqdText)
        val validationError = when {
            name.trim().isEmpty() -> "يرجى إدخال اسم منطقة التوصيل"
            fee == null -> "أجرة التوصيل بالدينار العراقي يجب أن تكون عدداً صحيحاً بدون كسور"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.saveDeliveryZone(id, name, fee!!, isActive).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, bannerMessage = "تم حفظ منطقة التوصيل بنجاح")
                    }
                    refreshAll()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun createCourierAccount(
        fullName: String,
        phone: String,
        initialPassword: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.createCourierAccount(fullName, phone, initialPassword).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, bannerMessage = "تم إنشاء حساب المندوب بنجاح")
                    }
                    refreshAll()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun assignOrderManually(
        order: Order,
        courierId: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.assignOrderToCourier(
                orderId = order.id,
                courierId = courierId,
                currentStatus = order.status
            ).fold(
                onSuccess = {
                    val courierName = _uiState.value.couriers.firstOrNull { it.id == courierId }?.fullName
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            bannerMessage = if (!courierName.isNullOrBlank()) {
                                "تم إسناد الطلب إلى المندوب $courierName"
                            } else {
                                "تم إسناد الطلب للمندوب بنجاح"
                            }
                        )
                    }
                    refreshAll()
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun retryAutoAssign(orderId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            repository.retryAutoAssignOrder(orderId).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            bannerMessage = "حالة الطلب الآن: ${updated.status.labelAr}"
                        )
                    }
                    refreshAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                AdminUiState(isSupabaseConfigured = repository.isSupabaseConfigured())
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    class Factory(
        private val repository: StoreRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminViewModel(repository) as T
        }
    }
}
