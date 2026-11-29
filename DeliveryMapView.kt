package com.example.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.OsmPlaceResult
import com.example.data.remote.OsmRouteResult
import com.example.domain.model.Coordinates
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object OsmDefaults {
    // Default center on Ghammas, Al-Qadisiyyah, Iraq
    val GHAMMAS_COORDINATES = Coordinates(31.7436, 44.6194)
}

private data class LeafletMapStatePayload(
    val centerLat: Double,
    val centerLng: Double,
    val zoom: Int,
    val isPickerMode: Boolean,
    val pickedMarker: Coordinates?,
    val courierMarker: Coordinates?,
    val orderMarkers: List<Order>,
    val selectedOrderId: String?,
    val routePoints: List<Coordinates>
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("centerLat", centerLat)
        root.put("centerLng", centerLng)
        root.put("zoom", zoom)
        root.put("isPickerMode", isPickerMode)
        if (pickedMarker != null) {
            root.put(
                "pickedMarker",
                JSONObject()
                    .put("lat", pickedMarker.latitude)
                    .put("lng", pickedMarker.longitude)
            )
        }
        if (courierMarker != null) {
            root.put(
                "courierMarker",
                JSONObject()
                    .put("lat", courierMarker.latitude)
                    .put("lng", courierMarker.longitude)
            )
        }
        val ordersArr = JSONArray()
        orderMarkers.forEach { order ->
            val lat = order.customerLat
            val lng = order.customerLng
            if (lat != null && lng != null) {
                ordersArr.put(
                    JSONObject()
                        .put("id", order.id)
                        .put("lat", lat)
                        .put("lng", lng)
                        .put("title", "طلب #${order.orderNumber ?: order.id.take(8)}")
                        .put("subtitle", "${order.customerName} • ${order.status.labelAr}")
                        .put("selected", order.id == selectedOrderId)
                        .put("status", order.status.apiValue)
                )
            }
        }
        root.put("orderMarkers", ordersArr)

        val routeArr = JSONArray()
        routePoints.forEach { pt ->
            routeArr.put(JSONArray().put(pt.latitude).put(pt.longitude))
        }
        root.put("routePoints", routeArr)
        return root.toString()
    }
}

private class LeafletJsBridge(
    private val onPickLocation: (Double, Double) -> Unit,
    private val onSelectOrder: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onMapLocationPicked(lat: Double, lng: Double) {
        mainHandler.post { onPickLocation(lat, lng) }
    }

    @JavascriptInterface
    fun onOrderMarkerClicked(orderId: String) {
        mainHandler.post { onSelectOrder(orderId) }
    }
}

@Composable
private fun rememberLeafletJsBridge(
    onPickLocation: (Double, Double) -> Unit,
    onSelectOrder: (String) -> Unit
): LeafletJsBridge = remember {
    LeafletJsBridge(
        onPickLocation = onPickLocation,
        onSelectOrder = onSelectOrder
    )
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun LeafletMapCanvas(
    payload: LeafletMapStatePayload,
    onLocationPicked: (Coordinates) -> Unit = {},
    onOrderMarkerClicked: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentOnPick by rememberUpdatedState(onLocationPicked)
    val currentOnOrderClick by rememberUpdatedState(onOrderMarkerClicked)
    val payloadJson = remember(payload) { payload.toJsonString() }

    var isPageReady by remember { mutableStateOf(false) }
    var lastSentJson by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val bridge = rememberLeafletJsBridge(
        onPickLocation = { lat, lng -> currentOnPick(Coordinates(lat, lng)) },
        onSelectOrder = { orderId -> currentOnOrderClick(orderId) }
    )

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(0xFF0C0D0F.toInt())
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    setSupportZoom(true)
                    builtInZoomControls = false
                    displayZoomControls = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
                addJavascriptInterface(bridge, "AndroidBridge")
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        isPageReady = true
                        val escaped = JSONObject.quote(payloadJson)
                        view?.evaluateJavascript("window.renderMapState($escaped);", null)
                        lastSentJson = payloadJson
                    }
                }
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }
                webViewRef = this
                loadDataWithBaseURL(
                    "https://mandoobghammas.local/",
                    LEAFLET_HTML_TEMPLATE,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { webView ->
            webViewRef = webView
            if (isPageReady && payloadJson != lastSentJson) {
                lastSentJson = payloadJson
                val escaped = JSONObject.quote(payloadJson)
                webView.evaluateJavascript("window.renderMapState($escaped);", null)
            }
        }
    )
}

@Composable
fun CustomerLocationPickerMap(
    selectedCoordinates: Coordinates?,
    isCapturingGps: Boolean,
    searchQuery: String,
    searchResults: List<OsmPlaceResult>,
    isSearchingAddress: Boolean,
    searchError: String?,
    detectedAddressSuggestion: String?,
    onSearchQueryChange: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onSelectSearchResult: (OsmPlaceResult) -> Unit,
    onApplyAddressSuggestion: () -> Unit,
    onSelectCoordinates: (Coordinates) -> Unit,
    onRequestGpsLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFullScreenPicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val center = selectedCoordinates ?: OsmDefaults.GHAMMAS_COORDINATES
    val payload = remember(selectedCoordinates, center) {
        LeafletMapStatePayload(
            centerLat = center.latitude,
            centerLng = center.longitude,
            zoom = if (selectedCoordinates != null) 16 else 14,
            isPickerMode = true,
            pickedMarker = selectedCoordinates,
            courierMarker = null,
            orderMarkers = emptyList(),
            selectedOrderId = null,
            routePoints = emptyList()
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Nominatim Free Address Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("osm_address_search_input"),
                placeholder = { Text("ابحث عن منطقة أو شارع (Nominatim)...", color = MutedSand) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold)
                },
                trailingIcon = {
                    if (isSearchingAddress) {
                        CircularProgressIndicator(
                            color = RoyalGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث", tint = MutedSand)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        onExecuteSearch()
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalGold,
                    unfocusedBorderColor = SubtleGoldBorder,
                    focusedContainerColor = DeepCharcoal,
                    unfocusedContainerColor = DeepCharcoal,
                    focusedTextColor = IvoryWhite,
                    unfocusedTextColor = IvoryWhite
                )
            )
            GoldOutlinedButton(
                text = "بحث",
                onClick = {
                    focusManager.clearFocus()
                    onExecuteSearch()
                },
                enabled = !isSearchingAddress && searchQuery.trim().length >= 2,
                modifier = Modifier.testTag("osm_address_search_button")
            )
        }

        if (!searchError.isNullOrBlank()) {
            Text(
                text = searchError,
                style = MaterialTheme.typography.bodySmall,
                color = RubyError
            )
        }

        if (searchResults.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DeepCharcoal,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    searchResults.forEachIndexed { idx, place ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    onSelectSearchResult(place)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Place,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = place.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (idx < searchResults.lastIndex) {
                            HorizontalDivider(color = SubtleGoldBorder)
                        }
                    }
                }
            }
        }

        // Embedded Interactive OpenStreetMap (Leaflet)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, RoyalGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .background(DeepCharcoal)
                .testTag("customer_osm_leaflet_map")
        ) {
            LeafletMapCanvas(
                payload = payload,
                onLocationPicked = onSelectCoordinates,
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianBlack.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SubtleGoldBorder),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = if (selectedCoordinates == null) {
                        "OpenStreetMap • اضغط على الخريطة لتثبيت موقعك"
                    } else {
                        String.format(
                            Locale.US,
                            "%.5f, %.5f",
                            selectedCoordinates.latitude,
                            selectedCoordinates.longitude
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selectedCoordinates == null) ChampagneGold else EmeraldSuccess,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DeepCharcoal.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                IconButton(
                    onClick = { showFullScreenPicker = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("expand_customer_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "توسيع خريطة OpenStreetMap",
                        tint = RoyalGold
                    )
                }
            }
        }

        if (!detectedAddressSuggestion.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GoldTintSurface,
                border = BorderStroke(1.dp, SubtleGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onApplyAddressSuggestion)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "العنوان المقترح: $detectedAddressSuggestion",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneGold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "اعتماد",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoldOutlinedButton(
                text = if (isCapturingGps) "جاري التحديد..." else "موقعي عبر GPS",
                onClick = onRequestGpsLocation,
                enabled = !isCapturingGps,
                icon = Icons.Filled.MyLocation,
                modifier = Modifier
                    .weight(1f)
                    .testTag("capture_location_button")
            )
            GoldOutlinedButton(
                text = "خريطة كاملة",
                onClick = { showFullScreenPicker = true },
                icon = Icons.Filled.Fullscreen,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_fullscreen_map_picker_button")
            )
        }
    }

    if (showFullScreenPicker) {
        FullScreenCustomerOsmPickerDialog(
            initialCoordinates = selectedCoordinates,
            detectedAddress = detectedAddressSuggestion,
            onDismiss = { showFullScreenPicker = false },
            onConfirm = { coords ->
                onSelectCoordinates(coords)
                showFullScreenPicker = false
            },
            onRequestGpsLocation = onRequestGpsLocation
        )
    }
}

@Composable
private fun FullScreenCustomerOsmPickerDialog(
    initialCoordinates: Coordinates?,
    detectedAddress: String?,
    onDismiss: () -> Unit,
    onConfirm: (Coordinates) -> Unit,
    onRequestGpsLocation: () -> Unit
) {
    var draftCoords by remember(initialCoordinates) {
        mutableStateOf(initialCoordinates ?: OsmDefaults.GHAMMAS_COORDINATES)
    }

    val payload = remember(draftCoords) {
        LeafletMapStatePayload(
            centerLat = draftCoords.latitude,
            centerLng = draftCoords.longitude,
            zoom = 16,
            isPickerMode = true,
            pickedMarker = draftCoords,
            courierMarker = null,
            orderMarkers = emptyList(),
            selectedOrderId = null,
            routePoints = emptyList()
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        ) {
            LeafletMapCanvas(
                payload = payload,
                onLocationPicked = { draftCoords = it },
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                color = DeepCharcoal.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تحديد موقع التوصيل (OpenStreetMap)",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اضغط على موقعك أو اسحب الدبوس الذهبي بدقة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق الخريطة",
                            tint = IvoryWhite
                        )
                    }
                }
            }

            Surface(
                color = DeepCharcoal.copy(alpha = 0.96f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "الإحداثيات المختارة: %.5f , %.5f",
                            draftCoords.latitude,
                            draftCoords.longitude
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldSuccess
                    )
                    if (!detectedAddress.isNullOrBlank()) {
                        Text(
                            text = detectedAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldOutlinedButton(
                            text = "موقعي (GPS)",
                            onClick = onRequestGpsLocation,
                            icon = Icons.Filled.MyLocation,
                            modifier = Modifier.weight(1f)
                        )
                        GoldButton(
                            text = "تأكيد الموقع",
                            onClick = { onConfirm(draftCoords) },
                            icon = Icons.Filled.Check,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("confirm_map_coordinates_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingLeafletMapCard(
    order: Order,
    courierCoordinates: Coordinates?,
    route: OsmRouteResult?,
    modifier: Modifier = Modifier
) {
    val custLat = order.customerLat ?: return
    val custLng = order.customerLng ?: return
    val customerCoords = Coordinates(custLat, custLng)

    val payload = remember(order, courierCoordinates, route) {
        LeafletMapStatePayload(
            centerLat = courierCoordinates?.latitude ?: custLat,
            centerLng = courierCoordinates?.longitude ?: custLng,
            zoom = 14,
            isPickerMode = false,
            pickedMarker = null,
            courierMarker = courierCoordinates,
            orderMarkers = listOf(order),
            selectedOrderId = order.id,
            routePoints = route?.points ?: if (courierCoordinates != null) {
                listOf(courierCoordinates, customerCoords)
            } else {
                emptyList()
            }
        )
    }

    LuxuryCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_order_tracking_osm_map"),
        containerColor = DeepCharcoal
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Route,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "خريطة تتبع الطلب (OpenStreetMap)",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (route != null) {
                    Text(
                        text = "${route.distanceLabelAr} • ${route.durationLabelAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, SubtleGoldBorder, RoundedCornerShape(14.dp))
            ) {
                LeafletMapCanvas(
                    payload = payload,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = if (courierCoordinates != null) {
                    "الأزرق: موقع المندوب • الذهبي: عنوان التوصيل"
                } else {
                    "الذهبي: عنوان التوصيل المحدد للطلب"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MutedSand
            )
        }
    }
}

@Composable
fun CourierOrdersInteractiveMapCard(
    courierCoordinates: Coordinates?,
    orders: List<Order>,
    selectedOrderId: String?,
    activeRoute: OsmRouteResult?,
    isLoadingRoute: Boolean,
    onSelectOrderOnMap: (Order) -> Unit,
    onOpenFullMap: (Order?) -> Unit,
    modifier: Modifier = Modifier
) {
    val ordersWithCoords = remember(orders) {
        orders.filter { it.customerLat != null && it.customerLng != null }
    }
    val focusedOrder = remember(ordersWithCoords, selectedOrderId) {
        ordersWithCoords.firstOrNull { it.id == selectedOrderId } ?: ordersWithCoords.firstOrNull()
    }
    val center = courierCoordinates
        ?: focusedOrder?.let { Coordinates(it.customerLat!!, it.customerLng!!) }
        ?: OsmDefaults.GHAMMAS_COORDINATES

    val routePoints = remember(activeRoute, focusedOrder, courierCoordinates) {
        when {
            activeRoute != null && activeRoute.points.size >= 2 -> activeRoute.points
            courierCoordinates != null && focusedOrder?.customerLat != null && focusedOrder.customerLng != null ->
                listOf(courierCoordinates, Coordinates(focusedOrder.customerLat, focusedOrder.customerLng))
            else -> emptyList()
        }
    }

    val payload = remember(center, courierCoordinates, ordersWithCoords, focusedOrder, routePoints) {
        LeafletMapStatePayload(
            centerLat = center.latitude,
            centerLng = center.longitude,
            zoom = 14,
            isPickerMode = false,
            pickedMarker = null,
            courierMarker = courierCoordinates,
            orderMarkers = ordersWithCoords,
            selectedOrderId = focusedOrder?.id,
            routePoints = routePoints
        )
    }

    LuxuryCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("courier_map_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "خريطة التوصيل (OpenStreetMap + OSRM)",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isLoadingRoute -> "جاري حساب المسار عبر OSRM..."
                                activeRoute != null -> "المسافة: ${activeRoute.distanceLabelAr} • الوقت التقديري: ${activeRoute.durationLabelAr}"
                                else -> "الطلبات على الخريطة: ${ordersWithCoords.size}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeRoute != null) EmeraldSuccess else MutedSand
                        )
                    }
                }
                GoldOutlinedButton(
                    text = "تكبير",
                    onClick = { onOpenFullMap(focusedOrder) },
                    icon = Icons.Filled.Fullscreen
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, SubtleGoldBorder, RoundedCornerShape(14.dp))
                    .background(DeepCharcoal)
            ) {
                LeafletMapCanvas(
                    payload = payload,
                    onOrderMarkerClicked = { clickedId ->
                        ordersWithCoords.firstOrNull { it.id == clickedId }?.let(onSelectOrderOnMap)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun FullScreenCourierMapDialog(
    courierCoordinates: Coordinates?,
    orders: List<Order>,
    initialSelectedOrder: Order?,
    activeRoute: OsmRouteResult?,
    isLoadingRoute: Boolean,
    onSelectOrder: (Order) -> Unit,
    onDismiss: () -> Unit,
    onNavigateExternal: (Double, Double) -> Unit
) {
    val ordersWithCoords = remember(orders) {
        orders.filter { it.customerLat != null && it.customerLng != null }
    }
    var selectedOrder by remember {
        mutableStateOf(
            initialSelectedOrder?.takeIf { it.customerLat != null && it.customerLng != null }
                ?: ordersWithCoords.firstOrNull()
        )
    }

    val center = selectedOrder?.let { Coordinates(it.customerLat!!, it.customerLng!!) }
        ?: courierCoordinates
        ?: OsmDefaults.GHAMMAS_COORDINATES

    val routePoints = remember(activeRoute, selectedOrder, courierCoordinates) {
        when {
            activeRoute != null && activeRoute.points.size >= 2 -> activeRoute.points
            courierCoordinates != null && selectedOrder?.customerLat != null && selectedOrder?.customerLng != null ->
                listOf(courierCoordinates, Coordinates(selectedOrder!!.customerLat!!, selectedOrder!!.customerLng!!))
            else -> emptyList()
        }
    }

    val payload = remember(center, courierCoordinates, ordersWithCoords, selectedOrder, routePoints) {
        LeafletMapStatePayload(
            centerLat = center.latitude,
            centerLng = center.longitude,
            zoom = 15,
            isPickerMode = false,
            pickedMarker = null,
            courierMarker = courierCoordinates,
            orderMarkers = ordersWithCoords,
            selectedOrderId = selectedOrder?.id,
            routePoints = routePoints
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        ) {
            LeafletMapCanvas(
                payload = payload,
                onOrderMarkerClicked = { clickedId ->
                    ordersWithCoords.firstOrNull { it.id == clickedId }?.let { order ->
                        selectedOrder = order
                        onSelectOrder(order)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                color = DeepCharcoal.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "خريطة التوصيل والمسار (Leaflet + OSRM)",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "الأزرق: موقعك الحالي • الذهبي/الأخضر: مواقع الزبائن",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق خريطة المندوب",
                            tint = IvoryWhite
                        )
                    }
                }
            }

            val currentOrder = selectedOrder
            if (currentOrder != null && currentOrder.customerLat != null && currentOrder.customerLng != null) {
                Surface(
                    color = DeepCharcoal.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "طلب #${currentOrder.orderNumber ?: currentOrder.id.take(8)} — ${currentOrder.customerName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            OrderStatusBadge(status = currentOrder.status)
                        }

                        if (isLoadingRoute) {
                            Text(
                                text = "جاري حساب المسار والمسافة عبر OSRM...",
                                style = MaterialTheme.typography.labelMedium,
                                color = SkyInfo
                            )
                        } else if (activeRoute != null) {
                            Text(
                                text = "المسافة: ${activeRoute.distanceLabelAr} • الزمن المتوقع: ${activeRoute.durationLabelAr}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "${currentOrder.deliveryAddress} • ${IqdFormatter.format(currentOrder.totalIqd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryWhite
                        )

                        GoldButton(
                            text = "فتح الإحداثيات في تطبيق الخرائط",
                            onClick = {
                                onNavigateExternal(currentOrder.customerLat, currentOrder.customerLng)
                            },
                            icon = Icons.Filled.Navigation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("courier_start_navigation_button")
                        )
                    }
                }
            }
        }
    }
}

private const val LEAFLET_HTML_TEMPLATE = """<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <style>
    html, body, #map {
      margin: 0;
      padding: 0;
      width: 100%;
      height: 100%;
      background: #0C0D0F;
      font-family: sans-serif;
    }
    .leaflet-container {
      background: #0C0D0F;
    }
    .mg-pin {
      width: 24px;
      height: 24px;
      border-radius: 50% 50% 50% 0;
      transform: rotate(-45deg);
      border: 2.5px solid #0C0D0F;
      box-shadow: 0 2px 8px rgba(0,0,0,0.55);
    }
    .mg-pin-gold { background: #D4AF37; }
    .mg-pin-green { background: #22C55E; }
    .mg-pin-courier {
      width: 18px;
      height: 18px;
      border-radius: 50%;
      background: #38BDF8;
      border: 3px solid #FFFFFF;
      box-shadow: 0 0 12px rgba(56,189,248,0.85);
    }
    .leaflet-popup-content-wrapper {
      background: #17191E;
      color: #F8F5EE;
      border: 1px solid #D4AF37;
      border-radius: 10px;
    }
    .leaflet-popup-tip {
      background: #17191E;
    }
  </style>
</head>
<body>
  <div id="map"></div>
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <script>
    (function() {
      var map = L.map('map', { zoomControl: true, attributionControl: true }).setView([31.7436, 44.6194], 14);
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '© OpenStreetMap'
      }).addTo(map);

      var pickedMarkerLayer = null;
      var courierMarkerLayer = null;
      var ordersGroup = L.layerGroup().addTo(map);
      var routeLayer = null;
      var currentIsPickerMode = false;
      var lastCameraKey = '';

      function goldPinIcon(isGreen) {
        return L.divIcon({
          className: '',
          html: '<div class="mg-pin ' + (isGreen ? 'mg-pin-green' : 'mg-pin-gold') + '"></div>',
          iconSize: [24, 24],
          iconAnchor: [12, 24],
          popupAnchor: [0, -24]
        });
      }

      function courierIcon() {
        return L.divIcon({
          className: '',
          html: '<div class="mg-pin-courier"></div>',
          iconSize: [18, 18],
          iconAnchor: [9, 9]
        });
      }

      map.on('click', function(e) {
        if (!currentIsPickerMode) return;
        var lat = e.latlng.lat;
        var lng = e.latlng.lng;
        if (!pickedMarkerLayer) {
          pickedMarkerLayer = L.marker([lat, lng], { icon: goldPinIcon(false), draggable: true }).addTo(map);
          pickedMarkerLayer.on('dragend', function(ev) {
            var pos = ev.target.getLatLng();
            if (window.AndroidBridge) {
              window.AndroidBridge.onMapLocationPicked(pos.lat, pos.lng);
            }
          });
        } else {
          pickedMarkerLayer.setLatLng([lat, lng]);
        }
        if (window.AndroidBridge) {
          window.AndroidBridge.onMapLocationPicked(lat, lng);
        }
      });

      window.renderMapState = function(jsonStr) {
        var state = JSON.parse(jsonStr);
        currentIsPickerMode = !!state.isPickerMode;

        // Picker marker
        if (state.pickedMarker) {
          var pLat = state.pickedMarker.lat;
          var pLng = state.pickedMarker.lng;
          if (!pickedMarkerLayer) {
            pickedMarkerLayer = L.marker([pLat, pLng], { icon: goldPinIcon(false), draggable: currentIsPickerMode }).addTo(map);
            if (currentIsPickerMode) {
              pickedMarkerLayer.on('dragend', function(ev) {
                var pos = ev.target.getLatLng();
                if (window.AndroidBridge) {
                  window.AndroidBridge.onMapLocationPicked(pos.lat, pos.lng);
                }
              });
            }
          } else {
            pickedMarkerLayer.setLatLng([pLat, pLng]);
          }
        } else if (pickedMarkerLayer) {
          map.removeLayer(pickedMarkerLayer);
          pickedMarkerLayer = null;
        }

        // Courier marker
        if (state.courierMarker) {
          var cLat = state.courierMarker.lat;
          var cLng = state.courierMarker.lng;
          if (!courierMarkerLayer) {
            courierMarkerLayer = L.marker([cLat, cLng], { icon: courierIcon() })
              .bindPopup('<b>موقع المندوب الحالي</b>')
              .addTo(map);
          } else {
            courierMarkerLayer.setLatLng([cLat, cLng]);
          }
        } else if (courierMarkerLayer) {
          map.removeLayer(courierMarkerLayer);
          courierMarkerLayer = null;
        }

        // Order markers
        ordersGroup.clearLayers();
        var boundsPoints = [];
        if (state.courierMarker) {
          boundsPoints.push([state.courierMarker.lat, state.courierMarker.lng]);
        }
        if (Array.isArray(state.orderMarkers)) {
          state.orderMarkers.forEach(function(item) {
            var isHighlight = !!item.selected || item.status === 'on_the_way';
            var m = L.marker([item.lat, item.lng], { icon: goldPinIcon(isHighlight) })
              .bindPopup('<b>' + item.title + '</b><br/>' + item.subtitle);
            m.on('click', function() {
              if (window.AndroidBridge) {
                window.AndroidBridge.onOrderMarkerClicked(item.id);
              }
            });
            ordersGroup.addLayer(m);
            boundsPoints.push([item.lat, item.lng]);
          });
        }

        // OSRM route polyline
        if (routeLayer) {
          map.removeLayer(routeLayer);
          routeLayer = null;
        }
        if (Array.isArray(state.routePoints) && state.routePoints.length >= 2) {
          routeLayer = L.polyline(state.routePoints, {
            color: '#D4AF37',
            weight: 5,
            opacity: 0.92
          }).addTo(map);
        }

        // Camera positioning
        var camKey = state.centerLat.toFixed(5) + ',' + state.centerLng.toFixed(5) + ',' + state.zoom + ',' + boundsPoints.length + ',' + (state.routePoints ? state.routePoints.length : 0);
        if (camKey !== lastCameraKey) {
          lastCameraKey = camKey;
          if (!currentIsPickerMode && boundsPoints.length >= 2) {
            map.fitBounds(boundsPoints, { padding: [36, 36], maxZoom: 16 });
          } else {
            map.setView([state.centerLat, state.centerLng], state.zoom, { animate: true });
          }
        }
      };
    })();
  </script>
</body>
</html>
"""
