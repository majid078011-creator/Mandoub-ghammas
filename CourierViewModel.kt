package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.location.LocationHelper
import com.example.data.remote.OsmMapService
import com.example.data.remote.OsmRouteResult
import com.example.data.repository.CourierRealtimeEvent
import com.example.data.repository.StoreRepository
import com.example.domain.model.AuthSession
import com.example.domain.model.Coordinates
import com.example.domain.model.Courier
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourierUiState(
    val isSupabaseConfigured: Boolean = true,
    val session: AuthSession? = null,
    val phoneInput: String = "",
    val passwordInput: String = "",
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val courierProfile: Courier? = null,
    val orders: List<Order> = emptyList(),
    val isLoading: Boolean = false,
    val isUpdatingStatus: Boolean = false,
    val updatingOrderId: String? = null,
    val isRealtimeConnected: Boolean = false,
    val realtimeStatusLabel: String = "جاري الاتصال المباشر...",
    val actionError: String? = null,
    val bannerMessage: String? = null,
    val showCompletedTab: Boolean = false,
    val activeRouteOrderId: String? = null,
    val activeRoute: OsmRouteResult? = null,
    val isLoadingRoute: Boolean = false
) {
    val activeOrders: List<Order>
        get() = orders.filter {
            it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED
        }

    val completedOrders: List<Order>
        get() = orders.filter {
            it.status == OrderStatus.DELIVERED || it.status == OrderStatus.CANCELLED
        }
}

class CourierViewModel(
    private val repository: StoreRepository,
    private val locationHelper: LocationHelper,
    private val osmMapService: OsmMapService
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CourierUiState(isSupabaseConfigured = repository.isSupabaseConfigured())
    )
    val uiState: StateFlow<CourierUiState> = _uiState.asStateFlow()

    private var realtimeJob: Job? = null
    private var observedCourierId: String? = null

    init {
        viewModelScope.launch {
            repository.sessionFlow.collect { session ->
                if (session?.role == UserRole.COURIER) {
                    repository.applySessionToken(session)
                    _uiState.update { it.copy(session = session, loginError = null) }
                    refreshDashboard()
                    startRealtimeObserver(session.userId)
                } else if (_uiState.value.session != null) {
                    stopRealtimeObserver()
                    _uiState.update {
                        it.copy(
                            session = null,
                            courierProfile = null,
                            orders = emptyList(),
                            isRealtimeConnected = false
                        )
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

    fun setShowCompletedTab(showCompleted: Boolean) {
        _uiState.update { it.copy(showCompletedTab = showCompleted) }
    }

    fun login() {
        val state = _uiState.value
        if (state.phoneInput.isBlank() || state.passwordInput.isBlank()) {
            _uiState.update { it.copy(loginError = "يرجى إدخال رقم الهاتف وكلمة المرور") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            repository.loginCourier(state.phoneInput, state.passwordInput).fold(
                onSuccess = { session ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            session = session,
                            passwordInput = "",
                            loginError = null
                        )
                    }
                    refreshDashboard()
                    startRealtimeObserver(session.userId)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = error.message ?: "تعذر تسجيل دخول المندوب"
                        )
                    }
                }
            )
        }
    }

    fun refreshDashboard() {
        val courierId = _uiState.value.session?.userId ?: return
        _uiState.update { it.copy(isSupabaseConfigured = repository.isSupabaseConfigured()) }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, actionError = null) }
            val profileRes = repository.fetchCourierProfile(courierId)
            val ordersRes = repository.fetchCourierOrders(courierId)

            val err = profileRes.exceptionOrNull()?.message ?: ordersRes.exceptionOrNull()?.message
            val nextProfile = profileRes.getOrNull() ?: _uiState.value.courierProfile
            val nextOrders = ordersRes.getOrDefault(_uiState.value.orders)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    courierProfile = nextProfile,
                    orders = nextOrders,
                    actionError = err
                )
            }
            val firstRoutable = nextOrders.firstOrNull {
                it.status != OrderStatus.DELIVERED &&
                    it.status != OrderStatus.CANCELLED &&
                    it.customerLat != null &&
                    it.customerLng != null
            }
            if (firstRoutable != null) {
                loadRouteForOrder(firstRoutable)
            }
        }
    }

    fun loadRouteForOrder(order: Order) {
        val custLat = order.customerLat ?: return
        val custLng = order.customerLng ?: return
        val profile = _uiState.value.courierProfile
        val courierLat = profile?.currentLat
        val courierLng = profile?.currentLng
        if (courierLat == null || courierLng == null) {
            _uiState.update {
                it.copy(
                    activeRouteOrderId = order.id,
                    activeRoute = null,
                    isLoadingRoute = false
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(activeRouteOrderId = order.id, isLoadingRoute = true) }
            val route = osmMapService.fetchRoute(
                from = Coordinates(courierLat, courierLng),
                to = Coordinates(custLat, custLng)
            )
            _uiState.update { state ->
                if (state.activeRouteOrderId == order.id) {
                    state.copy(activeRoute = route, isLoadingRoute = false)
                } else {
                    state
                }
            }
        }
    }

    fun reconnectRealtime() {
        val courierId = _uiState.value.session?.userId ?: return
        observedCourierId = null
        startRealtimeObserver(courierId)
    }

    private fun startRealtimeObserver(courierId: String) {
        if (observedCourierId == courierId && realtimeJob?.isActive == true) return
        stopRealtimeObserver()
        observedCourierId = courierId

        realtimeJob = viewModelScope.launch {
            repository.observeCourierOrdersRealtime(courierId).collect { event ->
                when (event) {
                    is CourierRealtimeEvent.ConnectionChanged -> {
                        _uiState.update {
                            it.copy(
                                isRealtimeConnected = event.isConnected,
                                realtimeStatusLabel = event.statusText
                            )
                        }
                    }
                    is CourierRealtimeEvent.OrderUpserted -> {
                        _uiState.update { state ->
                            val existing = state.orders.firstOrNull { it.id == event.order.id }
                            val merged = if (existing != null) {
                                event.order.copy(
                                    zoneName = event.order.zoneName ?: existing.zoneName,
                                    courierName = event.order.courierName ?: existing.courierName,
                                    courierPhone = event.order.courierPhone ?: existing.courierPhone,
                                    items = event.order.items.ifEmpty { existing.items }
                                )
                            } else {
                                event.order
                            }
                            val updatedList = if (existing != null) {
                                state.orders.map { if (it.id == merged.id) merged else it }
                            } else {
                                listOf(merged) + state.orders
                            }
                            state.copy(orders = updatedList)
                        }
                    }
                    is CourierRealtimeEvent.OrderRemoved -> {
                        _uiState.update { state ->
                            state.copy(orders = state.orders.filterNot { it.id == event.orderId })
                        }
                    }
                    CourierRealtimeEvent.RefreshRequested -> {
                        refreshOrdersSilently(courierId)
                    }
                }
            }
        }
    }

    private fun stopRealtimeObserver() {
        realtimeJob?.cancel()
        realtimeJob = null
        observedCourierId = null
    }

    private fun refreshOrdersSilently(courierId: String) {
        viewModelScope.launch {
            repository.fetchCourierOrders(courierId).onSuccess { fetched ->
                _uiState.update { it.copy(orders = fetched) }
            }
        }
    }

    fun toggleAvailability(isAvailable: Boolean) {
        val session = _uiState.value.session ?: return
        val profile = _uiState.value.courierProfile
        val coords = if (profile?.currentLat != null && profile.currentLng != null) {
            com.example.domain.model.Coordinates(profile.currentLat, profile.currentLng)
        } else null

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true, actionError = null) }
            repository.updateCourierStatus(
                courierId = session.userId,
                isAvailable = isAvailable,
                isSharingLocation = profile?.isSharingLocation ?: false,
                coordinates = coords
            ).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isUpdatingStatus = false,
                            courierProfile = updated,
                            bannerMessage = if (isAvailable) "تم تفعيل حالة التوفر لاستلام الطلبات" else "تم تعطيل حالة التوفر"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isUpdatingStatus = false, actionError = err.message)
                    }
                }
            )
        }
    }

    fun toggleLocationSharing(enable: Boolean) {
        val session = _uiState.value.session ?: return
        val currentAvailable = _uiState.value.courierProfile?.isAvailable ?: true

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true, actionError = null) }
            val coords = if (enable) {
                val locResult = locationHelper.fetchCurrentCoordinates()
                if (locResult.isFailure) {
                    _uiState.update {
                        it.copy(
                            isUpdatingStatus = false,
                            actionError = locResult.exceptionOrNull()?.message
                        )
                    }
                    return@launch
                }
                locResult.getOrNull()
            } else {
                null
            }

            repository.updateCourierStatus(
                courierId = session.userId,
                isAvailable = currentAvailable,
                isSharingLocation = enable,
                coordinates = coords
            ).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isUpdatingStatus = false,
                            courierProfile = updated,
                            bannerMessage = if (enable) "تم تفعيل مشاركة الموقع الجغرافي" else "تم إيقاف مشاركة الموقع"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isUpdatingStatus = false, actionError = err.message)
                    }
                }
            )
        }
    }

    fun syncCurrentLocation() {
        toggleLocationSharing(enable = true)
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(actionError = "يرجى منح صلاحية الموقع لتفعيل مشاركة موقع المندوب")
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        val courierId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isUpdatingStatus = true, updatingOrderId = orderId, actionError = null)
            }
            repository.updateCourierOrderStatus(orderId, courierId, newStatus).fold(
                onSuccess = { updatedOrder ->
                    _uiState.update { state ->
                        state.copy(
                            isUpdatingStatus = false,
                            updatingOrderId = null,
                            orders = state.orders.map { existing ->
                                if (existing.id == updatedOrder.id) {
                                    updatedOrder.copy(
                                        zoneName = updatedOrder.zoneName ?: existing.zoneName,
                                        courierName = updatedOrder.courierName ?: existing.courierName,
                                        courierPhone = updatedOrder.courierPhone ?: existing.courierPhone,
                                        items = updatedOrder.items.ifEmpty { existing.items }
                                    )
                                } else {
                                    existing
                                }
                            },
                            bannerMessage = "تم تحديث حالة الطلب إلى: ${newStatus.labelAr}"
                        )
                    }
                    refreshOrdersSilently(courierId)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isUpdatingStatus = false,
                            updatingOrderId = null,
                            actionError = err.message
                        )
                    }
                }
            )
        }
    }

    fun logout() {
        stopRealtimeObserver()
        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                CourierUiState(isSupabaseConfigured = repository.isSupabaseConfigured())
            }
        }
    }

    override fun onCleared() {
        stopRealtimeObserver()
        super.onCleared()
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, actionError = null) }
    }

    class Factory(
        private val repository: StoreRepository,
        private val locationHelper: LocationHelper,
        private val osmMapService: OsmMapService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CourierViewModel(repository, locationHelper, osmMapService) as T
        }
    }
}
