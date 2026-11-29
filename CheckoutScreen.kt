package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.ui.components.CustomerLocationPickerMap
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldButton
import com.example.ui.components.LuxuryCard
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
import com.example.ui.viewmodel.CustomerUiState
import com.example.ui.viewmodel.CustomerViewModel

@Composable
fun CheckoutScreen(
    uiState: CustomerUiState,
    viewModel: CustomerViewModel,
    onBackToCart: () -> Unit,
    onOrderCreated: (Order) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !uiState.isSubmittingOrder) {
        viewModel.clearCheckoutError()
        onBackToCart()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.captureCurrentLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (uiState.cartItems.isNotEmpty()) {
                Surface(
                    color = DeepCharcoal,
                    tonalElevation = 8.dp,
                    border = BorderStroke(1.dp, SubtleGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الإجمالي المستحق عند الاستلام",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSand
                                )
                                Text(
                                    text = IqdFormatter.format(uiState.checkoutTotalIqd),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("checkout_bottom_total_text")
                                )
                            }

                            GoldButton(
                                text = "تأكيد وإرسال الطلب",
                                onClick = { viewModel.submitOrder(onOrderCreated) },
                                isLoading = uiState.isSubmittingOrder,
                                enabled = !uiState.isSubmittingOrder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_order_button")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    title = "لا توجد منتجات لإتمام الطلب",
                    subtitle = "سلة المشتريات فارغة حالياً. أضف منتجات من المتجر للمتابعة.",
                    actionText = "العودة إلى السلة",
                    onAction = onBackToCart
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("checkout_scroll_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        LuxuryCard(
                            containerColor = GoldTintSurface,
                            borderColor = RoyalGold
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ShoppingBag,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "ملخص سلة المشتريات (${uiState.cartCount} قطعة)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                HorizontalDivider(color = SubtleGoldBorder)

                                uiState.cartItems.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.quantity} × ${item.product.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IvoryWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            text = IqdFormatter.format(item.lineTotalIqd),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ChampagneGold,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        LuxuryCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "بيانات المستلم وعنوان التوصيل",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )

                                OutlinedTextField(
                                    value = uiState.customerName,
                                    onValueChange = viewModel::updateCustomerName,
                                    label = { Text("الاسم الكامل") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = RoyalGold
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_name_input"),
                                    colors = checkoutFieldColors()
                                )

                                OutlinedTextField(
                                    value = uiState.customerPhone,
                                    onValueChange = viewModel::updateCustomerPhone,
                                    label = { Text("رقم الهاتف") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Phone,
                                            contentDescription = null,
                                            tint = RoyalGold
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_phone_input"),
                                    colors = checkoutFieldColors()
                                )

                                OutlinedTextField(
                                    value = uiState.deliveryAddress,
                                    onValueChange = viewModel::updateDeliveryAddress,
                                    label = { Text("عنوان التوصيل بالتفصيل (الحي، الشارع، أقرب نقطة دالة)") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = RoyalGold
                                        )
                                    },
                                    minLines = 2,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_address_input"),
                                    colors = checkoutFieldColors()
                                )
                            }
                        }
                    }

                    item {
                        LuxuryCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "منطقة التوصيل",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )

                                if (uiState.deliveryZones.isEmpty()) {
                                    Text(
                                        text = "لا توجد مناطق توصيل متاحة حالياً من الخادم.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RubyError
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiState.deliveryZones.forEach { zone ->
                                            val selected = uiState.selectedZoneId == zone.id
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) GoldTintSurface else ElevatedCharcoal,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (selected) RoyalGold else SubtleGoldBorder
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { viewModel.selectDeliveryZone(zone.id) }
                                                    .testTag("zone_option_${zone.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Filled.CheckCircle,
                                                                contentDescription = "مختارة",
                                                                tint = RoyalGold,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = zone.name,
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            color = IvoryWhite
                                                        )
                                                    }
                                                    Text(
                                                        text = IqdFormatter.format(zone.feeIqd),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = ChampagneGold,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        LuxuryCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "تحديد موقع التوصيل على الخريطة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "ابحث عن منطقتك أو الشارع عبر OpenStreetMap أو اضغط على الخريطة لتثبيت موقعك بدقة أو التقط إحداثياتك عبر GPS.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSand
                                )

                                CustomerLocationPickerMap(
                                    selectedCoordinates = uiState.capturedCoordinates,
                                    isCapturingGps = uiState.isCapturingLocation,
                                    searchQuery = uiState.mapSearchQuery,
                                    searchResults = uiState.mapSearchResults,
                                    isSearchingAddress = uiState.isSearchingAddress,
                                    searchError = uiState.mapSearchError,
                                    detectedAddressSuggestion = uiState.detectedAddressSuggestion,
                                    onSearchQueryChange = viewModel::updateMapSearchQuery,
                                    onExecuteSearch = viewModel::searchDeliveryAddressOnMap,
                                    onSelectSearchResult = viewModel::selectOsmPlace,
                                    onApplyAddressSuggestion = viewModel::applyAddressSuggestion,
                                    onSelectCoordinates = viewModel::updateSelectedCoordinates,
                                    onRequestGpsLocation = {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                )

                                if (!uiState.locationError.isNullOrBlank()) {
                                    Text(
                                        text = uiState.locationError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RubyError
                                    )
                                }
                            }
                        }
                    }

                    item {
                        LuxuryCard(
                            containerColor = GoldTintSurface,
                            borderColor = RoyalGold
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Payments,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "طريقة الدفع: الدفع نقداً عند الاستلام",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                HorizontalDivider(color = SubtleGoldBorder)

                                SummaryAmountRow(
                                    label = "المجموع الفرعي للمنتجات",
                                    amountIqd = uiState.cartSubtotalIqd
                                )
                                SummaryAmountRow(
                                    label = uiState.selectedZone?.let { "أجرة التوصيل (${it.name})" }
                                        ?: "أجرة التوصيل",
                                    amountIqd = uiState.selectedZone?.feeIqd ?: 0L
                                )

                                HorizontalDivider(color = SubtleGoldBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "المبلغ الإجمالي النهائي",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = IqdFormatter.format(uiState.checkoutTotalIqd),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("checkout_summary_total_text")
                                    )
                                }
                            }
                        }
                    }

                    if (!uiState.checkoutError.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RubyError.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, RubyError.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = uiState.checkoutError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RubyError,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                        .testTag("checkout_error_text")
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryAmountRow(
    label: String,
    amountIqd: Long
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSand
        )
        Text(
            text = IqdFormatter.format(amountIqd),
            style = MaterialTheme.typography.bodyLarge,
            color = IvoryWhite,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun checkoutFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RoyalGold,
    unfocusedBorderColor = SubtleGoldBorder,
    focusedLabelColor = ChampagneGold,
    unfocusedLabelColor = MutedSand,
    focusedTextColor = IvoryWhite,
    unfocusedTextColor = IvoryWhite,
    focusedContainerColor = ElevatedCharcoal,
    unfocusedContainerColor = ElevatedCharcoal
)
