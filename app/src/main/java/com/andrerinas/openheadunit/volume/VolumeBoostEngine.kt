package com.andrerinas.openheadunit.volume

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import com.andrerinas.openheadunit.utils.AppLog
import com.andrerinas.openheadunit.utils.Settings

/**
 * Applies a loudness gain to the device's global output mix (audio session 0), so that apps
 * which are already at 100% of their own volume — Amap / navi apps on Chinese head units are the
 * usual offenders — can be made audibly louder without root.
 *
 * The gain is chosen per foreground package: every app can carry its own target gain, with the
 * global value used by any app that has no profile of its own.
 *
 * Note: [LoudnessEnhancer] can only add gain, it cannot attenuate. Values are in millibels,
 * 1000 mB = +10 dB.
 */
object VolumeBoostEngine {

    /** Upper bound of the target gain. LoudnessEnhancer implementations clamp far below this. */
    const val MAX_GAIN_MB = 2000

    private val lock = Any()

    private var appContext: Context? = null

    private var enhancer: LoudnessEnhancer? = null
    private var lastAppliedMb = Int.MIN_VALUE
    private var lastError: String? = null

    @Volatile
    private var foregroundPackage: String? = null

    @Volatile
    private var running = false

    fun start(context: Context) {
        val ctx = context.applicationContext
        synchronized(lock) {
            appContext = ctx
            running = true
        }
        applyCurrent()
    }

    fun stop() {
        synchronized(lock) {
            running = false
            releaseLocked()
            lastAppliedMb = Int.MIN_VALUE
        }
    }

    fun isRunning(): Boolean = running

    /** True once the platform let us create the output-mix effect. */
    fun isEffectAvailable(): Boolean = synchronized(lock) { enhancer != null }

    fun lastError(): String? = synchronized(lock) { lastError }

    fun currentForegroundPackage(): String? = foregroundPackage

    /** Called by [ForegroundAppMonitor] whenever the visible app changes. */
    fun onForegroundPackageChanged(pkg: String?) {
        if (pkg == foregroundPackage) return
        foregroundPackage = pkg
        applyCurrent()
    }

    /** Re-reads the stored settings and re-applies the gain (used after the UI changed something). */
    fun refresh() = applyCurrent()

    /** Target gain for a package, honouring the per-app switch. */
    fun gainForPackage(settings: Settings, pkg: String?): Int {
        if (settings.audioBoostPerAppEnabled && pkg != null) {
            settings.audioBoostAppGain(pkg)?.let { return it.coerceIn(0, MAX_GAIN_MB) }
        }
        return settings.audioBoostGlobalGainMb.coerceIn(0, MAX_GAIN_MB)
    }

    private fun applyCurrent() {
        val ctx = appContext ?: return
        val settings = try {
            Settings(ctx)
        } catch (e: Exception) {
            return
        }

        synchronized(lock) {
            val enabled = try {
                running && settings.audioBoostEnabled
            } catch (e: Exception) {
                // Credential-encrypted storage not available yet (device still booting).
                false
            }
            if (!enabled) {
                releaseLocked()
                lastAppliedMb = Int.MIN_VALUE
                return
            }

            val target = try {
                gainForPackage(settings, foregroundPackage)
            } catch (e: Exception) {
                return
            }

            val effect = ensureEnhancerLocked()
            if (effect == null) return

            try {
                if (target == lastAppliedMb && effect.enabled) return
                effect.enabled = true
                effect.setTargetGain(target)
                lastAppliedMb = target
                lastError = null
                AppLog.i("VolumeBoost: gain ${target}mB for ${foregroundPackage ?: "all apps"}")
            } catch (e: Throwable) {
                lastError = e.message ?: e.javaClass.simpleName
                AppLog.e("VolumeBoost: setTargetGain failed", e)
                // A dead effect handle (audio server restart, route change) is worth one rebuild.
                releaseLocked()
                lastAppliedMb = Int.MIN_VALUE
            }
        }
    }

    private fun ensureEnhancerLocked(): LoudnessEnhancer? {
        enhancer?.let { return it }
        return try {
            // Session 0 == the global output mix: every app's audio passes through it, which is
            // what makes this work for apps we cannot hook into.
            val effect = LoudnessEnhancer(0)
            effect.enabled = true
            enhancer = effect
            lastError = null
            AppLog.i("VolumeBoost: attached LoudnessEnhancer to output mix")
            effect
        } catch (t: Throwable) {
            lastError = t.message ?: t.javaClass.simpleName
            AppLog.e("VolumeBoost: output-mix LoudnessEnhancer unavailable", t)
            null
        }
    }

    private fun releaseLocked() {
        val effect = enhancer ?: return
        enhancer = null
        try {
            effect.enabled = false
            effect.release()
        } catch (t: Throwable) {
            // Nothing useful to do; the handle is being dropped anyway.
        }
    }
}
