package com.basa.bashrok

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.basa.bashrok.alarm.AlarmScheduler
import com.basa.bashrok.alarm.Notifs
import com.basa.bashrok.data.Store
import com.basa.bashrok.ui.BashRokApp

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_COUNTDOWN = "countdownId"
    }

    private val openCountdown = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        Store.init(applicationContext)
        Notifs.ensureChannels(this)
        AlarmScheduler.rescheduleAll(this)
        handle(intent)
        setContent { BashRokApp(openCountdown) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        val id = i?.getLongExtra(EXTRA_COUNTDOWN, 0L) ?: 0L
        if (id != 0L) openCountdown.value = id
    }
}
