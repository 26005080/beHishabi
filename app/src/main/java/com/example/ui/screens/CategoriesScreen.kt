package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.domain.util.MoneyUtils
import com.example.ui.CategoriesUiState
import com.example.ui.CategorySummaryItem
import com.example.ui.components.DeleteTransactionDialog
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.TypedDeleteConfirmationDialog
import com.example.ui.components.categoryIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    uiState: CategoriesUiState,
    transactionsForCategory: (String) -> StateFlow<List<TransactionEntity>>,
    onEditTransaction: (Long) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onAddCategory: (String, TransactionType) -> Unit = { _, _ -> },
    onUpdateCategory: (Long, String, TransactionType?) -> Unit = { _, _, _ -> },
    onDeleteCategory: (CategorySummaryItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var selectedCategory by remember { mutableStateOf<CategorySummaryItem?>(null) }
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var addDialogInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingCategory by remember { mutableStateOf<CategorySummaryItem?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<CategorySummaryItem?>(null) }

    val totalCount = uiState.incomeCategories.size + uiState.expenseCategories.size

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.categoriesTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.categoriesSubtitle(
                                total = totalCount,
                                income = uiState.incomeCategories.size,
                                expense = uiState.expenseCategories.size
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            addDialogInitialType = TransactionType.EXPENSE
                            showAddCategoryDialog = true
                        },
                        modifier = Modifier.testTag("add_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = strings.addCategoryCd,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.newCategoryButton)
                    }
                }
            }

            // Income Section Header
            item {
                SectionBanner(
                    title = strings.incomeCategoriesHeader(uiState.incomeCategories.size),
                    total = MoneyUtils.formatBdt(uiState.totalIncomePaisa, showPlusSign = true),
                    color = financeColors.income,
                    containerColor = financeColors.incomeContainer
                )
            }

            items(
                items = uiState.incomeCategories,
                key = { "INC_${it.id}_${it.name}" }
            ) { item ->
                CategorySummaryCard(
                    item = item,
                    onClick = { selectedCategory = item },
                    onEdit = { editingCategory = item },
                    onDelete = { pendingDeleteCategory = item }
                )
            }

            // Expense Section Header
            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionBanner(
                    title = strings.expenseCategoriesHeader(uiState.expenseCategories.size),
                    total = MoneyUtils.formatBdt(-uiState.totalExpensePaisa, showPlusSign = true),
                    color = financeColors.expense,
                    containerColor = financeColors.expenseContainer
                )
            }

            items(
                items = uiState.expenseCategories,
                key = { "EXP_${it.id}_${it.name}" }
            ) { item ->
                CategorySummaryCard(
                    item = item,
                    onClick = { selectedCategory = item },
                    onEdit = { editingCategory = item },
                    onDelete = { pendingDeleteCategory = item }
                )
            }
        }
    }

    selectedCategory?.let { cat ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val catTransactions by remember(cat.name) {
            transactionsForCategory(cat.name)
        }.collectAsStateWithLifecycle()

        val catTotal = remember(catTransactions) {
            catTransactions.sumOf { it.amountPaisa }
        }
        val isIncome = cat.type == TransactionType.INCOME

        ModalBottomSheet(
            onDismissRequest = { selectedCategory = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.txCountLabel(catTransactions.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = MoneyUtils.formatBdt(if (isIncome) catTotal else -catTotal, showPlusSign = true),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isIncome) financeColors.income else financeColors.expense
                    )
                }

                if (catTransactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noTransactionsInCategory,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = catTransactions,
                            key = { it.id }
                        ) { tx ->
                            TransactionRowCard(
                                transaction = tx,
                                onClick = {
                                    selectedCategory = null
                                    onEditTransaction(tx.id)
                                },
                                onEdit = {
                                    selectedCategory = null
                                    onEditTransaction(tx.id)
                                },
                                onDelete = { pendingDelete = tx }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        CategoryEditorDialog(
            title = strings.addCategoryTitle,
            initialName = "",
            initialType = addDialogInitialType,
            allowTypeChange = true,
            confirmLabel = strings.addButton,
            onConfirm = { name, type ->
                onAddCategory(name, type)
                showAddCategoryDialog = false
            },
            onDismiss = { showAddCategoryDialog = false }
        )
    }

    editingCategory?.let { cat ->
        CategoryEditorDialog(
            title = strings.editCategoryTitle,
            initialName = cat.name,
            initialType = cat.type,
            allowTypeChange = cat.txCount == 0,
            confirmLabel = strings.saveButton,
            onConfirm = { newName, newType ->
                onUpdateCategory(cat.id, newName, newType)
                editingCategory = null
            },
            onDismiss = { editingCategory = null }
        )
    }

    pendingDeleteCategory?.let { cat ->
        TypedDeleteConfirmationDialog(
            title = strings.deleteCategoryTitle,
            message = strings.deleteCategoryMessage(cat.name, cat.type, cat.txCount),
            confirmButtonLabel = strings.deleteButton,
            onConfirm = {
                onDeleteCategory(cat)
                pendingDeleteCategory = null
            },
            onDismiss = { pendingDeleteCategory = null }
        )
    }

    pendingDelete?.let { tx ->
        DeleteTransactionDialog(
            transaction = tx,
            onConfirm = {
                onDeleteTransaction(tx)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    title: String,
    initialName: String,
    initialType: TransactionType,
    allowTypeChange: Boolean,
    confirmLabel: String,
    onConfirm: (String, TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    val canSave = name.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.selectTypeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == TransactionType.INCOME,
                        onClick = { if (allowTypeChange) selectedType = TransactionType.INCOME },
                        enabled = allowTypeChange || selectedType == TransactionType.INCOME,
                        label = { Text(strings.incomeShort) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = financeColors.incomeContainer,
                            selectedLabelColor = financeColors.onIncomeContainer
                        ),
                        modifier = Modifier.testTag("category_dialog_type_income")
                    )
                    FilterChip(
                        selected = selectedType == TransactionType.EXPENSE,
                        onClick = { if (allowTypeChange) selectedType = TransactionType.EXPENSE },
                        enabled = allowTypeChange || selectedType == TransactionType.EXPENSE,
                        label = { Text(strings.expenseShort) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = financeColors.expenseContainer,
                            selectedLabelColor = financeColors.onExpenseContainer
                        ),
                        modifier = Modifier.testTag("category_dialog_type_expense")
                    )
                }
                if (!allowTypeChange) {
                    Text(
                        text = strings.categoryTypeLockedNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.categoryNameLabel) },
                    placeholder = { Text(strings.categoryNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), selectedType) },
                enabled = canSave,
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_category_button")
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
private fun SectionBanner(
    title: String,
    total: String,
    color: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = total,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun CategorySummaryCard(
    item: CategorySummaryItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val isIncome = item.type == TransactionType.INCOME
    val accent = if (isIncome) financeColors.income else financeColors.expense
    val container = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("category_card_${item.name}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(item.name, item.type),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = strings.txCountLabel(item.txCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = MoneyUtils.formatBdt(
                    if (isIncome) item.totalPaisa else -item.totalPaisa,
                    showPlusSign = item.totalPaisa > 0L
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            if (item.id > 0L) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .testTag("edit_category_${item.name}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = strings.editCategoryCd,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .testTag("delete_category_${item.name}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = strings.deleteCategoryCd,
                        tint = financeColors.expense,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
