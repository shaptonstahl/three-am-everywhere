package us.haptonstahl.threeam

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.text.format.DateFormat
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date

/** Schedules rings and shows them. Only the next ring is ever scheduled; each books its successor. */
class Alarm(private val context: Context) {
    private val settings = Settings(context)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    /** Books the first ring after [after], or cancels if the alarm is off. Returns that ring. */
    @SuppressLint("MissingPermission") // Declared in the manifest; lint misreads the maxSdkVersion split.
    fun reschedule(after: Instant = Instant.now()): Ring? {
        if (!settings.enabled) {
            alarms.cancel(ringIntent(null))
            return null
        }
        val ring = Schedule.nextRing(after, settings.activeSnooze(after, ZoneId.systemDefault()))
        val millis = ring.at.toEpochMilli()
        // setAlarmClock is exempt from Doze, unlike every other kind of alarm.
        alarms.setAlarmClock(AlarmManager.AlarmClockInfo(millis, openApp(null)), ringIntent(ring.at))
        return ring
    }

    fun setEnabled(on: Boolean) {
        settings.enabled = on
        settings.snoozedUntil = null
        if (!on) silence()
        reschedule()
    }

    /** Handles the ring booked for [booked], then books the next. */
    fun ring(booked: Instant, now: Instant = Instant.now()) {
        if (!settings.enabled) return
        val late = now > booked.plusSeconds(MAX_LATE_SECONDS) // By then it is no longer 3:00 there.
        val snoozed = settings.activeSnooze(booked, ZoneId.systemDefault()) != null
        if (!late && !snoozed) show(Schedule.nextRing(booked.minusMillis(1)))
        reschedule(maxOf(now, booked))
    }

    /** Remembers [time] and stays quiet until the clock here next reads it. */
    fun snoozeUntil(time: LocalTime, now: Instant = Instant.now()) {
        silence()
        settings.snoozeTime = time
        settings.snoozedUntil = Schedule.snoozeEnd(now, ZoneId.systemDefault(), time)
        reschedule(now)
    }

    fun cancelSnooze() {
        settings.snoozedUntil = null
        reschedule()
    }

    fun silence() = notifications.cancel(NOTIFICATION_ID)

    fun localTime(at: Instant): String = DateFormat.getTimeFormat(context).format(Date.from(at))

    /** Formats a time of day in the phone's 12 or 24 hour style. */
    fun localTime(time: LocalTime): String {
        val here = ZoneId.systemDefault()
        // A date with no daylight saving change, so that no time of day is skipped.
        return localTime(java.time.LocalDate.of(2026, 1, 15).atTime(time).atZone(here).toInstant())
    }

    private fun show(ring: Ring) {
        createChannel()
        val title = Wording.title(ring)
        val body = Wording.body(ring, ZoneId.systemDefault(), localTime(ring.at))
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setWhen(ring.at.toEpochMilli())
            .setTimeoutAfter(RING_MILLIS)
            .setContentIntent(openApp(null))
            .addAction(action(R.string.snooze_until_three, broadcast(AlarmReceiver.ACTION_SNOOZE_NEXT)))
            .addAction(
                action(
                    context.getString(R.string.until_time, localTime(settings.snoozeTime)),
                    broadcast(AlarmReceiver.ACTION_SNOOZE_LOCAL),
                ),
            )
            .addAction(action(R.string.set_time, openApp(MainActivity.ACTION_PICK_SNOOZE)))
            .build()
        // Loops the sound until the notification is dealt with or times out.
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        notifications.notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        )
        // Alarm usage: follows the alarm volume, and Do Not Disturb's rule for alarms.
        val audio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        channel.setSound(android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI, audio)
        channel.vibrationPattern = longArrayOf(0, 500, 500)
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        notifications.createNotificationChannel(channel)
    }

    private fun action(label: Int, intent: PendingIntent) = action(context.getString(label), intent)

    private fun action(label: String, intent: PendingIntent): Notification.Action =
        Notification.Action.Builder(null, label, intent).build()

    private fun ringIntent(at: Instant?): PendingIntent =
        broadcast(AlarmReceiver.ACTION_RING) { if (at != null) putExtra(AlarmReceiver.EXTRA_AT, at.toEpochMilli()) }

    private fun broadcast(action: String, extras: Intent.() -> Unit = {}): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0, Intent(context, AlarmReceiver::class.java).setAction(action).apply(extras), FLAGS,
        )

    private fun openApp(action: String?): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).setAction(action), FLAGS)

    companion object {
        const val CHANNEL_ID = "three_am"
        const val NOTIFICATION_ID = 3
        const val RING_MILLIS = 60_000L
        const val MAX_LATE_SECONDS = 59L
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
