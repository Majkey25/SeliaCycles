package com.majkeylab.seliacycles

import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat

open class MainActivity : AppCompatActivity() {
    private val viewModel by lazy { ViewModelProvider(this)[MainViewModel::class.java] }
    private var holdingFirstFrame by mutableStateOf(true)
    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { viewModel.refreshForToday() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && BuildConfig.PLAY_AGE_SIGNALS) {
            checkPlayAgeSignalsOnLaunch()
        }
        WindowCompat.enableEdgeToEdge(window)
        window.isNavigationBarContrastEnforced = true
        if (savedInstanceState == null) routeProfile(intent)
        holdFirstFrame()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val locked by AppLock.locked.collectAsStateWithLifecycle()
            // Lets Android and Play measure the time until the records are visible, not only the first frame.
            ReportDrawnWhen { !state.loading }
            // Removing the app while it is locked keeps its saveable state, so an unfinished entry survives.
            val content = rememberSaveableStateHolder()
            SeliaCyclesTheme(state.backup.settings) {
                val lightBars = MaterialTheme.colorScheme.background.contrastColor() == Color.Black
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }
                when {
                    // Nothing is drawn yet. Composing the loading screen now would only delay the real one.
                    holdingFirstFrame && state.loading -> Unit
                    locked -> LockScreen(onUnlock = {
                        AppLock.authenticate(this@MainActivity, getString(R.string.app_lock_unlock)) { if (it) AppLock.unlock() }
                    })
                    else -> content.SaveableStateProvider("app") { SeliaCyclesApp(state, viewModel) }
                }
            }
        }
    }

    /** The saved theme arrives with the records. Waiting briefly avoids a flash of the default colors. */
    private fun holdFirstFrame() {
        val content = findViewById<View>(android.R.id.content)
        val deadline = SystemClock.uptimeMillis() + MAX_FIRST_FRAME_DELAY
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (viewModel.state.value.loading && SystemClock.uptimeMillis() < deadline) return false
                holdingFirstFrame = false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshForToday()
    }

    override fun onStart() {
        super.onStart()
        AppLock.onStart(this)
        ContextCompat.registerReceiver(this, dateReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        AppLock.onStop()
        unregisterReceiver(dateReceiver)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeProfile(intent)
    }

    private fun routeProfile(intent: Intent) {
        if (this !is ProfileActivity) return
        val id = intent.getStringExtra(ReminderWorker.PROFILE_ID_EXTRA) ?: return
        val day = intent.getStringExtra(CalendarWidget.DAY_EXTRA)?.let {
            runCatching { java.time.LocalDate.parse(it) }.getOrNull()
        }
        if (day != null) viewModel.openCalendar(id, day) else viewModel.selectProfile(id)
    }

    private companion object {
        const val MAX_FIRST_FRAME_DELAY = 1_000L
    }
}

class ProfileActivity : MainActivity()
