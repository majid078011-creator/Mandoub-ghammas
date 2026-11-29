package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.notifications.OrderNotificationHelper
import com.example.data.remote.OsmMapService
import com.example.data.remote.OsmRouteResult
import com.example.data.repository.OrderTrackingRealtimeEvent
import com.example.data.repository.StoreRepository
import com.example.domain.model.Coordinates
import com.example.domain.model.Courier
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderTrackingUiState(
    val orderId: String,
    val order: Order? = null,
    val courier: Courier? = null,
    val route: OsmRouteResult? = null,
    val isLoading: Boolean = true,
    val isLoadingRoute: Boolean = false,
    val isRealtimeConnected: Boolean = false,
    val realtimeStatusLabel: String = "جاري الاتصال بالبث المباشر...",
    val errorMessage: String? = null
) {
    val courierCoordinates: Coordinates?
        get() {
            val lat = courier?.currentLat ?: return null
            val lng = courier.currentLng ?: return null
            return Coordinates(lat, lng)
        }
}

class OrderTrackingViewModel(
    private val orderId: String,
    private val repository: StoreRepository,
    private val osmMapService: OsmMapService,
    private val notificationHelper: OrderNotificationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrderTrackingUiState(orderId = orderId))
    val uiState: StateFlow<OrderTrackingUiState> = _uiState.asStateFlow()

    private var realtimeJob: Job? = null
    private var lastObservedStatus: OrderStatus? = null
    private var lastRouteKey: String? = null

    init {
        viewModelScope.launch {
            refreshAll()
            startRealtime()
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.order == null, errorMessage = null) }
            repository.fetchOrderById(orderId).fold(
                onSuccess = { fetchedOrder ->
                    if (fetchedOrder == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "لم يتم العثور على هذا الطلب"
                            )
                        }
                        return@fold
                    }

                    lastObservedStatus = fetchedOrder.status
                    _uiState.update {
                        it.copy(
                            order = fetchedOrder,
                            isLoading = false,
                            errorMessage = null
                        )
                    }

                    val courierId = fetchedOrder.courierId
                    if (!courierId.isNullOrBlank()) {
                        fetchCourierAndRoute(courierId, fetchedOrder)
                    } else {
                        _uiState.update { it.copy(courier = null, route = null) }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "تعذر تحميل بيانات الطلب"
                        )
                    }
                }
            )
        }
    }

    fun reconnectRealtime() {
        realtimeJob?.cancel()
        realtimeJob = null
        startRealtime()
    }

    private fun startRealtime() {
        if (realtimeJob?.isActive == true) return
        val initialCourierId = _uiState.value.order?.courierId
        realtimeJob = viewModelScope.launch {
            repository.observeOrderTrackingRealtime(
                orderId = orderId,
                initialCourierId = initialCourierId
            ).collect { event ->
                when (event) {
                    is OrderTrackingRealtimeEvent.ConnectionChanged -> {
                        _uiState.update {
                            it.copy(
                                isRealtimeConnected = event.isConnected,
                                realtimeStatusLabel = event.statusText
                            )
                        }
                    }

                    is OrderTrackingRealtimeEvent.RefreshRequested -> {
                        refreshSilently()
                    }

                    is OrderTrackingRealtimeEvent.OrderUpdated -> {
                        handleRealtimeOrderUpdate(event.order)
                    }

                    is OrderTrackingRealtimeEvent.CourierLocationUpdated -> {
                        handleRealtimeCourierUpdate(event.courier)
                    }
                }
            }
        }
    }

    private suspend fun refreshSilently() {
        val fetched = repository.fetchOrderById(orderId).getOrNull() ?: return
        lastObservedStatus = fetched.status
        _uiState.update { it.copy(order = fetched, isLoading = false) }
        val courierId = fetched.courierId
        if (!courierId.isNullOrBlank()) {
            fetchCourierAndRoute(courierId, fetched)
        }
    }

    private suspend fun handleRealtimeOrderUpdate(partialOrder: Order) {
        val existing = _uiState.value.order
        val merged = if (existing != null) {
            existing.copy(
                status = partialOrder.status,
                courierId = partialOrder.courierId ?: existing.courierId,
                updatedAt = partialOrder.updatedAt ?: existing.updatedAt
            )
        } else {
            partialOrder
        }

        val previousStatus = lastObservedStatus
        if (previousStatus != null && previousStatus != merged.status) {
            if (merged.status == OrderStatus.ON_THE_WAY || merged.status == OrderStatus.DELIVERED) {
                notificationHelper.notifyOrderStatusChanged(merged)
            }
        }
        lastObservedStatus = merged.status

        _uiState.update { it.copy(order = merged, isLoading = false) }

        val courierId = merged.courierId
        if (!courierId.isNullOrBlank()) {
            fetchCourierAndRoute(courierId, merged)
        }
    }

    private suspend fun handleRealtimeCourierUpdate(courier: Courier) {
        _uiState.update { it.copy(courier = courier) }
        val order = _uiState.value.order ?: return
        recalculateRouteIfNeeded(courier, order)
    }

    private suspend fun fetchCourierAndRoute(courierId: String, order: Order) {
        val courier = repository.fetchCourierProfile(courierId).getOrNull() ?: return
        _uiState.update { it.copy(courier = courier) }
        recalculateRouteIfNeeded(courier, order)
    }

    private suspend fun recalculateRouteIfNeeded(courier: Courier, order: Order) {
        val courierLat = courier.currentLat ?: return
        val courierLng = courier.currentLng ?: return
        val custLat = order.customerLat ?: return
        val custLng = order.customerLng ?: return
        if (order.status == OrderStatus.DELIVERED || order.status == OrderStatus.CANCELLED) {
            _uiState.update { it.copy(route = null, isLoadingRoute = false) }
            return
        }

        val key = "${"%.4f".format(courierLat)},${"%.4f".format(courierLng)}->${"%.4f".format(custLat)},${"%.4f".format(custLng)}"
        if (key == lastRouteKey && _uiState.value.route != null) return
        lastRouteKey = key

        _uiState.update { it.copy(isLoadingRoute = true) }
        val fetchedRoute = osmMapService.fetchRoute(
            from = Coordinates(courierLat, courierLng),
            to = Coordinates(custLat, custLng)
        )
        _uiState.update { it.copy(route = fetchedRoute, isLoadingRoute = false) }
    }

    class Factory(
        private val orderId: String,
        private val repository: StoreRepository,
        private val osmMapService: OsmMapService,
        private val notificationHelper: OrderNotificationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrderTrackingViewModel(
                orderId = orderId,
                repository = repository,
                osmMapService = osmMapService,
                notificationHelper = notificationHelper
            ) as T
        }
    }
}
