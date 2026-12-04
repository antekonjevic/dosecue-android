package com.ip.dosecue

import android.app.Application
import android.os.StrictMode
import com.ip.dosecue.core.common.coroutines.ApplicationScope
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class DoseCueApplication : Application() {

    @Inject lateinit var alarmScheduler: AlarmScheduler

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onCreate() {
        // First, so it also watches what the rest of startup does.
        if (BuildConfig.DEBUG) enableStrictMode()
        super.onCreate()
        // Alarms vanish on force-stop and aren't part of a backup restore; no broadcast tells us
        // about either. Repairing missing ones on every start is cheap and never double-schedules.
        appScope.launch { alarmScheduler.ensureAllScheduled() }
    }

    /**
     * Debug builds only: report disk or network access on the main thread (a cause of jank and
     * "app not responding") and leaked resources such as unclosed cursors, in logcat (tag StrictMode).
     */
    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
        StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build())
    }
}
