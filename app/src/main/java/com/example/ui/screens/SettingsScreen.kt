package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AppSettings
import com.example.data.CricketMatch
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOut
import com.example.ui.components.CricketCard
import com.example.ui.components.CricketPrimaryButton
import com.example.ui.components.CricketSecondaryButton
import com.example.ui.components.CricketSwitchRow
import com.example.ui.components.CricketTextField
import com.example.ui.theme.LocalCricketColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    isGuest: Boolean,
    settings: AppSettings,
    matches: List<CricketMatch>,
    hasPendingWrites: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBuildBackupJson: (List<CricketMatch>) -> String,
    onRestoreBackup: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onExitGuestMode: () -> Unit
) {
    val colors = LocalCricketColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var oversText by remember { mutableStateOf(settings.overs.toString()) }
    var playersText by remember { mutableStateOf(settings.players.toString()) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showExitGuestDialog by remember { mutableStateOf(false) }
    var isLinkingGoogle by remember { mutableStateOf(false) }

    LaunchedEffect(settings.overs) {
        val currentInt = oversText.toIntOrNull()
        if (currentInt != settings.overs) {
            oversText = settings.overs.toString()
        }
    }
    LaunchedEffect(settings.players) {
        val currentInt = playersText.toIntOrNull()
        if (currentInt != settings.players) {
            playersText = settings.players.toString()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val payload = onBuildBackupJson(matches)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Backup exported (${matches.size} matches)")
            } catch (_: Exception) {
                onShowMessage("Failed to export backup file.")
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
                if (content != null) {
                    onRestoreBackup(content)
                } else {
                    onShowMessage("That file is not a Cricket Scorer backup.")
                }
            } catch (_: Exception) {
                onShowMessage("That file is not a Cricket Scorer backup.")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Defaults & Theme
        CricketCard {
            CricketTextField(
                value = oversText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }
                    oversText = filtered
                    filtered.toIntOrNull()?.let { n ->
                        onUpdateSettings { it.copy(overs = n.coerceAtLeast(1)) }
                    }
                },
                label = "Default overs",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                testTag = "settings_overs_input"
            )
            CricketTextField(
                value = playersText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }
                    playersText = filtered
                    filtered.toIntOrNull()?.let { n ->
                        onUpdateSettings { it.copy(players = n.coerceAtLeast(2)) }
                    }
                },
                label = "Default players per team",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                testTag = "settings_players_input"
            )
            Text(
                text = "Theme",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CricketSecondaryButton(
                    text = "Dark",
                    onClick = { onUpdateSettings { it.copy(theme = "dark") } },
                    isSelected = settings.theme != "light",
                    testTag = "theme_dark_button",
                    modifier = Modifier.weight(1f)
                )
                CricketSecondaryButton(
                    text = "Light",
                    onClick = { onUpdateSettings { it.copy(theme = "light") } },
                    isSelected = settings.theme == "light",
                    testTag = "theme_light_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Match Rules
        CricketCard {
            Text(
                text = "Match rules",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CricketSecondaryButton(
                    text = "Default",
                    onClick = { onUpdateSettings { it.copy(mode = "default") } },
                    isSelected = settings.mode != "custom",
                    testTag = "rules_default_button",
                    modifier = Modifier.weight(1f)
                )
                CricketSecondaryButton(
                    text = "Custom",
                    onClick = { onUpdateSettings { it.copy(mode = "custom") } },
                    isSelected = settings.mode == "custom",
                    testTag = "rules_custom_button",
                    modifier = Modifier.weight(1f)
                )
            }

            if (settings.mode != "custom") {
                Text(
                    text = "Wide and no ball add 1 run, all buttons show, and odd runs change strike.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            } else {
                CricketSwitchRow(
                    label = "Wide adds 1 run",
                    checked = settings.wideRuns > 0,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(wideRuns = if (checked) 1 else 0) }
                    },
                    testTag = "switch_wide_runs"
                )
                CricketSwitchRow(
                    label = "No ball adds 1 run",
                    checked = settings.nbRuns > 0,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(nbRuns = if (checked) 1 else 0) }
                    },
                    testTag = "switch_nb_runs"
                )
                Text(
                    text = "Show buttons",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
                CricketSwitchRow(
                    label = "No ball",
                    checked = settings.showNb,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showNb = checked) }
                    },
                    testTag = "switch_show_nb"
                )
                CricketSwitchRow(
                    label = "Leg bye",
                    checked = settings.showLb,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showLb = checked) }
                    },
                    testTag = "switch_show_lb"
                )
                CricketSwitchRow(
                    label = "Run out",
                    checked = settings.showRo,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showRo = checked) }
                    },
                    testTag = "switch_show_ro"
                )
                Text(
                    text = "Change strike on odd runs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
                CricketSwitchRow(
                    label = "Number only",
                    checked = settings.swapRuns,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(swapRuns = checked) }
                    },
                    testTag = "switch_swap_runs"
                )
                CricketSwitchRow(
                    label = "Bye or leg bye + number",
                    checked = settings.swapByes,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(swapByes = checked) }
                    },
                    testTag = "switch_swap_byes"
                )
                CricketSwitchRow(
                    label = "Wide + number",
                    checked = settings.swapWide,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(swapWide = checked) }
                    },
                    testTag = "switch_swap_wide"
                )
                CricketSwitchRow(
                    label = "No ball + number",
                    checked = settings.swapNb,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(swapNb = checked) }
                    },
                    testTag = "switch_swap_nb"
                )
            }
        }

        // Backup
        CricketCard {
            Text(
                text = "Backup",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.text
            )
            CricketSecondaryButton(
                text = stringResource(R.string.export_backup),
                onClick = {
                    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    exportLauncher.launch("cricket-backup-$dateStamp.json")
                },
                testTag = "export_backup_button",
                modifier = Modifier.fillMaxWidth()
            )
            CricketSecondaryButton(
                text = stringResource(R.string.restore_backup),
                onClick = {
                    restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                testTag = "restore_backup_button",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Account & Cloud Sync / Sign Out
        if (isGuest) {
            CricketCard {
                Text(
                    text = "Cloud Sync",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.text
                )
                Text(
                    text = stringResource(R.string.guest_sync_banner),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
                CricketPrimaryButton(
                    text = if (isLinkingGoogle) "Signing in…" else stringResource(R.string.save_to_cloud_google),
                    enabled = !isLinkingGoogle,
                    onClick = {
                        isLinkingGoogle = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { isLinkingGoogle = false },
                            onAuthError = { msg ->
                                isLinkingGoogle = false
                                onShowMessage(msg)
                            },
                            scope = scope,
                            onAuthCancelled = { isLinkingGoogle = false }
                        )
                    },
                    testTag = "settings_save_to_cloud_button",
                    modifier = Modifier.fillMaxWidth()
                )
                CricketSecondaryButton(
                    text = stringResource(R.string.exit_guest_mode),
                    onClick = {
                        if (matches.isNotEmpty()) {
                            showExitGuestDialog = true
                        } else {
                            onExitGuestMode()
                        }
                    },
                    isDanger = true,
                    testTag = "exit_guest_mode_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            CricketSecondaryButton(
                text = stringResource(R.string.sign_out),
                onClick = { showSignOutDialog = true },
                isDanger = true,
                testTag = "sign_out_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.text,
            textContentColor = colors.muted,
            title = { Text(text = stringResource(R.string.sign_out)) },
            text = {
                Text(
                    text = if (hasPendingWrites) {
                        stringResource(R.string.sign_out_pending_confirm)
                    } else {
                        stringResource(R.string.sign_out_confirm)
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.sign_out),
                        color = colors.danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(text = "Cancel", color = colors.text)
                }
            }
        )
    }

    if (showExitGuestDialog) {
        AlertDialog(
            onDismissRequest = { showExitGuestDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.text,
            textContentColor = colors.muted,
            title = { Text(text = stringResource(R.string.exit_guest_mode)) },
            text = {
                Text(text = stringResource(R.string.exit_guest_confirm, matches.size))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitGuestDialog = false
                        onExitGuestMode()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.exit_guest_mode),
                        color = colors.danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitGuestDialog = false }) {
                    Text(text = "Cancel", color = colors.text)
                }
            }
        )
    }
}
