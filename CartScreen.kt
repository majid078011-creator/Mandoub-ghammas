package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.domain.model.CartItem
import com.example.domain.model.IqdFormatter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.GoldTintSurface
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MutedSand
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RubyError
import com.example.ui.theme.SubtleGoldBorder
import com.example.ui.viewmodel.CustomerUiState

@Composable
fun CartScreen(
    uiState: CustomerUiState,
    onIncrementItem: (String) -> Unit,
    onDecrementItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onBrowseStore: () -> Unit,
    onProceedToCheckout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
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
            Column {
                Text(
                    text = "سلة المشتريات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.cartItems.isNotEmpty()) {
                    Text(
                        text = "${uiState.cartItems.size} أصناف • ${uiState.cartCount} قطعة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }

            if (uiState.cartItems.isNotEmpty()) {
                GoldOutlinedButton(
                    text = "إفراغ السلة",
                    onClick = { showClearConfirm = true },
                    icon = Icons.Filled.DeleteOutline,
                    modifier = Modifier.testTag("clear_cart_button")
                )
            }
        }

        if (uiState.cartItems.isEmpty()) {
            EmptyStatePanel(
                title = "سلة المشتريات فارغة",
                subtitle = "تصفح الأقسام والمنتجات وأضف ما تحتاجه إلى سلتك بسهولة.",
                actionText = "تصفح المتجر",
                onAction = onBrowseStore
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("cart_items_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.cartItems, key = { it.product.id }) { item ->
                    CartItemRowCard(
                        item = item,
                        onIncrement = { onIncrementItem(item.product.id) },
                        onDecrement = { onDecrementItem(item.product.id) },
                        onRemove = { onRemoveItem(item.product.id) }
                    )
                }
            }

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
                        Text(
                            text = "مجموع المنتجات (${uiState.cartCount} قطعة)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSand
                        )
                        Text(
                            text = IqdFormatter.format(uiState.cartSubtotalIqd),
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = SubtleGoldBorder)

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
                            text = "الدفع نقداً عند الاستلام • تُضاف أجرة التوصيل حسب المنطقة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }

                    GoldButton(
                        text = "إتمام الطلب",
                        onClick = onProceedToCheckout,
                        icon = Icons.Filled.LocalShipping,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("proceed_checkout_button")
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = DeepCharcoal,
            titleContentColor = ChampagneGold,
            textContentColor = IvoryWhite,
            title = { Text("إفراغ سلة المشتريات") },
            text = { Text("هل تريد حذف جميع المنتجات من السلة؟") },
            confirmButton = {
                GoldButton(
                    text = "نعم، إفراغ السلة",
                    onClick = {
                        showClearConfirm = false
                        onClearCart()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("إلغاء", color = MutedSand)
                }
            }
        )
    }
}

@Composable
private fun CartItemRowCard(
    item: CartItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    val canIncrement = item.quantity < item.product.stockQuantity

    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${item.product.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DeepCharcoal)
                        .border(1.dp, SubtleGoldBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.product.imageUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = item.product.imageUrl,
                            contentDescription = item.product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = {
                                CircularProgressIndicator(
                                    color = RoyalGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            error = {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingBag,
                                    contentDescription = item.product.name,
                                    tint = RoyalGold.copy(alpha = 0.7f)
                                )
                            }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = item.product.name,
                            tint = RoyalGold.copy(alpha = 0.7f)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = item.product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "سعر القطعة: ${IqdFormatter.format(item.product.priceIqd)} • المتاح: ${item.product.stockQuantity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("remove_cart_item_${item.product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "حذف ${item.product.name} من السلة",
                        tint = RubyError
                    )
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
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(DeepCharcoal)
                            .testTag("decrement_cart_item_${item.product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "إنقاص الكمية",
                            tint = ChampagneGold
                        )
                    }
                    Text(
                        text = "${item.quantity}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = onIncrement,
                        enabled = canIncrement,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(DeepCharcoal)
                            .testTag("increment_cart_item_${item.product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "زيادة الكمية",
                            tint = if (canIncrement) RoyalGold else MutedSand
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "الإجمالي الفرعي",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSand
                    )
                    Text(
                        text = IqdFormatter.format(item.lineTotalIqd),
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
