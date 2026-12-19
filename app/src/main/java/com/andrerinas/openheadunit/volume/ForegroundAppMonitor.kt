package com.andrerinas.openheadunit.volume

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import com.andrerinas.openheadunit.utils.AppLog

/**
 * Cheap foreground-app tracker built on UsageStatsManager, used to pick the per-app gain profile.
 *
 * Needs the "usage access" permission (Settings > Apps > Special access > Usage access). Without
 * it [pollForegroundPackage] returns null and the engine simply keeps the global gain.
 */
class ForegroundAppMonitor(
    private val context: Context,
    private val intervalMs: Long = 1500L,
    private val listener: (String?) -> Unit
) {

    private val usageStats: UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    private var thread: HandlerThread? = null
    private var handler: Handler? = null

    @Volatile
    private var stopped = false

    @Volatile
    private var lastReported: String? = null

    fun hasPermission(): Boolean {
        val manager = usageStats ?: return false
        val end = System.currentTimeMillis()
        return try {
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 24 * 60 * 60 * 1000, end)
                ?.isNotEmpty() == true
        } catch (e: Exception) {
            false
        }
    }

    fun start() {
        if (handler != null) return
        stopped = false
        val ht = HandlerThread("VolumeBoostForeground", Process.THREAD_PRIORITY_BACKGROUND)
        ht.start()
        thread = ht
        val h = Handler(ht.looper)
        handler = h
        h.post(pollRunnable)
    }

    fun stop() {
        stopped = true
        handler?.removeCallbacksAndMessages(null)
        handler = null
        thread?.quitSafely()
        thread = null
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (stopped) return
            val pkg = pollForegroundPackage()
            if (pkg != lastReported) {
                lastReported = pkg
                AppLog.d("VolumeBoost: foreground app = ${pkg ?: "unknown"}")
                listener(pkg)
            }
            handler?.postDelayed(this, intervalMs)
        }
    }

    private fun pollForegroundPackage(): String? {
        val manager = usageStats ?: return null
        val end = System.currentTimeMillis()
        val begin = end - 5 * 60 * 1000
        var bestPkg: String? = null
        var bestTime = 0L
        try {
            val events = manager.queryEvents(begin, end) ?: return null
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                // MOVE_TO_FOREGROUND (1) is ACTIVITY_RESUMED on API 29+; same numeric value, so
                // one check covers both. ACTIVITY_PAUSED / STOPPED (2 / 23) end the run.
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    if (event.timeStamp >= bestTime) {
                        bestTime = event.timeStamp
                        bestPkg = event.packageName
                    }
                }
            }
        } catch (e: Exception) {
            AppLog.w("VolumeBoost: queryEvents failed: ${e.message}")
            return null
        }

        // Our own UI being on screen must not swap the profile back to the global gain.
        if (bestPkg == context.packageName) return lastReported
        return bestPkg
    }
}
