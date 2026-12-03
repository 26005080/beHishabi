package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DataSummary
import com.example.data.remote.GoogleSignInButton
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.CloudSyncUiState
import com.example.ui.components.TypedDeleteConfirmationDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BeHisabiThemeExtras
import com.example.ui.theme.ThemeSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    summary: DataSummary,
    syncState: CloudSyncUiState,
    themeSettings: ThemeSettings = ThemeSettings(),
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectColorTheme: (AppColorTheme) -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onGoogleAuthSuccess: () -> Unit,
    onGoogleAuthError: (String) -> Unit,
    onSyncNow: () -> Unit,
    onRestoreFromGmail: () -> Unit = {},
    onSignOut: () -> Unit,
    onImportCsv: (Uri, Boolean) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onDeleteAllData: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingReplaceImportUri by remember { mutableStateOf<Uri?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsv(uri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Google / Gmail Cloud Sync Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (syncState.isSignedIn) {
                                    Icons.Outlined.CloudDone
                                } else {
                                    Icons.Outlined.CloudOff
                                },
                                contentDescription = null,
                                tint = if (syncState.isSignedIn) financeColors.income else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.gmailCloudSyncTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!syncState.isSignedIn) {
                            Text(
                                text = strings.gmailCloudSyncDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GoogleSignInButton(
                                onAuthSuccess = onGoogleAuthSuccess,
                                onAuthError = onGoogleAuthError
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = financeColors.incomeContainer.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!syncState.displayName.isNullOrBlank()) {
                                        Text(
                                            text = syncState.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = syncState.email ?: strings.googleConnectedFallback,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = financeColors.onIncomeContainer,
                                        modifier = Modifier.testTag("synced_gmail_address")
                                    )
                                    val statusText = when {
                                        syncState.isRestoring -> strings.restoringStatus
                                        syncState.isSyncing -> strings.syncingStatus
                                        syncState.errorMessage != null -> "${strings.errorPrefix}: ${syncState.errorMessage}"
                                        syncState.lastSyncedAtMillis != null -> {
                                            val formatted = remember(syncState.lastSyncedAtMillis) {
                                                SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault())
                                                    .format(Date(syncState.lastSyncedAtMillis))
                                            }
                                            "${strings.lastSyncedPrefix}: $formatted"
                                        }
                                        else -> strings.readyToSync
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (syncState.errorMessage != null) {
                                            financeColors.expense
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.testTag("sync_status_text")
                                    )
                                    val backupText = if (syncState.backupTxCount != null && syncState.backupTxCount > 0) {
                                        val backupTimeStr = remember(syncState.backupAtMillis) {
                                            syncState.backupAtMillis?.takeIf { it > 0L }?.let { millis ->
                                                SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault())
                                                    .format(Date(millis))
                                            } ?: "-"
                                        }
                                        strings.manualBackupAvailable(syncState.backupTxCount, backupTimeStr)
                                    } else {
                                        strings.noBackupYetHint
                                    }
                                    Text(
                                        text = backupText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("gmail_backup_summary_text")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !syncState.isSyncing && !syncState.isRestoring,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sync_now_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (syncState.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Outlined.CloudSync, contentDescription = null)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.syncNowButton, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showRestoreConfirm = true },
                                    enabled = !syncState.isSyncing && !syncState.isRestoring,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("restore_from_gmail_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (syncState.isRestoring) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.restoreFromGmailButton, maxLines = 1)
                                }
                            }

                            OutlinedButton(
                                onClick = onSignOut,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = financeColors.expense),
                                border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sign_out_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.signOutButton)
                            }
                        }
                    }
                }
            }

            // Language Switcher Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.languageCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = strings.languageCardDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = themeSettings.language == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectLanguage(lang) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    label = {
                                        Text(
                                            text = lang.nativeLabel,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("language_${lang.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Theme Switcher Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.themeCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = strings.displayModeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = themeSettings.mode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectThemeMode(mode) },
                                    label = { Text(strings.themeModeLabel(mode)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = strings.colorThemeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppColorTheme.entries.forEach { palette ->
                                val selected = themeSettings.colorTheme == palette
                                val paletteLabel = strings.colorThemeLabel(palette)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectColorTheme(palette) }
                                        .padding(6.dp)
                                        .testTag("color_theme_${palette.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(palette.swatchColor)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = paletteLabel,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = paletteLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Data Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.dataSummaryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SummaryRow(
                            label = strings.totalTransactionsLabel,
                            value = strings.totalTxSummaryValue(summary.totalCount),
                            modifier = Modifier.testTag("summary_total_count")
                        )

                        SummaryRow(
                            label = strings.totalIncomeCountLabel,
                            value = strings.totalTxSummaryValue(summary.incomeCount),
                            valueColor = financeColors.income,
                            modifier = Modifier.testTag("summary_income_count")
                        )

                        val dateRangeText = if (summary.minDateEpochDay != null && summary.maxDateEpochDay != null) {
                            strings.dateRangeValue(
                                DateUtils.formatDisplay(summary.minDateEpochDay),
                                DateUtils.formatDisplay(summary.maxDateEpochDay)
                            )
                        } else {
                            strings.noDataText
                        }
                        SummaryRow(
                            label = strings.dateRangeLabel,
                            value = dateRangeText,
                            modifier = Modifier.testTag("summary_date_range")
                        )

                        SummaryRow(
                            label = strings.totalIncome,
                            value = MoneyUtils.formatBdt(summary.totalIncomePaisa),
                            valueColor = financeColors.income,
                            modifier = Modifier.testTag("summary_total_income")
                        )

                        SummaryRow(
                            label = strings.totalExpense,
                            value = MoneyUtils.formatBdt(summary.totalExpensePaisa),
                            valueColor = financeColors.expense,
                            modifier = Modifier.testTag("summary_total_expense")
                        )

                        SummaryRow(
                            label = strings.netBalance,
                            value = MoneyUtils.formatBdt(summary.netPaisa),
                            valueColor = if (summary.netPaisa >= 0) financeColors.income else financeColors.expense,
                            modifier = Modifier.testTag("summary_net_balance")
                        )
                    }
                }
            }

            // CSV Import & Export Actions
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.csvBackupTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.csvBackupDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                val fileName = "beHisabi_${DateUtils.formatDisplay(DateUtils.todayEpochDay())}.csv"
                                exportLauncher.launch(fileName)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("export_csv_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.exportCsvButton)
                        }

                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("import_csv_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.importCsvButton)
                        }

                        OutlinedButton(
                            onClick = { showDeleteAllConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = financeColors.expenseContainer.copy(alpha = 0.28f),
                                contentColor = financeColors.expense
                            ),
                            border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_all_data_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.deleteAllDataButton, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // App Info Card with official uploaded beHisabi Logo
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.behisabi_logo),
                                contentDescription = strings.cdAppLogo,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .height(42.dp)
                                    .testTag("settings_app_logo")
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = strings.appVersionTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.appVersionDescription,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text(strings.csvImportMethodTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = strings.csvImportMethodMessage,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportCsv(uri, false)
                        pendingImportUri = null
                    }
                ) {
                    Text(strings.appendButton)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            pendingImportUri = null
                            pendingReplaceImportUri = uri
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = financeColors.expense)
                    ) {
                        Text(strings.replaceButton)
                    }
                    TextButton(onClick = { pendingImportUri = null }) {
                        Text(strings.cancelButton)
                    }
                }
            }
        )
    }

    pendingReplaceImportUri?.let { uri ->
        TypedDeleteConfirmationDialog(
            title = strings.replaceConfirmTitle,
            message = strings.replaceConfirmMessage,
            confirmButtonLabel = strings.replaceButton,
            onConfirm = {
                onImportCsv(uri, true)
                pendingReplaceImportUri = null
            },
            onDismiss = { pendingReplaceImportUri = null }
        )
    }

    if (showDeleteAllConfirm) {
        TypedDeleteConfirmationDialog(
            title = strings.deleteAllConfirmTitle,
            message = strings.deleteAllConfirmMessage,
            confirmButtonLabel = strings.deleteAllDataButton,
            onConfirm = {
                showDeleteAllConfirm = false
                onDeleteAllData()
            },
            onDismiss = { showDeleteAllConfirm = false }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text(strings.restoreConfirmTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = strings.restoreConfirmMessage(syncState.backupTxCount),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirm = false
                        onRestoreFromGmail()
                    }
                ) {
                    Text(strings.restoreConfirmButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
