package com.screensensei.app

import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.screensensei.app.ui.HomeScreen

/** Single Compose host. Displays live counts and accessibility service state. */
class MainActivity : ComponentActivity() {

    private var counts by mutableStateOf(emptyMap<String, Int>())
    private var serviceEnabled by mutableStateOf(false)

    private val prefs by lazy {
        getSharedPreferences(ReelDetectorService.PREFS_NAME, MODE_PRIVATE)
    }

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        counts = readCounts()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeScreen(
                instagramCount = counts[ReelDetectorService.INSTAGRAM] ?: 0,
                youtubeCount = counts[ReelDetectorService.YOUTUBE] ?: 0,
                serviceEnabled = serviceEnabled,
                onOpenSettings = {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onResume() {
        super.onResume()
        counts = readCounts()
        serviceEnabled = isServiceEnabled()
    }

    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onStop()
    }

    private fun readCounts(): Map<String, Int> =
        ReelDetectorService.TARGET_PACKAGES.associateWith {
            prefs.getInt(ReelDetectorService.countKey(it), 0)
        }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val target = ComponentName(this, ReelDetectorService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == target }
    }
}
