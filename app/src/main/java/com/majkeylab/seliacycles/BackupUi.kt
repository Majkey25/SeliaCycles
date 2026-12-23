package com.majkeylab.seliacycles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** Passwords stay in memory only: `remember` instead of saved state, which Android writes to disk. */
@Composable
internal fun NewBackupDialog(passwordRequired: Boolean, onDismiss: () -> Unit, onConfirm: (String?) -> Unit) {
    var protect by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val longEnough = password.length >= BackupCrypto.MIN_PASSWORD_LENGTH
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (passwordRequired) R.string.auto_backup else R.string.my_calendar_export_action)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (passwordRequired) Text(stringResource(R.string.auto_backup_password_body))
                else SwitchRow(R.string.backup_protect, protect) { protect = it }
                if (passwordRequired || protect) {
                    PasswordField(R.string.backup_password, password, ImeAction.Next,
                        error = stringResource(R.string.backup_password_short, BackupCrypto.MIN_PASSWORD_LENGTH)
                            .takeIf { password.isNotEmpty() && !longEnough }) { password = it }
                    PasswordField(R.string.backup_password_repeat, repeated, ImeAction.Done,
                        error = stringResource(R.string.backup_password_mismatch)
                            .takeIf { repeated.isNotEmpty() && repeated != password }) { repeated = it }
                    Text(stringResource(R.string.backup_password_warning), style = MaterialTheme.typography.bodySmall)
                } else Text(stringResource(R.string.my_calendar_export_body), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            val protected = passwordRequired || protect
            TextButton(onClick = { onConfirm(password.takeIf { protected }) }, enabled = !protected || longEnough && repeated == password) {
                Text(stringResource(if (passwordRequired) R.string.auto_backup_choose_folder else R.string.backup_choose_place))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun OpenBackupDialog(wrong: Boolean, busy: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.backup_open_title)) },
        text = {
            PasswordField(R.string.backup_password, password, ImeAction.Done,
                error = stringResource(R.string.backup_password_wrong).takeIf { wrong && !busy }) { password = it }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = !busy && password.isNotEmpty()) { Text(stringResource(R.string.backup_open)) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PasswordField(label: Int, value: String, imeAction: ImeAction, error: String?, onChange: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(if (visible) R.string.password_hide else R.string.password_show))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
