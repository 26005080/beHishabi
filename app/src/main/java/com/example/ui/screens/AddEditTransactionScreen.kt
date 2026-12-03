package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TransactionEntity
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.components.AmountCalculatorDialog
import com.example.ui.components.DeleteTransactionDialog
import com.example.ui.components.categoryIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    existingTransactionId: Long?,
    incomeCategories: List<String> = CategoryCatalog.incomeCategories,
    expenseCategories: List<String> = CategoryCatalog.expenseCategories,
    suggestedDescriptionsForType: (TransactionType) -> StateFlow<List<String>> = { MutableStateFlow(emptyList()) },
    loadTransaction: suspend (Long) -> TransactionEntity?,
    onSave: (
        existingId: Long?,
        dateEpochDay: Long,
        type: TransactionType,
        category: String,
        description: String,
        amountText: String,
        account: String
    ) -> Unit,
    onDelete: (TransactionEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val isEdit = existingTransactionId != null && existingTransactionId > 0L

    var loadedTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedCategory by remember { mutableStateOf(expenseCategories.firstOrNull() ?: CategoryCatalog.expenseCategories.first()) }
    var amountText by remember { mutableStateOf("") }
    var selectedEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
    var description by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("Cash") }

    var categoryExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingTransactionId) {
        if (existingTransactionId != null && existingTransactionId > 0L) {
            val tx = loadTransaction(existingTransactionId)
            if (tx != null) {
                loadedTx = tx
                selectedType = tx.type
                selectedCategory = tx.category
                amountText = MoneyUtils.formatPlainDecimal(tx.amountPaisa)
                selectedEpochDay = tx.dateEpochDay
                description = tx.description
                account = tx.account
            }
        }
    }

    val allCandidateDescriptions by remember(selectedType) {
        suggestedDescriptionsForType(selectedType)
    }.collectAsStateWithLifecycle()

    val matchingDescriptions = remember(description, allCandidateDescriptions) {
        val query = description.trim()
        if (query.isEmpty()) {
            emptyList()
        } else {
            val filtered = allCandidateDescriptions.filter { candidate ->
                candidate.contains(query, ignoreCase = true) && !candidate.equals(query, ignoreCase = true)
            }
            val (prefixMatches, innerMatches) = filtered.partition { it.startsWith(query, ignoreCase = true) }
            (prefixMatches + innerMatches).take(6)
        }
    }

    val availableCategories = remember(selectedType, incomeCategories, expenseCategories) {
        when (selectedType) {
            TransactionType.INCOME -> incomeCategories
            TransactionType.EXPENSE -> expenseCategories
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) strings.editTransactionTitle else strings.addTransactionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.cdBack
                        )
                    }
                },
                actions = {
                    if (isEdit && loadedTx != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("edit_screen_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.cdDeleteTransaction,
                                tint = financeColors.expense
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Type Toggle (আয় / ব্যয়)
                Text(
                    text = strings.typeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TypeToggleButton(
                        label = strings.incomeShort,
                        selected = selectedType == TransactionType.INCOME,
                        selectedColor = financeColors.income,
                        selectedContainer = financeColors.incomeContainer,
                        onClick = {
                            if (selectedType != TransactionType.INCOME) {
                                selectedType = TransactionType.INCOME
                                selectedCategory = incomeCategories.firstOrNull() ?: CategoryCatalog.incomeCategories.first()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_toggle_income")
                    )
                    TypeToggleButton(
                        label = strings.expenseShort,
                        selected = selectedType == TransactionType.EXPENSE,
                        selectedColor = financeColors.expense,
                        selectedContainer = financeColors.expenseContainer,
                        onClick = {
                            if (selectedType != TransactionType.EXPENSE) {
                                selectedType = TransactionType.EXPENSE
                                selectedCategory = expenseCategories.firstOrNull() ?: CategoryCatalog.expenseCategories.first()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_toggle_expense")
                    )
                }

                // Category Dropdown (ONLY categories of selected type)
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryDropdownLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(selectedCategory, selectedType),
                                contentDescription = null
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("category_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        availableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat, selectedType),
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    selectedCategory = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // Amount Input + Built-in Calculator Option
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { value ->
                        amountText = value
                        amountError = null
                    },
                    label = { Text(strings.amountLabel) },
                    prefix = {
                        Text(
                            text = "৳ ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showCalculator = true },
                            modifier = Modifier.testTag("open_calculator_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Calculate,
                                contentDescription = strings.cdOpenCalculator,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    placeholder = { Text(strings.amountPlaceholder) },
                    isError = amountError != null,
                    supportingText = amountError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("amount_input")
                )

                // Date Picker Row (DD-MM-YYYY)
                OutlinedCard(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("date_picker_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = strings.dateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = DateUtils.formatDisplay(selectedEpochDay),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = strings.cdSelectDate,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Description Field + Partial-Match Suggestions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.descriptionLabel) },
                        placeholder = { Text(strings.descriptionPlaceholder) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("description_input")
                    )

                    if (matchingDescriptions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("description_suggestions_box")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.descriptionSuggestionsLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    matchingDescriptions.forEachIndexed { index, suggestion ->
                                        SuggestionChip(
                                            onClick = { description = suggestion },
                                            label = {
                                                Text(
                                                    text = suggestion,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            modifier = Modifier.testTag("description_suggestion_chip_$index")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Account Field
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text(strings.accountLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Save Button
                Button(
                    onClick = {
                        val parsed = MoneyUtils.parseBdtToPaisa(amountText, allowNegative = false)
                        if (parsed == null || parsed <= 0L) {
                            amountError = strings.invalidAmountError
                            return@Button
                        }
                        onSave(
                            existingTransactionId,
                            selectedEpochDay,
                            selectedType,
                            selectedCategory,
                            description,
                            amountText,
                            account
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_transaction_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(
                        text = if (isEdit) strings.updateButton else strings.saveButton,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (isEdit && loadedTx != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = financeColors.expense),
                        border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(strings.deleteTransactionButton)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(selectedEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            selectedEpochDay = DateUtils.utcMillisToEpochDay(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.selectButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelButton)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showCalculator) {
        AmountCalculatorDialog(
            initialAmountText = amountText,
            onApplyAmount = { computedText ->
                amountText = computedText
                amountError = null
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }

    if (showDeleteConfirm && loadedTx != null) {
        DeleteTransactionDialog(
            transaction = loadedTx!!,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(loadedTx!!)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun TypeToggleButton(
    label: String,
    selected: Boolean,
    selectedColor: androidx.compose.ui.graphics.Color,
    selectedContainer: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) selectedContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) selectedColor else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
