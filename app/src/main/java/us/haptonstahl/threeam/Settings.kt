package us.haptonstahl.threeam

import android.content.Context
import android.content.SharedPreferences
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Kept in device-protected storage so the alarm can be rescheduled before first unlock. */
class Settings(context: Context) {
    private val prefs: SharedPreferences =
        context.createDeviceProtectedStorageContext().getSharedPreferences("alarm", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()

    /** The remembered x:xx in "snooze until x:xx". */
    var snoozeTime: LocalTime
        get() = LocalTime.ofSecondOfDay(prefs.getInt("snooze_minute", DEFAULT_SNOOZE_MINUTE) * 60L)
        set(value) = prefs.edit().putInt("snooze_minute", value.hour * 60 + value.minute).apply()

    /** Wall-clock time, not an instant: "until 7:00" still means 7:00 after a flight. */
    var snoozedUntil: LocalDateTime?
        get() = prefs.getString("snoozed_until", null)?.let(LocalDateTime::parse)
        set(value) = prefs.edit().putString("snoozed_until", value?.toString()).apply()

    /** The end of the snooze, or null if there is none or it is over. */
    fun activeSnooze(now: Instant, here: ZoneId): Instant? =
        snoozedUntil?.atZone(here)?.toInstant()?.takeIf { it > now }

    private companion object {
        const val DEFAULT_SNOOZE_MINUTE = 7 * 60
    }
}
