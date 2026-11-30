package dev.pranav.reef.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.pranav.reef.R
import java.text.DateFormat
import java.util.Date

/**
 * Ongoing countdown notification shown while a Mindful Launch app is unlocked.
 * Requested as a promoted ongoing notification, so on Android 16+ the countdown
 * also appears as a chip in the status bar.
 */
object MindfulUnlockNotifier {
    private const val NOTIFICATION_ID_BASE = 7000

    private fun notificationId(pkg: String) = NOTIFICATION_ID_BASE + pkg.hashCode()

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(MINDFUL_UNLOCK_CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                MINDFUL_UNLOCK_CHANNEL_ID,
                context.getString(R.string.mindful_unlock_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.mindful_unlock_channel_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
        )
    }

    fun show(context: Context, pkg: String, unlockedUntil: Long) {
        val remaining = unlockedUntil - System.currentTimeMillis()
        if (remaining <= 0) return
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)

        val pm = context.packageManager
        val appName = try {
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg
        }

        val contentIntent = pm.getLaunchIntentForPackage(pkg)?.let {
            PendingIntent.getActivity(
                context,
                notificationId(pkg),
                it,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val lockTime = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(unlockedUntil))

        val notification = NotificationCompat.Builder(context, MINDFUL_UNLOCK_CHANNEL_ID)
            .setSmallIcon(R.drawable.hourglass)
            .setContentTitle(context.getString(R.string.mindful_unlock_notification_title, appName))
            .setContentText(context.getString(R.string.mindful_unlock_notification_text, lockTime))
            .setWhen(unlockedUntil)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(remaining)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setRequestPromotedOngoing(true)
            .apply { contentIntent?.let(::setContentIntent) }
            .build()

        NotificationManagerCompat.from(context).notify(notificationId(pkg), notification)
    }

    fun cancel(context: Context, pkg: String) {
        NotificationManagerCompat.from(context).cancel(notificationId(pkg))
    }
}
