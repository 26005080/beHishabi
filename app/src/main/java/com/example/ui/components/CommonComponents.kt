package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras

fun categoryIcon(category: String, type: TransactionType): ImageVector = when (category) {
    "Salary" -> Icons.Outlined.Payments
    "Bonus" -> Icons.Outlined.Celebration
    "Savings" -> Icons.Outlined.Savings
    "Bill" -> Icons.Outlined.ReceiptLong
    "দৈনিক বাজার" -> Icons.Outlined.LocalGroceryStore
    "ব্যক্তিগত খরচ" -> Icons.Outlined.PersonOutline
    "যাতায়াত" -> Icons.Outlined.DirectionsBus
    "আনুষাঙ্গিক সাংসারিক" -> Icons.Outlined.Home
    "বাহিরের খাবার ও ট্রান্সপোর্ট" -> Icons.Outlined.Restaurant
    "গ্রামের বাড়ি" -> Icons.Outlined.HomeWork
    "স্বাস্থ্" -> Icons.Outlined.MedicalServices
    "গিফট" -> Icons.Outlined.CardGiftcard
    "সকল বিল" -> Icons.Outlined.ReceiptLong
    "পড়ালেখা" -> Icons.AutoMirrored.Outlined.MenuBook
    "ফলমূল" -> Icons.Outlined.Eco
    "বাসা ভাড়া" -> Icons.Outlined.AccountBalanceWallet
    "কেনাকাটা" -> Icons.Outlined.ShoppingBag
    "লস" -> Icons.Outlined.TrendingDown
    "ডিপিএস" -> Icons.Outlined.AccountBalance
    "ধার পরিশোধ" -> Icons.Outlined.CurrencyExchange
    "পার্সোনাল সেভিংস" -> Icons.Outlined.Savings
    "বিনোদন" -> Icons.Outlined.Movie
    "ধার প্রদান" -> Icons.Outlined.Handshake
    "ঈদ" -> Icons.Outlined.VolunteerActivism
    else -> if (type == TransactionType.INCOME) Icons.Outlined.AttachMoney else Icons.Outlined.FavoriteBorder
}

@Composable
fun TransactionRowCard(
    transaction: TransactionEntity,
    runningBalancePaisa: Long? = null,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val isIncome = transaction.type == TransactionType.INCOME
    val accentColor = if (isIncome) financeColors.income else financeColors.expense
    val containerColor = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer
    val onContainerColor = if (isIncome) financeColors.onIncomeContainer else financeColors.onExpenseContainer

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(transaction.category, transaction.type),
                    contentDescription = transaction.category,
                    tint = onContainerColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.category,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (transaction.description.isNotBlank()) {
                    Text(
                        text = transaction.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DateUtils.formatDisplay(transaction.dateEpochDay),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (runningBalancePaisa != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${strings.balancePrefix}: ${MoneyUtils.formatBdt(runningBalancePaisa)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (runningBalancePaisa >= 0) financeColors.income else financeColors.expense,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                val signedAmount = if (isIncome) transaction.amountPaisa else -transaction.amountPaisa
                Text(
                    text = MoneyUtils.formatBdt(signedAmount, showPlusSign = true),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                if (onEdit != null || onDelete != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .testTag("edit_tx_${transaction.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = strings.cdEditTransaction,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .testTag("delete_tx_${transaction.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = strings.cdDeleteTransaction,
                                    tint = financeColors.expense,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthSelectorBar(
    selectedMonth: AppYearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (AppYearMonth) -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showPicker by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("prev_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = strings.cdPreviousMonth,
                    tint = contentColor
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showPicker = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("month_picker_chip"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.yearMonthLabel(selectedMonth),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }

            IconButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("next_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = strings.cdNextMonth,
                    tint = contentColor
                )
            }
        }
    }

    if (showPicker) {
        MonthYearPickerDialog(
            initialMonth = selectedMonth,
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                onSelectMonth(picked)
                showPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthYearPickerDialog(
    initialMonth: AppYearMonth,
    onDismiss: () -> Unit,
    onConfirm: (AppYearMonth) -> Unit
) {
    val strings = LocalAppStrings.current
    var year by remember { mutableIntStateOf(initialMonth.year) }
    var month by remember { mutableIntStateOf(initialMonth.month) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.selectMonthTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { year -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = strings.previousYearCd)
                    }
                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { year += 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = strings.nextYearCd)
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    for (m in 1..12) {
                        val isSelected = m == month
                        FilledTonalButton(
                            onClick = { month = m },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = strings.monthName(m),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(AppYearMonth(year, month)) }) {
                Text(strings.okButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
fun TypedDeleteConfirmationDialog(
    title: String,
    message: String,
    confirmButtonLabel: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var confirmInput by remember { mutableStateOf("") }
    val isConfirmed = confirmInput.trim() == "DELETE"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = strings.typedDeletePrompt,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = financeColors.expense
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it },
                    placeholder = { Text("DELETE") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = confirmInput.isNotEmpty() && !isConfirmed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_confirmation_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = isConfirmed,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = financeColors.expense,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(confirmButtonLabel ?: strings.deleteButton, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
fun DeleteTransactionDialog(
    transaction: TransactionEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    TypedDeleteConfirmationDialog(
        title = strings.deleteTransactionTitle,
        message = strings.deleteTransactionMessage(
            category = transaction.category,
            amountFormatted = MoneyUtils.formatBdt(transaction.amountPaisa)
        ),
        confirmButtonLabel = strings.deleteButton,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
