package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseConfig
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.AmberPending
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldTintSurface
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MutedSand
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SubtleGoldBorder

@Composable
fun SettingsScreen(
    onOpenCourierPortal: () -> Unit,
    onOpenAdminPortal: () -> Unit,
    onBackToStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSupabaseConfigured = SupabaseClient.isConfigured

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LuxuryCard(
                containerColor = GoldTintSurface,
                borderColor = RoyalGold.copy(alpha = 0.6f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "بوابات التشغيل والإدارة",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مخصصة للمندوبين وإدارة المتجر فقط عبر تسجيل دخول محمي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }
            }

            SettingsPortalCard(
                title = "واجهة المندوب",
                subtitle = "تسجيل الدخول برقم الهاتف، استقبال الطلبات المسندة، وتحديث حالة التوصيل والموقع",
                icon = Icons.Filled.DeliveryDining,
                onClick = onOpenCourierPortal,
                testTag = "settings_open_courier_button"
            )

            SettingsPortalCard(
                title = "واجهة المدير",
                subtitle = "إدارة الأقسام والمنتجات والأسعار والمخزون ومناطق التوصيل وحسابات المندوبين",
                icon = Icons.Filled.AdminPanelSettings,
                onClick = onOpenAdminPortal,
                testTag = "settings_open_admin_button"
            )

            LuxuryCard(containerColor = DeepCharcoal) {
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
                            text = "حالة الاتصال بقاعدة بيانات Supabase",
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryWhite
                        )
                        Text(
                            text = if (isSupabaseConfigured) {
                                "تم تهيئة الاتصال الآمن عبر متغيرات البيئة"
                            } else {
                                SupabaseConfig.configurationIssueMessage.ifBlank {
                                    "بانتظار إضافة SUPABASE_URL و SUPABASE_ANON_KEY في الأسرار"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (isSupabaseConfigured) EmeraldSuccess else AmberPending).copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isSupabaseConfigured) EmeraldSuccess else AmberPending
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSupabaseConfigured) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (isSupabaseConfigured) EmeraldSuccess else AmberPending,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSupabaseConfigured) "مهيأ" else "غير مكتمل",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSupabaseConfigured) EmeraldSuccess else AmberPending
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            GoldOutlinedButton(
                text = "العودة إلى واجهة الزبون",
                onClick = onBackToStore,
                icon = Icons.Filled.Storefront,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_back_to_store_button")
            )
        }
    }
}

@Composable
private fun SettingsPortalCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    LuxuryCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        borderColor = SubtleGoldBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldTintSurface)
                    .border(1.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = RoyalGold,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "فتح $title",
                tint = RoyalGold
            )
        }
    }
}
