package com.example.abhoy.ui.home

import android.Manifest.permission.POST_NOTIFICATIONS
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.abhoy.R
import com.example.abhoy.fakecall.FakeCall
import com.example.abhoy.fakecall.FakeCallController

private val delays = listOf(
    10_000L to R.string.delay_10_seconds,
    60_000L to R.string.delay_1_minute,
    5 * 60_000L to R.string.delay_5_minutes,
)
private const val MAX_NAME_LENGTH = 40

@Composable
fun FakeCallDialog(call: FakeCall?, controller: FakeCallController, onRefused: () -> Unit, onDismiss: () -> Unit) {
    if (call?.phase == FakeCall.Phase.Scheduled) {
        MessageDialog(
            title = stringResource(R.string.fake_call_waiting),
            text = stringResource(R.string.fake_call_waiting_text, call.name),
            confirm = stringResource(R.string.fake_call_cancel),
            onConfirm = {
                controller.cancelScheduled()
                onDismiss()
            },
            onDismiss = onDismiss,
            dismiss = stringResource(R.string.close)
        )
        return
    }

    val defaultName = stringResource(R.string.fake_call_default_name)
    var name by rememberSaveable { mutableStateOf(defaultName) }
    var choice by rememberSaveable { mutableIntStateOf(0) }
    val start = {
        if (controller.canRing()) {
            controller.schedule(name.trim().ifEmpty { defaultName }, delays[choice].first)
        } else {
            onRefused()
        }
        onDismiss()
    }
    val permission = rememberLauncherForActivityResult(RequestPermission()) { start() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fake_call)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.fake_call_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(Modifier.selectableGroup()) {
                    delays.forEachIndexed { index, (_, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(choice == index, role = Role.RadioButton) { choice = index }
                        ) {
                            RadioButton(selected = choice == index, onClick = null)
                            Text(stringResource(label), Modifier.padding(start = 12.dp))
                        }
                    }
                }
                Text(stringResource(R.string.fake_call_note))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !controller.canRing()) {
                        permission.launch(POST_NOTIFICATIONS)
                    } else {
                        start()
                    }
                }
            ) { Text(stringResource(R.string.start)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
