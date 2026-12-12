package com.moonlit.dreams.alarm

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.data.prefs.AlarmSounds
import com.moonlit.dreams.ui.components.CrescentMoon
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTheme
import com.moonlit.dreams.ui.theme.MoonlitTypography
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * The alarm screen. Deliberately calm: no flashing, no red, no siren icon.
 * Dismiss stops playback; snooze quietly re-arms nine minutes later.
 */
class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            (getSystemService(KEYGUARD_SERVICE) as? KeyguardManager)
                ?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        val soundId = intent.getStringExtra(Extras.SOUND_ID) ?: AlarmSounds.all.first().id
        setContent {
            MoonlitTheme {
                AlarmRingScreen(
                    soundId = soundId,
                    onDismiss = {
                        AlarmPlaybackService.stop(this)
                        finish()
                    },
                    onSnooze = {
                        sendBroadcast(
                            android.content.Intent(this, AlarmActionReceiver::class.java)
                                .setAction(Actions.ALARM_SNOOZE)
                                .putExtra(Extras.SOUND_ID, soundId),
                        )
                        finish()
                    },
                )
            }
        }
    }

    /**
     * If the user navigates away (home button, back gesture) the sound must not
     * keep playing in the background — but we also must not kill the app process
     * in case the user is coming straight back. Stopping playback is enough.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        AlarmPlaybackService.stop(this)
    }

    override fun onPause() {
        super.onPause()
        if (isFinishing) {
            AlarmPlaybackService.stop(this)
        }
    }

    @Composable
    private fun AlarmRingScreen(soundId: String, onDismiss: () -> Unit, onSnooze: () -> Unit) {
        val transition = rememberInfiniteTransition(label = "alarm-glow")
        val breathe by transition.animateFloat(
            initialValue = 0.75f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breathe",
        )
        val sound = AlarmSounds.byId(soundId)
        val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        NightSky(Modifier.fillMaxSize(), starCount = 30) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 30.dp, vertical = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(24.dp))
                CrescentMoon(Modifier.size(200.dp), glow = breathe)
                Spacer(Modifier.height(28.dp))
                Text(
                    time,
                    style = MoonlitTypography.displayLarge,
                    color = MoonlitColors.Moonlight,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Good morning",
                    style = MoonlitTypography.headlineSmall,
                    color = MoonlitColors.Silver,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    sound.label,
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(
                    "Breathe. There is no rush. Your dream is still close.",
                    style = MoonlitTypography.bodyMedium,
                    color = MoonlitColors.SilverDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Spacer(Modifier.height(36.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    RingButton(
                        label = "Snooze 9m",
                        filled = false,
                        modifier = Modifier.weight(1f),
                        onClick = onSnooze,
                    )
                    RingButton(
                        label = "I'm awake",
                        filled = true,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    @Composable
    private fun RingButton(
        label: String,
        filled: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        Box(
            modifier
                .height(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (filled) MoonlitColors.Moonlight else Color.Transparent)
                .border(
                    width = 1.dp,
                    color = if (filled) Color.Transparent else MoonlitColors.Outline,
                    shape = RoundedCornerShape(18.dp),
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MoonlitTypography.titleMedium,
                color = if (filled) MoonlitColors.Midnight else MoonlitColors.Silver,
            )
        }
    }
}
