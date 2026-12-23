package com.screensensei.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Single Compose host. Reads persisted counts and opens the accessibility settings. */
class MainActivity : ComponentActivity() {

    private var counts by mutableStateOf(mapOf<String, Int>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Screen Sensei", style = MaterialTheme.typography.headlineMedium)
                        Text("Instagram reels: ${counts[ReelDetectorService.INSTAGRAM] ?: 0}")
                        Text("YouTube Shorts: ${counts[ReelDetectorService.YOUTUBE] ?: 0}")
                        Button(onClick = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }) {
                            Text("Enable accessibility service")
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences(ReelDetectorService.PREFS_NAME, MODE_PRIVATE)
        counts = ReelDetectorService.TARGET_PACKAGES.associateWith {
            prefs.getInt(ReelDetectorService.countKey(it), 0)
        }
    }
}
