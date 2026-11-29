package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.remote.OsmRouteResult
import com.example.data.remote.SupabaseConfig
import com.example.domain.model.Coordinates
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.Product
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.OrderCardView
import com.example.ui.components.OrderStepProgress
import com.example.ui.components.OrderTrackingLeafletMapCard
import com.example.ui.components.ProductRatingPill
import com.example.ui.components.ProductReviewsSection
import com.example.ui.components.SupabaseSetupBanner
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
import com.example.ui.viewmodel.CustomerUiState
import com.example.ui.viewmodel.CustomerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CustomerTab(val labelAr: String) {
    STORE("المتجر"),
    CART("السلة"),
    ORDERS("طلباتي")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerScreen(
    uiState: CustomerUiState,
    viewModel: CustomerViewModel,
    onOpenCheckout: () -> Unit,
    onOpenOrderTracking: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTab by rememberSaveable { mutableStateOf(CustomerTab.STORE) }
    var requestedNotificationOnOrder by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshNotificationPermissionStatus()
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBannerMessage()
    }

    LaunchedEffect(uiState.shouldOpenOrdersTab) {
        if (uiState.shouldOpenOrdersTab) {
            currentTab = CustomerTab.ORDERS
            viewModel.consumeOpenOrdersTab()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !uiState.hasNotificationPermission &&
                !requestedNotificationOnOrder
            ) {
                requestedNotificationOnOrder = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (currentTab != CustomerTab.STORE && uiState.selectedOrderForDetails == null) {
        BackHandler { currentTab = CustomerTab.STORE }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    CustomerBottomBar(
                        currentTab = currentTab,
                        cartCount = uiState.cartCount,
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepCharcoal,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        CustomerTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                CustomerTab.STORE -> Icons.Filled.Storefront
                                CustomerTab.CART -> Icons.Filled.ShoppingCart
                                CustomerTab.ORDERS -> Icons.Filled.ReceiptLong
                            }
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == CustomerTab.CART && uiState.cartCount > 0) {
                                        BadgedBox(badge = {
                                            Badge(containerColor = RoyalGold, contentColor = ObsidianBlack) {
                                                Text("${uiState.cartCount}")
                                            }
                                        }) {
                                            Icon(icon, contentDescription = tab.labelAr)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.labelAr)
                                    }
                                },
                                label = { Text(tab.labelAr) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = RoyalGold,
                                    unselectedIconColor = MutedSand,
                                    unselectedTextColor = MutedSand
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    AnimatedContent(
                        targetState = currentTab,
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val rtlFactor = if (isRtl) -1 else 1
                            val direction = if (forward) rtlFactor else -rtlFactor
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> (fullWidth / 4) * direction }
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                            ) + scaleIn(
                                initialScale = 0.98f,
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                            )) togetherWith (slideOutHorizontally(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                targetOffsetX = { fullWidth -> -(fullWidth / 5) * direction }
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 180)
                            ) + scaleOut(
                                targetScale = 0.98f,
                                animationSpec = tween(durationMillis = 220)
                            ))
                        },
                        label = "customer_tab_animated_content"
                    ) { tab ->
                        when (tab) {
                            CustomerTab.STORE -> CustomerStoreTab(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenCart = { currentTab = CustomerTab.CART },
                                onOpenOrderTracking = onOpenOrderTracking
                            )
                            CustomerTab.CART -> CartScreen(
                                uiState = uiState,
                                onIncrementItem = viewModel::incrementCartItem,
                                onDecrementItem = viewModel::decrementCartItem,
                                onRemoveItem = viewModel::removeCartItem,
                                onClearCart = viewModel::clearCart,
                                onBrowseStore = { currentTab = CustomerTab.STORE },
                                onProceedToCheckout = onOpenCheckout
                            )
                            CustomerTab.ORDERS -> CustomerOrdersTab(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenOrderTracking = onOpenOrderTracking,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val orderForDetails = uiState.selectedOrderForDetails
    if (orderForDetails != null) {
        BackHandler { viewModel.openOrderDetails(null) }
        OrderDetailsModalSheet(
            order = orderForDetails,
            courierCoordinates = uiState.trackedOrderCourierCoords,
            route = uiState.trackedOrderRoute,
            onOpenLiveTracking = {
                viewModel.openOrderDetails(null)
                onOpenOrderTracking(orderForDetails.id)
            },
            onDismiss = { viewModel.openOrderDetails(null) }
        )
    }
}

@Composable
private fun CustomerBottomBar(
    currentTab: CustomerTab,
    cartCount: Int,
    onSelectTab: (CustomerTab) -> Unit
) {
    NavigationBar(
        containerColor = DeepCharcoal,
        windowInsets = WindowInsets.navigationBars
    ) {
        CustomerTab.entries.forEach { tab ->
            val icon = when (tab) {
                CustomerTab.STORE -> Icons.Filled.Storefront
                CustomerTab.CART -> Icons.Filled.ShoppingCart
                CustomerTab.ORDERS -> Icons.Filled.ReceiptLong
            }
            NavigationBarItem(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("customer_nav_${tab.name.lowercase()}"),
                icon = {
                    if (tab == CustomerTab.CART && cartCount > 0) {
                        BadgedBox(badge = {
                            Badge(containerColor = RoyalGold, contentColor = ObsidianBlack) {
                                Text("$cartCount")
                            }
                        }) {
                            Icon(icon, contentDescription = tab.labelAr)
                        }
                    } else {
                        Icon(icon, contentDescription = tab.labelAr)
                    }
                },
                label = { Text(tab.labelAr) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ObsidianBlack,
                    selectedTextColor = ChampagneGold,
                    indicatorColor = RoyalGold,
                    unselectedIconColor = MutedSand,
                    unselectedTextColor = MutedSand
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerStoreTab(
    uiState: CustomerUiState,
    viewModel: CustomerViewModel,
    onOpenCart: () -> Unit,
    onOpenOrderTracking: (String) -> Unit
) {
    val cartMap = remember(uiState.cartItems) {
        uiState.cartItems.associate { it.product.id to it.quantity }
    }
    val categoryNames = remember(uiState.categories) {
        uiState.categories.associate { it.id to it.name }
    }
    val trackedOrder = remember(uiState.orders) {
        uiState.orders.firstOrNull {
            it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED
        } ?: uiState.orders.firstOrNull { it.status == OrderStatus.DELIVERED }
    }
    var selectedProductForDetails by remember { mutableStateOf<Product?>(null) }
    val focusManager = LocalFocusManager.current
    val isSearching = uiState.searchQuery.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = ObsidianBlack,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_search_input"),
                    placeholder = { Text("ابحث عن منتج بالاسم...", color = MutedSand) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "بحث عن المنتجات",
                            tint = RoyalGold
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    viewModel.updateSearchQuery("")
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("customer_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "مسح البحث",
                                    tint = MutedSand
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = SubtleGoldBorder,
                        focusedContainerColor = DeepCharcoal,
                        unfocusedContainerColor = DeepCharcoal,
                        focusedTextColor = IvoryWhite,
                        unfocusedTextColor = IvoryWhite,
                        cursorColor = RoyalGold
                    )
                )

                if (isSearching) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نتائج البحث: ${uiState.filteredProducts.size} منتج",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold,
                            modifier = Modifier.testTag("customer_search_results_count")
                        )
                        Text(
                            text = "عرض الكل",
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalGold,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    viewModel.updateSearchQuery("")
                                    focusManager.clearFocus()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = SubtleGoldBorder)

        PullToRefreshBox(
            isRefreshing = uiState.isLoadingCatalog,
            onRefresh = viewModel::refreshCatalog,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 166.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("products_lazy_vertical_grid"),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isSearching) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HeroStoreBanner(
                            cartCount = uiState.cartCount,
                            cartTotalIqd = uiState.cartSubtotalIqd,
                            onOpenCart = onOpenCart
                        )
                    }

                    if (trackedOrder != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ActiveOrderProgressCard(
                                order = trackedOrder,
                                onClick = { onOpenOrderTracking(trackedOrder.id) }
                            )
                        }
                    }
                }

                if (!uiState.isSupabaseConfigured) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SupabaseSetupBanner(
                            message = SupabaseConfig.configurationIssueMessage.ifBlank {
                                "يرجى إضافة SUPABASE_URL و SUPABASE_ANON_KEY في لوحة الأسرار لعرض أقسام ومنتجات المتجر الحقيقية."
                            }
                        )
                    }
                } else if (!uiState.catalogError.isNullOrBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SupabaseSetupBanner(message = uiState.catalogError)
                    }
                }

                if (uiState.isOfflineCachedMode && (uiState.products.isNotEmpty() || uiState.categories.isNotEmpty())) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OfflineCachedModeBanner(
                            lastCachedAtMillis = uiState.lastCachedAtMillis,
                            isRefreshing = uiState.isLoadingCatalog,
                            onRetry = viewModel::refreshCatalog
                        )
                    }
                }

                if (uiState.categories.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = uiState.selectedCategoryId == null,
                                    onClick = { viewModel.selectCategory(null) },
                                    label = { Text("الكل") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedCharcoal,
                                        labelColor = IvoryWhite
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = uiState.selectedCategoryId == null,
                                        borderColor = SubtleGoldBorder,
                                        selectedBorderColor = RoyalGold
                                    )
                                )
                            }
                            items(uiState.categories, key = { it.id }) { category ->
                                val selected = uiState.selectedCategoryId == category.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectCategory(category.id) },
                                    label = { Text(category.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedCharcoal,
                                        labelColor = IvoryWhite
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SubtleGoldBorder,
                                        selectedBorderColor = RoyalGold
                                    )
                                )
                            }
                        }
                    }
                }

                if (uiState.isLoadingCatalog && uiState.products.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = RoyalGold)
                        }
                    }
                } else if (uiState.filteredProducts.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (isSearching) {
                            EmptyStatePanel(
                                title = "لا توجد منتجات باسم «${uiState.searchQuery.trim()}»",
                                subtitle = "تأكد من كتابة اسم المنتج أو امسح البحث لعرض جميع المنتجات المتاحة.",
                                actionText = "مسح البحث",
                                onAction = {
                                    viewModel.updateSearchQuery("")
                                    focusManager.clearFocus()
                                }
                            )
                        } else {
                            EmptyStatePanel(
                                title = "لا توجد منتجات معروضة حالياً",
                                subtitle = if (uiState.isSupabaseConfigured) {
                                    "تظهر هنا المنتجات المرتبطة بقاعدة بيانات Supabase بمجرد توفرها في المتجر."
                                } else {
                                    "أكمل ربط مشروع Supabase لعرض الأقسام والمنتجات الحقيقية."
                                },
                                actionText = "تحديث المتجر",
                                onAction = viewModel::refreshCatalog
                            )
                        }
                    }
                } else {
                    items(uiState.filteredProducts, key = { it.id }) { product ->
                        ProductGridCard(
                            product = product,
                            categoryName = categoryNames[product.categoryId],
                            ratingSummary = uiState.productRatingSummaries[product.id],
                            quantityInCart = cartMap[product.id] ?: 0,
                            onOpenDetails = {
                                selectedProductForDetails = product
                                viewModel.openProductReviews(product.id)
                            },
                            onAdd = { viewModel.addToCart(product) },
                            onIncrement = { viewModel.incrementCartItem(product.id) },
                            onDecrement = { viewModel.decrementCartItem(product.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    val productForDetails = selectedProductForDetails
    if (productForDetails != null) {
        BackHandler { selectedProductForDetails = null }
        ProductDetailModalSheet(
            product = productForDetails,
            categoryName = categoryNames[productForDetails.categoryId],
            quantityInCart = cartMap[productForDetails.id] ?: 0,
            reviews = uiState.selectedProductReviews,
            isLoadingReviews = uiState.isLoadingProductReviews,
            reviewsError = uiState.productReviewsError,
            reviewRating = uiState.reviewRatingInput,
            reviewCustomerName = uiState.reviewCustomerNameInput,
            reviewComment = uiState.reviewCommentInput,
            isSubmittingReview = uiState.isSubmittingReview,
            reviewSubmitError = uiState.reviewSubmitError,
            onSelectReviewRating = viewModel::updateReviewRating,
            onReviewCustomerNameChange = viewModel::updateReviewCustomerName,
            onReviewCommentChange = viewModel::updateReviewComment,
            onSubmitReview = { viewModel.submitProductReview(productForDetails.id) },
            onDismiss = { selectedProductForDetails = null },
            onAdd = { viewModel.addToCart(productForDetails) },
            onIncrement = { viewModel.incrementCartItem(productForDetails.id) },
            onDecrement = { viewModel.decrementCartItem(productForDetails.id) }
        )
    }
}

@Composable
private fun HeroStoreBanner(
    cartCount: Int,
    cartTotalIqd: Long,
    onOpenCart: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_store_hero_banner),
            contentDescription = "خلفية متجر مندوب غماس",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.88f),
                            ObsidianBlack.copy(alpha = 0.55f),
                            ObsidianBlack.copy(alpha = 0.25f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "تسوق بدون تسجيل دخول",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalGold
                )
                Text(
                    text = "متجر مندوب غماس",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "توصيل سريع إلى باب منزلك • الدفع نقداً عند الاستلام",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold
                )
            }

            if (cartCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalGold,
                    modifier = Modifier
                        .clickable { onOpenCart() }
                        .testTag("hero_open_cart_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingCart,
                            contentDescription = "عرض السلة",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "السلة ($cartCount) • ${IqdFormatter.format(cartTotalIqd)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveOrderProgressCard(
    order: Order,
    onClick: () -> Unit
) {
    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("customer_active_order_progress_card"),
        containerColor = GoldTintSurface,
        borderColor = if (order.status == OrderStatus.DELIVERED) EmeraldSuccess else RoyalGold
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "متابعة طلبك #${order.orderNumber ?: order.id.take(8)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "التفاصيل",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalGold
                )
            }
            OrderStepProgress(status = order.status)
        }
    }
}

@Composable
private fun ProductGridCard(
    product: Product,
    categoryName: String?,
    ratingSummary: ProductRatingSummary?,
    quantityInCart: Int,
    onOpenDetails: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inStock = product.stockQuantity > 0
    LuxuryCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("product_card_${product.id}"),
        borderColor = if (quantityInCart > 0) RoyalGold else SubtleGoldBorder
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepCharcoal),
                contentAlignment = Alignment.Center
            ) {
                if (!product.imageUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = RoyalGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        error = {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = product.name,
                                tint = RoyalGold.copy(alpha = 0.65f),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.ShoppingBag,
                        contentDescription = product.name,
                        tint = RoyalGold.copy(alpha = 0.65f),
                        modifier = Modifier.size(40.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (inStock) ObsidianBlack.copy(alpha = 0.82f) else RubyError.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (inStock) "المتوفر: ${product.stockQuantity}" else "نفذت الكمية",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (inStock) ChampagneGold else IvoryWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (ratingSummary != null && ratingSummary.reviewCount > 0) {
                    ProductRatingPill(
                        summary = ratingSummary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    )
                }
            }

            if (!categoryName.isNullOrBlank()) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 40.dp)
            )

            if (!product.description.isNullOrBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = IqdFormatter.format(product.priceIqd),
                style = MaterialTheme.typography.titleMedium,
                color = RoyalGold,
                fontWeight = FontWeight.Bold
            )

            if (quantityInCart == 0) {
                GoldButton(
                    text = if (inStock) "أضف للسلة" else "غير متوفر",
                    onClick = onAdd,
                    enabled = inStock,
                    icon = if (inStock) Icons.Filled.Add else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_to_cart_${product.id}")
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldTintSurface)
                        .border(1.dp, RoyalGold, RoundedCornerShape(14.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "إنقاص الكمية",
                            tint = ChampagneGold
                        )
                    }
                    Text(
                        text = "$quantityInCart",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onIncrement,
                        enabled = quantityInCart < product.stockQuantity,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "زيادة الكمية",
                            tint = if (quantityInCart < product.stockQuantity) RoyalGold else MutedSand
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailModalSheet(
    product: Product,
    categoryName: String?,
    quantityInCart: Int,
    reviews: List<ProductReview>,
    isLoadingReviews: Boolean,
    reviewsError: String?,
    reviewRating: Int,
    reviewCustomerName: String,
    reviewComment: String,
    isSubmittingReview: Boolean,
    reviewSubmitError: String?,
    onSelectReviewRating: (Int) -> Unit,
    onReviewCustomerNameChange: (String) -> Unit,
    onReviewCommentChange: (String) -> Unit,
    onSubmitReview: () -> Unit,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val inStock = product.stockQuantity > 0
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        contentColor = IvoryWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ElevatedCharcoal)
                    .border(1.dp, SubtleGoldBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!product.imageUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = RoyalGold)
                            }
                        },
                        error = {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = product.name,
                                tint = RoyalGold.copy(alpha = 0.7f),
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.ShoppingBag,
                        contentDescription = product.name,
                        tint = RoyalGold.copy(alpha = 0.7f),
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            if (!categoryName.isNullOrBlank()) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalGold
                )
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.headlineSmall,
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )

            if (!product.description.isNullOrBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryWhite
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = IqdFormatter.format(product.priceIqd),
                    style = MaterialTheme.typography.headlineMedium,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (inStock) "المتوفر في المخزون: ${product.stockQuantity}" else "نفذت الكمية",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (inStock) EmeraldSuccess else RubyError
                )
            }

            if (quantityInCart == 0) {
                GoldButton(
                    text = if (inStock) "أضف إلى السلة" else "غير متوفر حالياً",
                    onClick = onAdd,
                    enabled = inStock,
                    icon = if (inStock) Icons.Filled.Add else null,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldTintSurface)
                        .border(1.dp, RoyalGold, RoundedCornerShape(14.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDecrement, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Remove, contentDescription = "إنقاص الكمية", tint = ChampagneGold)
                    }
                    Text(
                        text = "في السلة: $quantityInCart",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onIncrement,
                        enabled = quantityInCart < product.stockQuantity,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "زيادة الكمية",
                            tint = if (quantityInCart < product.stockQuantity) RoyalGold else MutedSand
                        )
                    }
                }
            }

            ProductReviewsSection(
                reviews = reviews,
                isLoadingReviews = isLoadingReviews,
                reviewsError = reviewsError,
                selectedRating = reviewRating,
                customerNameInput = reviewCustomerName,
                commentInput = reviewComment,
                isSubmitting = isSubmittingReview,
                submitError = reviewSubmitError,
                onSelectRating = onSelectReviewRating,
                onCustomerNameChange = onReviewCustomerNameChange,
                onCommentChange = onReviewCommentChange,
                onSubmitReview = onSubmitReview
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CustomerOrdersTab(
    uiState: CustomerUiState,
    viewModel: CustomerViewModel,
    onOpenOrderTracking: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تتبع الطلبات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampagneGold
                )
                if (uiState.ordersRealtimeStatusText.isNotBlank()) {
                    Text(
                        text = uiState.ordersRealtimeStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isOrdersRealtimeConnected) EmeraldSuccess else MutedSand
                    )
                }
            }
            GoldOutlinedButton(
                text = "تحديث",
                onClick = viewModel::refreshSavedOrders
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
            LuxuryCard(
                containerColor = GoldTintSurface,
                borderColor = RoyalGold
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = RoyalGold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "تفعيل إشعارات حالة الطلب",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "احصل على تنبيه محلي فوري عند تحرك المندوب أو إتمام التوصيل.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSand
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    GoldButton(
                        text = "تفعيل",
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.testTag("enable_notifications_button")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.phoneLookupQuery,
                onValueChange = viewModel::updatePhoneLookupQuery,
                modifier = Modifier
                    .weight(1f)
                    .testTag("order_phone_lookup_input"),
                placeholder = { Text("ابحث برقم الهاتف...", color = MutedSand) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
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
            GoldButton(
                text = "بحث",
                onClick = viewModel::searchOrdersByPhone,
                modifier = Modifier.testTag("order_phone_lookup_button")
            )
        }

        if (!uiState.ordersError.isNullOrBlank()) {
            Text(
                text = uiState.ordersError,
                style = MaterialTheme.typography.bodySmall,
                color = RubyError
            )
        }

        if (uiState.isLoadingOrders && uiState.orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RoyalGold)
            }
        } else if (uiState.orders.isEmpty()) {
            EmptyStatePanel(
                title = "لا توجد طلبات محفوظة بعد",
                subtitle = "بعد تأكيد أي طلب أو البحث برقم هاتفك، ستظهر تفاصيل الطلب وحالته المباشرة هنا."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.orders, key = { it.id }) { order ->
                    OrderCardView(
                        order = order,
                        onClick = { onOpenOrderTracking(order.id) },
                        footerContent = {
                            OrderStepProgress(status = order.status)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailsModalSheet(
    order: Order,
    courierCoordinates: Coordinates?,
    route: OsmRouteResult?,
    onOpenLiveTracking: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        contentColor = IvoryWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "تفاصيل الطلب #${order.orderNumber ?: order.id.take(8)}",
                style = MaterialTheme.typography.headlineSmall,
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )

            OrderStepProgress(status = order.status)

            GoldButton(
                text = "تتبع الطلب مباشرة (Realtime)",
                onClick = onOpenLiveTracking,
                icon = Icons.Filled.LocationOn,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_modal_open_live_tracking")
            )

            if (order.customerLat != null && order.customerLng != null) {
                OrderTrackingLeafletMapCard(
                    order = order,
                    courierCoordinates = courierCoordinates,
                    route = route
                )
            }

            HorizontalDivider(color = SubtleGoldBorder)

            OrderCardView(order = order)

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OfflineCachedModeBanner(
    lastCachedAtMillis: Long?,
    isRefreshing: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedSyncTime = remember(lastCachedAtMillis) {
        lastCachedAtMillis?.takeIf { it > 0L }?.let { millis ->
            runCatching {
                SimpleDateFormat("hh:mm a • dd/MM", Locale.forLanguageTag("ar")).format(Date(millis))
            }.getOrNull()
        }
    }

    LuxuryCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_cached_mode_banner"),
        borderColor = AmberPending.copy(alpha = 0.6f),
        containerColor = GoldTintSurface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberPending.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = "تصفح من الذاكرة المؤقتة بدون إنترنت",
                    tint = AmberPending,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "وضع التصفح دون اتصال",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (formattedSyncTime != null) {
                        "يتم عرض الأقسام والمنتجات المحفوظة في الجهاز (آخر تحديث: $formattedSyncTime)"
                    } else {
                        "يتم عرض الأقسام والمنتجات المحفوظة مؤقتاً على جهازك لحين عودة الاتصال."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand
                )
            }

            GoldOutlinedButton(
                text = if (isRefreshing) "جاري التحديث" else "تحديث",
                onClick = onRetry,
                enabled = !isRefreshing,
                icon = Icons.Filled.Refresh,
                modifier = Modifier.testTag("offline_cache_retry_button")
            )
        }
    }
}

