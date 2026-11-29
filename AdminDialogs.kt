package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.Category
import com.example.domain.model.Courier
import com.example.domain.model.DeliveryZone
import com.example.domain.model.Order
import com.example.domain.model.Product
import com.example.ui.components.GoldButton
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

@Composable
fun AssignCourierDialog(
    order: Order,
    couriers: List<Courier>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAssign: (String) -> Unit
) {
    var selectedCourierId by remember(order.id) {
        mutableStateOf(
            order.courierId
                ?: couriers.firstOrNull { it.isAvailable }?.id
                ?: couriers.firstOrNull()?.id.orEmpty()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        titleContentColor = ChampagneGold,
        textContentColor = IvoryWhite,
        title = {
            Text("إسناد الطلب #${order.orderNumber ?: order.id.take(8)} لمندوب")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الزبون: ${order.customerName} • ${order.zoneName ?: order.deliveryAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand
                )

                if (couriers.isEmpty()) {
                    Text(
                        text = "لا يوجد مندوبون مسجلون في النظام حالياً. أنشئ حساب مندوب أولاً من تبويب المندوبون.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RubyError
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(couriers, key = { it.id }) { courier ->
                            val isSelected = selectedCourierId == courier.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) GoldTintSurface else ElevatedCharcoal,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) RoyalGold else SubtleGoldBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedCourierId = courier.id }
                                    .testTag("assign_courier_option_${courier.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "مختار",
                                                tint = RoyalGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = courier.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = IvoryWhite,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${courier.phone} • طلبات نشطة: ${courier.activeOrdersCount}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedSand
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (courier.isAvailable) {
                                            EmeraldSuccess.copy(alpha = 0.16f)
                                        } else {
                                            AmberPending.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = if (courier.isAvailable) "متاح" else "غير متاح",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (courier.isAvailable) EmeraldSuccess else AmberPending,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "تأكيد الإسناد",
                onClick = { onAssign(selectedCourierId) },
                isLoading = isSaving,
                enabled = couriers.isNotEmpty() && selectedCourierId.isNotBlank(),
                modifier = Modifier.testTag("assign_courier_confirm_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MutedSand)
            }
        }
    )
}

@Composable
fun QuickPriceStockDialog(
    product: Product,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var priceText by remember(product.id) { mutableStateOf(product.priceIqd.toString()) }
    var stockText by remember(product.id) { mutableStateOf(product.stockQuantity.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        titleContentColor = ChampagneGold,
        textContentColor = IvoryWhite,
        title = { Text("تعديل السعر والمخزون") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { if (it.all(Char::isDigit)) priceText = it },
                    label = { Text("السعر بالدينار العراقي (عدد صحيح)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_edit_price_input"),
                    colors = adminInputColors()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val current = stockText.toIntOrNull() ?: 0
                            stockText = (current - 1).coerceAtLeast(0).toString()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(ElevatedCharcoal)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "إنقاص المخزون",
                            tint = ChampagneGold
                        )
                    }

                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { if (it.all(Char::isDigit)) stockText = it },
                        label = { Text("المخزون") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_edit_stock_input"),
                        colors = adminInputColors()
                    )

                    IconButton(
                        onClick = {
                            val current = stockText.toIntOrNull() ?: 0
                            stockText = (current + 1).toString()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(ElevatedCharcoal)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "زيادة المخزون",
                            tint = RoyalGold
                        )
                    }
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "حفظ التحديث",
                onClick = { onSave(priceText, stockText) },
                isLoading = isSaving,
                modifier = Modifier.testTag("quick_edit_save_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MutedSand)
            }
        }
    )
}

@Composable
fun CategoryFormDialog(
    initial: Category?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String?, Boolean, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 0).toString()) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        titleContentColor = ChampagneGold,
        textContentColor = IvoryWhite,
        title = { Text(if (initial == null) "إضافة قسم جديد" else "تعديل القسم") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القسم") },
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { if (it.all(Char::isDigit)) sortOrder = it },
                    label = { Text("ترتيب العرض") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminInputColors()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ظاهر للزبائن")
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = RoyalGold)
                    )
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "حفظ",
                onClick = { onSave(name, description, isActive, sortOrder) },
                isLoading = isSaving
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = MutedSand) }
        }
    )
}

@Composable
fun ProductFormDialog(
    initial: Product?,
    categories: List<Category>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String, String?, Boolean) -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.priceIqd?.toString().orEmpty()) }
    var stockText by remember { mutableStateOf(initial?.stockQuantity?.toString().orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        titleContentColor = ChampagneGold,
        textContentColor = IvoryWhite,
        title = { Text(if (initial == null) "إضافة منتج جديد" else "تعديل المنتج") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("اختر القسم", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                if (categories.isEmpty()) {
                    Text("يرجى إضافة قسم واحد على الأقل أولاً.", color = RubyError, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                                colors = adminChipColors()
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المنتج") },
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف المنتج (اختياري)") },
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { if (it.all(Char::isDigit)) priceText = it },
                    label = { Text("السعر بالدينار العراقي (عدد صحيح)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { if (it.all(Char::isDigit)) stockText = it },
                    label = { Text("الكمية في المخزون") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("رابط الصورة (اختياري)") },
                    singleLine = true,
                    colors = adminInputColors()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("متاح في المتجر")
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = RoyalGold)
                    )
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "حفظ",
                onClick = { onSave(selectedCategoryId, name, description, priceText, stockText, imageUrl, isActive) },
                isLoading = isSaving,
                enabled = categories.isNotEmpty()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = MutedSand) }
        }
    )
}

@Composable
fun ZoneFormDialog(
    initial: DeliveryZone?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var feeText by remember { mutableStateOf(initial?.feeIqd?.toString().orEmpty()) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        titleContentColor = ChampagneGold,
        textContentColor = IvoryWhite,
        title = { Text(if (initial == null) "إضافة منطقة توصيل" else "تعديل منطقة التوصيل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المنطقة") },
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { if (it.all(Char::isDigit)) feeText = it },
                    label = { Text("أجرة التوصيل بالدينار العراقي (عدد صحيح)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminInputColors()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المنطقة مفعّلة")
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = RoyalGold)
                    )
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "حفظ",
                onClick = { onSave(name, feeText, isActive) },
                isLoading = isSaving
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = MutedSand) }
        }
    )
}

@Composable
fun CreateCourierDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var initialPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCharcoal,
        titleContentColor = ChampagneGold,
        textContentColor = IvoryWhite,
        title = { Text("إنشاء حساب مندوب جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("اسم المندوب الكامل") },
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = adminInputColors()
                )
                OutlinedTextField(
                    value = initialPassword,
                    onValueChange = { initialPassword = it },
                    label = { Text("كلمة المرور الأولية (6 رموز فأكثر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = adminInputColors()
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = "إنشاء الحساب",
                onClick = { onCreate(fullName, phone, initialPassword) },
                isLoading = isSaving
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = MutedSand) }
        }
    )
}

@Composable
fun adminChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = RoyalGold,
    selectedLabelColor = ObsidianBlack,
    containerColor = ElevatedCharcoal,
    labelColor = IvoryWhite
)

@Composable
fun adminInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RoyalGold,
    unfocusedBorderColor = SubtleGoldBorder,
    focusedLabelColor = ChampagneGold,
    unfocusedLabelColor = MutedSand,
    focusedTextColor = IvoryWhite,
    unfocusedTextColor = IvoryWhite,
    focusedContainerColor = ElevatedCharcoal,
    unfocusedContainerColor = ElevatedCharcoal
)
