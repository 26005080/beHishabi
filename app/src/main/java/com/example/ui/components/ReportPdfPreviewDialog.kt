package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.pdf.GeneratedReportPdf
import com.example.data.pdf.ReportPdfGenerator
import com.example.domain.util.AppYearMonth
import com.example.ui.ReportPeriod
import com.example.ui.ReportUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.ReportCustomDateRangeDialog
import com.example.ui.screens.ReportDayPickerDialog
import com.example.ui.screens.ReportPeriodChipsRow
import com.example.ui.screens.ReportPeriodSelectorBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportPdfPreviewDialog(
    uiState: ReportUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onSelectWeekAnchor: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (AppYearMonth) -> Unit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    generatePdf: suspend () -> Result<GeneratedReportPdf>,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var generatedPdf by remember { mutableStateOf<GeneratedReportPdf?>(null) }
    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showDayPicker by remember { mutableStateOf(false) }
    var showWeekPicker by remember { mutableStateOf(false) }
    var showCustomRangePicker by remember { mutableStateOf(false) }

    val regenerateKey = remember(
        uiState.selectedPeriod,
        uiState.selectedDateEpochDay,
        uiState.weekStartEpochDay,
        uiState.selectedMonth,
        uiState.selectedYear,
        uiState.customStartEpochDay,
        uiState.customEndEpochDay,
        uiState.monthTotals,
        strings.language
    ) {
        "${uiState.selectedPeriod}_${uiState.selectedDateEpochDay}_${uiState.weekStartEpochDay}_" +
            "${uiState.selectedMonth}_${uiState.selectedYear}_${uiState.customStartEpochDay}_" +
            "${uiState.customEndEpochDay}_${uiState.monthTotals.incomePaisa}_${uiState.monthTotals.expensePaisa}_${strings.language}"
    }

    LaunchedEffect(regenerateKey) {
        isLoading = true
        errorMsg = null
        val pdfResult = generatePdf()
        pdfResult
            .onSuccess { pdf ->
                generatedPdf = pdf
                renderedPages = ReportPdfGenerator.renderPreviewBitmaps(pdf.file)
                isLoading = false
            }
            .onFailure { err ->
                generatedPdf = null
                renderedPages = emptyList()
                errorMsg = err.localizedMessage ?: strings.pdfGenerateFailedError
                isLoading = false
            }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val pdf = generatedPdf ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                runCatching {
                    ReportPdfGenerator.copyPdfToUri(context.contentResolver, pdf.file, uri)
                }.onSuccess {
                    onShowMessage(strings.pdfSavedMessage)
                }.onFailure { err ->
                    onShowMessage("${strings.pdfSaveFailedError}: ${err.localizedMessage ?: ""}".trim())
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = strings.pdfPreviewTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            generatedPdf?.let { pdf ->
                                Text(
                                    text = strings.pdfPageCounter(pdf.pageCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("pdf_close_button")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = strings.closeButton)
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val pdf = generatedPdf ?: return@OutlinedButton
                                val shareIntent = ReportPdfGenerator.createShareIntent(
                                    context = context,
                                    pdfFile = pdf.file,
                                    chooserTitle = strings.pdfShareButton
                                )
                                context.startActivity(shareIntent)
                            },
                            enabled = !isLoading && generatedPdf != null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_share_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pdfShareButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                val pdf = generatedPdf ?: return@Button
                                saveLauncher.launch(pdf.suggestedFileName)
                            },
                            enabled = !isLoading && generatedPdf != null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_save_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pdfSaveButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Direct Period & Date / Range controls inside A4 PDF Viewer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportPeriodChipsRow(
                        selectedPeriod = uiState.selectedPeriod,
                        strings = strings,
                        onSelectPeriod = onSelectPeriod
                    )
                    ReportPeriodSelectorBar(
                        uiState = uiState,
                        strings = strings,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        onOpenDayPicker = { showDayPicker = true },
                        onPreviousWeek = onPreviousWeek,
                        onNextWeek = onNextWeek,
                        onOpenWeekPicker = { showWeekPicker = true },
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onSelectMonth = onSelectMonth,
                        onPreviousYear = onPreviousYear,
                        onNextYear = onNextYear,
                        onOpenCustomRangePicker = { showCustomRangePicker = true }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = strings.pdfGeneratingText,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        errorMsg != null -> {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pdf_pages_list"),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                itemsIndexed(renderedPages) { index, bitmap ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Card(
                                            shape = RoundedCornerShape(6.dp),
                                            colors = CardDefaults.cardColors(containerColor = Color.White),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(
                                                    ReportPdfGenerator.A4_WIDTH_PT.toFloat() /
                                                        ReportPdfGenerator.A4_HEIGHT_PT.toFloat()
                                                )
                                        ) {
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = strings.pdfPageFooter(index + 1),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Text(
                                            text = strings.pdfPageFooter(index + 1),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDayPicker) {
        ReportDayPickerDialog(
            initialEpochDay = uiState.selectedDateEpochDay,
            onSelectDay = onSelectDay,
            onDismiss = { showDayPicker = false }
        )
    }

    if (showWeekPicker) {
        ReportDayPickerDialog(
            initialEpochDay = uiState.selectedWeekAnchorEpochDay,
            onSelectDay = onSelectWeekAnchor,
            onDismiss = { showWeekPicker = false }
        )
    }

    if (showCustomRangePicker) {
        ReportCustomDateRangeDialog(
            initialStartEpochDay = uiState.customStartEpochDay,
            initialEndEpochDay = uiState.customEndEpochDay,
            onSelectRange = onSelectCustomRange,
            onDismiss = { showCustomRangePicker = false }
        )
    }
}
