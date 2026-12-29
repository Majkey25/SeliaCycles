package com.majkeylab.seliacycles

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal enum class DockAction(@param:StringRes val label: Int, val icon: ImageVector, val tint: Color) {
    PERIOD(R.string.flow_unknown, Icons.Rounded.WaterDrop, Color(0xFFFF93A8)),
    SYMPTOMS(R.string.symptoms, Icons.Rounded.MonitorHeart, Color(0xFF75DDD0)),
    NOTE(R.string.note, Icons.Rounded.EditNote, Color(0xFFBFAAFF)),
}

private val DockColor = Color(0xFF1C1F2B)
private val DockInset = 8.dp
private val Rim = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f))

@Composable
internal fun FloatingDock(
    screens: List<Screen>,
    selected: Screen,
    onSelect: (Screen) -> Unit,
    day: LocalDate,
    canLog: Boolean,
    busy: Boolean,
    canEditPeriod: Boolean,
    onLog: (DockAction) -> Unit,
) {
    // Drop the menu when the profile, date or destination changes, including widget navigation.
    val enabled = canLog && !busy
    val available = canLog && !rememberLongBusy(busy)
    val menu = remember(selected, day, enabled) { MutableTransitionState(false) }
    val colors = MaterialTheme.colorScheme
    val accent = lerp(colors.primary, Color.White, 0.34f)
    val rotation = animateFloatAsState(if (menu.targetState) 45f else 0f, spring(0.74f, 520f), label = "add")
    // In Simple mode there are three tabs. Keep them together and put Add at the end.
    val addIndex = if (screens.size == 4) 2 else screens.size
    val tab = screens.indexOf(selected)
    val count = screens.size + 1
    val position = animateFloatAsState(
        (tab + (if (tab >= addIndex) 1 else 0) + 0.5f) / count, tween(240), label = "dock position",
    )
    Box(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.widthIn(max = 456.dp).fillMaxWidth()) {
            Surface(shape = CircleShape, color = DockColor, contentColor = Color.White, border = Rim, shadowElevation = 10.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = DockInset)
                        .drawBehind {
                            val x = size.width * if (layoutDirection == LayoutDirection.Rtl) 1f - position.value else position.value
                            val center = Offset(x, size.height)
                            drawCircle(
                                Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent), center, 52.dp.toPx()),
                                radius = 52.dp.toPx(), center = center,
                            )
                            drawRoundRect(accent, Offset(x - 10.dp.toPx(), size.height - 6.dp.toPx()),
                                Size(20.dp.toPx(), 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                        }.selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (slot in 0 until count) {
                        if (slot == addIndex) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier.size(52.dp)
                                        .shadow(8.dp, CircleShape, ambientColor = accent, spotColor = accent)
                                        .clip(CircleShape)
                                        .background(if (available) colors.primary else Color.White.copy(alpha = 0.1f))
                                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)))
                                        .clickable(enabled = enabled, role = Role.Button) { menu.targetState = !menu.targetState },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Add,
                                        stringResource(if (menu.targetState) R.string.close else R.string.dock_add),
                                        Modifier.size(31.dp).graphicsLayer { rotationZ = rotation.value },
                                        tint = if (available) colors.onPrimary else Color.Gray)
                                }
                            }
                        } else {
                            val screen = screens[if (slot > addIndex) slot - 1 else slot]
                            DockTab(
                                screen, screen == selected, { onSelect(screen) }, Modifier.weight(1f),
                                first = slot == 0, last = slot == count - 1,
                            )
                        }
                    }
                }
            }
            if (menu.targetState || menu.currentState || !menu.isIdle) {
                // Keep the app's text scale and language in the separate popup window.
                val density = LocalDensity.current
                val resources = LocalResources.current
                // A zero-height anchor keeps the popup above the dock without resizing the screen.
                Box(Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
                    Popup(
                        alignment = Alignment.BottomCenter,
                        offset = IntOffset(0, with(density) { -10.dp.roundToPx() }),
                        properties = PopupProperties(focusable = true),
                        onDismissRequest = { menu.targetState = false },
                    ) {
                        val origin = TransformOrigin(0.5f, 1f)
                        AnimatedVisibility(
                            visibleState = menu,
                            enter = fadeIn(tween(130)) + scaleIn(tween(190), 0.84f, origin),
                            exit = fadeOut(tween(100)) + scaleOut(tween(120), 0.92f, origin),
                        ) {
                            CompositionLocalProvider(LocalDensity provides density, LocalResources provides resources) {
                                QuickActions(day, canEditPeriod) { action ->
                                    if (menu.targetState) {
                                        menu.targetState = false
                                        onLog(action)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTab(
    screen: Screen,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier,
    first: Boolean,
    last: Boolean,
) {
    val progress = animateFloatAsState(if (selected) 1f else 0f, spring(0.68f, 570f), label = "tab lift")
    val start = if (first) DockInset else 0.dp
    val end = if (last) DockInset else 0.dp
    Column(
        // Extend the touch target and ripple into the rim without moving the label or indicator.
        modifier.layout { measurable, constraints ->
            val extra = (start + end).roundToPx()
            val tab = measurable.measure(constraints.offset(horizontal = extra))
            layout(tab.width - extra, tab.height) { tab.placeRelative(-start.roundToPx(), 0) }
        }.selectable(selected, role = Role.Tab, onClick = onSelect)
            .padding(start = start, end = end)
            .heightIn(min = 72.dp).padding(top = 8.dp, bottom = 10.dp)
            .graphicsLayer { alpha = 0.72f + 0.28f * progress.value },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(if (selected) screen.selectedIcon else screen.icon, contentDescription = null,
            Modifier.size(24.dp).graphicsLayer {
                translationY = -2.dp.toPx() * progress.value
                scaleX = 1f + 0.1f * progress.value
                scaleY = scaleX
            }, tint = Color.White)
        DockLabel(screen.label)
    }
}

@Composable
private fun DockLabel(@StringRes label: Int) {
    Text(
        stringResource(label), color = Color.White, fontWeight = FontWeight.Medium,
        style = MaterialTheme.typography.labelMedium, letterSpacing = 0.sp, textAlign = TextAlign.Center,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = (10f / LocalDensity.current.fontScale.coerceAtLeast(1f)).sp,
            maxFontSize = 12.sp,
        ),
    )
}

@Composable
private fun QuickActions(day: LocalDate, canEditPeriod: Boolean, onChoose: (DockAction) -> Unit) {
    val title = stringResource(R.string.dock_add)
    val date = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(currentLocale()))
    Surface(
        modifier = Modifier.width(304.dp).semantics { paneTitle = title },
        color = DockColor, contentColor = Color.White, shape = RoundedCornerShape(28.dp), border = Rim, shadowElevation = 8.dp,
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date, Modifier.padding(vertical = 4.dp), color = Color.White, style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth()) {
                DockAction.entries.forEach { action ->
                    val enabled = action != DockAction.PERIOD || canEditPeriod
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                            .clickable(enabled, role = Role.Button) { onChoose(action) }
                            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(action.icon, contentDescription = null, tint = action.tint,
                            modifier = Modifier.background(action.tint.copy(alpha = 0.14f), CircleShape)
                                .padding(9.dp).size(24.dp))
                        DockLabel(action.label)
                    }
                }
            }
        }
    }
}
