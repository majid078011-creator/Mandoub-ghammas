package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Coordinates
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.ui.components.CourierOrdersInteractiveMapCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FullScreenCourierMapDialog
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.OrderCardView
import com.example.ui.components.OrderStepProgress
import com.example.ui.theme.AmberPending
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldTintSurface
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MutedSand
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RubyError
import com.example.ui.theme.SubtleGoldBorder
import com.example.ui.viewmodel.CourierUiState
import com.example.ui.viewmodel.CourierViewModel
import java.util.Locale

@Composable
fun CourierScreen(
    uiState: CourierUiState,
    viewModel: CourierViewModel,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.bannerMessage, uiState.actionError) {
        val msg = uiState.bannerMessage ?: uiState.actionError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        AnimatedContent(
            targetState = uiState.session == null,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                (slideInVertically(
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                    initialOffsetY = { fullHeight -> fullHeight / 12 }
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                ) + scaleIn(
                    initialScale = 0.98f,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )) togetherWith (slideOutVertically(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    targetOffsetY = { fullHeight -> -fullHeight / 16 }
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 200)
                ) + scaleOut(
                    targetScale = 0.98f,
                    animationSpec = tween(durationMillis = 220)
                ))
            },
            label = "courier_auth_dashboard_transition"
        ) { isLoggedOut ->
            if (isLoggedOut) {
                CourierLoginScreen(
                    uiState = uiState,
                    onPhoneChange = viewModel::updatePhoneInput,
                    onPasswordChange = viewModel::updatePasswordInput,
                    onLoginClick = viewModel::login
                )
            } else {
                CourierDashboardContent(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourierDashboardContent(
    uiState: CourierUiState,
    viewModel: CourierViewModel
) {
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.toggleLocationSharing(true)
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    val profile = uiState.courierProfile
    val displayedOrders = if (uiState.showCompletedTab) uiState.completedOrders else uiState.activeOrders
    var showFullMapDialog by remember { mutableStateOf(false) }
    var selectedOrderForMap by remember { mutableStateOf<Order?>(null) }
    val courierCoords = remember(profile?.currentLat, profile?.currentLng) {
        if (profile?.currentLat != null && profile.currentLng != null) {
            Coordinates(profile.currentLat, profile.currentLng)
        } else {
            null
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading,
        onRefresh = viewModel::refreshDashboard,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("courier_dashboard_orders_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LuxuryCard(
                        containerColor = GoldTintSurface,
                        borderColor = RoyalGold
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مرحباً، ${profile?.fullName ?: uiState.session?.fullName.orEmpty()}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "الهاتف: ${profile?.phone ?: uiState.session?.phone.orEmpty()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSand
                                    )
                                }

                                IconButton(
                                    onClick = viewModel::logout,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("courier_logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "تسجيل الخروج",
                                        tint = RubyError
                                    )
                                }
                            }

                            RealtimeStatusPill(
                                isConnected = uiState.isRealtimeConnected,
                                statusLabel = uiState.realtimeStatusLabel,
                                onReconnect = viewModel::reconnectRealtime
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CourierStatChip(
                                    label = "الطلبات النشطة",
                                    value = "${uiState.activeOrders.size}",
                                    highlight = true,
                                    modifier = Modifier.weight(1f)
                                )
                                CourierStatChip(
                                    label = "الطلبات المكتملة",
                                    value = "${uiState.completedOrders.size}",
                                    highlight = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(color = SubtleGoldBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "حالة التوفر لاستلام الطلبات",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IvoryWhite
                                    )
                                    Text(
                                        text = if (profile?.isAvailable == true) {
                                            "متاح — يمكنك استلام عدة طلبات في نفس الوقت"
                                        } else {
                                            "غير متاح — لن يتم إسناد طلبات جديدة إليك"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (profile?.isAvailable == true) EmeraldSuccess else MutedSand
                                    )
                                }
                                Switch(
                                    checked = profile?.isAvailable ?: false,
                                    onCheckedChange = viewModel::toggleAvailability,
                                    enabled = !uiState.isUpdatingStatus,
                                    modifier = Modifier.testTag("courier_availability_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = RoyalGold,
                                        uncheckedThumbColor = MutedSand,
                                        uncheckedTrackColor = ElevatedCharcoal
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مشاركة الموقع المباشر",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IvoryWhite
                                    )
                                    val lat = profile?.currentLat
                                    val lng = profile?.currentLng
                                    Text(
                                        text = if (profile?.isSharingLocation == true && lat != null && lng != null) {
                                            String.format(Locale.US, "مفعّلة (%.5f , %.5f)", lat, lng)
                                        } else {
                                            "متوقفة — فعّلها لتوجيه أقرب الطلبات إليك"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (profile?.isSharingLocation == true) EmeraldSuccess else MutedSand
                                    )
                                }
                                Switch(
                                    checked = profile?.isSharingLocation ?: false,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        } else {
                                            viewModel.toggleLocationSharing(false)
                                        }
                                    },
                                    enabled = !uiState.isUpdatingStatus,
                                    modifier = Modifier.testTag("courier_location_sharing_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = RoyalGold,
                                        uncheckedThumbColor = MutedSand,
                                        uncheckedTrackColor = ElevatedCharcoal
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GoldOutlinedButton(
                                    text = "تحديث موقعي الآن",
                                    onClick = {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    icon = Icons.Filled.MyLocation,
                                    enabled = !uiState.isUpdatingStatus,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("courier_update_location_button")
                                )
                                GoldOutlinedButton(
                                    text = "تحديث الطلبات",
                                    onClick = viewModel::refreshDashboard,
                                    enabled = !uiState.isLoading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("courier_refresh_orders_button")
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = !uiState.showCompletedTab,
                            onClick = { viewModel.setShowCompletedTab(false) },
                            label = { Text("الطلبات الموكلة (${uiState.activeOrders.size})") },
                            modifier = Modifier.testTag("courier_tab_active"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ElevatedCharcoal,
                                labelColor = IvoryWhite
                            )
                        )
                        FilterChip(
                            selected = uiState.showCompletedTab,
                            onClick = { viewModel.setShowCompletedTab(true) },
                            label = { Text("المكتملة (${uiState.completedOrders.size})") },
                            modifier = Modifier.testTag("courier_tab_completed"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ElevatedCharcoal,
                                labelColor = IvoryWhite
                            )
                        )
                    }
                }

                if (!uiState.showCompletedTab && uiState.activeOrders.isNotEmpty()) {
                    item {
                        CourierOrdersInteractiveMapCard(
                            courierCoordinates = courierCoords,
                            orders = uiState.activeOrders,
                            selectedOrderId = uiState.activeRouteOrderId,
                            activeRoute = uiState.activeRoute,
                            isLoadingRoute = uiState.isLoadingRoute,
                            onSelectOrderOnMap = { order ->
                                viewModel.loadRouteForOrder(order)
                            },
                            onOpenFullMap = { order ->
                                selectedOrderForMap = order
                                if (order != null) {
                                    viewModel.loadRouteForOrder(order)
                                }
                                showFullMapDialog = true
                            }
                        )
                    }
                }

                if (uiState.isLoading && displayedOrders.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = RoyalGold)
                        }
                    }
                } else if (displayedOrders.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = if (uiState.showCompletedTab) {
                                "لا توجد طلبات مكتملة بعد"
                            } else {
                                "لا توجد طلبات موكلة إليك حالياً"
                            },
                            subtitle = "تصل الطلبات الجديدة وتحديثاتها تلقائياً عبر Supabase Realtime بمجرد إسنادها إليك.",
                            actionText = "تحديث القائمة",
                            onAction = viewModel::refreshDashboard
                        )
                    }
                } else {
                    items(displayedOrders, key = { it.id }) { order ->
                        CourierOrderItem(
                            order = order,
                            isUpdatingThisOrder = uiState.isUpdatingStatus && uiState.updatingOrderId == order.id,
                            isBusy = uiState.isUpdatingStatus,
                            onCallCustomer = { phone ->
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(intent)
                            },
                            onOpenMap = { _, _ ->
                                selectedOrderForMap = order
                                viewModel.loadRouteForOrder(order)
                                showFullMapDialog = true
                            },
                            onUpdateStatus = { newStatus ->
                                viewModel.updateOrderStatus(order.id, newStatus)
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showFullMapDialog) {
        FullScreenCourierMapDialog(
            courierCoordinates = courierCoords,
            orders = uiState.activeOrders.ifEmpty { uiState.orders },
            initialSelectedOrder = selectedOrderForMap,
            activeRoute = uiState.activeRoute,
            isLoadingRoute = uiState.isLoadingRoute,
            onSelectOrder = { order ->
                selectedOrderForMap = order
                viewModel.loadRouteForOrder(order)
            },
            onDismiss = { showFullMapDialog = false },
            onNavigateExternal = { lat, lng ->
                val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng")
                val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
                runCatching { context.startActivity(geoIntent) }.onFailure {
                    val osmWebUri = Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=16/$lat/$lng")
                    context.startActivity(Intent(Intent.ACTION_VIEW, osmWebUri))
                }
            }
        )
    }
}

@Composable
private fun RealtimeStatusPill(
    isConnected: Boolean,
    statusLabel: String,
    onReconnect: () -> Unit
) {
    val pillColor = if (isConnected) EmeraldSuccess else AmberPending
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = pillColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, pillColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isConnected) {
                    Modifier.clickable(onClick = onReconnect)
                } else {
                    Modifier
                }
            )
            .testTag("courier_realtime_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                )
                Icon(
                    imageVector = if (isConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = pillColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = pillColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!isConnected) {
                Text(
                    text = "إعادة اتصال",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CourierStatChip(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, if (highlight) RoyalGold.copy(alpha = 0.6f) else SubtleGoldBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSand,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = if (highlight) RoyalGold else ChampagneGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CourierOrderItem(
    order: Order,
    isUpdatingThisOrder: Boolean,
    isBusy: Boolean,
    onCallCustomer: (String) -> Unit,
    onOpenMap: (Double, Double) -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    OrderCardView(
        order = order,
        modifier = Modifier.testTag("courier_order_card_${order.id}"),
        footerContent = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OrderStepProgress(status = order.status)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoldOutlinedButton(
                        text = "اتصال بالزبون",
                        onClick = { onCallCustomer(order.customerPhone) },
                        icon = Icons.Filled.Call,
                        modifier = Modifier.weight(1f)
                    )
                    if (order.customerLat != null && order.customerLng != null) {
                        GoldOutlinedButton(
                            text = "موقع الزبون",
                            onClick = { onOpenMap(order.customerLat, order.customerLng) },
                            icon = Icons.Filled.LocationOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED) {
                    HorizontalDivider(color = SubtleGoldBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تحديث حالة الطلب لحظياً:",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )
                        if (isUpdatingThisOrder) {
                            CircularProgressIndicator(
                                color = RoyalGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val recommendedNext = when (order.status) {
                        OrderStatus.PENDING_ASSIGNMENT, OrderStatus.ASSIGNED -> OrderStatus.PREPARING
                        OrderStatus.PREPARING -> OrderStatus.ON_THE_WAY
                        OrderStatus.ON_THE_WAY -> OrderStatus.DELIVERED
                        else -> null
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrderStatusActionButton(
                            label = "قيد التجهيز",
                            targetStatus = OrderStatus.PREPARING,
                            currentStatus = order.status,
                            isRecommendedNext = recommendedNext == OrderStatus.PREPARING,
                            enabled = !isBusy && order.status != OrderStatus.PREPARING,
                            icon = Icons.Filled.Inventory2,
                            testTag = "courier_status_preparing_${order.id}",
                            onClick = { onUpdateStatus(OrderStatus.PREPARING) }
                        )
                        OrderStatusActionButton(
                            label = "في الطريق",
                            targetStatus = OrderStatus.ON_THE_WAY,
                            currentStatus = order.status,
                            isRecommendedNext = recommendedNext == OrderStatus.ON_THE_WAY,
                            enabled = !isBusy && order.status != OrderStatus.ON_THE_WAY,
                            icon = Icons.Filled.LocalShipping,
                            testTag = "courier_status_ontheway_${order.id}",
                            onClick = { onUpdateStatus(OrderStatus.ON_THE_WAY) }
                        )
                        OrderStatusActionButton(
                            label = "تم التوصيل",
                            targetStatus = OrderStatus.DELIVERED,
                            currentStatus = order.status,
                            isRecommendedNext = recommendedNext == OrderStatus.DELIVERED,
                            enabled = !isBusy && order.status != OrderStatus.DELIVERED,
                            icon = Icons.Filled.CheckCircle,
                            testTag = "courier_status_delivered_${order.id}",
                            onClick = { onUpdateStatus(OrderStatus.DELIVERED) }
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun OrderStatusActionButton(
    label: String,
    targetStatus: OrderStatus,
    currentStatus: OrderStatus,
    isRecommendedNext: Boolean,
    enabled: Boolean,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val isCurrent = currentStatus == targetStatus
    if (isRecommendedNext) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RoyalGold,
                contentColor = ObsidianBlack,
                disabledContainerColor = SubtleGoldBorder,
                disabledContentColor = MutedSand
            )
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isCurrent) EmeraldSuccess else SubtleGoldBorder
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isCurrent) EmeraldSuccess.copy(alpha = 0.14f) else DeepCharcoal,
                contentColor = if (isCurrent) EmeraldSuccess else ChampagneGold,
                disabledContainerColor = if (isCurrent) EmeraldSuccess.copy(alpha = 0.14f) else DeepCharcoal,
                disabledContentColor = if (isCurrent) EmeraldSuccess else MutedSand
            )
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = if (isCurrent) "$label (الحالة الحالية)" else label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
