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
@file:Suppress("TooManyFunctions")

package org.meshtastic.feature.firmware

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.m3.Markdown
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.CommonUri
import org.meshtastic.core.database.entity.FirmwareRelease
import org.meshtastic.core.database.entity.FirmwareReleaseType
import org.meshtastic.core.model.DeviceHardware
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.UiText
import org.meshtastic.core.resources.back
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.chirpy
import org.meshtastic.core.resources.dont_show_again_for_device
import org.meshtastic.core.resources.firmware_maintenance_select_drive
import org.meshtastic.core.resources.firmware_maintenance_upgrade_bootloader_action
import org.meshtastic.core.resources.firmware_maintenance_upgrade_confirm_text
import org.meshtastic.core.resources.firmware_maintenance_upgrade_confirm_title
import org.meshtastic.core.resources.firmware_recovery_button
import org.meshtastic.core.resources.firmware_recovery_explanation
import org.meshtastic.core.resources.firmware_update_almost_there
import org.meshtastic.core.resources.firmware_update_alpha
import org.meshtastic.core.resources.firmware_update_checking
import org.meshtastic.core.resources.firmware_update_confirm_file_button
import org.meshtastic.core.resources.firmware_update_confirm_file_message
import org.meshtastic.core.resources.firmware_update_confirm_file_title
import org.meshtastic.core.resources.firmware_update_currently_installed
import org.meshtastic.core.resources.firmware_update_device
import org.meshtastic.core.resources.firmware_update_disclaimer_chirpy_says
import org.meshtastic.core.resources.firmware_update_disclaimer_text
import org.meshtastic.core.resources.firmware_update_disclaimer_title
import org.meshtastic.core.resources.firmware_update_disconnect_warning
import org.meshtastic.core.resources.firmware_update_do_not_close
import org.meshtastic.core.resources.firmware_update_done
import org.meshtastic.core.resources.firmware_update_error
import org.meshtastic.core.resources.firmware_update_hang_tight
import org.meshtastic.core.resources.firmware_update_keep_device_close
import org.meshtastic.core.resources.firmware_update_latest
import org.meshtastic.core.resources.firmware_update_local_file
import org.meshtastic.core.resources.firmware_update_method_detail
import org.meshtastic.core.resources.firmware_update_nightly
import org.meshtastic.core.resources.firmware_update_rak4631_bootloader_hint
import org.meshtastic.core.resources.firmware_update_release_notes
import org.meshtastic.core.resources.firmware_update_retry
import org.meshtastic.core.resources.firmware_update_save_dfu_file
import org.meshtastic.core.resources.firmware_update_select_file
import org.meshtastic.core.resources.firmware_update_slow_bootloader_hint
import org.meshtastic.core.resources.firmware_update_source_local
import org.meshtastic.core.resources.firmware_update_stable
import org.meshtastic.core.resources.firmware_update_success
import org.meshtastic.core.resources.firmware_update_success_wiped
import org.meshtastic.core.resources.firmware_update_taking_a_while
import org.meshtastic.core.resources.firmware_update_target
import org.meshtastic.core.resources.firmware_update_unknown_release
import org.meshtastic.core.resources.firmware_update_unsupported_transport
import org.meshtastic.core.resources.firmware_update_usb_bootloader_warning
import org.meshtastic.core.resources.firmware_update_usb_instruction_text
import org.meshtastic.core.resources.firmware_update_usb_instruction_title
import org.meshtastic.core.resources.firmware_update_verification_failed
import org.meshtastic.core.resources.firmware_update_verifying
import org.meshtastic.core.resources.firmware_update_waiting_reconnect
import org.meshtastic.core.resources.firmware_update_wipe_ble_detail
import org.meshtastic.core.resources.firmware_update_wipe_confirm_warning
import org.meshtastic.core.resources.firmware_update_wipe_label
import org.meshtastic.core.resources.firmware_update_wipe_usb_detail
import org.meshtastic.core.resources.i_know_what_i_m_doing
import org.meshtastic.core.resources.img_chirpy
import org.meshtastic.core.resources.img_hw_unknown
import org.meshtastic.core.resources.learn_more
import org.meshtastic.core.resources.okay
import org.meshtastic.core.resources.pangea_firmware_check_failed_body
import org.meshtastic.core.resources.pangea_firmware_check_failed_title
import org.meshtastic.core.resources.pangea_firmware_checking
import org.meshtastic.core.resources.pangea_firmware_connect_body
import org.meshtastic.core.resources.pangea_firmware_connect_title
import org.meshtastic.core.resources.pangea_firmware_unknown_model_body
import org.meshtastic.core.resources.pangea_firmware_unknown_model_title
import org.meshtastic.core.resources.pangea_firmware_updates
import org.meshtastic.core.resources.pangea_try_again
import org.meshtastic.core.resources.retry
import org.meshtastic.core.resources.save
import org.meshtastic.core.ui.component.MeshtasticDialog
import org.meshtastic.core.ui.icon.Bluetooth
import org.meshtastic.core.ui.icon.CheckCircle
import org.meshtastic.core.ui.icon.CloudDownload
import org.meshtastic.core.ui.icon.Dangerous
import org.meshtastic.core.ui.icon.Folder
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Refresh
import org.meshtastic.core.ui.icon.Usb
import org.meshtastic.core.ui.icon.Warning
import org.meshtastic.core.ui.icon.Wifi
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosActivityIndicator
import org.meshtastic.core.ui.ios.IosButton
import org.meshtastic.core.ui.ios.IosButtonStyle
import org.meshtastic.core.ui.ios.IosCard
import org.meshtastic.core.ui.ios.IosCardShape
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.IosInset
import org.meshtastic.core.ui.ios.IosProgressBar
import org.meshtastic.core.ui.ios.IosPushedColumnScreen
import org.meshtastic.core.ui.ios.IosSegmentedControl
import org.meshtastic.core.ui.ios.IosSwitch
import org.meshtastic.core.ui.util.KeepScreenOn
import org.meshtastic.core.ui.util.rememberOpenDocumentTreeLauncher
import org.meshtastic.core.ui.util.rememberOpenFileLauncher
import org.meshtastic.core.ui.util.rememberOpenUrl
import org.meshtastic.core.ui.util.rememberSaveFileLauncher

private const val CYCLE_DELAY_MS = 4500L

/**
 * Flashing instructions for the OTAFIX 2.1 bootloader, which lifts the BLE DFU MTU cap (20-byte → 244-byte packets,
 * ~10× faster updates). Offered on the Success screen after a low-speed transfer — never mid-upload, where leaving the
 * app could drop the DFU link and brick the device.
 */
private const val OTAFIX_BOOTLOADER_URL =
    "https://github.com/meshtastic/Adafruit_nRF52_Bootloader_OTAFIX/blob/master/changelog.md#otafix-21"

@Composable
@Suppress("LongMethod")
fun FirmwareUpdateScreen(onNavigateUp: () -> Unit, viewModel: FirmwareUpdateViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selectedReleaseType by viewModel.selectedReleaseType.collectAsStateWithLifecycle()
    val deviceHardware by viewModel.deviceHardware.collectAsStateWithLifecycle()
    val currentVersion by viewModel.currentFirmwareVersion.collectAsStateWithLifecycle()
    val selectedRelease by viewModel.selectedRelease.collectAsStateWithLifecycle()
    val pendingLocalFirmwareFile by viewModel.pendingLocalFirmwareFile.collectAsStateWithLifecycle()
    val nightlyUnlocked by viewModel.nightlyUnlocked.collectAsStateWithLifecycle()

    var showExitConfirmation by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberOpenFileLauncher { uri: CommonUri? ->
        uri?.let { viewModel.prepareLocalFirmwareFile(it) }
    }

    val saveFileLauncher = rememberSaveFileLauncher { uri -> viewModel.saveDfuFile(uri) }

    // Maintenance passes pick the whole volume, not a filename, so the app can read INFO_UF2.TXT and confirm it really
    // is the device's update drive before writing anything to it.
    val volumePickerLauncher = rememberOpenDocumentTreeLauncher { uri ->
        uri?.let { viewModel.writeMaintenancePass(it) }
    }

    val actions =
        remember(viewModel, onNavigateUp) {
            FirmwareUpdateActions(
                onReleaseTypeSelect = viewModel::setReleaseType,
                onStartUpdate = viewModel::startUpdate,
                onPickFile = {
                    if (state is FirmwareUpdateState.Ready) {
                        filePickerLauncher("*/*")
                    }
                },
                onSaveFile = { fileName -> saveFileLauncher(fileName, UF2_MIME_TYPE) },
                onPickVolume = volumePickerLauncher,
                onBootloaderUpgrade = viewModel::startBootloaderUpgrade,
                onConfirmLocalFile = viewModel::confirmLocalFirmwareFile,
                onDismissLocalFile = viewModel::dismissLocalFirmwareFile,
                onRetry = viewModel::checkForUpdates,
                onCancel = { showExitConfirmation = true },
                onDone = { onNavigateUp() },
                onDismissBootloaderWarning = viewModel::dismissBootloaderWarningForCurrentDevice,
            )
        }

    KeepScreenOn(shouldKeepFirmwareScreenOn(state))

    val backHandlerState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backHandlerState,
        isBackEnabled = shouldKeepFirmwareScreenOn(state),
        onBackCompleted = { showExitConfirmation = true },
    )

    if (showExitConfirmation) {
        MeshtasticDialog(
            onDismiss = { showExitConfirmation = false },
            title = stringResource(Res.string.firmware_update_disclaimer_title),
            message = stringResource(Res.string.firmware_update_disconnect_warning),
            confirmText = stringResource(Res.string.firmware_update_retry),
            onConfirm = {
                showExitConfirmation = false
                viewModel.cancelUpdate()
                onNavigateUp()
            },
            dismissText = stringResource(Res.string.back),
        )
    }

    pendingLocalFirmwareFile?.let { pendingFile ->
        LocalFirmwareFileConfirmationDialog(
            pendingFile = pendingFile,
            onConfirm = actions.onConfirmLocalFile,
            onDismiss = actions.onDismissLocalFile,
        )
    }

    FirmwareUpdateScaffold(
        modifier = modifier,
        onNavigateUp = onNavigateUp,
        state = state,
        selectedReleaseType = selectedReleaseType,
        showNightly = nightlyUnlocked,
        actions = actions,
        deviceHardware = deviceHardware,
        currentVersion = currentVersion,
        selectedRelease = selectedRelease,
    )
}

@Composable
private fun LocalFirmwareFileConfirmationDialog(
    pendingFile: PendingLocalFirmwareFile,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MeshtasticDialog(
        onDismiss = onDismiss,
        title = stringResource(Res.string.firmware_update_confirm_file_title),
        confirmText = stringResource(Res.string.firmware_update_confirm_file_button),
        onConfirm = onConfirm,
        dismissText = stringResource(Res.string.cancel),
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.firmware_update_confirm_file_message),
                    style = Ios.type.subheadline,
                )
                Spacer(Modifier.height(12.dp))
                SelectionContainer {
                    Text(
                        text = pendingFile.fileName,
                        modifier = Modifier.fillMaxWidth(),
                        style = Ios.type.subheadline,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.firmware_update_device, pendingFile.deviceName),
                    style = Ios.type.footnote,
                    color = Ios.colors.secondaryLabel,
                )
                Text(
                    text = stringResource(Res.string.firmware_update_target, pendingFile.platformioTarget),
                    style = Ios.type.footnote,
                    color = Ios.colors.secondaryLabel,
                )
            }
        },
    )
}

@Composable
private fun FirmwareUpdateScaffold(
    onNavigateUp: () -> Unit,
    state: FirmwareUpdateState,
    selectedReleaseType: FirmwareReleaseType,
    showNightly: Boolean,
    actions: FirmwareUpdateActions,
    deviceHardware: DeviceHardware?,
    currentVersion: String?,
    selectedRelease: FirmwareRelease?,
    modifier: Modifier = Modifier,
) {
    // iOS shows its "reconnect" page until it knows the radio's hardware, and that page has no title.
    val unavailable =
        deviceHardware == null &&
            (
                state is FirmwareUpdateState.Idle ||
                    state is FirmwareUpdateState.Checking ||
                    state is FirmwareUpdateState.Error
                )
    IosPushedColumnScreen(
        title = if (unavailable) "" else stringResource(Res.string.pangea_firmware_updates),
        onBack = onNavigateUp,
        modifier = modifier,
    ) {
        if (unavailable) {
            FirmwareUnavailableCard(
                reason = firmwareUnavailableReason(state),
                onRetry = actions.onRetry,
                modifier = Modifier.padding(horizontal = IosInset).padding(top = 37.dp),
            )
            return@IosPushedColumnScreen
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = IosInset).animateContentSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (deviceHardware != null) {
                Spacer(Modifier.height(16.dp))
                // Recovery flashes the stored channel's current release, so the channel picker would mislead.
                val showReleaseSelector =
                    (
                        state is FirmwareUpdateState.Ready ||
                            state is FirmwareUpdateState.Idle ||
                            state is FirmwareUpdateState.Checking
                        ) &&
                        (state as? FirmwareUpdateState.Ready)?.isRecovery != true
                AnimatedVisibility(visible = showReleaseSelector) {
                    Column {
                        ReleaseTypeSelector(selectedReleaseType, showNightly, actions.onReleaseTypeSelect)
                        Spacer(Modifier.height(16.dp))
                    }
                }
                DeviceInfoCard(
                    deviceHardware = deviceHardware,
                    release = selectedRelease,
                    currentFirmwareVersion = currentVersion,
                    selectedReleaseType = selectedReleaseType,
                )
                Spacer(Modifier.height(16.dp))
            }

            Box(contentAlignment = Alignment.TopCenter) {
                FirmwareUpdateContent(state = state, selectedReleaseType = selectedReleaseType, actions = actions)
            }
        }
    }
}

/** Why the Firmware Updates page has nothing to show yet, as the iPhone app tells them apart (`Firmware.swift`). */
internal enum class FirmwareUnavailable {
    /** No radio connected. */
    NO_RADIO,

    /** The check is running, or the radio hasn't yet said what model it is. */
    CHECKING,

    /** The check itself failed, which on a phone nearly always means no internet. */
    CHECK_FAILED,

    /** The radio's model isn't one firmware is published for. */
    UNKNOWN_MODEL,
}

internal fun firmwareUnavailableReason(state: FirmwareUpdateState): FirmwareUnavailable = when (state) {
    is FirmwareUpdateState.Error ->
        when (state.reason) {
            FirmwareUpdateState.Error.Reason.NO_RADIO -> FirmwareUnavailable.NO_RADIO
            FirmwareUpdateState.Error.Reason.RADIO_NOT_READ -> FirmwareUnavailable.CHECKING
            FirmwareUpdateState.Error.Reason.UNKNOWN_MODEL -> FirmwareUnavailable.UNKNOWN_MODEL
            FirmwareUpdateState.Error.Reason.OTHER -> FirmwareUnavailable.CHECK_FAILED
        }

    else -> FirmwareUnavailable.CHECKING
}

/**
 * iOS's empty Firmware Updates page, in a card: what is missing and what to do about it, in plain words
 * (`ContentUnavailableView` in `Firmware.swift`). Only a failed check offers [onRetry]; the others resolve by
 * themselves once the radio connects or answers.
 */
@Composable
private fun FirmwareUnavailableCard(reason: FirmwareUnavailable, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(IosCardShape)
            .background(c.groupedRow)
            .padding(start = 24.dp, end = 24.dp, top = 34.dp, bottom = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (reason == FirmwareUnavailable.CHECKING) {
            IosActivityIndicator(color = c.secondaryLabel, size = 28.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(Res.string.pangea_firmware_checking),
                style = Ios.type.body,
                color = c.secondaryLabel,
                textAlign = TextAlign.Center,
            )
            return@Column
        }
        val (icon, title, body) =
            when (reason) {
                FirmwareUnavailable.NO_RADIO ->
                    Triple(
                        IosIcons.RadiowavesSlash,
                        Res.string.pangea_firmware_connect_title,
                        Res.string.pangea_firmware_connect_body,
                    )

                FirmwareUnavailable.UNKNOWN_MODEL ->
                    Triple(
                        IosIcons.QuestionCircle,
                        Res.string.pangea_firmware_unknown_model_title,
                        Res.string.pangea_firmware_unknown_model_body,
                    )

                else ->
                    Triple(
                        IosIcons.WifiExclamation,
                        Res.string.pangea_firmware_check_failed_title,
                        Res.string.pangea_firmware_check_failed_body,
                    )
            }
        Icon(icon, contentDescription = null, tint = c.secondaryLabel, modifier = Modifier.size(60.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(title),
            style = Ios.type.title2.copy(fontWeight = FontWeight.Bold),
            color = c.label,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(body), style = Ios.type.body, color = c.secondaryLabel, textAlign = TextAlign.Center)
        if (reason == FirmwareUnavailable.CHECK_FAILED) {
            Spacer(Modifier.height(16.dp))
            IosButton(
                text = stringResource(Res.string.pangea_try_again),
                onClick = onRetry,
                style = IosButtonStyle.Tinted,
                fullWidth = false,
            )
        }
    }
}

private fun shouldKeepFirmwareScreenOn(state: FirmwareUpdateState): Boolean = when (state) {
    is FirmwareUpdateState.Downloading,
    is FirmwareUpdateState.Processing,
    is FirmwareUpdateState.Updating,
    is FirmwareUpdateState.Verifying,
    -> true

    // A maintenance pass is mid-sequence: the device may already have no application, and the pass queue lives in
    // the
    // ViewModel, so letting the screen sleep (and the ViewModel clear) would strand the device.
    is FirmwareUpdateState.AwaitingFileSave -> state.step.isDestructive || state.retryMessage != null

    else -> false
}

@Composable
private fun FirmwareUpdateContent(
    state: FirmwareUpdateState,
    selectedReleaseType: FirmwareReleaseType,
    actions: FirmwareUpdateActions,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        when (state) {
            is FirmwareUpdateState.Idle,
            FirmwareUpdateState.Checking,
            -> CheckingState()

            is FirmwareUpdateState.Ready ->
                ReadyState(state = state, selectedReleaseType = selectedReleaseType, actions = actions)

            is FirmwareUpdateState.Downloading ->
                ProgressContent(state.progressState, onCancel = actions.onCancel, isDownloading = true)

            is FirmwareUpdateState.Processing -> ProgressContent(state.progressState, onCancel = actions.onCancel)

            is FirmwareUpdateState.Updating ->
                ProgressContent(state.progressState, onCancel = actions.onCancel, isUpdating = true)

            is FirmwareUpdateState.Verifying -> VerifyingState()

            is FirmwareUpdateState.VerificationFailed ->
                VerificationFailedState(onRetry = { actions.onStartUpdate(false) }, onIgnore = actions.onDone)

            is FirmwareUpdateState.Error -> ErrorState(error = state.error, onRetry = actions.onRetry)

            is FirmwareUpdateState.Success ->
                SuccessState(
                    onDone = actions.onDone,
                    wasLowSpeedTransfer = state.wasLowSpeedTransfer,
                    deviceWasWiped = state.deviceWasWiped,
                )

            is FirmwareUpdateState.AwaitingFileSave ->
                AwaitingFileSaveState(
                    state = state,
                    onSaveFile = actions.onSaveFile,
                    onPickVolume = actions.onPickVolume,
                )
        }
    }
}

@Composable
internal fun VerifyingState() {
    IosActivityIndicator(modifier = Modifier.size(64.dp), color = Ios.colors.systemGray)
    Spacer(Modifier.height(24.dp))
    Text(stringResource(Res.string.firmware_update_verifying), style = Ios.type.headline)
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(Res.string.firmware_update_waiting_reconnect),
        style = Ios.type.subheadline,
        color = Ios.colors.secondaryLabel,
    )
    Spacer(Modifier.height(16.dp))
    CyclingMessages()
}

@Composable
internal fun CheckingState() {
    IosActivityIndicator(modifier = Modifier.size(64.dp), color = Ios.colors.systemGray)
    Spacer(Modifier.height(24.dp))
    Text(stringResource(Res.string.firmware_update_checking), style = Ios.type.body)
}

@Composable
@Suppress("LongMethod")
private fun ReadyState(
    state: FirmwareUpdateState.Ready,
    selectedReleaseType: FirmwareReleaseType,
    actions: FirmwareUpdateActions,
) {
    // Unknown == no update path for this transport+device combo (e.g. ESP32 over Serial, nRF52 over TCP). Say so
    // up front instead of offering a button whose handler would only throw on press.
    if (state.updateMethod is FirmwareUpdateMethod.Unknown) {
        UnsupportedTransportState()
        return
    }

    var showDisclaimer by remember { mutableStateOf(false) }
    // Deliberately not persisted anywhere: the wipe is an explicit per-update opt-in, never sticky.
    var wipeDevice by rememberSaveable { mutableStateOf(false) }
    val device = state.deviceHardware
    val haptic = LocalHapticFeedback.current

    val wipeOffer = wipeOffer(state, selectedReleaseType)
    val wipeArmed = wipeOffer.offered && wipeDevice && wipeOffer.refusal == null

    if (showDisclaimer) {
        DisclaimerDialog(
            updateMethod = state.updateMethod,
            wipeDevice = wipeArmed,
            onDismiss = { showDisclaimer = false },
            onConfirm = {
                showDisclaimer = false
                if (selectedReleaseType == FirmwareReleaseType.LOCAL) {
                    actions.onPickFile()
                } else {
                    actions.onStartUpdate(wipeArmed)
                }
            },
        )
    }

    if (state.showBootloaderWarning) {
        BootloaderWarningCard(deviceHardware = device, onDismissForDevice = actions.onDismissBootloaderWarning)
        Spacer(Modifier.height(16.dp))
    }

    if (state.maintenance.showBootloaderUpgrade) {
        UsbMaintenanceCard(deviceName = device.displayName, onBootloaderUpgrade = actions.onBootloaderUpgrade)
        Spacer(Modifier.height(16.dp))
    }

    if (wipeOffer.offered) {
        WipeDeviceToggle(
            updateMethod = state.updateMethod,
            refusal = wipeOffer.refusal,
            wipeDevice = wipeDevice,
            onWipeDeviceChange = { wipeDevice = it },
        )
        Spacer(Modifier.height(16.dp))
    }

    if (state.isRecovery) {
        Text(
            text = stringResource(Res.string.firmware_recovery_explanation),
            style = Ios.type.subheadline,
            color = Ios.colors.secondaryLabel,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
    }

    Spacer(Modifier.height(16.dp))

    ReadyActionButton(state, selectedReleaseType) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showDisclaimer = true
    }
}

@Composable
private fun UnsupportedTransportState() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        Icon(
            MeshtasticIcons.Warning,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = Ios.colors.secondaryLabel,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(Res.string.firmware_update_unsupported_transport),
            style = Ios.type.body,
            color = Ios.colors.secondaryLabel,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun DisclaimerDialog(
    updateMethod: FirmwareUpdateMethod,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    wipeDevice: Boolean = false,
) {
    MeshtasticDialog(
        onDismiss = onDismiss,
        title = stringResource(Res.string.firmware_update_disclaimer_title),
        confirmText = stringResource(Res.string.i_know_what_i_m_doing),
        onConfirm = onConfirm,
        dismissText = stringResource(Res.string.cancel),
        text = {
            Column(modifier = Modifier.animateContentSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(Res.string.firmware_update_disclaimer_text))
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        MeshtasticIcons.Warning,
                        contentDescription = null,
                        tint = Ios.colors.systemRed,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(Res.string.firmware_update_disconnect_warning),
                        style = Ios.type.caption1,
                        color = Ios.colors.systemRed,
                    )
                }
                if (wipeDevice) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            MeshtasticIcons.Warning,
                            contentDescription = null,
                            tint = Ios.colors.systemRed,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(Res.string.firmware_update_wipe_confirm_warning),
                            style = Ios.type.caption1,
                            color = Ios.colors.systemRed,
                        )
                    }
                }
                if (updateMethod is FirmwareUpdateMethod.Ble) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ChirpyCard()
                }
            }
        },
    )
}

/** The Ready state's primary action: pick a local file, or start the release update over the active transport. */
@Composable
private fun ReadyActionButton(
    state: FirmwareUpdateState.Ready,
    selectedReleaseType: FirmwareReleaseType,
    onClick: () -> Unit,
) {
    if (state.updateMethod is FirmwareUpdateMethod.Unknown) return
    if (selectedReleaseType != FirmwareReleaseType.LOCAL && state.release == null) return
    Column {
        // iOS's large capsule, the update path's symbol before its words.
        IosButton(
            text =
            when {
                selectedReleaseType == FirmwareReleaseType.LOCAL ->
                    stringResource(Res.string.firmware_update_select_file)

                state.isRecovery -> stringResource(Res.string.firmware_recovery_button)

                else ->
                    stringResource(
                        resource = Res.string.firmware_update_method_detail,
                        stringResource(state.updateMethod.description),
                    )
            },
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            large = true,
            icon =
            if (selectedReleaseType == FirmwareReleaseType.LOCAL) {
                MeshtasticIcons.Folder
            } else {
                when (state.updateMethod) {
                    FirmwareUpdateMethod.Ble -> MeshtasticIcons.Bluetooth
                    FirmwareUpdateMethod.Usb -> MeshtasticIcons.Usb
                    FirmwareUpdateMethod.Wifi -> MeshtasticIcons.Wifi
                }
            },
        )
        if (selectedReleaseType != FirmwareReleaseType.LOCAL && state.release != null) {
            Spacer(Modifier.height(24.dp))
            ReleaseNotesCard(state.release.releaseNotes)
        }
    }
}

/** Whether the wipe opt-in is shown for this Ready state, and the reason it is disabled when it is. */
internal data class WipeOffer(val offered: Boolean, val refusal: UsbMaintenanceRefusal? = null)

/**
 * A wipe can only be offered where a mechanism exists for it: the vetted UF2 erase sequence over USB, or a
 * post-verification factory reset over BLE/WiFi. Local files and recovery flows never wipe.
 */
internal fun wipeOffer(state: FirmwareUpdateState.Ready, selectedReleaseType: FirmwareReleaseType): WipeOffer {
    val offered =
        selectedReleaseType != FirmwareReleaseType.LOCAL &&
            state.release != null &&
            !state.isRecovery &&
            when (state.updateMethod) {
                FirmwareUpdateMethod.Usb -> state.maintenance.show

                FirmwareUpdateMethod.Ble,
                FirmwareUpdateMethod.Wifi,
                -> true

                FirmwareUpdateMethod.Unknown -> false
            }
    val refusal = state.maintenance.eraseRefusal.takeIf { state.updateMethod is FirmwareUpdateMethod.Usb }
    return WipeOffer(offered = offered, refusal = refusal)
}

/**
 * Per-update opt-in for wiping the device as part of the update — always off by default.
 *
 * Over USB this is a true flash erase (the vetted UF2 maintenance sequence, which reinstalls the selected release
 * afterwards); over BLE/WiFi it is a factory reset issued only after the update is verified. A USB erase the gate
 * refuses stays **visible but disabled with its reason shown**, because the reason is the useful part — it tells the
 * user this app can't confirm their device's SoftDevice and points them at the web flasher.
 */
@Composable
internal fun WipeDeviceToggle(
    updateMethod: FirmwareUpdateMethod,
    refusal: UsbMaintenanceRefusal?,
    wipeDevice: Boolean,
    onWipeDeviceChange: (Boolean) -> Unit,
) {
    val enabled = refusal == null
    IosCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(Res.string.firmware_update_wipe_label), style = Ios.type.body)
                    Text(
                        text =
                        when (updateMethod) {
                            FirmwareUpdateMethod.Usb -> stringResource(Res.string.firmware_update_wipe_usb_detail)
                            else -> stringResource(Res.string.firmware_update_wipe_ble_detail)
                        },
                        style = Ios.type.footnote,
                        color = Ios.colors.secondaryLabel,
                    )
                }
                Spacer(Modifier.width(8.dp))
                IosSwitch(checked = wipeDevice && enabled, onCheckedChange = onWipeDeviceChange, enabled = enabled)
            }
            refusal?.let {
                Spacer(Modifier.height(4.dp))
                Text(text = usbMaintenanceRefusalText(it), style = Ios.type.footnote, color = Ios.colors.secondaryLabel)
            }
        }
    }
}

@Composable
private fun ChirpyCard() {
    IosCard(
        modifier = Modifier.fillMaxWidth().padding(4.dp),
        colors = CardDefaults.cardColors(containerColor = Ios.colors.fieldFill),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = spacedBy(4.dp),
            ) {
                Text(text = "🪜", modifier = Modifier.size(48.dp), style = Ios.type.title1)
                Image(
                    painter = painterResource(Res.drawable.img_chirpy),
                    contentScale = ContentScale.Fit,
                    contentDescription = stringResource(Res.string.chirpy),
                    modifier = Modifier.size(48.dp),
                )
            }
            Text(
                text = stringResource(Res.string.firmware_update_disclaimer_chirpy_says),
                style = Ios.type.caption2,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DeviceHardwareImage(deviceHardware: DeviceHardware, modifier: Modifier = Modifier) {
    val hwImg = deviceHardware.images?.getOrNull(1) ?: deviceHardware.images?.getOrNull(0) ?: "unknown.svg"
    val imageUrl = "https://flasher.meshtastic.org/img/devices/$hwImg"
    val fallbackPainter = painterResource(Res.drawable.img_hw_unknown)

    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current).data(imageUrl).crossfade(true).build(),
        contentScale = ContentScale.Fit,
        contentDescription = deviceHardware.displayName,
        placeholder = fallbackPainter,
        error = fallbackPainter,
        fallback = fallbackPainter,
        modifier = modifier,
    )
}

@Composable
private fun ReleaseNotesCard(releaseNotes: String) {
    IosCard(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = Ios.colors.background),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(Res.string.firmware_update_release_notes), style = Ios.type.headline)
            Spacer(modifier = Modifier.height(12.dp))
            Markdown(content = releaseNotes, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DeviceInfoCard(
    deviceHardware: DeviceHardware,
    release: FirmwareRelease?,
    currentFirmwareVersion: String? = null,
    selectedReleaseType: FirmwareReleaseType = FirmwareReleaseType.STABLE,
) {
    val target = deviceHardware.hwModelSlug.ifEmpty { deviceHardware.platformioTarget }

    IosCard(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = Ios.colors.groupedRow),
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceHardwareImage(deviceHardware, Modifier.size(80.dp))

                Text(
                    stringResource(Res.string.firmware_update_device, deviceHardware.displayName),
                    style = Ios.type.title3,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.firmware_update_target, target),
                style = Ios.type.subheadline,
                color = Ios.colors.secondaryLabel,
            )
            Spacer(Modifier.height(4.dp))
            val currentVersionString =
                stringResource(
                    Res.string.firmware_update_currently_installed,
                    currentFirmwareVersion?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.firmware_update_unknown_release),
                )
            Text(modifier = Modifier.fillMaxWidth(), text = currentVersionString)
            Spacer(Modifier.height(4.dp))
            val (label, version) =
                if (selectedReleaseType == FirmwareReleaseType.LOCAL) {
                    stringResource(Res.string.firmware_update_source_local) to ""
                } else {
                    val releaseVersion = release?.title ?: stringResource(Res.string.firmware_update_unknown_release)
                    stringResource(Res.string.firmware_update_latest, "") to releaseVersion
                }
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = "$label$version",
                style = Ios.type.body,
                color = Ios.colors.tint,
            )
        }
    }
}

/**
 * Offers the OTAFIX bootloader upgrade where an image exists for the device's Board-ID.
 *
 * Destructive, so it sits behind a confirmation and is rendered as a low-emphasis text button rather than anything that
 * competes with the primary update action — the same treatment [BootloaderWarningCard] uses. Factory erase is not
 * offered here: it lives on the update action itself as the [WipeDeviceToggle] opt-in, so an erase always ends with a
 * release installed. A missing bootloader image hides the card — that is a coverage gap, not something a user can act
 * on.
 */
@Composable
internal fun UsbMaintenanceCard(deviceName: String, onBootloaderUpgrade: () -> Unit) {
    var showUpgradeConfirmation by rememberSaveable { mutableStateOf(false) }

    if (showUpgradeConfirmation) {
        MeshtasticDialog(
            onDismiss = { showUpgradeConfirmation = false },
            title = stringResource(Res.string.firmware_maintenance_upgrade_confirm_title),
            message = stringResource(Res.string.firmware_maintenance_upgrade_confirm_text, deviceName),
            confirmText = stringResource(Res.string.firmware_maintenance_upgrade_bootloader_action),
            onConfirm = {
                showUpgradeConfirmation = false
                onBootloaderUpgrade()
            },
            dismissText = stringResource(Res.string.cancel),
        )
    }

    IosCard(modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Column(modifier = Modifier.padding(16.dp)) {
            IosButton(
                text = stringResource(Res.string.firmware_maintenance_upgrade_bootloader_action),
                onClick = { showUpgradeConfirmation = true },
                style = IosButtonStyle.Plain,
            )
        }
    }
}

/**
 * Copy for a pre-flight refusal shown inline next to the disabled button.
 *
 * Resolves the same [usbMaintenanceRefusalMessage] mapping the ViewModel uses for a refusal raised mid-flow, so the two
 * call sites can never drift out of sync with each other.
 */
@Composable
private fun usbMaintenanceRefusalText(refusal: UsbMaintenanceRefusal): String =
    usbMaintenanceRefusalMessage(refusal).asString()

@Composable
private fun BootloaderWarningCard(deviceHardware: DeviceHardware, onDismissForDevice: () -> Unit) {
    val openUrl = rememberOpenUrl()

    IosCard(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        colors =
        CardDefaults.cardColors(
            containerColor = Ios.colors.systemRed.copy(alpha = 0.12f),
            contentColor = Ios.colors.systemRed,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = MeshtasticIcons.Warning, contentDescription = null, tint = Ios.colors.systemRed)
                Spacer(Modifier.width(8.dp))
                Text(
                    text =
                    stringResource(Res.string.firmware_update_usb_bootloader_warning, deviceHardware.displayName),
                    style = Ios.type.subheadline,
                )
            }

            val slug = deviceHardware.hwModelSlug
            if (slug.equals("RAK4631", ignoreCase = true)) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.firmware_update_rak4631_bootloader_hint),
                    style = Ios.type.footnote,
                )
            }

            val infoUrl = deviceHardware.bootloaderInfoUrl
            if (!infoUrl.isNullOrEmpty()) {
                Spacer(Modifier.height(8.dp))
                IosButton(
                    text = stringResource(Res.string.learn_more),
                    onClick = { openUrl(infoUrl) },
                    style = IosButtonStyle.Plain,
                )
            }

            Spacer(Modifier.height(8.dp))
            IosButton(
                text = stringResource(Res.string.dont_show_again_for_device),
                onClick = onDismissForDevice,
                style = IosButtonStyle.Plain,
            )
        }
    }
}

@Composable
private fun ReleaseTypeSelector(
    selectedReleaseType: FirmwareReleaseType,
    showNightly: Boolean,
    onReleaseTypeSelect: (FirmwareReleaseType) -> Unit,
) {
    val types = buildList {
        add(FirmwareReleaseType.STABLE to Res.string.firmware_update_stable)
        add(FirmwareReleaseType.ALPHA to Res.string.firmware_update_alpha)
        // Hidden behind the hidden-features unlock, mirroring the web flasher's konami-gated nightly.
        if (showNightly) add(FirmwareReleaseType.NIGHTLY to Res.string.firmware_update_nightly)
        add(FirmwareReleaseType.LOCAL to Res.string.firmware_update_local_file)
    }
    // iOS's segmented control, as the iPhone app picks a release channel.
    IosSegmentedControl(
        options = types.map { (_, label) -> stringResource(label) },
        selectedIndex = types.indexOfFirst { it.first == selectedReleaseType }.coerceAtLeast(0),
        onSelect = { onReleaseTypeSelect(types[it].first) },
        modifier = Modifier.height(32.dp),
        textStyle = Ios.type.subheadline,
    )
}

@Composable
private fun ProgressContent(
    progressState: ProgressState,
    onCancel: () -> Unit,
    isDownloading: Boolean = false,
    isUpdating: Boolean = false,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        if (isDownloading) {
            Icon(
                MeshtasticIcons.CloudDownload,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Ios.colors.tint,
            )
        } else {
            CircularWavyProgressIndicator(
                progress = { if (isUpdating) progressState.progress else 1f },
                modifier = Modifier.size(64.dp),
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(progressState.message.asString(), style = Ios.type.headline, textAlign = TextAlign.Center)

        val details = progressState.details
        if (details != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = details,
                style = Ios.type.footnote,
                color = Ios.colors.secondaryLabel,
                textAlign = TextAlign.Center,
            )
        }

        val hint = progressState.hint
        if (hint != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = hint.asString(),
                style = Ios.type.footnote,
                color = Ios.colors.tint,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(12.dp))

        if (isDownloading || isUpdating) {
            IosProgressBar(
                progress = { progressState.progress },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        CyclingMessages()
        Spacer(Modifier.height(24.dp))
        IosButton(text = stringResource(Res.string.cancel), onClick = onCancel, style = IosButtonStyle.Tinted)
    }
}

@Composable
internal fun AwaitingFileSaveState(
    state: FirmwareUpdateState.AwaitingFileSave,
    onSaveFile: (String) -> Unit,
    onPickVolume: () -> Unit,
) {
    // Keyed on the step so each leg of a multi-pass sequence re-shows its own instructions. An unkeyed remember would
    // leave the second pass with no dialog at all, since the branch stays in composition across the transition.
    var showDialog by rememberSaveable(state.step) { mutableStateOf(true) }

    // A maintenance pass has no artifact yet: the image is chosen from what the volume reports, so the user points at
    // the drive and the app names the file.
    val fileName = state.fileName
    val launchPicker = { if (fileName != null) onSaveFile(fileName) else onPickVolume() }

    if (showDialog) {
        MeshtasticDialog(
            onDismiss = { /* No-op to force user to acknowledge */ },
            title = stringResource(Res.string.firmware_update_usb_instruction_title),
            confirmText = stringResource(Res.string.okay),
            onConfirm = {
                showDialog = false
                launchPicker()
            },
            text = {
                Text(
                    if (fileName != null) {
                        stringResource(Res.string.firmware_update_usb_instruction_text)
                    } else {
                        stringResource(Res.string.firmware_maintenance_select_drive)
                    },
                )
            },
            dismissable = false,
        )
    }

    IosActivityIndicator(modifier = Modifier.size(64.dp), color = Ios.colors.systemGray)
    Spacer(Modifier.height(24.dp))
    Text(
        stringResource(Res.string.firmware_update_save_dfu_file),
        style = Ios.type.headline,
        textAlign = TextAlign.Center,
    )

    state.retryMessage?.let { retry ->
        Spacer(Modifier.height(12.dp))
        Text(
            text = retry.asString(),
            style = Ios.type.subheadline,
            color = Ios.colors.systemRed,
            textAlign = TextAlign.Center,
        )
    }

    if (!showDialog) {
        Spacer(Modifier.height(16.dp))
        IosButton(text = stringResource(Res.string.save), onClick = launchPicker)
    }
}

@Composable
private fun CyclingMessages() {
    val messages =
        listOf(
            stringResource(Res.string.firmware_update_hang_tight),
            stringResource(Res.string.firmware_update_keep_device_close),
            stringResource(Res.string.firmware_update_do_not_close),
            stringResource(Res.string.firmware_update_almost_there),
            stringResource(Res.string.firmware_update_taking_a_while),
        )
    var currentMessageIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(CYCLE_DELAY_MS)
            currentMessageIndex = (currentMessageIndex + 1) % messages.size
        }
    }

    Text(
        messages[currentMessageIndex],
        style = Ios.type.subheadline,
        color = Ios.colors.secondaryLabel,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().height(48.dp),
    )
}

@Composable
private fun VerificationFailedState(onRetry: () -> Unit, onIgnore: () -> Unit) {
    Icon(
        MeshtasticIcons.Warning,
        contentDescription = null,
        modifier = Modifier.size(64.dp),
        tint = Ios.colors.systemRed,
    )
    Spacer(Modifier.height(24.dp))
    Text(
        stringResource(Res.string.firmware_update_verification_failed),
        color = Ios.colors.systemRed,
        style = Ios.type.body,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(32.dp))
    Row(horizontalArrangement = spacedBy(16.dp)) {
        IosButton(
            text = stringResource(Res.string.firmware_update_retry),
            onClick = onRetry,
            style = IosButtonStyle.Tinted,
            icon = MeshtasticIcons.Refresh,
        )
        IosButton(text = stringResource(Res.string.firmware_update_done), onClick = onIgnore)
    }
}

@Composable
internal fun ErrorState(error: UiText, onRetry: () -> Unit) {
    Icon(
        MeshtasticIcons.Dangerous,
        contentDescription = null,
        modifier = Modifier.size(64.dp),
        tint = Ios.colors.systemRed,
    )
    Spacer(Modifier.height(24.dp))
    Text(
        stringResource(Res.string.firmware_update_error, error.asString()),
        color = Ios.colors.systemRed,
        style = Ios.type.body,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(32.dp))
    IosButton(
        text = stringResource(Res.string.firmware_update_retry),
        onClick = onRetry,
        style = IosButtonStyle.Tinted,
        icon = MeshtasticIcons.Refresh,
    )
}

@Composable
internal fun SuccessState(wasLowSpeedTransfer: Boolean = false, deviceWasWiped: Boolean = false, onDone: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val openUrl = rememberOpenUrl()
    LaunchedEffect(Unit) { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            MeshtasticIcons.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = Ios.colors.tint,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(Res.string.firmware_update_success),
            color = Ios.colors.tint,
            style = Ios.type.title1,
            textAlign = TextAlign.Center,
        )
        if (deviceWasWiped) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.firmware_update_success_wiped),
                style = Ios.type.subheadline,
                color = Ios.colors.secondaryLabel,
                textAlign = TextAlign.Center,
            )
        }
        // The just-finished transfer was MTU-capped (stock bootloader). Now that the device is back and it's safe to
        // leave the app, offer a one-time OTAFIX upgrade tip for faster future updates.
        if (wasLowSpeedTransfer) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.firmware_update_slow_bootloader_hint),
                style = Ios.type.subheadline,
                color = Ios.colors.secondaryLabel,
                textAlign = TextAlign.Center,
            )
            IosButton(
                text = stringResource(Res.string.learn_more),
                onClick = { openUrl(OTAFIX_BOOTLOADER_URL) },
                style = IosButtonStyle.Plain,
            )
        }
        Spacer(Modifier.height(32.dp))
        IosButton(
            text = stringResource(Res.string.firmware_update_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
            large = true,
        )
    }
}
