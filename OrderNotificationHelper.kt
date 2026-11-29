package com.example.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.IqdFormatter
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus

class OrderNotificationHelper(private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تحديثات حالة الطلب",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات فورية عند تحرك المندوب بالطلب أو إتمام التوصيل"
                    enableVibration(true)
                    enableLights(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyOrderStatusChanged(order: Order): Boolean {
        if (order.status != OrderStatus.ON_THE_WAY && order.status != OrderStatus.DELIVERED) {
            return false
        }
        ensureChannel()
        if (!hasNotificationPermission()) {
            return false
        }
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) {
            return false
        }

        val orderCode = order.orderNumber?.takeIf { it.isNotBlank() } ?: order.id.take(8)
        val (title, body) = when (order.status) {
            OrderStatus.ON_THE_WAY -> {
                val courierPart = order.courierName?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                "طلبك #$orderCode في الطريق إليك" to
                    "انطلق المندوب$courierPart لتوصيل طلبك إلى ${order.deliveryAddress}."
            }
            OrderStatus.DELIVERED -> {
                "تم توصيل طلبك #$orderCode بنجاح" to
                    "شكراً لطلبك من متجر مندوب غماس. المبلغ الإجمالي: ${IqdFormatter.format(order.totalIqd)}."
            }
            else -> return false
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ORDER_ID, order.id)
        }
        val requestCode = (order.id + ":" + order.status.apiValue).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_order)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(GOLD_ACCENT_ARGB)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            manager.notify(requestCode, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        const val CHANNEL_ID = "order_status_updates"
        const val EXTRA_ORDER_ID = "extra_open_order_id"
        private const val GOLD_ACCENT_ARGB = 0xFFD4AF37.toInt()
    }
}
