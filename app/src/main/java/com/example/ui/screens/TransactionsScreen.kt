package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TransactionEntity
import com.example.domain.AccountingUtils
import com.example.ui.LedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DraftBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OptionalDatePickerField
import com.example.ui.components.SaveOrDraftBar
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedBg
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: LedgerUiState,
    openEditorTrigger: Boolean = false,
    onConsumeEditorTrigger: () -> Unit = {},
    onSaveTransaction: (TransactionEntity, (Boolean) -> Unit) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var filterType by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, DRAFT
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<TransactionEntity?>(null) }

    if (openEditorTrigger) {
        editingTx = null
        showForm = true
        onConsumeEditorTrigger()
    }

    val filtered = remember(state.transactions, filterType) {
        when (filterType) {
            "INCOME" -> state.transactions.filter { it.type == "INCOME" && !it.isDraft }
            "EXPENSE" -> state.transactions.filter { it.type == "EXPENSE" && !it.isDraft }
            "DRAFT" -> state.transactions.filter { it.isDraft }
            else -> state.transactions
        }
    }

    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTx = null; showForm = true },
                modifier = Modifier
                    .padding(bottom = contentPadding.calculateBottomPadding())
                    .testTag("add_tx_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন আয় বা খরচ")
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("আয় ও খরচ", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ProfitGreenBg),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("মোট আয়", style = MaterialTheme.typography.labelMedium, color = ProfitGreen)
                            Text(AccountingUtils.formatAmount(state.dashboard.totalIncome, sym), style = MaterialTheme.typography.titleLarge, color = ProfitGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ExpenseRedBg),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("মোট খরচ", style = MaterialTheme.typography.labelMedium, color = ExpenseRed)
                            Text(AccountingUtils.formatAmount(state.dashboard.totalExpense, sym), style = MaterialTheme.typography.titleLarge, color = ExpenseRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("ALL" to "সব", "INCOME" to "আয়", "EXPENSE" to "খরচ", "DRAFT" to "খসড়া").forEach { (key, label) ->
                        FilterChip(
                            selected = filterType == key,
                            onClick = { filterType = key },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Payments,
                        title = "কোনো আয়-খরচ রেকর্ড নেই",
                        subtitle = "ক্যাটাগরি, বিবরণ ও তারিখ সবই ঐচ্ছিক — শুধু টাকার পরিমাণ লিখলেই সংরক্ষণ করা যাবে।",
                        actionLabel = "লেনদেন যোগ করুন",
                        onAction = { editingTx = null; showForm = true },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { tx ->
                    val isIncome = tx.type == "INCOME"
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isIncome) ProfitGreenBg else ExpenseRedBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isIncome) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                                    contentDescription = if (isIncome) "আয়" else "খরচ",
                                    tint = if (isIncome) ProfitGreen else ExpenseRed,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = tx.category.ifBlank { if (isIncome) "সাধারণ আয়" else "সাধারণ খরচ" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (tx.isDraft) DraftBadge()
                                }
                                Text(
                                    text = buildString {
                                        append(AccountingUtils.formatDateBangla(tx.transactionDate))
                                        if (tx.description.isNotBlank()) append(" • ${tx.description}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = AccountingUtils.formatAmount(tx.amount, sym),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isIncome) ProfitGreen else ExpenseRed,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { editingTx = tx; showForm = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = tx }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        TransactionFormSheet(
            initial = editingTx,
            incomeCategories = state.incomeCategories,
            expenseCategories = state.expenseCategories,
            onDismiss = { showForm = false },
            onSave = { tx ->
                onSaveTransaction(tx) { ok -> if (ok) showForm = false }
            },
        )
    }

    deleteTarget?.let { tx ->
        ConfirmDeleteDialog(
            title = "লেনদেন মুছবেন?",
            message = "${AccountingUtils.formatAmount(tx.amount, sym)} এর রেকর্ডটি মুছে যাবে। নিশ্চিত?",
            onConfirm = { onDeleteTransaction(tx); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionFormSheet(
    initial: TransactionEntity?,
    incomeCategories: List<String>,
    expenseCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(initial?.type ?: "EXPENSE") }
    var amountText by remember { mutableStateOf(initial?.amount?.let { AccountingUtils.formatPlainNumber(it) } ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var dateIso by remember { mutableStateOf(initial?.transactionDate ?: "") }
    var amountError by remember { mutableStateOf<String?>(null) }

    val chips = if (type == "INCOME") incomeCategories else expenseCategories

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initial == null) "নতুন আয় / খরচ" else "লেনদেন সম্পাদনা", style = MaterialTheme.typography.headlineSmall)
            Text("শুধু টাকার পরিমাণ আবশ্যক। ক্যাটাগরি, বিবরণ ও তারিখ ঐচ্ছিক।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == "INCOME",
                    onClick = { type = "INCOME" },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("আয়") }
                SegmentedButton(
                    selected = type == "EXPENSE",
                    onClick = { type = "EXPENSE" },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("খরচ") }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; amountError = null },
                label = { Text("টাকার পরিমাণ *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
            )

            Text("দ্রুত ক্যাটাগরি (ঐচ্ছিক)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { chip ->
                    FilterChip(
                        selected = category == chip,
                        onClick = { category = if (category == chip) "" else chip },
                        label = { Text(chip) },
                    )
                }
            }
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("কাস্টম ক্যাটাগরি লিখুন (ঐচ্ছিক)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("বিবরণ / নোট (ঐচ্ছিক)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OptionalDatePickerField("তারিখ (ঐচ্ছিক)", dateIso, onDateSelected = { dateIso = it })

            SaveOrDraftBar(
                onSave = {
                    val amt = AccountingUtils.parseOptionalDouble(amountText)
                    if (amt == null || amt <= 0.0) {
                        amountError = "সঠিক টাকার পরিমাণ লিখুন।"
                        return@SaveOrDraftBar
                    }
                    val base = initial ?: TransactionEntity(type = type, amount = amt)
                    onSave(base.copy(type = type, amount = amt, category = category.trim(), description = description.trim(), transactionDate = dateIso, isDraft = false))
                },
                onSaveDraft = {
                    val amt = AccountingUtils.parseOptionalDouble(amountText)
                    if (amt == null || amt <= 0.0) {
                        amountError = "খসড়া রাখতেও টাকার পরিমাণ প্রয়োজন।"
                        return@SaveOrDraftBar
                    }
                    val base = initial ?: TransactionEntity(type = type, amount = amt)
                    onSave(base.copy(type = type, amount = amt, category = category.trim(), description = description.trim(), transactionDate = dateIso, isDraft = true))
                },
            )
        }
    }
}
