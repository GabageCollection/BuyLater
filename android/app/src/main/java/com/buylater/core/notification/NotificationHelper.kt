package com.buylater.core.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.buylater.BuyLaterApplication
import com.buylater.R
import com.buylater.MainActivity

object NotificationHelper {
    /**
     * 展示一条提醒通知。
     *
     * @param productId 关联的商品 id。传入时 notificationId 由"通知类型 + 商品"共同决定，
     *                  不同商品的同类提醒不会互相覆盖；不传则按标题聚合（如购物节汇总提醒）。
     */
    fun showReminder(context: Context, title: String, body: String, productId: String? = null): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return false

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val channel = context.getSystemService(android.app.NotificationManager::class.java)
            ?.getNotificationChannel(BuyLaterApplication.CHANNEL_ID)
        if (channel?.importance == android.app.NotificationManager.IMPORTANCE_NONE) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_PRODUCT_ID, productId)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, productId?.hashCode() ?: title.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, BuyLaterApplication.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        // 通知 id：按"通知类型（标题）+ 商品"区分，避免不同商品的同类提醒互相覆盖
        val notificationId = if (productId != null) {
            31 * title.hashCode() + productId.hashCode()
        } else {
            title.hashCode()
        }
        NotificationManagerCompat.from(context).notify(notificationId, notification)
        return true
    }

    const val EXTRA_PRODUCT_ID = "com.buylater.extra.PRODUCT_ID"
}
