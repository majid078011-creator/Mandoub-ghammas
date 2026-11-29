package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.IqdFormatter
import com.example.domain.model.OrderStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LuxuryCard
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
import com.example.ui.viewmodel.AdminAnalyticsSummary
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.DailyOrderMetric
import com.example.ui.viewmodel.WeeklySalesMetric
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.common.shape.CorneredShape
import kotlin.math.roundToLong

private enum class AnalyticsPeriodFilter(val labelAr: String) {
    ALL("الكل (يومي + أسبوعي)"),
    DAILY("المبيعات اليومية"),
    WEEKLY("المبيعات الأسبوعية")
}

@Composable
fun AdminAnalyticsScreen(
    uiState: AdminUiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(uiState.orders) { uiState.analyticsSummary }
    var selectedFilter by rememberSaveable { mutableStateOf(AnalyticsPeriodFilter.ALL) }

    if (uiState.orders.isEmpty()) {
        EmptyStatePanel(
            title = "لا توجد بيانات طلبات لعرض الرسوم البيانية",
            subtitle = "بمجرد تسجيل طلبات في النظام ستظهر هنا رسوم المبيعات اليومية والأسبوعية بالدينار العراقي.",
            actionText = "تحديث البيانات",
            onAction = onRefresh,
            modifier = modifier
        )
        return
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("admin_analytics_list"),
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SalesKpiOverviewCard(summary = summary)
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AnalyticsPeriodFilter.entries) { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.labelAr) },
                            modifier = Modifier.testTag("analytics_filter_${filter.name.lowercase()}"),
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

            item {
                AnimatedContent(
                    targetState = selectedFilter,
                    transitionSpec = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180))
                    },
                    label = "analytics_period_transition"
                ) { activeFilter ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (activeFilter != AnalyticsPeriodFilter.WEEKLY && summary.dailyMetrics.isNotEmpty()) {
                            DailySalesIqdChartCard(dailyMetrics = summary.dailyMetrics)
                            DailyOrdersCountChartCard(dailyMetrics = summary.dailyMetrics)
                        }

                        if (activeFilter != AnalyticsPeriodFilter.DAILY && summary.weeklyMetrics.isNotEmpty()) {
                            WeeklySalesIqdChartCard(
                                weeklyMetrics = summary.weeklyMetrics,
                                weeklyGrowthPercent = summary.weeklyGrowthPercent
                            )
                        }
                    }
                }
            }

            item {
                SalesStatusBreakdownCard(summary = summary)
            }
        }
    }
}

@Composable
private fun SalesKpiOverviewCard(summary: AdminAnalyticsSummary) {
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
                        text = "لوحة إحصائيات المبيعات (د.ع)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                summary.weeklyGrowthPercent?.let { growth ->
                    val isPositive = growth >= 0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (isPositive) EmeraldSuccess else RubyError).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (isPositive) EmeraldSuccess else RubyError)
                    ) {
                        Text(
                            text = if (isPositive) "+$growth% أسبوعياً" else "$growth% أسبوعياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPositive) EmeraldSuccess else RubyError,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiBox(
                    title = "مبيعات اليوم",
                    value = IqdFormatter.format(summary.todaySalesIqd),
                    accent = ChampagneGold,
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    title = "مبيعات هذا الأسبوع",
                    value = IqdFormatter.format(summary.thisWeekSalesIqd),
                    accent = RoyalGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiBox(
                    title = "المبيعات المكتملة",
                    value = IqdFormatter.format(summary.totalCompletedSalesIqd),
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    title = "مبيعات قيد التنفيذ",
                    value = IqdFormatter.format(summary.totalActiveSalesIqd),
                    accent = AmberPending,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiBox(
                    title = "متوسط قيمة الطلب",
                    value = IqdFormatter.format(summary.averageOrderValueIqd),
                    accent = ChampagneGold,
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    title = "نسبة التوصيل المكتمل",
                    value = "${summary.completionRatePercent}%",
                    accent = SkyInfo,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KpiBox(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, SubtleGoldBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSand
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DailySalesIqdChartCard(dailyMetrics: List<DailyOrderMetric>) {
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(dailyMetrics) {
        modelProducer.runTransaction {
            lineSeries {
                series(dailyMetrics.map { it.totalSalesIqd })
            }
        }
    }

    val bottomFormatter = remember(dailyMetrics) {
        CartesianValueFormatter { _, value, _ ->
            val index = value.toInt()
            dailyMetrics.getOrNull(index)?.displayLabel ?: ""
        }
    }
    val startFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            formatCompactIqdAxis(value.roundToLong())
        }
    }

    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_sales_iqd_chart_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.TrendingUp,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "المبيعات اليومية بالدينار العراقي (آخر 7 أيام)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "إجمالي آخر 7 أيام: ${IqdFormatter.format(dailyMetrics.sumOf { it.totalSalesIqd })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(
                            lineProvider = LineCartesianLayer.LineProvider.series(
                                LineCartesianLayer.Line(
                                    fill = LineCartesianLayer.LineFill.single(fill(ChampagneGold)),
                                    areaFill = LineCartesianLayer.AreaFill.single(
                                        fill(RoyalGold.copy(alpha = 0.22f))
                                    )
                                )
                            )
                        ),
                        startAxis = VerticalAxis.rememberStart(valueFormatter = startFormatter),
                        bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter)
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
            }
        }
    }
}

@Composable
private fun WeeklySalesIqdChartCard(
    weeklyMetrics: List<WeeklySalesMetric>,
    weeklyGrowthPercent: Int?
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(weeklyMetrics) {
        modelProducer.runTransaction {
            columnSeries {
                series(weeklyMetrics.map { it.totalSalesIqd })
                series(weeklyMetrics.map { it.deliveredSalesIqd })
            }
        }
    }

    val bottomFormatter = remember(weeklyMetrics) {
        CartesianValueFormatter { _, value, _ ->
            val index = value.toInt()
            weeklyMetrics.getOrNull(index)?.displayLabel ?: ""
        }
    }
    val startFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            formatCompactIqdAxis(value.roundToLong())
        }
    }

    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_sales_iqd_chart_card")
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
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "المبيعات الأسبوعية بالدينار العراقي (آخر 4 أسابيع)",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "إجمالي 4 أسابيع: ${IqdFormatter.format(weeklyMetrics.sumOf { it.totalSalesIqd })}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }
                if (weeklyGrowthPercent != null) {
                    Text(
                        text = if (weeklyGrowthPercent >= 0) "+$weeklyGrowthPercent%" else "$weeklyGrowthPercent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (weeklyGrowthPercent >= 0) EmeraldSuccess else RubyError,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendPill(color = RoyalGold, label = "إجمالي المبيعات")
                LegendPill(color = EmeraldSuccess, label = "المبيعات المكتملة")
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberColumnCartesianLayer(
                            columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                                rememberLineComponent(
                                    fill = fill(RoyalGold),
                                    thickness = 16.dp,
                                    shape = CorneredShape.rounded(
                                        topLeftPercent = 28,
                                        topRightPercent = 28
                                    )
                                ),
                                rememberLineComponent(
                                    fill = fill(EmeraldSuccess),
                                    thickness = 16.dp,
                                    shape = CorneredShape.rounded(
                                        topLeftPercent = 28,
                                        topRightPercent = 28
                                    )
                                )
                            )
                        ),
                        startAxis = VerticalAxis.rememberStart(valueFormatter = startFormatter),
                        bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter)
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }

            HorizontalDivider(color = SubtleGoldBorder)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeklyMetrics.reversed().forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${week.displayLabel} (${week.rangeLabel}) • ${week.orderCount} طلب",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                        Text(
                            text = IqdFormatter.format(week.totalSalesIqd),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyOrdersCountChartCard(dailyMetrics: List<DailyOrderMetric>) {
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(dailyMetrics) {
        modelProducer.runTransaction {
            columnSeries {
                series(dailyMetrics.map { it.orderCount })
            }
        }
    }

    val bottomFormatter = remember(dailyMetrics) {
        CartesianValueFormatter { _, value, _ ->
            val index = value.toInt()
            dailyMetrics.getOrNull(index)?.displayLabel ?: ""
        }
    }
    val startFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            value.roundToLong().toString()
        }
    }

    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_orders_chart_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = RoyalGold,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "عدد الطلبات اليومية (آخر 7 أيام)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "إجمالي الطلبات غير الملغاة: ${dailyMetrics.sumOf { it.orderCount }} طلب",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberColumnCartesianLayer(
                            columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                                rememberLineComponent(
                                    fill = fill(RoyalGold),
                                    thickness = 18.dp,
                                    shape = CorneredShape.rounded(
                                        topLeftPercent = 30,
                                        topRightPercent = 30
                                    )
                                )
                            )
                        ),
                        startAxis = VerticalAxis.rememberStart(valueFormatter = startFormatter),
                        bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter)
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
            }
        }
    }
}

@Composable
private fun LegendPill(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSand
        )
    }
}

private fun formatCompactIqdAxis(amount: Long): String {
    return when {
        amount >= 1_000_000L -> "${amount / 1_000_000L}M"
        amount >= 1_000L -> "${amount / 1_000L}K"
        else -> amount.toString()
    }
}

@Composable
private fun SalesStatusBreakdownCard(summary: AdminAnalyticsSummary) {
    val maxSales = (summary.statusBreakdown.maxOfOrNull { it.totalIqd } ?: 1L).coerceAtLeast(1L)

    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_status_breakdown_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "حالة المبيعات حسب مراحل الطلب (د.ع)",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider(color = SubtleGoldBorder)

            summary.statusBreakdown.forEach { metric ->
                val barColor = when (metric.status) {
                    OrderStatus.PENDING_ASSIGNMENT -> AmberPending
                    OrderStatus.ASSIGNED -> SkyInfo
                    OrderStatus.PREPARING -> RoyalGold
                    OrderStatus.ON_THE_WAY -> ChampagneGold
                    OrderStatus.DELIVERED -> EmeraldSuccess
                    OrderStatus.CANCELLED -> RubyError
                }
                val fraction = (metric.totalIqd.toFloat() / maxSales.toFloat()).coerceIn(0f, 1f)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barColor)
                            )
                            Text(
                                text = "${metric.status.labelAr} (${metric.count})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryWhite
                            )
                        }
                        Text(
                            text = IqdFormatter.format(metric.totalIqd),
                            style = MaterialTheme.typography.labelLarge,
                            color = barColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { fraction },
                        color = barColor,
                        trackColor = DeepCharcoal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            if (summary.totalCancelledSalesIqd > 0L) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "قيمة الطلبات الملغاة: ${IqdFormatter.format(summary.totalCancelledSalesIqd)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RubyError
                )
            }
        }
    }
}
