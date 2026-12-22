package us.haptonstahl.threeam

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.widget.Button
import android.widget.Switch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.time.Instant
import java.time.LocalTime
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36])
class AlarmTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val notifications get() = context.getSystemService(NotificationManager::class.java)
    private val originalZone = TimeZone.getDefault()

    @Before fun chicago() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Chicago"))
        Settings(context).enabled = true
    }

    @After fun restoreZone() = TimeZone.setDefault(originalZone)

    private fun booked(): Instant? = shadowOf(context.getSystemService(AlarmManager::class.java))
        .nextScheduledAlarm?.alarmClockInfo?.triggerTime?.let(Instant::ofEpochMilli)

    private fun shown(): Notification? = shadowOf(notifications).getNotification(Alarm.NOTIFICATION_ID)

    @Test fun `a ring names the place, loops, and books the next one`() {
        val at = Instant.parse("2027-01-15T21:15:00Z")
        Alarm(context).ring(at, now = at.plusMillis(200))
        val notification = shown()!!
        assertEquals("It's 3:00 AM in Kathmandu 🇳🇵", notification.extras.getString(Notification.EXTRA_TITLE))
        assertTrue(notification.flags and Notification.FLAG_INSISTENT != 0)
        assertEquals(Alarm.RING_MILLIS, notification.timeoutAfter)
        assertEquals(3, notification.actions.size)
        assertEquals("Until 7:00 AM", notification.actions[1].title.toString().replace('\u202f', ' '))
        assertEquals(Instant.parse("2027-01-15T21:30:00Z"), booked())
    }

    @Test fun `a ring delivered too late stays quiet but books the next`() {
        val at = Instant.parse("2027-01-15T21:15:00Z")
        Alarm(context).ring(at, now = at.plusSeconds(600))
        assertNull(shown())
        assertEquals(Instant.parse("2027-01-15T21:30:00Z"), booked())
    }

    @Test fun `snoozing silences, remembers the time, and books the first 3 AM from then`() {
        val at = Instant.parse("2027-01-15T09:00:00Z")
        Alarm(context).ring(at, now = at)
        assertNotNull(shown())
        Alarm(context).snoozeUntil(LocalTime.of(7, 10), now = at.plusSeconds(5))
        assertNull(shown())
        assertEquals(LocalTime.of(7, 10), Settings(context).snoozeTime)
        assertEquals(Instant.parse("2027-01-15T13:15:00Z"), booked())
    }

    @Test fun `a snooze follows local time across a zone change`() {
        Alarm(context).snoozeUntil(LocalTime.of(7, 0), now = Instant.parse("2027-01-15T09:00:00Z"))
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
        Alarm(context).reschedule(Instant.parse("2027-01-15T10:00:00Z"))
        assertEquals(Instant.parse("2027-01-15T15:00:00Z"), booked())
    }

    @Test fun `the notification's local snooze button uses the remembered time`() {
        Settings(context).snoozeTime = LocalTime.of(6, 45)
        AlarmReceiver().onReceive(context, Intent(AlarmReceiver.ACTION_SNOOZE_LOCAL))
        assertEquals(LocalTime.of(6, 45), Settings(context).snoozedUntil!!.toLocalTime())
    }

    @Test fun `rebooks after a restart, but only when on`() {
        AlarmReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNotNull(booked())
        Alarm(context).setEnabled(false)
        assertNull(booked())
        AlarmReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNull(booked())
    }

    @Test fun `the switch and the snooze button work on screen`() {
        Settings(context).enabled = false
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<Switch>(R.id.enabled).performClick()
        assertTrue(Settings(context).enabled)
        assertNotNull(booked())
        activity.findViewById<Button>(R.id.snooze).performClick()
        assertNotNull(Settings(context).snoozedUntil)
        activity.findViewById<Button>(R.id.snooze).performClick()
        assertNull(Settings(context).snoozedUntil)
    }

    @Test fun `Set time opens the picker, then remembers and snoozes`() {
        Robolectric.buildActivity(MainActivity::class.java, Intent(MainActivity.ACTION_PICK_SNOOZE)).setup()
        val picker = ShadowDialog.getLatestDialog() as TimePickerDialog
        picker.updateTime(8, 20)
        picker.getButton(TimePickerDialog.BUTTON_POSITIVE).performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals(LocalTime.of(8, 20), Settings(context).snoozeTime)
        assertEquals(LocalTime.of(8, 20), Settings(context).snoozedUntil!!.toLocalTime())
    }
}
