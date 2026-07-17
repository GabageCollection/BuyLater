package com.buylater

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.buylater.core.notification.RefreshProductStatusScheduler
import com.buylater.core.notification.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class BuyLaterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        ReminderScheduler.schedule(this)
        RefreshProductStatusScheduler.schedule(this)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "购买提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "购物节、冷静期和价格提醒"
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "buy_later_reminders"
    }
}
