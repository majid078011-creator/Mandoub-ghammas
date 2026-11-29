package com.example.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.di.AppContainer
import com.example.ui.components.MandoobTopBar
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.CourierScreen
import com.example.ui.screens.CustomerScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.CourierViewModel
import com.example.ui.viewmodel.CustomerViewModel
import com.example.ui.viewmodel.OrderTrackingViewModel
import kotlinx.coroutines.delay

object AppRoutes {
    const val ROUTE_CUSTOMER = "customer"
    const val ROUTE_CHECKOUT = "checkout"
    const val ROUTE_ORDER_TRACKING = "order_tracking/{orderId}"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_COURIER = "courier"
    const val ROUTE_ADMIN = "admin"

    fun orderTrackingRoute(orderId: String): String = "order_tracking/$orderId"
}

@Composable
fun AppNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    pendingNotificationOrderId: String? = null,
    onNotificationOrderConsumed: () -> Unit = {}
) {
    val customerViewModel: CustomerViewModel = viewModel(
        factory = remember {
            CustomerViewModel.Factory(
                container.repository,
                container.locationHelper,
                container.notificationHelper,
                container.osmMapService
            )
        }
    )
    val courierViewModel: CourierViewModel = viewModel(
        factory = remember {
            CourierViewModel.Factory(
                container.repository,
                container.locationHelper,
                container.osmMapService
            )
        }
    )
    val adminViewModel: AdminViewModel = viewModel(
        factory = remember { AdminViewModel.Factory(container.repository) }
    )

    LaunchedEffect(pendingNotificationOrderId) {
        val targetOrderId = pendingNotificationOrderId ?: return@LaunchedEffect
        navController.popBackStack(
            route = navController.graph.findStartDestination().route ?: AppRoutes.ROUTE_CUSTOMER,
            inclusive = false
        )
        customerViewModel.openOrderFromNotification(targetOrderId)
        navController.navigate(AppRoutes.orderTrackingRoute(targetOrderId)) {
            launchSingleTop = true
        }
        onNotificationOrderConsumed()
    }

    val customerState by customerViewModel.uiState.collectAsStateWithLifecycle()
    val courierState by courierViewModel.uiState.collectAsStateWithLifecycle()
    val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()

    var splashDismissed by rememberSaveable { mutableStateOf(false) }
    var minSplashElapsed by remember { mutableStateOf(false) }
    var maxSplashTimeoutElapsed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(1150L)
        minSplashElapsed = true
    }
    LaunchedEffect(Unit) {
        delay(4500L)
        maxSplashTimeoutElapsed = true
    }
    LaunchedEffect(
        minSplashElapsed,
        maxSplashTimeoutElapsed,
        customerState.hasCompletedInitialLoad,
        pendingNotificationOrderId
    ) {
        if (!splashDismissed) {
            if (pendingNotificationOrderId != null) {
                splashDismissed = true
            } else if (minSplashElapsed && (customerState.hasCompletedInitialLoad || maxSplashTimeoutElapsed)) {
                splashDismissed = true
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.ROUTE_CUSTOMER

    val (topTitle, topSubtitle) = when {
        currentRoute == AppRoutes.ROUTE_CHECKOUT -> "إتمام الطلب" to "تأكيد العنوان وإرسال الطلب"
        currentRoute.startsWith("order_tracking/") -> "تتبع الطلب المباشر" to "تحديث لحظي لموقع المندوب وحالة الطلب"
        currentRoute == AppRoutes.ROUTE_SETTINGS -> "الضبط" to "بوابات المندوب والمدير"
        currentRoute == AppRoutes.ROUTE_COURIER -> if (courierState.session == null) {
            "تسجيل دخول المندوب" to "التحقق من بيانات المندوب"
        } else {
            "واجهة المندوب" to "استلام وتوصيل الطلبات"
        }
        currentRoute == AppRoutes.ROUTE_ADMIN -> "واجهة المدير" to "إدارة المتجر والمندوبين"
        else -> "مندوب غماس" to "متجر وتوصيل فوري"
    }

    val isCustomerRoot = currentRoute == AppRoutes.ROUTE_CUSTOMER

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        MandoobTopBar(
            title = topTitle,
            subtitle = topSubtitle,
            showBackButton = !isCustomerRoot,
            onBackClick = { navController.popBackStack() },
            showSettingsAction = isCustomerRoot,
            onSettingsClick = {
                navController.navigate(AppRoutes.ROUTE_SETTINGS) {
                    launchSingleTop = true
                }
            },
            onRefreshClick = when (currentRoute) {
                AppRoutes.ROUTE_CUSTOMER -> ({ customerViewModel.refreshAll() })
                AppRoutes.ROUTE_COURIER -> if (courierState.session != null) {
                    ({ courierViewModel.refreshDashboard() })
                } else null
                AppRoutes.ROUTE_ADMIN -> ({ adminViewModel.refreshAll() })
                else -> null
            },
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
        )

        NavHost(
            navController = navController,
            startDestination = AppRoutes.ROUTE_CUSTOMER,
            modifier = Modifier.weight(1f),
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(260)
                ) + fadeIn(animationSpec = tween(220))
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(220)
                ) + fadeOut(animationSpec = tween(180))
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(260)
                ) + fadeIn(animationSpec = tween(220))
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220)
                ) + fadeOut(animationSpec = tween(180))
            }
        ) {
            composable(route = AppRoutes.ROUTE_CUSTOMER) {
                CustomerScreen(
                    uiState = customerState,
                    viewModel = customerViewModel,
                    onOpenCheckout = {
                        customerViewModel.clearCheckoutError()
                        navController.navigate(AppRoutes.ROUTE_CHECKOUT) {
                            launchSingleTop = true
                        }
                    },
                    onOpenOrderTracking = { orderId ->
                        navController.navigate(AppRoutes.orderTrackingRoute(orderId)) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(route = AppRoutes.ROUTE_CHECKOUT) {
                CheckoutScreen(
                    uiState = customerState,
                    viewModel = customerViewModel,
                    onBackToCart = {
                        customerViewModel.clearCheckoutError()
                        navController.popBackStack()
                    },
                    onOrderCreated = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = AppRoutes.ROUTE_ORDER_TRACKING,
                arguments = listOf(navArgument("orderId") { type = NavType.StringType })
            ) { backStackEntryArg ->
                val orderId = backStackEntryArg.arguments?.getString("orderId").orEmpty()
                val trackingViewModel: OrderTrackingViewModel = viewModel(
                    key = "order_tracking_$orderId",
                    factory = remember(orderId) {
                        OrderTrackingViewModel.Factory(
                            orderId = orderId,
                            repository = container.repository,
                            osmMapService = container.osmMapService,
                            notificationHelper = container.notificationHelper
                        )
                    }
                )
                val trackingState by trackingViewModel.uiState.collectAsStateWithLifecycle()
                OrderTrackingScreen(
                    uiState = trackingState,
                    viewModel = trackingViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(route = AppRoutes.ROUTE_SETTINGS) {
                SettingsScreen(
                    onOpenCourierPortal = {
                        navController.navigate(AppRoutes.ROUTE_COURIER) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAdminPortal = {
                        navController.navigate(AppRoutes.ROUTE_ADMIN) {
                            launchSingleTop = true
                        }
                    },
                    onBackToStore = {
                        navController.popBackStack(
                            route = navController.graph.findStartDestination().route
                                ?: AppRoutes.ROUTE_CUSTOMER,
                            inclusive = false
                        )
                    }
                )
            }

            composable(route = AppRoutes.ROUTE_COURIER) {
                CourierScreen(
                    uiState = courierState,
                    viewModel = courierViewModel
                )
            }

            composable(route = AppRoutes.ROUTE_ADMIN) {
                AdminScreen(
                    uiState = adminState,
                    viewModel = adminViewModel
                )
            }
        }
    }

        AnimatedVisibility(
            visible = !splashDismissed,
            exit = fadeOut(animationSpec = tween(420)) +
                scaleOut(targetScale = 1.04f, animationSpec = tween(420))
        ) {
            SplashScreen(isSupabaseConfigured = customerState.isSupabaseConfigured)
        }
    }
}
