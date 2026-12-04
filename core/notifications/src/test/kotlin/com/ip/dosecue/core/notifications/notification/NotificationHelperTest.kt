package com.ip.dosecue.core.notifications.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.common.NotificationChannels
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.notifications.alarm.ReminderIntents
import com.ip.dosecue.core.testing.FakeTimeProvider
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNotificationManager

@RunWith(AndroidJUnit4::class)
class NotificationHelperTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val notifications: ShadowNotificationManager = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val helper = NotificationHelper(app, FakeTimeProvider())

    private val medication = Medication(
        id = 1,
        name = "Ibuprofen",
        dosage = "200 mg",
        frequency = Frequency.DAILY,
        times = listOf(LocalTime.of(8, 0)),
        daysOfWeek = emptySet(),
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        notes = "",
    )
    private val dose = ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 8, 0))

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // A library module has no launcher activity; register one like the app's MainActivity.
        val launcher = ComponentName(app, "com.example.Launcher")
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(launcher)
            addIntentFilterForActivity(
                launcher,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
            )
        }
    }

    private fun posted(): Notification = notifications.getNotification(dose.notificationId)

    @Test
    fun `reminder goes to the reminders channel with title and three actions`() {
        helper.showReminder(dose, medication)

        val notification = posted()
        assertEquals(NotificationChannels.REMINDERS, notification.channelId)
        assertEquals("Ibuprofen 200 mg", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(listOf("Taken", "Skip", "Snooze"), notification.actions.map { it.title.toString() })
        assertEquals(Notification.CATEGORY_REMINDER, notification.category)
        assertEquals("a reminder must be allowed to alert", Notification.GROUP_ALERT_ALL, notification.groupAlertBehavior)
    }

    @Test
    fun `tapping the reminder opens the app's own activity with the dose deep link`() {
        // Regression: an implicit ACTION_VIEW intent resolved to nothing, so tapping did nothing.
        helper.showReminder(dose, medication)

        val intent = shadowOf(posted().contentIntent).savedIntent
        assertEquals("com.example.Launcher", intent.component?.className)
        val epoch = dose.dateTime.toInstant(ZoneOffset.UTC).toEpochMilli()
        assertEquals("dosecue://dose/1/$epoch", intent.dataString)
    }

    @Test
    fun `action buttons carry the dose to the action receiver`() {
        helper.showReminder(dose, medication)

        val taken = shadowOf(posted().actions.first().actionIntent).savedIntent
        assertEquals(ReminderIntents.ACTION_DOSE_TAKEN, taken.action)
        assertEquals(NotificationActionReceiver::class.java.name, taken.component?.className)
        assertEquals(1L, taken.getLongExtra(ReminderIntents.EXTRA_MEDICATION_ID, -1))
        assertEquals("2026-03-10T08:00", taken.getStringExtra(ReminderIntents.EXTRA_DOSE_DATE_TIME))
    }

    @Test
    fun `missed notice has no actions and does not alert`() {
        helper.showMissed(dose, medication)

        val notification = posted()
        assertTrue(notification.actions.isNullOrEmpty())
        // NotificationCompat.setSilent(true) is implemented as "alert only for a group summary",
        // and this notification never is one, so it never makes a sound or vibrates.
        assertEquals(Notification.GROUP_ALERT_SUMMARY, notification.groupAlertBehavior)
    }

    @Test
    fun `later reminders for the same dose replace the notification, and cancel removes it`() {
        helper.showReminder(dose, medication)
        helper.showReminder(dose, medication)
        assertEquals(1, notifications.allNotifications.size)

        helper.cancel(dose)
        assertTrue(notifications.allNotifications.isEmpty())
    }

    @Test
    fun `without notification permission nothing is posted and nothing crashes`() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        helper.showReminder(dose, medication)
        assertNull(notifications.getNotification(dose.notificationId))
    }
}
