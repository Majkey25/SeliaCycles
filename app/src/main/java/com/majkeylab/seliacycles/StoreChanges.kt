package com.majkeylab.seliacycles

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Tells other open screens that the stored records changed. [source] is the screen that already knows, if any. */
internal data class StoreChange(val number: Int, val source: Any?)

internal object StoreChanges {
    private val _latest = MutableStateFlow(StoreChange(0, null))
    val latest = _latest.asStateFlow()

    fun notifyChanged(source: Any? = null) = _latest.update { StoreChange(it.number + 1, source) }
}
