package com.screensensei.app

import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
            ScreenSenseiScreen(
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

@Composable
private fun ScreenSenseiScreen(
    instagramCount: Int,
    youtubeCount: Int,
    serviceEnabled: Boolean,
    onOpenSettings: () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val background = if (dark) Color(0xFF141415) else Color(0xFFFAFAFA)
    val card = if (dark) Color(0xFF19191B) else Color(0xFFFFFFFF)
    val raised = if (dark) Color(0xFF232325) else Color(0xFFF4F4F5)
    val primary = if (dark) Color(0xFFEDEDED) else Color(0xFF171717)
    val secondary = if (dark) Color(0xFFA1A1A6) else Color(0xFF525252)
    val muted = if (dark) Color(0xFF85858B) else Color(0xFF737373)
    val hairline = primary.copy(alpha = 0.08f)
    val activeDot = if (dark) Color(0xFF4CC38A) else Color(0xFF16A34A)
    val inactiveDot = if (dark) Color(0xFF52525B) else Color(0xFFA3A3A3)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Text(
                text = "Screen Sensei",
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.3).sp,
                color = primary,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (serviceEnabled) activeDot else inactiveDot),
                )
                Text(
                    text = if (serviceEnabled) "Service active" else "Service off",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = secondary,
                )
            }

            Spacer(Modifier.height(32.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = card,
                border = BorderStroke(1.dp, hairline),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    CountRow(
                        label = "Instagram Reels",
                        count = instagramCount,
                        labelColor = secondary,
                        figureColor = primary,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        thickness = 1.dp,
                        color = hairline,
                    )
                    CountRow(
                        label = "YouTube Shorts",
                        count = youtubeCount,
                        labelColor = secondary,
                        figureColor = primary,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Counts after 2 s without scrolling while each app is open",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = muted,
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (serviceEnabled) raised else primary,
                    contentColor = if (serviceEnabled) primary else background,
                ),
                border = if (serviceEnabled) BorderStroke(1.dp, hairline) else null,
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                ),
            ) {
                Text(
                    text = if (serviceEnabled) {
                        "Accessibility settings"
                    } else {
                        "Enable accessibility service"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun CountRow(
    label: String,
    count: Int,
    labelColor: Color,
    figureColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = labelColor,
        )
        Text(
            text = count.toString(),
            style = TextStyle(
                fontSize = 32.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
                color = figureColor,
            ),
        )
    }
}
