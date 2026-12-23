package com.majkeylab.seliacycles

import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Decides when a returning user must unlock again. Kept free of Android types so the timing can be tested. */
internal class LockSession(private val graceMillis: Long = 60_000) {
    private var unlocked = false
    private var visibleActivities = 0
    private var leftAt: Long? = null

    /** Returns whether the lock must cover the app. Overlapping activities and rotation keep one session. */
    fun onStart(enabled: Boolean, now: Long): Boolean {
        val expired = visibleActivities == 0 && leftAt?.let { now - it > graceMillis } == true
        visibleActivities++
        if (expired) unlocked = false
        return enabled && !unlocked
    }

    fun onStop(now: Long) {
        visibleActivities = (visibleActivities - 1).coerceAtLeast(0)
        if (visibleActivities == 0) leftAt = now
    }

    /** Also ends the time away: the system PIN screen itself can take longer than the grace period. */
    fun unlock() {
        unlocked = true
        leftAt = null
    }
}

/** Optional screen-lock gate for the whole app. It hides the records; it does not encrypt them. */
@SuppressLint("UseKtx") // Check the commit result; KTX edit discards it.
internal object AppLock {
    private val session = LockSession()
    private val _locked = MutableStateFlow(false)
    val locked = _locked.asStateFlow()

    private fun preferences(context: Context) = context.getSharedPreferences("app_lock", Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = preferences(context).getBoolean("enabled", false)

    /** Without a phone lock there is nothing to ask for, so the gate opens instead of trapping the records. */
    fun isAvailable(context: Context): Boolean = context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    fun setEnabled(activity: Activity, enabled: Boolean) {
        check(preferences(activity).edit().putBoolean("enabled", enabled).commit()) { "Could not save the app lock" }
        session.unlock()
        _locked.value = false
        applyWindowPrivacy(activity)
    }

    fun onStart(activity: Activity) {
        _locked.value = session.onStart(isEnabled(activity) && isAvailable(activity), SystemClock.elapsedRealtime())
        applyWindowPrivacy(activity)
    }

    fun onStop() = session.onStop(SystemClock.elapsedRealtime())

    fun unlock() {
        session.unlock()
        _locked.value = false
    }

    /** Hide the app in the recent-apps list while the lock is on. Before Android 13 this also blocks screenshots. */
    private fun applyWindowPrivacy(activity: Activity) {
        val hidden = isEnabled(activity)
        when {
            Build.VERSION.SDK_INT >= 33 -> activity.setRecentsScreenshotEnabled(!hidden)
            hidden -> activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else -> activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun authenticate(activity: Activity, title: String, onResult: (Boolean) -> Unit) {
        val prompt = BiometricPrompt.Builder(activity).setTitle(title).apply {
            if (Build.VERSION.SDK_INT >= 30) setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            else @Suppress("DEPRECATION") setDeviceCredentialAllowed(true)
        }.build()
        prompt.authenticate(CancellationSignal(), activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(true)
            override fun onAuthenticationError(errorCode: Int, message: CharSequence) = onResult(false)
        })
    }
}

@Composable
internal fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.app_lock_locked), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Button(onClick = onUnlock) {
                Icon(Icons.Outlined.LockOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.app_lock_unlock))
            }
        }
    }
}
