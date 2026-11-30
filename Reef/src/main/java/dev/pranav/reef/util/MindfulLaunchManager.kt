package dev.pranav.reef.util

import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MindfulLaunchManager {

    fun isEnabled(): Boolean {
        return prefs.getBoolean("mindful_launch_enabled", false)
    }

    fun getDurationSeconds(pkg: String? = null): Int {
        val defaultDuration = prefs.getInt("mindful_launch_duration", 10)
        val appKey = pkg?.let(::durationKey)
        return if (appKey != null && prefs.contains(appKey)) {
            prefs.getInt(appKey, defaultDuration)
        } else {
            defaultDuration
        }
    }

    fun getWarningMessage(pkg: String? = null): String {
        val defaultMessage = prefs.getString("mindful_launch_warning", "") ?: ""
        val appKey = pkg?.let(::warningMessageKey)
        return if (appKey != null && prefs.contains(appKey)) {
            prefs.getString(appKey, defaultMessage) ?: defaultMessage
        } else {
            defaultMessage
        }
    }

    fun isLimitEnabled(pkg: String? = null): Boolean {
        val defaultEnabled = prefs.getBoolean("mindful_launch_limit_enabled", false)
        val appKey = pkg?.let(::limitEnabledKey)
        return if (appKey != null && prefs.contains(appKey)) {
            prefs.getBoolean(appKey, defaultEnabled)
        } else {
            defaultEnabled
        }
    }

    fun getLimitCount(pkg: String? = null): Int {
        val defaultLimit = prefs.getInt("mindful_launch_limit_count", 5)
        val appKey = pkg?.let(::limitCountKey)
        return if (appKey != null && prefs.contains(appKey)) {
            prefs.getInt(appKey, defaultLimit)
        } else {
            defaultLimit
        }
    }

    fun getMaxUnlockMinutes(pkg: String? = null): Int {
        val defaultMax = prefs.getInt(
            "mindful_launch_max_unlock_minutes",
            MindfulUnlockPolicy.DEFAULT_MAX_MINUTES
        )
        val appKey = pkg?.let(::maxUnlockKey)
        val value = if (appKey != null && prefs.contains(appKey)) {
            prefs.getInt(appKey, defaultMax)
        } else {
            defaultMax
        }
        return MindfulUnlockPolicy.coerceMax(value)
    }

    fun hasAppOverrides(pkg: String): Boolean {
        return prefs.contains(durationKey(pkg))
    }

    fun setAppOverrides(
        pkg: String,
        durationSeconds: Int,
        warningMessage: String,
        limitEnabled: Boolean,
        limitCount: Int,
        maxUnlockMinutes: Int
    ) {
        prefs.edit {
            putInt(durationKey(pkg), durationSeconds.coerceIn(5, 300))
            putString(warningMessageKey(pkg), warningMessage)
            putBoolean(limitEnabledKey(pkg), limitEnabled)
            putInt(limitCountKey(pkg), limitCount.coerceIn(1, 100))
            putInt(maxUnlockKey(pkg), MindfulUnlockPolicy.coerceMax(maxUnlockMinutes))
        }
    }

    fun clearAppOverrides(pkg: String) {
        prefs.edit {
            remove(durationKey(pkg))
            remove(warningMessageKey(pkg))
            remove(limitEnabledKey(pkg))
            remove(limitCountKey(pkg))
            remove(maxUnlockKey(pkg))
        }
    }

    fun getMindfulApps(): Set<String> {
        return prefs.getStringSet("mindful_launch_apps", emptySet()) ?: emptySet()
    }

    fun setMindfulApps(apps: Set<String>) {
        prefs.edit {
            putStringSet("mindful_launch_apps", apps)
        }
    }

    fun isMindfulApp(pkg: String): Boolean {
        return getMindfulApps().contains(pkg)
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun getDailyLaunchCount(pkg: String): Int {
        val dateStr = getTodayDateString()
        return prefs.getInt("mindful_launch_count_${pkg}_${dateStr}", 0)
    }

    fun incrementDailyLaunchCount(pkg: String) {
        val dateStr = getTodayDateString()
        val currentCount = getDailyLaunchCount(pkg)
        prefs.edit {
            putInt("mindful_launch_count_${pkg}_${dateStr}", currentCount + 1)
        }
    }

    fun isLaunchLimitReached(pkg: String): Boolean {
        if (!isLimitEnabled(pkg)) return false
        return getDailyLaunchCount(pkg) >= getLimitCount(pkg)
    }

    fun getUnlockedUntil(pkg: String): Long {
        return prefs.getLong(unlockedUntilKey(pkg), 0L)
    }

    fun isCurrentlyUnlocked(pkg: String): Boolean {
        val now = System.currentTimeMillis()
        val unlockedUntil = getUnlockedUntil(pkg)
        if (now >= unlockedUntil) return false
        // Guard against unlocks stored before the max existed, or a lowered max.
        val maxMillis = getMaxUnlockMinutes(pkg) * 60_000L
        return unlockedUntil - now <= maxMillis
    }

    /** Unlocks [pkg] for at most the configured max. Returns the unlock end time. */
    fun unlockApp(pkg: String, durationMinutes: Int): Long {
        val minutes = MindfulUnlockPolicy.clampMinutes(durationMinutes, getMaxUnlockMinutes(pkg))
        val unlockedUntil = System.currentTimeMillis() + minutes * 60_000L
        prefs.edit {
            putLong(unlockedUntilKey(pkg), unlockedUntil)
        }
        incrementDailyLaunchCount(pkg)
        return unlockedUntil
    }

    fun lockApp(pkg: String) {
        prefs.edit { remove(unlockedUntilKey(pkg)) }
    }

    private fun unlockedUntilKey(pkg: String) = "mindful_launch_unlocked_until_$pkg"

    private fun maxUnlockKey(pkg: String) = "mindful_launch_max_unlock_$pkg"

    private fun durationKey(pkg: String) = "mindful_launch_duration_$pkg"

    private fun warningMessageKey(pkg: String) = "mindful_launch_warning_$pkg"

    private fun limitEnabledKey(pkg: String) = "mindful_launch_limit_enabled_$pkg"

    private fun limitCountKey(pkg: String) = "mindful_launch_limit_count_$pkg"
}
