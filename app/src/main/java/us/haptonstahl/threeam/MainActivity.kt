package us.haptonstahl.threeam

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class MainActivity : Activity() {
    private lateinit var alarm: Alarm
    private lateinit var settings: Settings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alarm = Alarm(this)
        settings = Settings(this)
        setContentView(R.layout.main)

        view<Switch>(R.id.enabled).setOnClickListener {
            val on = (it as Switch).isChecked
            alarm.setEnabled(on)
            if (on && Build.VERSION.SDK_INT >= 33) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
            }
            refresh()
        }
        view<Button>(R.id.snooze).setOnClickListener {
            if (settings.activeSnooze(Instant.now(), ZoneId.systemDefault()) != null) {
                alarm.cancelSnooze()
            } else {
                alarm.snoozeUntil(settings.snoozeTime)
            }
            refresh()
        }
        view<Button>(R.id.change_time).setOnClickListener { pickTime(thenSnooze = false) }
        view<Button>(R.id.fix_notifications).setOnClickListener {
            startActivity(
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
        if (savedInstanceState == null) handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        alarm.reschedule() // Recovers from a force stop, which clears an app's alarms.
        refresh()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<String>, results: IntArray) = refresh()

    /** The notification's "Set time…" button lands here. */
    private fun handle(intent: Intent) {
        alarm.silence()
        if (intent.action == ACTION_PICK_SNOOZE) pickTime(thenSnooze = true)
    }

    private fun pickTime(thenSnooze: Boolean) {
        val current = settings.snoozeTime
        TimePickerDialog(this, { _, hour, minute ->
            val time = LocalTime.of(hour, minute)
            val snoozing = settings.activeSnooze(Instant.now(), ZoneId.systemDefault()) != null
            if (settings.enabled && (thenSnooze || snoozing)) alarm.snoozeUntil(time) else settings.snoozeTime = time
            refresh()
        }, current.hour, current.minute, DateFormat.is24HourFormat(this)).show()
    }

    private fun refresh() {
        val now = Instant.now()
        val on = settings.enabled
        val snooze = settings.activeSnooze(now, ZoneId.systemDefault())
        val snoozeTime = alarm.localTime(settings.snoozeTime)

        view<Switch>(R.id.enabled).isChecked = on
        view<TextView>(R.id.status).text = if (on) {
            val next = Schedule.nextRing(now, snooze)
            getString(R.string.next_ring, alarm.localTime(next.at))
        } else {
            getString(R.string.off)
        }
        view<Button>(R.id.snooze).apply {
            isEnabled = on
            text = if (snooze != null) getString(R.string.cancel_snooze) else getString(R.string.snooze_until, snoozeTime)
        }
        view<TextView>(R.id.snooze_status).text =
            if (snooze != null) getString(R.string.snoozed_until, alarm.localTime(snooze)) else ""
        val blocked = on && !getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        view<View>(R.id.fix_notifications).visibility = if (blocked) View.VISIBLE else View.GONE
    }

    private fun <T : View> view(id: Int): T = findViewById(id)

    companion object {
        const val ACTION_PICK_SNOOZE = "us.haptonstahl.threeam.PICK_SNOOZE"
    }
}
