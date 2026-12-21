/*
 * Copyright (c) 2026 Meshtastic LLC
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.meshtastic.feature.connections.pangea

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.pangea.RadioAutoConfig
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.ble_scan_needs_location_services
import org.meshtastic.core.resources.bluetooth
import org.meshtastic.core.resources.bluetooth_disabled
import org.meshtastic.core.resources.bluetooth_permission_blocked_rationale
import org.meshtastic.core.resources.bluetooth_permission_blocked_rationale_pre31
import org.meshtastic.core.resources.bluetooth_permission_rationale
import org.meshtastic.core.resources.bluetooth_permission_rationale_pre31
import org.meshtastic.core.resources.bonding_failed_permissions
import org.meshtastic.core.resources.close
import org.meshtastic.core.resources.network
import org.meshtastic.core.resources.open_bluetooth_settings
import org.meshtastic.core.resources.open_location_settings
import org.meshtastic.core.resources.open_settings
import org.meshtastic.core.resources.pangea_pair_code_failed
import org.meshtastic.core.resources.pangea_pair_code_failed_body
import org.meshtastic.core.resources.pangea_pair_code_hint
import org.meshtastic.core.resources.pangea_pair_connecting
import org.meshtastic.core.resources.pangea_pair_desc
import org.meshtastic.core.resources.pangea_pair_failed
import org.meshtastic.core.resources.pangea_pair_failed_body
import org.meshtastic.core.resources.pangea_pair_first_time
import org.meshtastic.core.resources.pangea_pair_looking
import org.meshtastic.core.resources.pangea_pair_search_again
import org.meshtastic.core.resources.pangea_pair_title
import org.meshtastic.core.resources.pangea_pair_try_again
import org.meshtastic.core.resources.pangea_pair_usb_refused
import org.meshtastic.core.resources.pangea_pair_usb_refused_body
import org.meshtastic.core.resources.pangea_radio
import org.meshtastic.core.resources.usb
import org.meshtastic.core.ui.component.PermissionRecoveryCard
import org.meshtastic.core.ui.component.RecoveryCard
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosActivityIndicator
import org.meshtastic.core.ui.ios.IosButton
import org.meshtastic.core.ui.ios.IosButtonStyle
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.iosLastLine
import org.meshtastic.core.ui.ios.iosPressable
import org.meshtastic.core.ui.util.PermissionStatus
import org.meshtastic.core.ui.util.PermissionUiState
import org.meshtastic.core.ui.util.bleScanRequiresLocationServices
import org.meshtastic.core.ui.util.isBluetoothDisabled
import org.meshtastic.core.ui.util.isGpsDisabled
import org.meshtastic.core.ui.util.rememberBluetoothPermissionState
import org.meshtastic.core.ui.util.rememberLocalNetworkPermissionState
import org.meshtastic.core.ui.util.rememberOpenBluetoothSettings
import org.meshtastic.core.ui.util.rememberOpenLocationSettings
import org.meshtastic.core.ui.viewmodel.ConnectionsViewModel
import org.meshtastic.feature.connections.PairingFailure
import org.meshtastic.feature.connections.PairingFailureEvent
import org.meshtastic.feature.connections.ScannerViewModel
import org.meshtastic.feature.connections.model.DeviceListEntry
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Pair Your Radio, as on the Pangea iPhone app (PairRadioView): looks for radios nearby, connects to the one tapped and
 * waits until it has sent its settings, then calls [onPair]. Pangea radios are listed first. With
 * [finishIfAlreadyConnected] (first-run setup), a radio that is already connected moves straight on.
 *
 * Unlike iOS there is no "Switch to this radio?" warning: Android keeps each radio's chats in its own database, so
 * switching doesn't remove any.
 */
@Suppress("LongMethod")
@Composable
fun PairRadioContent(
    onPair: () -> Unit,
    modifier: Modifier = Modifier,
    finishIfAlreadyConnected: Boolean = true,
    scanModel: ScannerViewModel = koinViewModel(),
    connectionsViewModel: ConnectionsViewModel = koinViewModel(),
) {
    val c = Ios.colors
    val bleDevices by scanModel.bleDevicesForUi.collectAsStateWithLifecycle()
    val networkDevices by scanModel.discoveredTcpDevicesForUi.collectAsStateWithLifecycle()
    val usbDevices by scanModel.usbDevicesForUi.collectAsStateWithLifecycle()
    // Demo Mode, last: only offered in debug builds or with hidden features unlocked, as on the Connect screen.
    val demoDevices by scanModel.virtualDevicesForUi.collectAsStateWithLifecycle()
    val isBleScanning by scanModel.isBleScanning.collectAsStateWithLifecycle()
    val isNetworkScanning by scanModel.isNetworkScanning.collectAsStateWithLifecycle()
    val blePermissionRefusal by scanModel.blePermissionRefusal.collectAsStateWithLifecycle()
    // What stands between this page and a Bluetooth search. Setup asks for the permission a page earlier but moves on
    // whatever the answer, and this page also opens from Settings, so none of it can be taken as given.
    val bluetoothPermission = rememberBluetoothPermissionState()
    val localNetworkPermission = rememberLocalNetworkPermissionState()
    val blocker =
        pairBluetoothBlocker(
            bluetoothSupported = scanModel.bluetoothSupported,
            permissionGranted = bluetoothPermission.isGranted,
            bluetoothOff = isBluetoothDisabled(),
            locationServicesOff = bleScanRequiresLocationServices && isGpsDisabled(),
        )
    var selected by remember { mutableStateOf<DeviceListEntry?>(null) }
    // How the last tap ended, when it did not end connected.
    var failure by remember { mutableStateOf<PairOutcome?>(null) }
    // The view model's count of failed pairings when the radio was tapped, to tell this tap's failure from an old one.
    var failuresBeforeTap by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val currentOnPair by rememberUpdatedState(onPair)

    fun finish() {
        if (!finished) {
            finished = true
            currentOnPair()
        }
    }

    LaunchedEffect(Unit) {
        if (finishIfAlreadyConnected && connectionsViewModel.connectionState.value is ConnectionState.Connected) {
            finish()
        }
    }
    // Look for radios while the page is on screen and nothing is connecting: not in the background, where a Bluetooth
    // scan only drains the battery, and not during a connection, which a scan competes with for the phone's radio.
    // Keyed on what can block a search, so granting the permission or switching Bluetooth on starts one without a tap.
    // The network is searched only where the app may: Android 17 asks first, and without the grant the system puts up
    // its own device picker. Calling startBleScan() then startNetworkScan() here, as this page first did, searched the
    // network only: each of those stops the other.
    val searching = selected == null && !finished
    LifecycleStartEffect(searching, blocker, localNetworkPermission.isGranted) {
        if (searching) {
            scanModel.startPairingScan(bluetooth = blocker == null, network = localNetworkPermission.isGranted)
        }
        onStopOrDispose { scanModel.stopPairingScan() }
    }
    val scanning = isBleScanning || isNetworkScanning
    // Off for a moment, not merely between a stop and the start that follows it (the first frame, a grant landing).
    val searchStopped by
        produceState(initialValue = false, scanning) {
            if (scanning) {
                value = false
            } else {
                delay(SEARCH_SETTLE)
                value = true
            }
        }
    LaunchedEffect(selected) {
        if (selected == null) return@LaunchedEffect
        val outcome =
            awaitPairOutcome(
                connectionState = connectionsViewModel.connectionState,
                pairingFailure = scanModel.pairingFailure,
                failuresBeforeTap = failuresBeforeTap,
                timeout = CONNECT_TIMEOUT,
            )
        if (outcome == PairOutcome.CONNECTED) {
            finish()
        } else {
            failure = outcome
            // Clearing the pick starts the search again, through the effect above.
            selected = null
        }
    }

    val radios =
        (bleDevices + networkDevices + usbDevices)
            .distinctBy { it.fullAddress }
            .sortedByDescending { RadioAutoConfig.isPangeaRadio(it.name) } + demoDevices
    val working = selected != null && !finished

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            IosIcons.AntennaTwoTone,
            contentDescription = null,
            tint = c.tint,
            modifier = Modifier.padding(top = 20.dp).size(58.dp),
        )
        Text(
            stringResource(Res.string.pangea_pair_title),
            style = Ios.type.largeTitle,
            color = c.label,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 9.dp),
        )
        Text(
            stringResource(Res.string.pangea_pair_desc).iosLastLine(),
            style = Ios.type.body,
            color = c.secondaryLabel,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 11.dp),
        )
        Spacer(Modifier.size(24.dp))
        when {
            working -> Progress()

            else -> {
                pairFailureToShow(failure, permissionRefused = blePermissionRefusal)?.let { ErrorCard(it) }
                BluetoothBlockerCard(blocker, bluetoothPermission)
                // The phone refused a scan or a pairing although the app holds the permission (a partial grant, or a
                // phone maker's quirk). The Connections screen says so; this page only said it was looking.
                if (blocker == null && blePermissionRefusal) {
                    RecoveryCard(
                        message = stringResource(Res.string.bonding_failed_permissions),
                        actionLabel = stringResource(Res.string.open_settings),
                        onAction = {
                            scanModel.clearBlePermissionRefusal()
                            bluetoothPermission.openAppSettings()
                        },
                        modifier = Modifier.padding(bottom = 16.dp),
                        onDismiss = { scanModel.clearBlePermissionRefusal() },
                        dismissContentDescription = stringResource(Res.string.close),
                    )
                }
                if (radios.isEmpty()) {
                    when (pairEmptyState(blocked = blocker != null, scanning = scanning || !searchStopped)) {
                        // The card above says what to do. A spinner under it would promise a search that isn't running.
                        PairEmptyState.BLOCKED -> Unit

                        PairEmptyState.LOOKING -> Looking()

                        PairEmptyState.STOPPED ->
                            SearchAgain {
                                scanModel.startPairingScan(
                                    bluetooth = blocker == null,
                                    network = localNetworkPermission.isGranted,
                                )
                            }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        radios.forEach { entry ->
                            RadioRow(entry) {
                                failure = null
                                // Read before the tap is handed on: a pairing can fail before onSelected returns.
                                failuresBeforeTap = scanModel.pairingFailure.value?.attempt ?: 0
                                // An unpaired radio asks for Android's pairing dialog first, then connects by itself.
                                // If that pairing fails this page says so, so the app-wide alert is not raised too.
                                scanModel.onSelected(entry, alertOnPairingFailure = false)
                                selected = entry
                            }
                        }
                    }
                    Text(
                        stringResource(Res.string.pangea_pair_code_hint),
                        style = Ios.type.footnote,
                        color = c.secondaryLabel,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                }
            }
        }
    }
}

/** How a tap on a radio ended. */
internal enum class PairOutcome {
    /** The radio connected and sent its settings. */
    CONNECTED,

    /** Nothing connected in time: the radio is off, out of range, or would not take the connection. */
    TIMED_OUT,

    /** Android's Bluetooth pairing ended without a bond: a wrong code, or a dialog cancelled or left unanswered. */
    PAIRING_FAILED,

    /** Android's dialog asking to let the app use the USB device was declined. */
    USB_REFUSED,
}

/**
 * Waits for the tapped radio to finish its handshake (settings and radios nearby downloaded), for its pairing to fail,
 * or for [timeout], whichever comes first.
 *
 * A radio that was already connected when the tap landed doesn't count as [PairOutcome.CONNECTED] until the connection
 * has dropped and come back. A pairing failure counts only if it is newer than [failuresBeforeTap], the view model's
 * count when the radio was tapped, so one left from an earlier try can't end this one.
 */
internal suspend fun awaitPairOutcome(
    connectionState: Flow<ConnectionState>,
    pairingFailure: Flow<PairingFailureEvent?>,
    failuresBeforeTap: Int,
    timeout: Duration,
): PairOutcome = withTimeoutOrNull(timeout) {
    merge(
        connectionState
            .dropWhile { it is ConnectionState.Connected }
            .filter { it is ConnectionState.Connected }
            .map { PairOutcome.CONNECTED },
        pairingFailure
            .filterNotNull()
            .filter { it.attempt > failuresBeforeTap }
            .map {
                when (it.kind) {
                    PairingFailure.BLUETOOTH -> PairOutcome.PAIRING_FAILED
                    PairingFailure.USB_PERMISSION -> PairOutcome.USB_REFUSED
                }
            },
    )
        .first()
} ?: PairOutcome.TIMED_OUT

/**
 * The failure Pair Your Radio explains in its own card, or null. A pairing Android refused for want of a permission has
 * a card of its own with the button that fixes it, and saying "check the code" beside that would point the wrong way.
 */
internal fun pairFailureToShow(failure: PairOutcome?, permissionRefused: Boolean): PairOutcome? =
    failure.takeUnless { it == PairOutcome.PAIRING_FAILED && permissionRefused }

/** Why Pair Your Radio can't search for Bluetooth radios, the most basic reason first. */
internal enum class PairBluetoothBlocker {
    /** The app may not scan: never asked, declined, or (before Android 12) no Location permission. */
    PERMISSION,

    /** The phone's Bluetooth is switched off. */
    BLUETOOTH_OFF,

    /** Android 11 and older return no scan results, and no error, while Location is switched off. */
    LOCATION_OFF,
}

/**
 * What stops a Bluetooth search, or null when nothing does. Hardware without Bluetooth has nothing to fix, so it is
 * never "blocked": such a device pairs over USB or the network.
 */
internal fun pairBluetoothBlocker(
    bluetoothSupported: Boolean,
    permissionGranted: Boolean,
    bluetoothOff: Boolean,
    locationServicesOff: Boolean,
): PairBluetoothBlocker? = when {
    !bluetoothSupported -> null
    !permissionGranted -> PairBluetoothBlocker.PERMISSION
    bluetoothOff -> PairBluetoothBlocker.BLUETOOTH_OFF
    locationServicesOff -> PairBluetoothBlocker.LOCATION_OFF
    else -> null
}

/** What Pair Your Radio shows where the radios go while none has been found. */
internal enum class PairEmptyState {
    /** A card above already says why the page can't look and what to do about it. */
    BLOCKED,

    /** A search is running. */
    LOOKING,

    /** No search is running and nothing on the page explains why, so offer to start one. */
    STOPPED,
}

internal fun pairEmptyState(blocked: Boolean, scanning: Boolean): PairEmptyState = when {
    blocked -> PairEmptyState.BLOCKED
    scanning -> PairEmptyState.LOOKING
    else -> PairEmptyState.STOPPED
}

/** What to do about a Bluetooth search that can't run, with the button that does it. Nothing when it can. */
@Composable
private fun BluetoothBlockerCard(blocker: PairBluetoothBlocker?, permission: PermissionUiState) {
    val spacing = Modifier.padding(bottom = 16.dp)
    when (blocker) {
        null -> Unit

        PairBluetoothBlocker.PERMISSION -> {
            val willNotAskAgain = permission.status == PermissionStatus.PERMANENTLY_DENIED
            // Before Android 12 the permission behind a Bluetooth scan is Location, so the words have to name that.
            val rationale =
                when {
                    willNotAskAgain && bleScanRequiresLocationServices ->
                        Res.string.bluetooth_permission_blocked_rationale_pre31

                    willNotAskAgain -> Res.string.bluetooth_permission_blocked_rationale

                    bleScanRequiresLocationServices -> Res.string.bluetooth_permission_rationale_pre31

                    else -> Res.string.bluetooth_permission_rationale
                }
            PermissionRecoveryCard(state = permission, rationale = stringResource(rationale), modifier = spacing)
        }

        PairBluetoothBlocker.BLUETOOTH_OFF ->
            RecoveryCard(
                message = stringResource(Res.string.bluetooth_disabled),
                actionLabel = stringResource(Res.string.open_bluetooth_settings),
                onAction = rememberOpenBluetoothSettings(),
                modifier = spacing,
            )

        PairBluetoothBlocker.LOCATION_OFF ->
            RecoveryCard(
                message = stringResource(Res.string.ble_scan_needs_location_services),
                actionLabel = stringResource(Res.string.open_location_settings),
                onAction = rememberOpenLocationSettings(),
                modifier = spacing,
            )
    }
}

/** Shown when no search is running and nothing else on the page says why, such as after the phone refused a scan. */
@Composable
private fun SearchAgain(onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(Res.string.pangea_pair_failed_body),
            style = Ios.type.body,
            color = Ios.colors.secondaryLabel,
            textAlign = TextAlign.Center,
        )
        IosButton(
            text = stringResource(Res.string.pangea_pair_search_again),
            onClick = onClick,
            style = IosButtonStyle.Tinted,
            fullWidth = false,
        )
    }
}

@Composable
private fun Looking() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IosActivityIndicator(color = Ios.colors.secondaryLabel)
        Text(stringResource(Res.string.pangea_pair_looking), style = Ios.type.body, color = Ios.colors.secondaryLabel)
    }
}

@Composable
private fun Progress() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IosActivityIndicator(color = Ios.colors.secondaryLabel, size = 32.dp)
        Text(stringResource(Res.string.pangea_pair_connecting), style = Ios.type.headline, color = Ios.colors.label)
        Text(
            stringResource(Res.string.pangea_pair_first_time),
            style = Ios.type.footnote,
            color = Ios.colors.secondaryLabel,
        )
    }
}

/** Says how the last tap failed and what to try, in the words for that failure. */
@Composable
private fun ErrorCard(failure: PairOutcome) {
    val c = Ios.colors
    val orange = c.systemOrange
    val (title, body) =
        when (failure) {
            PairOutcome.PAIRING_FAILED -> Res.string.pangea_pair_code_failed to Res.string.pangea_pair_code_failed_body

            PairOutcome.USB_REFUSED -> Res.string.pangea_pair_usb_refused to Res.string.pangea_pair_usb_refused_body

            PairOutcome.TIMED_OUT,
            PairOutcome.CONNECTED,
            -> Res.string.pangea_pair_failed to Res.string.pangea_pair_failed_body
        }
    Column(
        Modifier.fillMaxWidth()
            .padding(bottom = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(orange.copy(alpha = 0.12f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(IosIcons.WarningFill, contentDescription = null, tint = orange, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(title), style = Ios.type.headline, color = orange)
        }
        Text(stringResource(body), style = Ios.type.subheadline, color = c.secondaryLabel)
        Text(stringResource(Res.string.pangea_pair_try_again), style = Ios.type.subheadline, color = c.label)
    }
}

@Composable
private fun RadioRow(entry: DeviceListEntry, onClick: () -> Unit) {
    val c = Ios.colors
    val serial = RadioAutoConfig.pangeaSerial(entry.name)
    val transport =
        when (entry) {
            is DeviceListEntry.Ble -> stringResource(Res.string.bluetooth)
            is DeviceListEntry.Usb -> stringResource(Res.string.usb)
            else -> stringResource(Res.string.network)
        }
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.secondaryFill)
            .iosPressable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (serial != null) IosIcons.CheckSeal else IosIcons.RadioWaves,
            contentDescription = null,
            tint = if (serial != null) c.tint else c.secondaryLabel,
            modifier = Modifier.width(36.dp).size(28.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (serial != null) stringResource(Res.string.pangea_radio) else entry.name,
                style = Ios.type.headline.copy(fontWeight = FontWeight.SemiBold),
                color = c.label,
            )
            Text(serial ?: transport, style = Ios.type.subheadline, color = c.secondaryLabel)
        }
        Icon(IosIcons.ChevronRight, contentDescription = null, tint = c.tertiaryLabel, modifier = Modifier.size(16.dp))
    }
}

/** How long to wait for a picked radio to connect and send its settings before offering the list again. */
private val CONNECT_TIMEOUT = 90.seconds

/** How long no search has to have been running before the page offers to start one, in place of its spinner. */
private val SEARCH_SETTLE = 1.seconds
