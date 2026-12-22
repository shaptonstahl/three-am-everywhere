package us.haptonstahl.threeam

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import java.time.Instant

/** Rings, handles the notification's snooze buttons, and rebooks after a restart or clock change. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarm = Alarm(context)
        when (intent.action) {
            ACTION_RING -> alarm.ring(Instant.ofEpochMilli(intent.getLongExtra(EXTRA_AT, 0)))
            ACTION_SNOOZE_NEXT -> {
                // The next 3 AM is already booked, so silence is all this takes.
                alarm.silence()
                toast(context, context.getString(R.string.snoozed_until_three))
            }
            ACTION_SNOOZE_LOCAL -> {
                val time = Settings(context).snoozeTime
                alarm.snoozeUntil(time)
                toast(context, context.getString(R.string.snoozed_until, alarm.localTime(time)))
            }
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> alarm.reschedule()
        }
    }

    private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    companion object {
        const val ACTION_RING = "us.haptonstahl.threeam.RING"
        const val ACTION_SNOOZE_NEXT = "us.haptonstahl.threeam.SNOOZE_NEXT"
        const val ACTION_SNOOZE_LOCAL = "us.haptonstahl.threeam.SNOOZE_LOCAL"
        const val EXTRA_AT = "at"
    }
}
