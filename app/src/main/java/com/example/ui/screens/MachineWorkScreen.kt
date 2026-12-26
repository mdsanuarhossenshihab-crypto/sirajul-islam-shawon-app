package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.CustomerEntity
import com.example.data.MachineWorkEntity
import com.example.domain.AccountingUtils
import com.example.domain.SaveResult
import com.example.ui.LedgerUiState
import com.example.ui.MachineWorkSummary
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DraftBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OptionalDatePickerField
import com.example.ui.components.SaveOrDraftBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueAmber
import com.example.ui.theme.DueAmberBg
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import java.util.UUID

private enum class WorkFilter(val label: String) {
    ALL("সব"),
    DUE("বকেয়া"),
    PAID("পরিশোধিত"),
    DRAFT("খসড়া"),
}

@Composable
fun MachineWorkScreen(
    state: LedgerUiState,
    openEditorTrigger: Boolean = false,
    onConsumeEditorTrigger: () -> Unit = {},
    initialFilterDrafts: Boolean = false,
    onConsumeDraftFilter: () -> Unit = {},
    onSaveWork: (MachineWorkEntity) -> Unit,
    onDeleteWork: (MachineWorkEntity) -> Unit,
    onRecordPayment: (Long, Double, String, String, String, (SaveResult<*>) -> Unit) -> Unit,
    onDeletePayment: (com.example.data.CustomerPaymentEntity) -> Unit,
    onPrintBill: (MachineWorkSummary) -> Unit,
    onShareBillPdf: (MachineWorkSummary) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var filter by remember { mutableStateOf(WorkFilter.ALL) }
    var editingWork by remember { mutableStateOf<MachineWorkEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var billSummary by remember { mutableStateOf<MachineWorkSummary?>(null) }
    var paymentTarget by remember { mutableStateOf<MachineWorkSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<MachineWorkEntity?>(null) }

    if (openEditorTrigger) {
        editingWork = null
        showForm = true
        onConsumeEditorTrigger()
    }
    if (initialFilterDrafts) {
        filter = WorkFilter.DRAFT
        onConsumeDraftFilter()
    }

    val filteredWorks = remember(state.machineWorks, filter) {
        when (filter) {
            WorkFilter.ALL -> state.machineWorks
            WorkFilter.DUE -> state.machineWorks.filter { !it.work.isDraft && it.dueAmount > 0.0 }
            WorkFilter.PAID -> state.machineWorks.filter { !it.work.isDraft && it.dueAmount <= 0.0 }
            WorkFilter.DRAFT -> state.machineWorks.filter { it.work.isDraft }
        }
    }

    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingWork = null
                    showForm = true
                },
                modifier = Modifier
                    .padding(bottom = contentPadding.calculateBottomPadding())
                    .testTag("add_work_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন মেশিনের কাজ")
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "মেশিনের কাজ ও বিল",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkFilter.entries.forEach { wf ->
                        FilterChip(
                            selected = filter == wf,
                            onClick = { filter = wf },
                            label = { Text(wf.label) },
                            modifier = Modifier.testTag("work_filter_${wf.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filteredWorks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Agriculture,
                        title = "কোনো কাজের রেকর্ড নেই",
                        subtitle = "সব ঘর পূরণ করা জরুরি নয় — শুধু যা তথ্য আছে তা দিয়ে সংরক্ষণ বা খসড়া রাখতে পারেন।",
                        actionLabel = "নতুন কাজ যোগ করুন",
                        onAction = {
                            editingWork = null
                            showForm = true
                        },
                    )
                }
            } else {
                items(filteredWorks, key = { it.work.id }) { item ->
                    MachineWorkCard(
                        summary = item,
                        currency = sym,
                        onPayClick = { paymentTarget = item },
                        onBillClick = { billSummary = item },
                        onEditClick = {
                            editingWork = item.work
                            showForm = true
                        },
                        onDeleteClick = { deleteTarget = item.work },
                    )
                }
            }
        }
    }

    if (showForm) {
        MachineWorkFormSheet(
            initialWork = editingWork,
            customers = state.customers,
            defaultRatePerAcre = state.settings.defaultRatePerAcre,
            currency = sym,
            onDismiss = { showForm = false },
            onSave = { work ->
                onSaveWork(work)
                showForm = false
            },
        )
    }

    billSummary?.let { current ->
        // Always reflect latest DB state inside sheet
        val fresh = state.machineWorks.find { it.work.id == current.work.id } ?: current
        CustomerBillSheet(
            summary = fresh,
            settings = state.settings,
            onDismiss = { billSummary = null },
            onPrint = { onPrintBill(fresh) },
            onSharePdf = { onShareBillPdf(fresh) },
            onDeletePayment = onDeletePayment,
        )
    }

    paymentTarget?.let { target ->
        val fresh = state.machineWorks.find { it.work.id == target.work.id } ?: target
        RecordPaymentDialog(
            title = "কাস্টমার পেমেন্ট জমা",
            subtitle = "${fresh.work.customerNameSnapshot.ifBlank { "অনামা কাস্টমার" }} • বিল: ${fresh.work.billNumber}",
            maxDue = fresh.dueAmount,
            currency = sym,
            onDismiss = { paymentTarget = null },
            onSubmit = { amount, date, notes, token, onError ->
                onRecordPayment(fresh.work.id, amount, date, notes, token) { res ->
                    when (res) {
                        is SaveResult.Success -> paymentTarget = null
                        is SaveResult.Error -> onError(res.messageBn)
                    }
                }
            },
        )
    }

    deleteTarget?.let { work ->
        ConfirmDeleteDialog(
            title = "কাজের রেকর্ড মুছবেন?",
            message = "বিল #${work.billNumber} এবং এর সকল পেমেন্ট স্থায়ীভাবে মুছে যাবে। আপনি কি নিশ্চিত?",
            onConfirm = {
                onDeleteWork(work)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun MachineWorkCard(
    summary: MachineWorkSummary,
    currency: String,
    onPayClick: () -> Unit,
    onBillClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val w = summary.work
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("machine_work_card_${w.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = w.customerNameSnapshot.ifBlank { "অনামা কাস্টমার" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "#${w.billNumber}  •  ${AccountingUtils.formatDateBangla(w.workDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (w.isDraft) {
                    DraftBadge()
                } else if (summary.dueAmount > 0.0) {
                    StatusBadge(
                        text = "বকেয়া ${AccountingUtils.formatAmount(summary.dueAmount, currency)}",
                        backgroundColor = DueAmberBg,
                        contentColor = DueAmber,
                    )
                } else {
                    StatusBadge(
                        text = "পরিশোধিত",
                        backgroundColor = ProfitGreenBg,
                        contentColor = ProfitGreen,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("জমি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = w.landAcres?.let { "${AccountingUtils.formatNumber(it)} একর" } ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Column {
                    Text("দর/একর", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = w.ratePerAcreSnapshot?.let { AccountingUtils.formatAmount(it, currency) } ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("মোট চার্জ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = AccountingUtils.formatAmount(w.totalCharge, currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (w.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = w.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onBillClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("বিল PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!w.isDraft && summary.dueAmount > 0.0) {
                    Button(
                        onClick = onPayClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("জমা নিন", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachineWorkFormSheet(
    initialWork: MachineWorkEntity?,
    customers: List<CustomerEntity>,
    defaultRatePerAcre: Double,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (MachineWorkEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCustomerId by remember { mutableStateOf(initialWork?.customerId) }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var dateIso by remember { mutableStateOf(initialWork?.workDate ?: "") }
    var landText by remember { mutableStateOf(AccountingUtils.formatPlainNumber(initialWork?.landAcres)) }
    // Snapshot: editing keeps old bill rate; new record pre-fills default rate if > 0
    var rateText by remember {
        mutableStateOf(
            if (initialWork != null) {
                AccountingUtils.formatPlainNumber(initialWork.ratePerAcreSnapshot)
            } else if (defaultRatePerAcre > 0.0) {
                AccountingUtils.formatPlainNumber(defaultRatePerAcre)
            } else ""
        )
    }
    // Cash payment defaults to 0 without forcing user entry
    var cashText by remember {
        mutableStateOf(
            if (initialWork != null && initialWork.initialCashPaid > 0.0) {
                AccountingUtils.formatPlainNumber(initialWork.initialCashPaid)
            } else ""
        )
    }
    var notes by remember { mutableStateOf(initialWork?.notes ?: "") }

    val acres = AccountingUtils.parseOptionalDouble(landText)
    val rate = AccountingUtils.parseOptionalDouble(rateText)
    val autoTotal = AccountingUtils.calculateMachineTotal(acres, rate)
    val cashPaid = AccountingUtils.parseOptionalDouble(cashText) ?: 0.0
    val autoDue = AccountingUtils.calculateDue(autoTotal, cashPaid)
    val selectedCustomer = customers.find { it.id == selectedCustomerId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initialWork == null) "নতুন মেশিনের কাজ" else "কাজের রেকর্ড সম্পাদনা",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "সব ঘর ঐচ্ছিক। জমি ও দর দিলে মোট চার্জ স্বয়ংক্রিয়ভাবে হিসাব হবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Optional Customer Selector
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedCustomer?.let { "${it.name.ifBlank { "অনামা" }} (${it.customerCode})" }
                        ?: initialWork?.customerNameSnapshot?.takeIf { it.isNotBlank() }
                        ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("কাস্টমার নির্বাচন (ঐচ্ছিক)") },
                    placeholder = { Text("খালি রাখলে অনামা কাস্টমার") },
                    trailingIcon = {
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { customerMenuExpanded = true },
                    enabled = false,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { customerMenuExpanded = true },
                )
                DropdownMenu(
                    expanded = customerMenuExpanded,
                    onDismissRequest = { customerMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("কোনো কাস্টমার নয় (ঐচ্ছিক)") },
                        onClick = {
                            selectedCustomerId = null
                            customerMenuExpanded = false
                        },
                    )
                    customers.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${c.name.ifBlank { "অনামা" }} • ${c.customerCode}") },
                            onClick = {
                                selectedCustomerId = c.id
                                customerMenuExpanded = false
                            },
                        )
                    }
                }
            }

            OptionalDatePickerField(
                label = "কাজের তারিখ (ঐচ্ছিক)",
                dateIso = dateIso,
                onDateSelected = { dateIso = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = landText,
                    onValueChange = { landText = it },
                    label = { Text("জমি (একর)") },
                    placeholder = { Text("যেমন: ২.৫") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("work_land_input"),
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("দর (প্রতি একর)") },
                    placeholder = { Text("ঐচ্ছিক") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("work_rate_input"),
                )
            }

            // Live Auto-Calculated Total Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "স্বয়ংক্রিয় মোট চার্জ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = AccountingUtils.formatAmount(autoTotal, currency),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("work_auto_total_text"),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "বাকি (প্রাথমিক)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = AccountingUtils.formatAmount(autoDue, currency),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (autoDue > 0) DueAmber else ProfitGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = cashText,
                onValueChange = { cashText = it },
                label = { Text("নগদ জমা (খালি থাকলে ০)") },
                placeholder = { Text("০") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("work_cash_input"),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("নোট / বিবরণ (ঐচ্ছিক)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(4.dp))
            SaveOrDraftBar(
                onSave = {
                    val base = initialWork ?: MachineWorkEntity()
                    onSave(
                        base.copy(
                            customerId = selectedCustomerId,
                            workDate = dateIso,
                            landAcres = acres,
                            ratePerAcreSnapshot = rate,
                            totalCharge = autoTotal,
                            initialCashPaid = cashPaid.coerceAtLeast(0.0),
                            notes = notes.trim(),
                            isDraft = false,
                        )
                    )
                },
                onSaveDraft = {
                    val base = initialWork ?: MachineWorkEntity()
                    onSave(
                        base.copy(
                            customerId = selectedCustomerId,
                            workDate = dateIso,
                            landAcres = acres,
                            ratePerAcreSnapshot = rate,
                            totalCharge = autoTotal,
                            initialCashPaid = cashPaid.coerceAtLeast(0.0),
                            notes = notes.trim(),
                            isDraft = true,
                        )
                    )
                },
            )
        }
    }
}

@Composable
fun RecordPaymentDialog(
    title: String,
    subtitle: String,
    maxDue: Double,
    currency: String,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, date: String, notes: String, requestToken: String, onError: (String) -> Unit) -> Unit,
) {
    // Unique idempotency token per dialog open prevents accidental duplicate submissions!
    val requestToken = remember { UUID.randomUUID().toString() }
    var amountText by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(AccountingUtils.todayIso()) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "সর্বোচ্চ প্রদেয় বকেয়া: ${AccountingUtils.formatAmount(maxDue, currency)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = DueAmber,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text("টাকার পরিমাণ *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
                )
                OptionalDatePickerField(
                    label = "পেমেন্ট তারিখ",
                    dateIso = dateIso,
                    onDateSelected = { dateIso = it },
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !submitting,
                onClick = {
                    val parsed = AccountingUtils.parseOptionalDouble(amountText)
                    if (parsed == null || parsed <= 0.0) {
                        errorText = "সঠিক টাকার পরিমাণ লিখুন।"
                        return@Button
                    }
                    if (parsed > maxDue + 0.005) {
                        errorText = "বকেয়ার চেয়ে বেশি টাকা দেওয়া যাবে না (${AccountingUtils.formatAmount(maxDue, currency)})।"
                        return@Button
                    }
                    submitting = true
                    onSubmit(parsed, dateIso, notes, requestToken) { msg ->
                        errorText = msg
                        submitting = false
                    }
                },
                modifier = Modifier.testTag("submit_payment_button"),
            ) {
                Text("জমা করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
    )
}
