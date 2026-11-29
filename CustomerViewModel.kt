package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.location.LocationHelper
import com.example.data.notifications.OrderNotificationHelper
import com.example.data.remote.OsmMapService
import com.example.data.remote.OsmPlaceResult
import com.example.data.remote.OsmRouteResult
import com.example.data.remote.SupabaseConfig
import com.example.data.repository.CustomerRealtimeEvent
import com.example.data.repository.StoreRepository
import com.example.domain.model.CartItem
import com.example.domain.model.Category
import com.example.domain.model.Coordinates
import com.example.domain.model.DeliveryZone
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.Product
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerUiState(
    val isSupabaseConfigured: Boolean = true,
    val isLoadingCatalog: Boolean = false,
    val hasCompletedInitialLoad: Boolean = false,
    val isOfflineCachedMode: Boolean = false,
    val lastCachedAtMillis: Long? = null,
    val catalogError: String? = null,
    val categories: List<Category> = emptyList(),
    val products: List<Product> = emptyList(),
    val deliveryZones: List<DeliveryZone> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val cartItems: List<CartItem> = emptyList(),
    val isCheckoutSheetOpen: Boolean = false,
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val selectedZoneId: String? = null,
    val capturedCoordinates: Coordinates? = null,
    val isCapturingLocation: Boolean = false,
    val locationError: String? = null,
    val isSubmittingOrder: Boolean = false,
    val checkoutError: String? = null,
    val orders: List<Order> = emptyList(),
    val isLoadingOrders: Boolean = false,
    val ordersError: String? = null,
    val phoneLookupQuery: String = "",
    val selectedOrderForDetails: Order? = null,
    val shouldOpenOrdersTab: Boolean = false,
    val isOrdersRealtimeConnected: Boolean = false,
    val ordersRealtimeStatusText: String = "",
    val hasNotificationPermission: Boolean = true,
    val mapSearchQuery: String = "",
    val mapSearchResults: List<OsmPlaceResult> = emptyList(),
    val isSearchingAddress: Boolean = false,
    val mapSearchError: String? = null,
    val detectedAddressSuggestion: String? = null,
    val trackedOrderCourierCoords: Coordinates? = null,
    val trackedOrderRoute: OsmRouteResult? = null,
    val productRatingSummaries: Map<String, ProductRatingSummary> = emptyMap(),
    val selectedProductReviews: List<ProductReview> = emptyList(),
    val isLoadingProductReviews: Boolean = false,
    val productReviewsError: String? = null,
    val reviewRatingInput: Int = 5,
    val reviewCustomerNameInput: String = "",
    val reviewCommentInput: String = "",
    val isSubmittingReview: Boolean = false,
    val reviewSubmitError: String? = null,
    val bannerMessage: String? = null
) {
    val cartCount: Int
        get() = cartItems.sumOf { it.quantity }

    val cartSubtotalIqd: Long
        get() = cartItems.sumOf { it.lineTotalIqd }

    val selectedZone: DeliveryZone?
        get() = deliveryZones.firstOrNull { it.id == selectedZoneId }

    val checkoutTotalIqd: Long
        get() = cartSubtotalIqd + (selectedZone?.feeIqd ?: 0L)

    val filteredProducts: List<Product>
        get() {
            val normalizedQuery = normalizeArabicForSearch(searchQuery)
            return products.filter { product ->
                val matchesCategory = selectedCategoryId == null || product.categoryId == selectedCategoryId
                val matchesSearch = normalizedQuery.isEmpty() ||
                    normalizeArabicForSearch(product.name).contains(normalizedQuery, ignoreCase = true)
                matchesCategory && matchesSearch
            }
        }
}

private fun normalizeArabicForSearch(input: String): String {
    if (input.isBlank()) return ""
    val sb = StringBuilder(input.length)
    for (ch in input.trim()) {
        when (ch) {
            'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
            'ة' -> sb.append('ه')
            'ى' -> sb.append('ي')
            'ؤ' -> sb.append('و')
            'ئ' -> sb.append('ي')
            // Skip Arabic diacritics (tashkeel) and tatweel
            in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

class CustomerViewModel(
    private val repository: StoreRepository,
    private val locationHelper: LocationHelper,
    private val notificationHelper: OrderNotificationHelper,
    private val osmMapService: OsmMapService
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CustomerUiState(
            isSupabaseConfigured = repository.isSupabaseConfigured(),
            hasNotificationPermission = notificationHelper.hasNotificationPermission()
        )
    )
    val uiState: StateFlow<CustomerUiState> = _uiState.asStateFlow()

    private val knownOrderStatuses = mutableMapOf<String, OrderStatus>()
    private var statusesLoaded = false
    private var realtimeJob: Job? = null

    init {
        viewModelScope.launch {
            loadCachedCatalogIntoState()
            ensureKnownStatusesLoaded()
            refreshAll()
        }
    }

    private suspend fun loadCachedCatalogIntoState() {
        val cached = repository.loadCachedCatalog() ?: return
        if (!cached.hasCatalogContent && cached.deliveryZones.isEmpty()) return
        _uiState.update { state ->
            val categories = if (state.categories.isEmpty()) cached.categories else state.categories
            val products = if (state.products.isEmpty()) cached.products else state.products
            val zones = if (state.deliveryZones.isEmpty()) cached.deliveryZones else state.deliveryZones
            state.copy(
                categories = categories,
                products = products,
                deliveryZones = zones,
                selectedZoneId = state.selectedZoneId ?: zones.firstOrNull()?.id,
                lastCachedAtMillis = cached.cachedAtEpochMillis.takeIf { it > 0L }
            )
        }
    }

    fun refreshAll() {
        refreshCatalog()
        refreshSavedOrders()
        startOrdersRealtimeIfNeeded()
    }

    fun refreshCatalog() {
        val configured = repository.isSupabaseConfigured()
        _uiState.update { it.copy(isSupabaseConfigured = configured) }
        if (!configured) {
            viewModelScope.launch {
                loadCachedCatalogIntoState()
                _uiState.update { state ->
                    val hasCached = state.products.isNotEmpty() || state.categories.isNotEmpty()
                    state.copy(
                        isLoadingCatalog = false,
                        hasCompletedInitialLoad = true,
                        isOfflineCachedMode = hasCached,
                        catalogError = SupabaseConfig.configurationIssueMessage.ifBlank {
                            "يرجى ضبط SUPABASE_URL و SUPABASE_ANON_KEY في لوحة الأسرار لعرض المنتجات والأقسام."
                        }
                    )
                }
            }
            return
        }

        viewModelScope.launch {
            loadCachedCatalogIntoState()
            _uiState.update { it.copy(isLoadingCatalog = true, catalogError = null) }

            val (catResult, prodResult, zoneResult) = coroutineScope {
                val catDeferred = async { repository.fetchCategories(activeOnly = true) }
                val prodDeferred = async { repository.fetchProducts(activeOnly = true) }
                val zoneDeferred = async { repository.fetchDeliveryZones(activeOnly = true) }
                Triple(catDeferred.await(), prodDeferred.await(), zoneDeferred.await())
            }

            val firstError = catResult.exceptionOrNull()?.message
                ?: prodResult.exceptionOrNull()?.message
                ?: zoneResult.exceptionOrNull()?.message

            val diskFallback = if (firstError != null) repository.loadCachedCatalog() else null

            _uiState.update { state ->
                val resolvedCategories = catResult.getOrNull()
                    ?: state.categories.ifEmpty { diskFallback?.categories.orEmpty() }
                val resolvedProducts = prodResult.getOrNull()
                    ?: state.products.ifEmpty { diskFallback?.products.orEmpty() }
                val resolvedZones = zoneResult.getOrNull()
                    ?: state.deliveryZones.ifEmpty { diskFallback?.deliveryZones.orEmpty() }

                val hasCachedCatalog = resolvedCategories.isNotEmpty() || resolvedProducts.isNotEmpty()
                val offlineFallbackActive = firstError != null && hasCachedCatalog
                val updatedSelectedCategoryId = if (
                    catResult.isSuccess &&
                    state.selectedCategoryId != null &&
                    resolvedCategories.none { it.id == state.selectedCategoryId }
                ) {
                    null
                } else {
                    state.selectedCategoryId
                }

                state.copy(
                    isLoadingCatalog = false,
                    hasCompletedInitialLoad = true,
                    isOfflineCachedMode = offlineFallbackActive,
                    lastCachedAtMillis = if (firstError == null) {
                        System.currentTimeMillis()
                    } else {
                        state.lastCachedAtMillis ?: diskFallback?.cachedAtEpochMillis?.takeIf { it > 0L }
                    },
                    catalogError = if (offlineFallbackActive) null else firstError,
                    categories = resolvedCategories,
                    products = resolvedProducts,
                    deliveryZones = resolvedZones,
                    selectedCategoryId = updatedSelectedCategoryId,
                    selectedZoneId = state.selectedZoneId ?: resolvedZones.firstOrNull()?.id
                )
            }

            if (firstError == null) {
                loadAllReviewSummariesSilently()
            }
        }
    }

    private fun loadAllReviewSummariesSilently() {
        viewModelScope.launch {
            repository.fetchAllReviews().onSuccess { allReviews ->
                val summaries = allReviews
                    .groupBy { it.productId }
                    .mapValues { (_, list) ->
                        ProductRatingSummary(
                            averageRating = list.map { it.rating }.average(),
                            reviewCount = list.size
                        )
                    }
                _uiState.update { it.copy(productRatingSummaries = summaries) }
            }
        }
    }

    fun openProductReviews(productId: String) {
        _uiState.update {
            it.copy(
                selectedProductReviews = emptyList(),
                isLoadingProductReviews = repository.isSupabaseConfigured(),
                productReviewsError = null,
                reviewSubmitError = null,
                reviewRatingInput = 5,
                reviewCommentInput = ""
            )
        }
        if (!repository.isSupabaseConfigured()) return
        viewModelScope.launch {
            repository.fetchProductReviews(productId).fold(
                onSuccess = { reviews ->
                    _uiState.update { state ->
                        val updatedMap = state.productRatingSummaries.toMutableMap()
                        if (reviews.isNotEmpty()) {
                            updatedMap[productId] = ProductRatingSummary(
                                averageRating = reviews.map { it.rating }.average(),
                                reviewCount = reviews.size
                            )
                        }
                        state.copy(
                            selectedProductReviews = reviews,
                            isLoadingProductReviews = false,
                            productReviewsError = null,
                            productRatingSummaries = updatedMap
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingProductReviews = false,
                            productReviewsError = err.message ?: "تعذر تحميل التقييمات"
                        )
                    }
                }
            )
        }
    }

    fun updateReviewRating(rating: Int) {
        _uiState.update { it.copy(reviewRatingInput = rating.coerceIn(1, 5), reviewSubmitError = null) }
    }

    fun updateReviewCustomerName(name: String) {
        _uiState.update { it.copy(reviewCustomerNameInput = name, reviewSubmitError = null) }
    }

    fun updateReviewComment(comment: String) {
        _uiState.update { it.copy(reviewCommentInput = comment, reviewSubmitError = null) }
    }

    fun submitProductReview(productId: String) {
        val state = _uiState.value
        if (!repository.isSupabaseConfigured()) {
            _uiState.update { it.copy(reviewSubmitError = "يرجى إكمال إعداد الاتصال بـ Supabase أولاً") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingReview = true, reviewSubmitError = null) }
            val fallbackName = state.reviewCustomerNameInput.ifBlank { state.customerName }
            repository.submitProductReview(
                productId = productId,
                customerName = fallbackName,
                rating = state.reviewRatingInput,
                comment = state.reviewCommentInput
            ).fold(
                onSuccess = { created ->
                    _uiState.update { current ->
                        val updatedList = listOf(created) + current.selectedProductReviews
                        val updatedMap = current.productRatingSummaries.toMutableMap()
                        updatedMap[productId] = ProductRatingSummary(
                            averageRating = updatedList.map { it.rating }.average(),
                            reviewCount = updatedList.size
                        )
                        current.copy(
                            isSubmittingReview = false,
                            selectedProductReviews = updatedList,
                            productRatingSummaries = updatedMap,
                            reviewCommentInput = "",
                            reviewRatingInput = 5,
                            reviewSubmitError = null,
                            bannerMessage = "شكراً لك! تم إضافة تقييمك بنجاح"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmittingReview = false,
                            reviewSubmitError = err.message ?: "تعذر إرسال التقييم"
                        )
                    }
                }
            )
        }
    }

    fun selectCategory(categoryId: String?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun addToCart(product: Product) {
        if (product.stockQuantity <= 0) {
            _uiState.update { it.copy(bannerMessage = "عذراً، هذا المنتج غير متوفر حالياً في المخزون") }
            return
        }
        _uiState.update { state ->
            val existing = state.cartItems.firstOrNull { it.product.id == product.id }
            val updated = if (existing == null) {
                state.cartItems + CartItem(product = product, quantity = 1)
            } else {
                if (existing.quantity >= product.stockQuantity) {
                    return@update state.copy(
                        bannerMessage = "تم الوصول إلى الحد الأقصى المتاح في المخزون (${product.stockQuantity})"
                    )
                }
                state.cartItems.map { item ->
                    if (item.product.id == product.id) item.copy(quantity = item.quantity + 1) else item
                }
            }
            state.copy(cartItems = updated, bannerMessage = "تمت إضافة «${product.name}» إلى السلة")
        }
    }

    fun incrementCartItem(productId: String) {
        _uiState.update { state ->
            val target = state.cartItems.firstOrNull { it.product.id == productId } ?: return@update state
            if (target.quantity >= target.product.stockQuantity) {
                return@update state.copy(
                    bannerMessage = "الكمية المطلوبة تجاوزت المخزون المتاح (${target.product.stockQuantity})"
                )
            }
            state.copy(
                cartItems = state.cartItems.map { item ->
                    if (item.product.id == productId) item.copy(quantity = item.quantity + 1) else item
                }
            )
        }
    }

    fun decrementCartItem(productId: String) {
        _uiState.update { state ->
            val updated = state.cartItems.mapNotNull { item ->
                if (item.product.id == productId) {
                    if (item.quantity <= 1) null else item.copy(quantity = item.quantity - 1)
                } else {
                    item
                }
            }
            state.copy(cartItems = updated)
        }
    }

    fun removeCartItem(productId: String) {
        _uiState.update { state ->
            val removed = state.cartItems.firstOrNull { it.product.id == productId }
            state.copy(
                cartItems = state.cartItems.filterNot { it.product.id == productId },
                bannerMessage = removed?.let { "تم حذف «${it.product.name}» من السلة" }
            )
        }
    }

    fun clearCart() {
        _uiState.update { it.copy(cartItems = emptyList()) }
    }

    fun setCheckoutSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isCheckoutSheetOpen = open, checkoutError = null) }
    }

    fun updateCustomerName(value: String) {
        _uiState.update { it.copy(customerName = value, checkoutError = null) }
    }

    fun updateCustomerPhone(value: String) {
        _uiState.update { it.copy(customerPhone = value, checkoutError = null) }
    }

    fun updateDeliveryAddress(value: String) {
        _uiState.update { it.copy(deliveryAddress = value, checkoutError = null) }
    }

    fun selectDeliveryZone(zoneId: String) {
        _uiState.update { it.copy(selectedZoneId = zoneId, checkoutError = null) }
    }

    fun updateMapSearchQuery(query: String) {
        _uiState.update { it.copy(mapSearchQuery = query, mapSearchError = null) }
    }

    fun searchDeliveryAddressOnMap() {
        val query = _uiState.value.mapSearchQuery.trim()
        if (query.length < 2) {
            _uiState.update { it.copy(mapSearchResults = emptyList(), mapSearchError = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingAddress = true, mapSearchError = null) }
            osmMapService.searchAddress(query).fold(
                onSuccess = { results ->
                    _uiState.update {
                        it.copy(
                            isSearchingAddress = false,
                            mapSearchResults = results,
                            mapSearchError = if (results.isEmpty()) "لم يتم العثور على نتائج مطابقة في OpenStreetMap" else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingAddress = false,
                            mapSearchError = err.message ?: "تعذر البحث عن العنوان"
                        )
                    }
                }
            )
        }
    }

    fun selectOsmPlace(place: OsmPlaceResult) {
        _uiState.update { state ->
            state.copy(
                capturedCoordinates = place.coordinates,
                detectedAddressSuggestion = place.displayName,
                deliveryAddress = state.deliveryAddress.ifBlank { place.displayName },
                mapSearchResults = emptyList(),
                mapSearchError = null,
                locationError = null,
                checkoutError = null
            )
        }
    }

    fun applyAddressSuggestion() {
        val suggestion = _uiState.value.detectedAddressSuggestion ?: return
        _uiState.update { it.copy(deliveryAddress = suggestion, checkoutError = null) }
    }

    fun updateSelectedCoordinates(coordinates: Coordinates) {
        _uiState.update {
            it.copy(
                capturedCoordinates = coordinates,
                locationError = null,
                checkoutError = null
            )
        }
        reverseGeocodeIntoSuggestion(coordinates)
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                isCapturingLocation = false,
                locationError = "يتطلب تأكيد الطلب صلاحية الموقع لتحديد أقرب مندوب متاح إليك"
            )
        }
    }

    fun captureCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCapturingLocation = true, locationError = null) }
            val result = locationHelper.fetchCurrentCoordinates()
            result.fold(
                onSuccess = { coords ->
                    _uiState.update {
                        it.copy(
                            isCapturingLocation = false,
                            capturedCoordinates = coords,
                            locationError = null
                        )
                    }
                    reverseGeocodeIntoSuggestion(coords)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isCapturingLocation = false,
                            locationError = error.message ?: "تعذر تحديد الموقع الحالي"
                        )
                    }
                }
            )
        }
    }

    private fun reverseGeocodeIntoSuggestion(coords: Coordinates) {
        viewModelScope.launch {
            osmMapService.reverseGeocode(coords).onSuccess { address ->
                if (!address.isNullOrBlank()) {
                    _uiState.update { state ->
                        state.copy(
                            detectedAddressSuggestion = address,
                            deliveryAddress = state.deliveryAddress.ifBlank { address }
                        )
                    }
                }
            }
        }
    }

    fun submitOrder(onOrderCreated: (Order) -> Unit) {
        val state = _uiState.value
        val validationError = when {
            state.cartItems.isEmpty() -> "السلة فارغة"
            state.customerName.trim().length < 2 -> "يرجى إدخال الاسم الكامل"
            state.customerPhone.trim().length < 8 -> "يرجى إدخال رقم هاتف صحيح"
            state.deliveryAddress.trim().length < 4 -> "يرجى إدخال عنوان التوصيل بالتفصيل"
            state.selectedZoneId == null -> "يرجى اختيار منطقة التوصيل"
            state.capturedCoordinates == null -> "يرجى تحديد موقعك الجغرافي على الخريطة ليتم إسناد أقرب مندوب"
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(checkoutError = validationError) }
            return
        }

        val coords = state.capturedCoordinates ?: return
        val zoneId = state.selectedZoneId ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingOrder = true, checkoutError = null) }
            val result = repository.submitCustomerOrder(
                customerName = state.customerName,
                customerPhone = state.customerPhone,
                deliveryAddress = state.deliveryAddress,
                coordinates = coords,
                zoneId = zoneId,
                cartItems = state.cartItems
            )
            result.fold(
                onSuccess = { order ->
                    _uiState.update { current ->
                        current.copy(
                            isSubmittingOrder = false,
                            isCheckoutSheetOpen = false,
                            cartItems = emptyList(),
                            orders = listOf(order) + current.orders.filterNot { it.id == order.id },
                            selectedOrderForDetails = order,
                            shouldOpenOrdersTab = true,
                            bannerMessage = "تم تأكيد الطلب بنجاح (${order.status.labelAr})"
                        )
                    }
                    recordOrderBaseline(order)
                    refreshCatalog()
                    startOrdersRealtimeIfNeeded()
                    onOrderCreated(order)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            checkoutError = error.message ?: "تعذر إرسال الطلب"
                        )
                    }
                }
            )
        }
    }

    fun refreshSavedOrders() {
        if (!repository.isSupabaseConfigured()) return
        viewModelScope.launch {
            ensureKnownStatusesLoaded()
            _uiState.update { it.copy(isLoadingOrders = true, ordersError = null) }
            repository.fetchSavedCustomerOrders().fold(
                onSuccess = { fetched ->
                    processOrdersForStatusNotifications(fetched)
                    _uiState.update { state ->
                        val updatedSelected = state.selectedOrderForDetails?.let { sel ->
                            fetched.firstOrNull { it.id == sel.id } ?: sel
                        }
                        state.copy(
                            isLoadingOrders = false,
                            orders = fetched,
                            selectedOrderForDetails = updatedSelected
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoadingOrders = false, ordersError = err.message)
                    }
                }
            )
        }
    }

    fun updatePhoneLookupQuery(phone: String) {
        _uiState.update { it.copy(phoneLookupQuery = phone) }
    }

    fun searchOrdersByPhone() {
        val phone = _uiState.value.phoneLookupQuery.trim()
        if (phone.isEmpty()) return
        viewModelScope.launch {
            ensureKnownStatusesLoaded()
            _uiState.update { it.copy(isLoadingOrders = true, ordersError = null) }
            repository.lookupOrdersByPhone(phone).fold(
                onSuccess = { fetched ->
                    processOrdersForStatusNotifications(fetched)
                    _uiState.update { state ->
                        val merged = (fetched + state.orders).distinctBy { it.id }
                        state.copy(
                            isLoadingOrders = false,
                            orders = merged,
                            ordersError = if (fetched.isEmpty()) "لا توجد طلبات مسجلة لهذا الرقم" else null
                        )
                    }
                    if (fetched.isNotEmpty()) {
                        startOrdersRealtimeIfNeeded()
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoadingOrders = false, ordersError = err.message)
                    }
                }
            )
        }
    }

    fun refreshNotificationPermissionStatus() {
        _uiState.update {
            it.copy(hasNotificationPermission = notificationHelper.hasNotificationPermission())
        }
    }

    fun openOrderFromNotification(orderId: String) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            val existing = _uiState.value.orders.firstOrNull { it.id == orderId }
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        selectedOrderForDetails = existing,
                        shouldOpenOrdersTab = true
                    )
                }
            } else {
                _uiState.update { it.copy(shouldOpenOrdersTab = true) }
                refreshSavedOrders()
            }
        }
    }

    private fun startOrdersRealtimeIfNeeded() {
        if (!repository.isSupabaseConfigured()) return
        if (realtimeJob?.isActive == true) return
        realtimeJob = viewModelScope.launch {
            val hasTrackableOrders = _uiState.value.orders.isNotEmpty() ||
                repository.getSavedOrderIds().isNotEmpty()
            if (!hasTrackableOrders) return@launch

            repository.observeCustomerOrdersRealtime().collect { event ->
                when (event) {
                    is CustomerRealtimeEvent.ConnectionChanged -> {
                        _uiState.update {
                            it.copy(
                                isOrdersRealtimeConnected = event.isConnected,
                                ordersRealtimeStatusText = event.statusText
                            )
                        }
                    }
                    is CustomerRealtimeEvent.RefreshRequested -> {
                        refreshSavedOrders()
                    }
                    is CustomerRealtimeEvent.OrderUpdated -> {
                        handleRealtimeOrderUpdate(event.order)
                    }
                }
            }
        }
    }

    private suspend fun handleRealtimeOrderUpdate(partialOrder: Order) {
        ensureKnownStatusesLoaded()
        val savedIds = repository.getSavedOrderIds()
        val isTracked = partialOrder.id in savedIds ||
            knownOrderStatuses.containsKey(partialOrder.id) ||
            _uiState.value.orders.any { it.id == partialOrder.id }

        if (!isTracked) return

        val existing = _uiState.value.orders.firstOrNull { it.id == partialOrder.id }
        val mergedOrder = if (existing != null) {
            existing.copy(
                status = partialOrder.status,
                courierId = partialOrder.courierId ?: existing.courierId,
                updatedAt = partialOrder.updatedAt ?: existing.updatedAt
            )
        } else {
            partialOrder
        }

        processOrdersForStatusNotifications(listOf(mergedOrder))

        _uiState.update { state ->
            val updatedList = if (existing != null) {
                state.orders.map { if (it.id == mergedOrder.id) mergedOrder else it }
            } else {
                listOf(mergedOrder) + state.orders
            }
            val updatedSelected = if (state.selectedOrderForDetails?.id == mergedOrder.id) {
                mergedOrder
            } else {
                state.selectedOrderForDetails
            }
            state.copy(
                orders = updatedList,
                selectedOrderForDetails = updatedSelected
            )
        }

        refreshSavedOrders()
    }

    private suspend fun ensureKnownStatusesLoaded() {
        if (statusesLoaded) return
        knownOrderStatuses.putAll(repository.getKnownOrderStatuses())
        statusesLoaded = true
    }

    private suspend fun recordOrderBaseline(order: Order) {
        ensureKnownStatusesLoaded()
        knownOrderStatuses[order.id] = order.status
        repository.saveKnownOrderStatuses(knownOrderStatuses)
    }

    private suspend fun processOrdersForStatusNotifications(orders: List<Order>) {
        if (orders.isEmpty()) return
        ensureKnownStatusesLoaded()
        var changed = false
        for (order in orders) {
            val previousStatus = knownOrderStatuses[order.id]
            if (previousStatus != null && previousStatus != order.status) {
                if (order.status == OrderStatus.ON_THE_WAY || order.status == OrderStatus.DELIVERED) {
                    notificationHelper.notifyOrderStatusChanged(order)
                    val orderCode = order.orderNumber?.takeIf { it.isNotBlank() } ?: order.id.take(8)
                    val banner = when (order.status) {
                        OrderStatus.ON_THE_WAY -> "طلبك #$orderCode أصبح الآن في الطريق إليك"
                        OrderStatus.DELIVERED -> "تم توصيل طلبك #$orderCode بنجاح"
                        else -> null
                    }
                    if (banner != null) {
                        _uiState.update { it.copy(bannerMessage = banner) }
                    }
                }
            }
            if (knownOrderStatuses[order.id] != order.status) {
                knownOrderStatuses[order.id] = order.status
                changed = true
            }
        }
        if (changed) {
            repository.saveKnownOrderStatuses(knownOrderStatuses)
        }
    }

    fun openOrderDetails(order: Order?) {
        _uiState.update {
            it.copy(
                selectedOrderForDetails = order,
                trackedOrderCourierCoords = null,
                trackedOrderRoute = null
            )
        }
        if (order != null &&
            order.customerLat != null &&
            order.customerLng != null &&
            !order.courierId.isNullOrBlank() &&
            order.status != OrderStatus.DELIVERED &&
            order.status != OrderStatus.CANCELLED
        ) {
            val customerCoords = Coordinates(order.customerLat, order.customerLng)
            viewModelScope.launch {
                val courier = repository.fetchCourierProfile(order.courierId).getOrNull()
                if (courier?.currentLat != null && courier.currentLng != null) {
                    val courierCoords = Coordinates(courier.currentLat, courier.currentLng)
                    val route = osmMapService.fetchRoute(courierCoords, customerCoords)
                    _uiState.update { state ->
                        if (state.selectedOrderForDetails?.id == order.id) {
                            state.copy(
                                trackedOrderCourierCoords = courierCoords,
                                trackedOrderRoute = route
                            )
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun consumeOpenOrdersTab() {
        _uiState.update { it.copy(shouldOpenOrdersTab = false) }
    }

    fun clearCheckoutError() {
        _uiState.update { it.copy(checkoutError = null) }
    }

    class Factory(
        private val repository: StoreRepository,
        private val locationHelper: LocationHelper,
        private val notificationHelper: OrderNotificationHelper,
        private val osmMapService: OsmMapService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerViewModel(repository, locationHelper, notificationHelper, osmMapService) as T
        }
    }
}
