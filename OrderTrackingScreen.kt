package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.OrderCardView
import com.example.ui.components.OrderStepProgress
import com.example.ui.components.OrderTrackingLeafletMapCard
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
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SubtleGoldBorder
import com.example.ui.viewmodel.OrderTrackingUiState
import com.example.ui.viewmodel.OrderTrackingViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    uiState: OrderTrackingUiState,
    viewModel: OrderTrackingViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = viewModel::refreshAll,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when {
                    uiState.isLoading && uiState.order == null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = RoyalGold)
                        }
                    }

                    uiState.order == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStatePanel(
                                title = "تعذر تحميل بيانات التتبع",
                                subtitle = uiState.errorMessage ?: "تأكد من الاتصال بالإنترنت وأعد المحاولة.",
                                actionText = "إعادة المحاولة",
                                onAction = viewModel::refreshAll
                            )
                        }
                    }

                    else -> {
                        val order = uiState.order
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                                .testTag("live_order_tracking_screen"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                LiveTrackingStatusBanner(
                                    isConnected = uiState.isRealtimeConnected,
                                    statusLabel = uiState.realtimeStatusLabel,
                                    onReconnect = viewModel::reconnectRealtime
                                )
                            }

                            if (order.customerLat != null && order.customerLng != null) {
                                item {
                                    OrderTrackingLeafletMapCard(
                                        order = order,
                                        courierCoordinates = uiState.courierCoordinates,
                                        route = uiState.route
                                    )
                                }
                            }

                            item {
                                OrderTimelineCard(order = order)
                            }

                            item {
                                CourierLiveCard(
                                    order = order,
                                    uiState = uiState,
                                    onCallCourier = { phone ->
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                        context.startActivity(intent)
                                    }
                                )
                            }

                            item {
                                OrderCardView(order = order)
                            }

                            item {
                                GoldOutlinedButton(
                                    text = "تحديث موقع وحالة الطلب",
                                    onClick = viewModel::refreshAll,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            item { Spacer(modifier = Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTrackingStatusBanner(
    isConnected: Boolean,
    statusLabel: String,
    onReconnect: () -> Unit
) {
    val pillColor by animateColorAsState(
        targetValue = if (isConnected) EmeraldSuccess else AmberPending,
        animationSpec = tween(300),
        label = "tracking_realtime_color"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = pillColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, pillColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!isConnected) Modifier.clickable(onClick = onReconnect) else Modifier)
            .testTag("order_tracking_realtime_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                )
                Icon(
                    imageVector = if (isConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = pillColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = pillColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (!isConnected) {
                Text(
                    text = "إعادة اتصال",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OrderTimelineCard(order: Order) {
    val activeStep = when (order.status) {
        OrderStatus.PENDING_ASSIGNMENT -> 0
        OrderStatus.ASSIGNED -> 1
        OrderStatus.PREPARING -> 2
        OrderStatus.ON_THE_WAY -> 3
        OrderStatus.DELIVERED -> 4
        OrderStatus.CANCELLED -> -1
    }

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
                Text(
                    text = "مراحل تنفيذ الطلب #${order.orderNumber ?: order.id.take(8)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }

            OrderStepProgress(status = order.status)

            HorizontalDivider(color = SubtleGoldBorder)

            if (order.status == OrderStatus.CANCELLED) {
                Text(
                    text = "تم إلغاء هذا الطلب.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RubyError,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                TimelineStepRow(
                    icon = Icons.Filled.HourglassTop,
                    title = "استلام الطلب وتعيين المندوب",
                    subtitle = if (activeStep >= 1) "تم إسناد الطلب للمندوب" else "جاري اختيار أقرب مندوب متاح",
                    isReached = activeStep >= 0,
                    isCurrent = activeStep == 0 || activeStep == 1
                )
                TimelineStepRow(
                    icon = Icons.Filled.Inventory2,
                    title = "قيد التجهيز",
                    subtitle = "يقوم المندوب بتجهيز الطلب واستلامه",
                    isReached = activeStep >= 2,
                    isCurrent = activeStep == 2
                )
                TimelineStepRow(
                    icon = Icons.Filled.LocalShipping,
                    title = "في الطريق إليك",
                    subtitle = "المندوب متجه الآن إلى موقعك المحدد على الخريطة",
                    isReached = activeStep >= 3,
                    isCurrent = activeStep == 3
                )
                TimelineStepRow(
                    icon = Icons.Filled.CheckCircle,
                    title = "تم التوصيل",
                    subtitle = "تم تسليم الطلب بنجاح",
                    isReached = activeStep >= 4,
                    isCurrent = activeStep == 4
                )
            }
        }
    }
}

@Composable
private fun TimelineStepRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isReached: Boolean,
    isCurrent: Boolean
) {
    val tint = when {
        isCurrent -> RoyalGold
        isReached -> EmeraldSuccess
        else -> MutedSand.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, tint)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(8.dp)
                    .size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isReached) IvoryWhite else MutedSand,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isCurrent) ChampagneGold else MutedSand
            )
        }
    }
}

@Composable
private fun CourierLiveCard(
    order: Order,
    uiState: OrderTrackingUiState,
    onCallCourier: (String) -> Unit
) {
    val courier = uiState.courier
    val courierName = courier?.fullName ?: order.courierName
    val courierPhone = courier?.phone ?: order.courierPhone
    val coords = uiState.courierCoordinates

    LuxuryCard(
        containerColor = DeepCharcoal,
        borderColor = SubtleGoldBorder
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeliveryDining,
                    contentDescription = null,
                    tint = SkyInfo,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "معلومات المندوب والموقع المباشر",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }

            if (courierName.isNullOrBlank()) {
                Text(
                    text = "بانتظار إسناد الطلب لأقرب مندوب. سيتحدث هذا القسم تلقائياً فور التعيين.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = courierName,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryWhite,
                            fontWeight = FontWeight.Bold
                        )
                        if (!courierPhone.isNullOrBlank()) {
                            Text(
                                text = "الهاتف: $courierPhone",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSand
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (coords != null) EmeraldSuccess else AmberPending).copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            (if (coords != null) EmeraldSuccess else AmberPending).copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = if (coords != null) EmeraldSuccess else AmberPending,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (coords != null) "الموقع نشط" else "غير متاح الآن",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (coords != null) EmeraldSuccess else AmberPending
                            )
                        }
                    }
                }

                if (coords != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = SkyInfo,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "إحداثيات المندوب: %.5f , %.5f",
                                coords.latitude,
                                coords.longitude
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = SkyInfo
                        )
                    }
                }

                val route = uiState.route
                if (route != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElevatedCharcoal,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "المسافة المتبقية: ${route.distanceLabelAr} • الوصول المتوقع: ${route.durationLabelAr}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (!courierPhone.isNullOrBlank()) {
                    GoldButton(
                        text = "اتصال بالمندوب",
                        onClick = { onCallCourier(courierPhone) },
                        icon = Icons.Filled.Call,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tracking_call_courier_button")
                    )
                }
            }
        }
    }
}
