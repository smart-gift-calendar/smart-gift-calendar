package com.smartgiftcalendar.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.models.BIRTHDAY_REMINDER_DAYS
import com.smartgiftcalendar.app.domain.repository_interfaces.BirthdayRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Posts a local notification for every cached birthday that is due today or within
 * [BIRTHDAY_REMINDER_DAYS] days. The list comes from [BirthdayRepository], so it reflects the
 * same Room rows the calendar shows.
 */
@Singleton
class ReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BirthdayRepository
) {
    private companion object {
        const val CHANNEL_ID = "birthday_reminders"
    }

    suspend fun showDueReminders() {
        val reminders = repository.observeEvents().first()
            .mapNotNull { event ->
                val days = event.daysUntil()
                if (days == 0L || days == BIRTHDAY_REMINDER_DAYS) event to days else null
            }
            .sortedBy { (_, days) -> days }
        if (reminders.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        createChannel()
        val manager = NotificationManagerCompat.from(context)
        reminders.forEachIndexed { index, (event, days) ->
            // Localized reminder text for 3 days before or birthday day.
            val message = if (days == 0L) {
                context.getString(R.string.reminder_today, event.name)
            } else {
                context.getString(R.string.reminder_three_days, event.name)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
                .setContentTitle(context.getString(R.string.notification_title))
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            manager.notify(1000 + index, notification)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
