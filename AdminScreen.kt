package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.Category
import com.example.data.remote.SupabaseConfig
import com.example.domain.model.Courier
import com.example.domain.model.DeliveryZone
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.Product
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.OrderCardView
import com.example.ui.components.OrderStepProgress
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
import com.example.ui.viewmodel.AdminSection
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.AdminViewModel
import java.util.Locale

@Composable
fun AdminScreen(
    uiState: AdminUiState,
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.bannerMessage, uiState.errorMessage) {
        val msg = uiState.bannerMessage ?: uiState.errorMessage ?: return@LaunchedEffect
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
            label = "admin_auth_dashboard_transition"
        ) { isLoggedOut ->
            if (isLoggedOut) {
                AdminLoginContent(uiState = uiState, viewModel = viewModel)
            } else {
                AdminDashboardContent(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AdminLoginContent(
    uiState: AdminUiState,
    viewModel: AdminViewModel
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!uiState.isSupabaseConfigured) {
            SupabaseSetupBanner(
                message = SupabaseConfig.configurationIssueMessage.ifBlank {
                    "يرجى ضبط SUPABASE_URL و SUPABASE_ANON_KEY في لوحة الأسرار قبل تسجيل دخول المدير."
                }
            )
        }

        LuxuryCard(
            containerColor = DeepCharcoal,
            borderColor = RoyalGold.copy(alpha = 0.5f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = RoyalGold
                    )
                    Column {
                        Text(
                            text = "لوحة إدارة مندوب غماس",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "إدارة الطلبات، الأسعار والمخزون، مناطق التوصيل والمندوبين",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.phoneInput,
                    onValueChange = viewModel::updatePhoneInput,
                    label = { Text("البريد الإلكتروني أو معرف المدير") },
                    placeholder = { Text("admin@example.com", color = MutedSand.copy(alpha = 0.6f)) },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = RoyalGold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_phone_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors()
                )

                OutlinedTextField(
                    value = uiState.passwordInput,
                    onValueChange = viewModel::updatePasswordInput,
                    label = { Text("كلمة المرور") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyalGold) },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "تبديل إظهار كلمة المرور",
                                tint = MutedSand
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors()
                )

                if (!uiState.loginError.isNullOrBlank()) {
                    Text(
                        text = uiState.loginError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RubyError
                    )
                }

                GoldButton(
                    text = "دخول لوحة المدير",
                    onClick = viewModel::login,
                    isLoading = uiState.isLoggingIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_login_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDashboardContent(
    uiState: AdminUiState,
    viewModel: AdminViewModel
) {
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }

    var quickEditProduct by remember { mutableStateOf<Product?>(null) }
    var orderToAssign by remember { mutableStateOf<Order?>(null) }

    var editingZone by remember { mutableStateOf<DeliveryZone?>(null) }
    var showZoneDialog by remember { mutableStateOf(false) }

    var showCreateCourierDialog by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading,
        onRefresh = viewModel::refreshAll,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LuxuryCard(
                    containerColor = GoldTintSurface,
                    borderColor = RoyalGold
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "لوحة المدير — ${uiState.session?.fullName.orEmpty()}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )
                                val pendingCount = uiState.orders.count { it.status == OrderStatus.PENDING_ASSIGNMENT }
                                Text(
                                    text = "بانتظار التعيين: $pendingCount • إجمالي الطلبات: ${uiState.orders.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pendingCount > 0) AmberPending else MutedSand
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.selectSection(AdminSection.ANALYTICS) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_open_analytics_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BarChart,
                                        contentDescription = "الإحصائيات والرسوم البيانية",
                                        tint = if (uiState.selectedSection == AdminSection.ANALYTICS) {
                                            ChampagneGold
                                        } else {
                                            RoyalGold
                                        }
                                    )
                                }
                                GoldOutlinedButton(
                                    text = "تحديث",
                                    onClick = viewModel::refreshAll,
                                    enabled = !uiState.isLoading
                                )
                                IconButton(
                                    onClick = viewModel::logout,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "تسجيل خروج المدير",
                                        tint = RubyError
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminMetricTile(
                                label = "الطلبات",
                                value = "${uiState.orders.size}",
                                modifier = Modifier.weight(1f)
                            )
                            AdminMetricTile(
                                label = "المنتجات",
                                value = "${uiState.products.size}",
                                modifier = Modifier.weight(1f)
                            )
                            AdminMetricTile(
                                label = "المندوبون",
                                value = "${uiState.couriers.size}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminSection.entries) { section ->
                        val selected = uiState.selectedSection == section
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectSection(section) },
                            label = { Text(section.titleAr) },
                            modifier = Modifier.testTag("admin_section_${section.name.lowercase()}"),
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

                if (uiState.isLoading && uiState.orders.isEmpty() && uiState.products.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = RoyalGold)
                    }
                } else {
                    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    AnimatedContent(
                        targetState = uiState.selectedSection,
                        modifier = Modifier.weight(1f),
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
                        label = "admin_section_animated_content"
                    ) { section ->
                        when (section) {
                            AdminSection.ORDERS -> AdminOrdersSection(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenManualAssign = { orderToAssign = it }
                            )
                            AdminSection.ANALYTICS -> AdminAnalyticsScreen(
                                uiState = uiState,
                                onRefresh = viewModel::refreshAll
                            )
                            AdminSection.PRODUCTS -> AdminProductsSection(
                                uiState = uiState,
                                onAddProduct = {
                                    editingProduct = null
                                    showProductDialog = true
                                },
                                onQuickEditPriceStock = { quickEditProduct = it },
                                onEditProduct = { product ->
                                    editingProduct = product
                                    showProductDialog = true
                                },
                                onDeleteProduct = { viewModel.deleteProduct(it.id) }
                            )
                            AdminSection.CATEGORIES -> AdminCategoriesSection(
                                uiState = uiState,
                                onAddCategory = {
                                    editingCategory = null
                                    showCategoryDialog = true
                                },
                                onEditCategory = { category ->
                                    editingCategory = category
                                    showCategoryDialog = true
                                },
                                onDeleteCategory = { viewModel.deleteCategory(it.id) }
                            )
                            AdminSection.ZONES -> AdminZonesSection(
                                uiState = uiState,
                                onAddZone = {
                                    editingZone = null
                                    showZoneDialog = true
                                },
                                onEditZone = { zone ->
                                    editingZone = zone
                                    showZoneDialog = true
                                }
                            )
                            AdminSection.COURIERS -> AdminCouriersSection(
                                uiState = uiState,
                                onCreateCourier = { showCreateCourierDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    val targetOrderForAssign = orderToAssign
    if (targetOrderForAssign != null) {
        AssignCourierDialog(
            order = targetOrderForAssign,
            couriers = uiState.couriers,
            isSaving = uiState.isSaving,
            onDismiss = { orderToAssign = null },
            onAssign = { courierId ->
                viewModel.assignOrderManually(
                    order = targetOrderForAssign,
                    courierId = courierId,
                    onDone = { orderToAssign = null }
                )
            }
        )
    }

    val targetQuickProduct = quickEditProduct
    if (targetQuickProduct != null) {
        QuickPriceStockDialog(
            product = targetQuickProduct,
            isSaving = uiState.isSaving,
            onDismiss = { quickEditProduct = null },
            onSave = { priceText, stockText ->
                viewModel.updateProductPriceAndStock(
                    productId = targetQuickProduct.id,
                    priceIqdText = priceText,
                    stockText = stockText,
                    onDone = { quickEditProduct = null }
                )
            }
        )
    }

    if (showCategoryDialog) {
        CategoryFormDialog(
            initial = editingCategory,
            isSaving = uiState.isSaving,
            onDismiss = { showCategoryDialog = false },
            onSave = { name, desc, isActive, sortOrder ->
                viewModel.saveCategory(
                    id = editingCategory?.id,
                    name = name,
                    description = desc,
                    isActive = isActive,
                    sortOrderText = sortOrder,
                    onDone = { showCategoryDialog = false }
                )
            }
        )
    }

    if (showProductDialog) {
        ProductFormDialog(
            initial = editingProduct,
            categories = uiState.categories,
            isSaving = uiState.isSaving,
            onDismiss = { showProductDialog = false },
            onSave = { categoryId, name, desc, priceText, stockText, imageUrl, isActive ->
                viewModel.saveProduct(
                    id = editingProduct?.id,
                    categoryId = categoryId,
                    name = name,
                    description = desc,
                    priceIqdText = priceText,
                    stockText = stockText,
                    imageUrl = imageUrl,
                    isActive = isActive,
                    onDone = { showProductDialog = false }
                )
            }
        )
    }

    if (showZoneDialog) {
        ZoneFormDialog(
            initial = editingZone,
            isSaving = uiState.isSaving,
            onDismiss = { showZoneDialog = false },
            onSave = { name, feeText, isActive ->
                viewModel.saveDeliveryZone(
                    id = editingZone?.id,
                    name = name,
                    feeIqdText = feeText,
                    isActive = isActive,
                    onDone = { showZoneDialog = false }
                )
            }
        )
    }

    if (showCreateCourierDialog) {
        CreateCourierDialog(
            isSaving = uiState.isSaving,
            onDismiss = { showCreateCourierDialog = false },
            onCreate = { name, phone, password ->
                viewModel.createCourierAccount(
                    fullName = name,
                    phone = phone,
                    initialPassword = password,
                    onDone = { showCreateCourierDialog = false }
                )
            }
        )
    }
}

@Composable
private fun AdminMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, SubtleGoldBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = RoyalGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSand
            )
        }
    }
}

@Composable
private fun AdminOrdersSection(
    uiState: AdminUiState,
    viewModel: AdminViewModel,
    onOpenManualAssign: (Order) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = uiState.orderSearchQuery,
            onValueChange = viewModel::updateOrderSearchQuery,
            placeholder = { Text("ابحث برقم الطلب، اسم الزبون، الهاتف أو المندوب...", color = MutedSand) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "بحث", tint = RoyalGold) },
            trailingIcon = {
                if (uiState.orderSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateOrderSearchQuery("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "مسح البحث", tint = MutedSand)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_order_search_input"),
            colors = adminInputColors()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.orderStatusFilter == null,
                    onClick = { viewModel.selectOrderFilter(null) },
                    label = { Text("الكل (${uiState.orders.size})") },
                    colors = adminChipColors()
                )
            }
            items(OrderStatus.entries) { status ->
                val count = uiState.orders.count { it.status == status }
                FilterChip(
                    selected = uiState.orderStatusFilter == status,
                    onClick = { viewModel.selectOrderFilter(status) },
                    label = { Text("${status.labelAr} ($count)") },
                    colors = adminChipColors()
                )
            }
        }

        if (uiState.filteredOrders.isEmpty()) {
            EmptyStatePanel(
                title = "لا توجد طلبات مطابقة",
                subtitle = "ستظهر هنا جميع طلبات الزبائن في النظام وحالة إسنادها للمندوبين."
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_orders_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.filteredOrders, key = { it.id }) { order ->
                    val canAssign = order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED
                    OrderCardView(
                        order = order,
                        modifier = Modifier.testTag("admin_order_card_${order.id}"),
                        footerContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OrderStepProgress(status = order.status)

                                if (canAssign) {
                                    HorizontalDivider(color = SubtleGoldBorder)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GoldOutlinedButton(
                                            text = if (order.courierId.isNullOrBlank()) {
                                                "إسناد يدوي لمندوب معين"
                                            } else {
                                                "تغيير المندوب يدوياً"
                                            },
                                            onClick = { onOpenManualAssign(order) },
                                            icon = Icons.Filled.PersonPinCircle,
                                            enabled = !uiState.isSaving,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_manual_assign_${order.id}")
                                        )

                                        if (order.status == OrderStatus.PENDING_ASSIGNMENT) {
                                            GoldButton(
                                                text = "إعادة التوزيع التلقائي لأقرب مندوب",
                                                onClick = { viewModel.retryAutoAssign(order.id) },
                                                isLoading = uiState.isSaving,
                                                icon = Icons.Filled.AutoAwesome,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_auto_assign_${order.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminProductsSection(
    uiState: AdminUiState,
    onAddProduct: () -> Unit,
    onQuickEditPriceStock: (Product) -> Unit,
    onEditProduct: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    val categoryNames = remember(uiState.categories) {
        uiState.categories.associate { it.id to it.name }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoldButton(
            text = "إضافة منتج جديد",
            onClick = onAddProduct,
            icon = Icons.Filled.Add,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_add_product_button")
        )

        if (uiState.products.isEmpty()) {
            EmptyStatePanel(
                title = "لا توجد منتجات مسجلة",
                subtitle = "ابدأ بإضافة الأقسام ثم المنتجات وتحديد أسعارها بالدينار العراقي ومخزونها."
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_products_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.products, key = { it.id }) { product ->
                    LuxuryCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_product_card_${product.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "القسم: ${categoryNames[product.categoryId] ?: "غير محدد"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSand
                                    )
                                    Text(
                                        text = "${IqdFormatter.format(product.priceIqd)} • المخزون: ${product.stockQuantity} • ${if (product.isActive) "نشط" else "مخفي"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoyalGold
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onEditProduct(product) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "تعديل المنتج", tint = ChampagneGold)
                                    }
                                    IconButton(
                                        onClick = { onDeleteProduct(product) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف المنتج", tint = RubyError)
                                    }
                                }
                            }

                            GoldOutlinedButton(
                                text = "تعديل السعر والمخزون",
                                onClick = { onQuickEditPriceStock(product) },
                                icon = Icons.Filled.Inventory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_quick_price_stock_${product.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesSection(
    uiState: AdminUiState,
    onAddCategory: () -> Unit,
    onEditCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoldButton(
            text = "إضافة قسم جديد",
            onClick = onAddCategory,
            icon = Icons.Filled.Add,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_add_category_button")
        )

        if (uiState.categories.isEmpty()) {
            EmptyStatePanel(
                title = "لا توجد أقسام مسجلة",
                subtitle = "أضف أقسام المتجر لتنظيم المنتجات وعرضها للزبائن."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.categories, key = { it.id }) { category ->
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold
                                )
                                if (!category.description.isNullOrBlank()) {
                                    Text(
                                        text = category.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSand
                                    )
                                }
                                Text(
                                    text = "الترتيب: ${category.sortOrder} • ${if (category.isActive) "ظاهر للزبائن" else "مخفي"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (category.isActive) EmeraldSuccess else MutedSand
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onEditCategory(category) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "تعديل القسم", tint = ChampagneGold)
                                }
                                IconButton(
                                    onClick = { onDeleteCategory(category) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف القسم", tint = RubyError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminZonesSection(
    uiState: AdminUiState,
    onAddZone: () -> Unit,
    onEditZone: (DeliveryZone) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoldButton(
            text = "إضافة منطقة توصيل",
            onClick = onAddZone,
            icon = Icons.Filled.Add,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_add_zone_button")
        )

        if (uiState.zones.isEmpty()) {
            EmptyStatePanel(
                title = "لا توجد مناطق توصيل",
                subtitle = "أضف مناطق التوصيل وأجورها بالدينار العراقي (أعداد صحيحة بدون كسور)."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.zones, key = { it.id }) { zone ->
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = zone.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryWhite
                                )
                                Text(
                                    text = "أجرة التوصيل: ${IqdFormatter.format(zone.feeIqd)} • ${if (zone.isActive) "مفعّلة" else "معطّلة"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RoyalGold
                                )
                            }
                            IconButton(
                                onClick = { onEditZone(zone) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "تعديل المنطقة", tint = ChampagneGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCouriersSection(
    uiState: AdminUiState,
    onCreateCourier: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoldButton(
            text = "إنشاء حساب مندوب جديد",
            onClick = onCreateCourier,
            icon = Icons.Filled.PersonAdd,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_create_courier_button")
        )

        if (uiState.couriers.isEmpty()) {
            EmptyStatePanel(
                title = "لا يوجد مندوبون مسجلون",
                subtitle = "أنشئ حسابات المندوبين وحدد كلمة المرور الأولية لكل مندوب."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.couriers, key = { it.id }) { courier ->
                    CourierSummaryCard(courier = courier)
                }
            }
        }
    }
}

@Composable
private fun CourierSummaryCard(courier: Courier) {
    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = courier.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (courier.isAvailable) EmeraldSuccess.copy(alpha = 0.16f) else AmberPending.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (courier.isAvailable) EmeraldSuccess else AmberPending)
                ) {
                    Text(
                        text = if (courier.isAvailable) "متاح" else "غير متاح",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (courier.isAvailable) EmeraldSuccess else AmberPending,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "الهاتف: ${courier.phone} • الطلبات النشطة: ${courier.activeOrdersCount}",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryWhite
            )
            val coordsText = if (courier.isSharingLocation && courier.currentLat != null && courier.currentLng != null) {
                String.format(Locale.US, "مشاركة الموقع مفعّلة (%.5f , %.5f)", courier.currentLat, courier.currentLng)
            } else {
                "مشاركة الموقع متوقفة"
            }
            Text(
                text = coordsText,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSand
            )
        }
    }
}
