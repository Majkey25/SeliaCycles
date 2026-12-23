package com.majkeylab.seliacycles

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tells an open screen that a notification button changed the stored records behind it. */
internal object StoreChanges {
    private val _count = MutableStateFlow(0)
    val count = _count.asStateFlow()

    fun notifyChanged() { _count.value++ }
}
