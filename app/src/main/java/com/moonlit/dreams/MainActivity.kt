package com.moonlit.dreams

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.moonlit.dreams.alarm.Extras
import com.moonlit.dreams.ui.MoonlitApp
import com.moonlit.dreams.ui.theme.MoonlitTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer.from(this)
        setContent {
            MoonlitTheme {
                MoonlitApp(
                    container = container,
                    deepLinkTarget = intent?.getStringExtra(Extras.DEEP_LINK_TARGET),
                    deepLinkDreamId = intent?.getLongExtra(Extras.DREAM_ID, 0L)?.takeIf { it > 0 },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}
