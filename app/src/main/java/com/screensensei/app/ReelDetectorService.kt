package com.screensensei.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * Counts reels while a target app is foreground. The service is always bound once enabled;
 * only the event subscription switches (Option B: cheap window events outside the app).
 */
class ReelDetectorService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val countRunnable = Runnable { countActive() }
    private var armedPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        setEventTypes(BASE_EVENTS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> onWindowChanged(pkg)
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> if (pkg == armedPackage) {
                handler.removeCallbacks(countRunnable)
                handler.postDelayed(countRunnable, COUNT_DELAY_MS)
            }
        }
    }

    private fun onWindowChanged(pkg: String) {
        val next = nextArmedPackage(armedPackage, pkg, rootInActiveWindow?.packageName?.toString())
        if (next == armedPackage) return
        if (next != null) {
            armedPackage = next
            setEventTypes(ARMED_EVENTS)
            Log.d(TAG, "armed for $next")
        } else {
            disarm()
        }
    }

    private fun disarm() {
        Log.d(TAG, "disarmed from $armedPackage")
        armedPackage = null
        handler.removeCallbacks(countRunnable)
        setEventTypes(BASE_EVENTS)
    }

    override fun onDestroy() {
        handler.removeCallbacks(countRunnable)
        super.onDestroy()
    }

    private fun countActive() {
        val pkg = armedPackage ?: return
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = countKey(pkg)
        val next = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, next).apply()
        Log.d(TAG, "counted $pkg -> $next")
    }

    private fun setEventTypes(types: Int) {
        val info = serviceInfo ?: return
        info.eventTypes = types
        setServiceInfo(info)
    }

    override fun onInterrupt() = Unit

    companion object {
        const val COUNT_DELAY_MS = 2_000L
        const val PREFS_NAME = "reel_counts"
        const val INSTAGRAM = "com.instagram.android"
        const val YOUTUBE = "com.google.android.youtube"
        val TARGET_PACKAGES = setOf(INSTAGRAM, YOUTUBE)
        private val TRANSIENT_PACKAGES = setOf("com.android.systemui", "android")
        private const val BASE_EVENTS = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        private const val ARMED_EVENTS =
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
        private const val TAG = "ReelDetector"

        fun countKey(pkg: String) = "count_$pkg"

        internal fun nextArmedPackage(
            current: String?,
            eventPkg: String,
            activeRootPkg: String?,
        ): String? {
            if (eventPkg in TARGET_PACKAGES) return eventPkg
            if (current == null) return null
            // Keep counting when a shade, dialog, toast, or keyboard overlays the target app.
            if (eventPkg in TRANSIENT_PACKAGES || activeRootPkg == current) return current
            return null
        }
    }
}
