package com.majkeylab.seliacycles

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController

private enum class CustomColorTarget(@param:StringRes val label: Int) {
    PRIMARY(R.string.custom_primary_color),
    SECONDARY(R.string.custom_secondary_color),
    TERTIARY(R.string.custom_tertiary_color),
    ENTRY(R.string.custom_entry_color),
    BACKGROUND(R.string.appearance_background),
    SURFACE(R.string.appearance_surface),
    TEXT(R.string.appearance_text),
}

@Composable
internal fun ThemeModeSelector(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTheme.entries.forEach { theme ->
            val isSelected = selected == theme
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 64.dp).clip(shape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(theme) },
                    ).padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(themeIcon(theme), contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(themeLabel(theme)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun CustomPaletteSettings(settings: AppSettings, onSave: (AppSettings) -> Unit) {
    val custom = settings.customPalette
    var target by remember { mutableStateOf<CustomColorTarget?>(null) }
    var showHex by remember { mutableStateOf(false) }
    var primary by remember(custom.primaryRgb) { mutableStateOf(custom.primaryRgb.rgbHex()) }
    var secondary by remember(custom.secondaryRgb) { mutableStateOf(custom.secondaryRgb.rgbHex()) }
    var tertiary by remember(custom.tertiaryRgb) { mutableStateOf(custom.tertiaryRgb.rgbHex()) }
    var entry by remember(custom.entryRgb) { mutableStateOf(custom.entryRgb.rgbHex()) }
    val dark = LocalAppDarkTheme.current
    val scheme = paletteColorScheme(AppPalette.CUSTOM, custom,
        if (settings.paletteFor(dark) == AppPalette.CUSTOM) dark else !dark)
    SectionLabel(Icons.Outlined.Palette, R.string.custom_colors)
    CustomColorRow(CustomColorTarget.PRIMARY, custom.primaryRgb) { target = CustomColorTarget.PRIMARY }
    CustomColorRow(CustomColorTarget.SECONDARY, custom.secondaryRgb) { target = CustomColorTarget.SECONDARY }
    CustomColorRow(CustomColorTarget.TERTIARY, custom.tertiaryRgb) { target = CustomColorTarget.TERTIARY }
    CustomColorRow(CustomColorTarget.ENTRY, custom.entryRgb) { target = CustomColorTarget.ENTRY }
    CustomColorRow(CustomColorTarget.BACKGROUND, custom.backgroundRgb ?: (scheme.background.toArgb() and 0xFFFFFF)) { target = CustomColorTarget.BACKGROUND }
    CustomColorRow(CustomColorTarget.SURFACE, custom.surfaceRgb ?: (scheme.surface.toArgb() and 0xFFFFFF)) { target = CustomColorTarget.SURFACE }
    CustomColorRow(CustomColorTarget.TEXT, custom.textRgb ?: (scheme.onSurface.toArgb() and 0xFFFFFF)) { target = CustomColorTarget.TEXT }
    Text(stringResource(R.string.appearance_contrast_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = { showHex = !showHex }) {
        Icon(Icons.Outlined.Palette, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.exact_colors))
        Spacer(Modifier.width(4.dp))
        Icon(if (showHex) Icons.Outlined.Remove else Icons.Default.Add, contentDescription = null)
    }
    if (showHex) {
        HexColorField(primary, {
            primary = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(primaryRgb = rgb))) }
        }, R.string.custom_primary_color)
        HexColorField(secondary, {
            secondary = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(secondaryRgb = rgb))) }
        }, R.string.custom_secondary_color)
        HexColorField(tertiary, {
            tertiary = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(tertiaryRgb = rgb))) }
        }, R.string.custom_tertiary_color)
        HexColorField(entry, {
            entry = it
            parseRgbHex(it)?.let { rgb -> onSave(settings.copy(customPalette = custom.copy(entryRgb = rgb))) }
        }, R.string.custom_entry_color)
        listOf(CustomColorTarget.BACKGROUND, CustomColorTarget.SURFACE, CustomColorTarget.TEXT).forEach { field ->
            val value = when (field) {
                CustomColorTarget.BACKGROUND -> custom.backgroundRgb ?: (scheme.background.toArgb() and 0xFFFFFF)
                CustomColorTarget.SURFACE -> custom.surfaceRgb ?: (scheme.surface.toArgb() and 0xFFFFFF)
                else -> custom.textRgb ?: (scheme.onSurface.toArgb() and 0xFFFFFF)
            }
            var hex by remember(value) { mutableStateOf(value.rgbHex()) }
            HexColorField(hex, { input ->
                hex = input
                parseRgbHex(input)?.let { rgb ->
                    onSave(settings.copy(customPalette = when (field) {
                        CustomColorTarget.BACKGROUND -> custom.copy(backgroundRgb = rgb)
                        CustomColorTarget.SURFACE -> custom.copy(surfaceRgb = rgb)
                        else -> custom.copy(textRgb = rgb)
                    }))
                }
            }, field.label)
        }
    }
    OutlinedButton(
        onClick = { onSave(settings.copy(customPalette = CustomPalette())) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Outlined.Refresh, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.reset_colors))
    }
    target?.let { selectedTarget ->
        val initial = when (selectedTarget) {
            CustomColorTarget.PRIMARY -> custom.primaryRgb
            CustomColorTarget.SECONDARY -> custom.secondaryRgb
            CustomColorTarget.TERTIARY -> custom.tertiaryRgb
            CustomColorTarget.ENTRY -> custom.entryRgb
            CustomColorTarget.BACKGROUND -> custom.backgroundRgb ?: (scheme.background.toArgb() and 0xFFFFFF)
            CustomColorTarget.SURFACE -> custom.surfaceRgb ?: (scheme.surface.toArgb() and 0xFFFFFF)
            CustomColorTarget.TEXT -> custom.textRgb ?: (scheme.onSurface.toArgb() and 0xFFFFFF)
        }
        ColorPickerDialog(
            title = selectedTarget.label,
            initialRgb = initial,
            onDismiss = { target = null },
            onSave = { rgb ->
                val updated = when (selectedTarget) {
                    CustomColorTarget.PRIMARY -> custom.copy(primaryRgb = rgb)
                    CustomColorTarget.SECONDARY -> custom.copy(secondaryRgb = rgb)
                    CustomColorTarget.TERTIARY -> custom.copy(tertiaryRgb = rgb)
                    CustomColorTarget.ENTRY -> custom.copy(entryRgb = rgb)
                    CustomColorTarget.BACKGROUND -> custom.copy(backgroundRgb = rgb)
                    CustomColorTarget.SURFACE -> custom.copy(surfaceRgb = rgb)
                    CustomColorTarget.TEXT -> custom.copy(textRgb = rgb)
                }
                onSave(settings.copy(customPalette = updated))
                target = null
            },
        )
    }
}

@Composable
private fun CustomColorRow(target: CustomColorTarget, rgb: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF000000L or rgb.toLong())))
        Column(Modifier.weight(1f)) {
            Text(stringResource(target.label), fontWeight = FontWeight.SemiBold)
            Text("#${rgb.rgbHex()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
    }
}

@Composable
internal fun ColorPickerDialog(
    @StringRes title: Int,
    initialRgb: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val controller = rememberColorPickerController()
    var selectedRgb by remember(title, initialRgb) { mutableIntStateOf(initialRgb) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HsvColorPicker(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    controller = controller,
                    initialColor = Color(0xFF000000L or initialRgb.toLong()),
                    onColorChanged = { envelope ->
                        if (envelope.fromUser) selectedRgb = envelope.color.toArgb() and 0xFFFFFF
                    },
                )
                BrightnessSlider(
                    modifier = Modifier.fillMaxWidth().height(28.dp),
                    controller = controller,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .background(Color(0xFF000000L or selectedRgb.toLong())),
                    )
                    Text("#${selectedRgb.rgbHex()}", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(selectedRgb) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun HexColorField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int) {
    val valid = parseRgbHex(value) != null
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val cleaned = input.removePrefix("#").filter { it.digitToIntOrNull(16) != null }.take(6).uppercase()
            onValueChange(cleaned)
        },
        label = { Text(stringResource(label)) },
        prefix = { Text("#") },
        leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
        supportingText = if (valid) null else {{ Text(stringResource(R.string.hex_color_hint)) }},
        isError = !valid,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun Int.rgbHex(): String = toString(16).padStart(6, '0').uppercase()

private fun themeIcon(theme: AppTheme): ImageVector = when (theme) {
    AppTheme.SYSTEM -> Icons.Outlined.Devices
    AppTheme.LIGHT -> Icons.Outlined.WbSunny
    AppTheme.DARK -> Icons.Outlined.Bedtime
}

@StringRes
private fun themeLabel(theme: AppTheme): Int = when (theme) {
    AppTheme.SYSTEM -> R.string.theme_system
    AppTheme.LIGHT -> R.string.theme_light
    AppTheme.DARK -> R.string.theme_dark
}

@StringRes
internal fun paletteLabel(palette: AppPalette): Int = when (palette) {
    AppPalette.SELIA -> R.string.palette_selia
    AppPalette.ROSE -> R.string.palette_rose
    AppPalette.OCEAN -> R.string.palette_ocean
    AppPalette.FOREST -> R.string.palette_forest
    AppPalette.SUNSET -> R.string.palette_sunset
    AppPalette.LILAC -> R.string.palette_lilac
    AppPalette.CUSTOM -> R.string.palette_custom
    AppPalette.MATERIAL -> R.string.palette_material
    AppPalette.AMOLED -> R.string.palette_amoled
    AppPalette.GRAPHITE -> R.string.palette_graphite
    AppPalette.SAND -> R.string.palette_sand
    AppPalette.MINT -> R.string.palette_mint
}
