package com.majkeylab.seliacycles

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test

/** A small profile can finish loading while the view model is still being constructed. That crashed the app at launch. */
class FastStartTest {
    @Test fun loadingMayFinishDuringConstruction() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as Application
        check(app.packageName.endsWith(".qa")) { "Device tests must never use the personal app database" }
        CycleStore(app).use { it.clearAll() }
        repeat(500) {
            instrumentation.runOnMainSync {
                val store = ViewModelStore()
                ViewModelProvider(store, ViewModelProvider.AndroidViewModelFactory.getInstance(app))[MainViewModel::class.java]
                store.clear()
            }
        }
    }
}
