package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.UserRole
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
import com.example.ui.theme.WarmBronzeGold

@Composable
fun MandoobTopBar(
    title: String,
    subtitle: String?,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    showSettingsAction: Boolean,
    onSettingsClick: () -> Unit,
    onRefreshClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepCharcoal,
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedContent(
                        targetState = showBackButton,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            )) togetherWith (fadeOut(animationSpec = tween(160)) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(160)
                            ))
                        },
                        label = "top_bar_leading_transition"
                    ) { isBack ->
                        if (isBack) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("top_bar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = ChampagneGold
                                )
                            }
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.icon_mandoob_foreground),
                                contentDescription = "شعار مندوب غماس",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, RoyalGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = title to subtitle,
                        transitionSpec = {
                            (slideInVertically(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                initialOffsetY = { it / 3 }
                            ) + fadeIn(animationSpec = tween(220))) togetherWith (slideOutVertically(
                                animationSpec = tween(180),
                                targetOffsetY = { -it / 3 }
                            ) + fadeOut(animationSpec = tween(160)))
                        },
                        label = "top_bar_title_transition"
                    ) { (animatedTitle, animatedSubtitle) ->
                        Column {
                            Text(
                                text = animatedTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!animatedSubtitle.isNullOrBlank()) {
                                Text(
                                    text = animatedSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSand,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(
                        visible = onRefreshClick != null,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.85f, animationSpec = tween(200)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f, animationSpec = tween(150))
                    ) {
                        IconButton(
                            onClick = { onRefreshClick?.invoke() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("global_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث البيانات",
                                tint = RoyalGold
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSettingsAction,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.85f, animationSpec = tween(200)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f, animationSpec = tween(150))
                    ) {
                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_icon_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "الضبط",
                                tint = ChampagneGold
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = SubtleGoldBorder)
        }
    }
}

@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SubtleGoldBorder,
    containerColor: Color = ElevatedCharcoal,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RoyalGold,
            contentColor = ObsidianBlack,
            disabledContainerColor = SubtleGoldBorder,
            disabledContentColor = MutedSand
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = ObsidianBlack
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GoldOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (enabled) RoyalGold else SubtleGoldBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = ChampagneGold,
            disabledContentColor = MutedSand
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SupabaseSetupBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    LuxuryCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = AmberPending.copy(alpha = 0.65f),
        containerColor = GoldTintSurface
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = "تنبيه إعداد قاعدة البيانات",
                tint = AmberPending,
                modifier = Modifier.size(26.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "إعداد الاتصال بقاعدة بيانات Supabase",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryWhite
                )
            }
        }
    }
}

@Composable
fun OrderStatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (status) {
        OrderStatus.PENDING_ASSIGNMENT -> AmberPending
        OrderStatus.ASSIGNED -> SkyInfo
        OrderStatus.PREPARING -> RoyalGold
        OrderStatus.ON_THE_WAY -> ChampagneGold
        OrderStatus.DELIVERED -> EmeraldSuccess
        OrderStatus.CANCELLED -> RubyError
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = badgeColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
    ) {
        Text(
            text = status.labelAr,
            style = MaterialTheme.typography.labelMedium,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun OrderStepProgress(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    if (status == OrderStatus.CANCELLED) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                        imageVector = Icons.Filled.Cancel,
                        contentDescription = null,
                        tint = RubyError,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "تم إلغاء الطلب",
                        style = MaterialTheme.typography.labelMedium,
                        color = RubyError,
                        fontWeight = FontWeight.Bold
                    )
                }
                OrderStatusBadge(status = status)
            }
            LinearProgressIndicator(
                progress = { 1f },
                color = RubyError,
                trackColor = DeepCharcoal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .testTag("order_progress_bar_cancelled")
            )
        }
        return
    }

    val stages = listOf(
        "بانتظار التجهيز",
        "قيد التجهيز",
        "جاري التوصيل",
        "تم الوصول"
    )
    val activeStageIndex = when (status) {
        OrderStatus.PENDING_ASSIGNMENT, OrderStatus.ASSIGNED -> 0
        OrderStatus.PREPARING -> 1
        OrderStatus.ON_THE_WAY -> 2
        OrderStatus.DELIVERED -> 3
        OrderStatus.CANCELLED -> 0
    }
    val targetFraction = when (status) {
        OrderStatus.PENDING_ASSIGNMENT -> 0.20f
        OrderStatus.ASSIGNED -> 0.30f
        OrderStatus.PREPARING -> 0.55f
        OrderStatus.ON_THE_WAY -> 0.80f
        OrderStatus.DELIVERED -> 1.0f
        OrderStatus.CANCELLED -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 450),
        label = "order_progress_anim"
    )

    val stageIcon = when (activeStageIndex) {
        0 -> Icons.Filled.HourglassTop
        1 -> Icons.Filled.Inventory2
        2 -> Icons.Filled.LocalShipping
        else -> Icons.Filled.CheckCircle
    }
    val accentColor = if (status == OrderStatus.DELIVERED) EmeraldSuccess else RoyalGold
    val currentStageTitle = when (status) {
        OrderStatus.PENDING_ASSIGNMENT -> "بانتظار التجهيز"
        OrderStatus.ASSIGNED -> "تم إسناد المندوب • بانتظار التجهيز"
        OrderStatus.PREPARING -> "قيد التجهيز"
        OrderStatus.ON_THE_WAY -> "جاري التوصيل (في الطريق)"
        OrderStatus.DELIVERED -> "تم الوصول (تم التوصيل)"
        OrderStatus.CANCELLED -> "ملغي"
    }
    val progressPercent = (targetFraction * 100).toInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = stageIcon,
                    contentDescription = currentStageTitle,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = currentStageTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (status == OrderStatus.DELIVERED) EmeraldSuccess else ChampagneGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$progressPercent%",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            color = accentColor,
            trackColor = DeepCharcoal,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .border(0.5.dp, SubtleGoldBorder, RoundedCornerShape(999.dp))
                .testTag("order_progress_bar_${status.apiValue}")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            stages.forEachIndexed { index, label ->
                val reached = index <= activeStageIndex
                val isCurrent = index == activeStageIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 20.dp else 16.dp)
                            .clip(CircleShape)
                            .background(if (reached) accentColor else ObsidianBlack)
                            .border(
                                width = 1.5.dp,
                                color = if (reached) ChampagneGold else SubtleGoldBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (reached) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = label,
                                tint = ObsidianBlack,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isCurrent && status == OrderStatus.DELIVERED -> EmeraldSuccess
                            isCurrent -> ChampagneGold
                            reached -> IvoryWhite
                            else -> MutedSand
                        },
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LuxuryCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = DeepCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_state_emblem),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, SubtleGoldBorder, RoundedCornerShape(24.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSand,
                textAlign = TextAlign.Center
            )
            if (actionText != null && onAction != null) {
                GoldOutlinedButton(text = actionText, onClick = onAction)
            }
        }
    }
}

@Composable
fun OrderCardView(
    order: Order,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    footerContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    LuxuryCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "طلب #${order.orderNumber ?: order.id.take(8)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    if (!order.createdAt.isNullOrBlank()) {
                        Text(
                            text = order.createdAt.take(16).replace("T", " "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }
                OrderStatusBadge(status = order.status)
            }

            HorizontalDivider(color = SubtleGoldBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "الزبون: ${order.customerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryWhite
                    )
                    Text(
                        text = "الهاتف: ${order.customerPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = listOfNotNull(order.zoneName, order.deliveryAddress)
                                .filter { it.isNotBlank() }
                                .joinToString(" — "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!order.courierName.isNullOrBlank()) {
                Surface(
                    color = GoldTintSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SubtleGoldBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المندوب: ${order.courierName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold
                        )
                        if (!order.courierPhone.isNullOrBlank()) {
                            Text(
                                text = order.courierPhone,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalGold
                            )
                        }
                    }
                }
            }

            if (order.items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.productName} × ${item.quantity}",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryWhite,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = IqdFormatter.format(item.lineTotalIqd),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSand
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SubtleGoldBorder)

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
                        imageVector = Icons.Filled.Payments,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "نقداً عند الاستلام",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSand
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "أجرة التوصيل: ${IqdFormatter.format(order.deliveryFeeIqd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                    Text(
                        text = "الإجمالي: ${IqdFormatter.format(order.totalIqd)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (footerContent != null) {
                Spacer(modifier = Modifier.height(4.dp))
                footerContent()
            }
        }
    }
}
