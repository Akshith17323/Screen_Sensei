package com.screensensei.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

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
                if (isPlayerOnScreen(pkg)) {
                    handler.postDelayed(countRunnable, COUNT_DELAY_MS)
                }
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

    private fun coversMostOfScreen(node: AccessibilityNodeInfo): Boolean {
        if (!node.isVisibleToUser) return false
        val metrics = resources.displayMetrics
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (!bounds.intersect(0, 0, metrics.widthPixels, metrics.heightPixels)) return false
        val area = bounds.width().toLong() * bounds.height().toLong()
        val screenArea = metrics.widthPixels.toLong() * metrics.heightPixels.toLong()
        return area >= screenArea * MIN_PLAYER_AREA_SHARE
    }

    private fun isPlayerOnScreen(pkg: String): Boolean {
        val root = rootInActiveWindow ?: return false
        return playerMarkerViewIds(pkg).any { id ->
            root.findAccessibilityNodeInfosByViewId(id).any(::coversMostOfScreen)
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
        private const val MIN_PLAYER_AREA_SHARE = 0.7

        // Resource ids that exist only in the full-screen Reels/Shorts player, not in Stories,
        // feed, Explore, comments, or Shorts shelves. Hidden copies in the tree are skipped by area.
        private val PLAYER_MARKERS = mapOf(
            INSTAGRAM to listOf(
                "clips_viewer_view_pager",
                "clips_viewer_container",
                "clips_view_pager",
                "clips_viewer_fragment_container",
                "clips_viewer_pager",
                "clips_video_container",
                "clips_media_component",
            ),
            YOUTUBE to listOf(
                "reel_recycler",
                "reel_player_page_container",
                "reel_watch_player",
                "reel_watch_fragment_root",
                "reel_watch_pager",
                "reel_watch_fragment_container",
                "reel_video_player",
                "reel_player_underlay",
                "shorts_video_pager",
                "shorts_player",
                "shorts_container",
            ),
        )

        fun countKey(pkg: String) = "count_$pkg"

        internal fun playerMarkerViewIds(pkg: String): List<String> =
            PLAYER_MARKERS[pkg].orEmpty().map { "$pkg:id/$it" }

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
