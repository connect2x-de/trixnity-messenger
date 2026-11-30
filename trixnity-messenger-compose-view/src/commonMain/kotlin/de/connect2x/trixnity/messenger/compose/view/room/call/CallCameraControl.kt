package de.connect2x.trixnity.messenger.compose.view.room.call

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerCallApi
import de.connect2x.trixnity.messenger.call.CallCameraDevice
import de.connect2x.trixnity.messenger.call.CallCameraSelection
import de.connect2x.trixnity.messenger.compose.view.Platform
import de.connect2x.trixnity.messenger.compose.view.common.SplitMenuButton
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.isMobile
import de.connect2x.trixnity.messenger.compose.view.root.IsSinglePane

@TrixnityMessengerCallApi
@Composable
internal fun CallCameraControl(
    cameraEnabled: Boolean,
    selection: CallCameraSelection?,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onSelect: (String?) -> Unit,
    i18n: I18nView,
) {
    val active = cameraEnabled
    val canSelect = cameraEnabled && selection != null
    var expanded by remember(canSelect) { mutableStateOf(false) }
    val devices = selection?.devices.orEmpty()
    val selectedIndex = devices.indexOfFirst { it.id == selection?.selectedId }
    val isMobile = Platform.current.isMobile
    val cameraIcon: @Composable () -> Unit = {
        Icon(
            if (active) Icons.Default.Videocam else Icons.Default.VideocamOff,
            if (active) i18n.callCameraOff() else i18n.callCameraOn(),
        )
    }
    val cameraLabel =
        when {
            isMobile -> i18n.callCamera()
            selectedIndex >= 0 -> devices[selectedIndex].label(selectedIndex, i18n)
            else -> i18n.callDefaultCamera()
        }

    SplitMenuButton(
        expanded = expanded,
        onExpandedChange = {
            expanded = it
            if (it) onOpen()
        },
        onClick = onToggle,
        menuContentDescription = i18n.callSelectCamera(),
        modifier = Modifier.widthIn(max = 224.dp),
        menuEnabled = canSelect,
        compact = IsSinglePane.current,
        icon = cameraIcon,
        content = {
            if (!IsSinglePane.current) {
                Text(
                    cameraLabel,
                    Modifier.widthIn(max = 112.dp),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) {
        if (isMobile) {
            DropdownMenuItem(
                text = { Text(i18n.callSwitchCamera()) },
                leadingIcon = { Icon(Icons.Default.Cameraswitch, contentDescription = null) },
                enabled = selection?.loading != true && devices.size > 1,
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
        } else if (selection?.loading == true || devices.isEmpty()) {
            DropdownMenuItem(
                text = { Text(if (selection?.loading == true) i18n.loading() else i18n.callNoCameras()) },
                enabled = false,
                onClick = {},
            )
        } else {
            devices.forEachIndexed { index, device ->
                val isSelected = index == selectedIndex
                DropdownMenuItem(
                    text = { Text(device.label(index, i18n)) },
                    modifier = Modifier.semantics { selected = isSelected },
                    trailingIcon =
                        if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                    onClick = {
                        expanded = false
                        onSelect(device.id)
                    },
                )
            }
        }
    }
}

@TrixnityMessengerCallApi
private fun CallCameraDevice.label(index: Int, i18n: I18nView): String {
    return label.ifBlank { i18n.callCameraDevice(index + 1) }
}
