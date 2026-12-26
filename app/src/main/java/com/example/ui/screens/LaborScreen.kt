package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LaborPaymentEntity
import com.example.data.LaborWorkEntity
import com.example.data.LaborerEntity
import com.example.domain.AccountingUtils
import com.example.domain.SaveResult
import com.example.ui.LaborerSummary
import com.example.ui.LedgerUiState
import com.example.ui.components.AvatarPhoto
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
import kotlinx.coroutines.launch

@Composable
fun LaborScreen(
    state: LedgerUiState,
    onImportPhoto: suspend (Uri) -> String?,
    onSaveLaborer: (LaborerEntity) -> Unit,
    onDeleteLaborer: (LaborerEntity) -> Unit,
    onSaveLaborWork: (LaborWorkEntity) -> Unit,
    onDeleteLaborWork: (LaborWorkEntity) -> Unit,
    onRecordLaborPayment: (Long, Double, String, String, String, (SaveResult<LaborPaymentEntity>) -> Unit) -> Unit,
    onDeleteLaborPayment: (LaborPaymentEntity) -> Unit,
    onPrintReceipt: (LaborPaymentEntity) -> Unit,
    onShareReceiptPdf: (LaborPaymentEntity) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var editingLaborer by remember { mutableStateOf<LaborerEntity?>(null) }
    var showLaborerForm by remember { mutableStateOf(false) }
    var editingWork by remember { mutableStateOf<LaborWorkEntity?>(null) }
    var preselectedLaborerId by remember { mutableStateOf<Long?>(null) }
    var showWorkForm by remember { mutableStateOf(false) }
    var selectedLaborer by remember { mutableStateOf<LaborerSummary?>(null) }
    var payTarget by remember { mutableStateOf<LaborerSummary?>(null) }
    var receiptPreview by remember { mutableStateOf<LaborPaymentEntity?>(null) }
    var deleteLaborerTarget by remember { mutableStateOf<LaborerEntity?>(null) }
    var deleteWorkTarget by remember { mutableStateOf<LaborWorkEntity?>(null) }
    var deletePaymentTarget by remember { mutableStateOf<LaborPaymentEntity?>(null) }

    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLaborer = null
                    showLaborerForm = true
                },
                modifier = Modifier
                    .padding(bottom = contentPadding.calculateBottomPadding())
                    .testTag("add_laborer_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন শ্রমিক")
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
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedButton(
                    onClick = {
                        editingWork = null
                        preselectedLaborerId = null
                        showWorkForm = true
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("add_labor_work_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.WorkOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("শ্রমিকের কাজ লিপিবদ্ধ করুন (ঐচ্ছিক ঘর)")
                }
            }

            if (state.laborerSummaries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Badge,
                        title = "কোনো শ্রমিক যুক্ত হয়নি",
                        subtitle = "নাম, ছবি, ফোন, ঠিকানা ও কাজ সবই ঐচ্ছিক। শুধু যা তথ্য আছে তা দিয়ে রাখুন।",
                        actionLabel = "শ্রমিক যোগ করুন",
                        onAction = {
                            editingLaborer = null
                            showLaborerForm = true
                        },
                    )
                }
            } else {
                items(state.laborerSummaries, key = { it.laborer.id }) { summary ->
                    LaborerCard(
                        summary = summary,
                        currency = sym,
                        onOpenDetail = { selectedLaborer = summary },
                        onAddWork = {
                            editingWork = null
                            preselectedLaborerId = summary.laborer.id
                            showWorkForm = true
                        },
                        onPayWage = { payTarget = summary },
                        onEdit = {
                            editingLaborer = summary.laborer
                            showLaborerForm = true
                        },
                        onDelete = { deleteLaborerTarget = summary.laborer },
                    )
                }
            }

            // Recent standalone/draft labor works not attached to a laborer
            val unlinkedWorks = state.laborWorks.filter { it.laborerId == null }
            if (unlinkedWorks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("অনামা / খসড়া শ্রম কাজ", style = MaterialTheme.typography.titleMedium)
                }
                items(unlinkedWorks, key = { "unlinked_${it.id}" }) { lw ->
                    LaborWorkMiniRow(
                        work = lw,
                        currency = sym,
                        onEdit = {
                            editingWork = lw
                            preselectedLaborerId = null
                            showWorkForm = true
                        },
                        onDelete = { deleteWorkTarget = lw },
                    )
                }
            }
        }
    }

    if (showLaborerForm) {
        LaborerFormSheet(
            initial = editingLaborer,
            onImportPhoto = onImportPhoto,
            onDismiss = { showLaborerForm = false },
            onSave = { l ->
                onSaveLaborer(l)
                showLaborerForm = false
            },
        )
    }

    if (showWorkForm) {
        LaborWorkFormSheet(
            initial = editingWork,
            preselectedLaborerId = preselectedLaborerId,
            laborers = state.laborers,
            currency = sym,
            onDismiss = { showWorkForm = false },
            onSave = { w ->
                onSaveLaborWork(w)
                showWorkForm = false
            },
        )
    }

    selectedLaborer?.let { current ->
        val fresh = state.laborerSummaries.find { it.laborer.id == current.laborer.id } ?: current
        val works = state.laborWorks.filter { it.laborerId == fresh.laborer.id }
        val payments = state.laborPayments.filter { it.laborerId == fresh.laborer.id }
        LaborerDetailSheet(
            summary = fresh,
            works = works,
            payments = payments,
            currency = sym,
            onDismiss = { selectedLaborer = null },
            onAddWork = {
                editingWork = null
                preselectedLaborerId = fresh.laborer.id
                showWorkForm = true
            },
            onPayWage = { payTarget = fresh },
            onOpenReceipt = { receiptPreview = it },
            onEditWork = { w ->
                editingWork = w
                preselectedLaborerId = fresh.laborer.id
                showWorkForm = true
            },
            onDeleteWork = { deleteWorkTarget = it },
            onDeletePayment = { deletePaymentTarget = it },
        )
    }

    payTarget?.let { target ->
        val fresh = state.laborerSummaries.find { it.laborer.id == target.laborer.id } ?: target
        RecordPaymentDialog(
            title = "শ্রমিকের মজুরি পরিশোধ",
            subtitle = "${fresh.laborer.name.ifBlank { "অনামা শ্রমিক" }} • ${fresh.laborer.laborerCode}",
            maxDue = fresh.remainingWage,
            currency = sym,
            onDismiss = { payTarget = null },
            onSubmit = { amount, date, notes, token, onError ->
                onRecordLaborPayment(fresh.laborer.id, amount, date, notes, token) { res ->
                    when (res) {
                        is SaveResult.Success -> {
                            payTarget = null
                            receiptPreview = res.data
                        }
                        is SaveResult.Error -> onError(res.messageBn)
                    }
                }
            },
        )
    }

    receiptPreview?.let { payment ->
        LaborReceiptSheet(
            payment = payment,
            settings = state.settings,
            onDismiss = { receiptPreview = null },
            onPrint = { onPrintReceipt(payment) },
            onSharePdf = { onShareReceiptPdf(payment) },
        )
    }

    deleteLaborerTarget?.let { l ->
        ConfirmDeleteDialog(
            title = "শ্রমিক মুছবেন?",
            message = "${l.name.ifBlank { l.laborerCode }} এর তথ্য ও পেমেন্ট রসিদ মুছে যাবে। নিশ্চিত?",
            onConfirm = {
                onDeleteLaborer(l)
                deleteLaborerTarget = null
            },
            onDismiss = { deleteLaborerTarget = null },
        )
    }

    deleteWorkTarget?.let { w ->
        ConfirmDeleteDialog(
            title = "শ্রমিকের কাজ মুছবেন?",
            message = "এই কাজের রেকর্ড মুছে ফেললে মজুরি হিসাব আপডেট হবে। নিশ্চিত?",
            onConfirm = {
                onDeleteLaborWork(w)
                deleteWorkTarget = null
            },
            onDismiss = { deleteWorkTarget = null },
        )
    }

    deletePaymentTarget?.let { p ->
        ConfirmDeleteDialog(
            title = "রসিদ মুছবেন?",
            message = "রসিদ ${p.receiptNumber} (${AccountingUtils.formatAmount(p.amount, sym)}) মুছতে চান?",
            onConfirm = {
                onDeleteLaborPayment(p)
                deletePaymentTarget = null
            },
            onDismiss = { deletePaymentTarget = null },
        )
    }
}

@Composable
private fun LaborerCard(
    summary: LaborerSummary,
    currency: String,
    onOpenDetail: () -> Unit,
    onAddWork: () -> Unit,
    onPayWage: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val l = summary.laborer
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDetail),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarPhoto(photoPath = l.photoPath, fallbackText = l.name.ifBlank { l.laborerCode }, fallbackIcon = Icons.Outlined.Badge, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = l.name.ifBlank { "অনামা শ্রমিক" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (l.isDraft) DraftBadge()
                    }
                    Text(
                        "${l.laborerCode}${if (l.phone.isNotBlank()) " • ${AccountingUtils.toBanglaDigits(l.phone)}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatusBadge("মজুরি ${AccountingUtils.formatAmount(summary.totalWages, currency)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
                StatusBadge("পরিশোধ ${AccountingUtils.formatAmount(summary.totalPaid, currency)}", ProfitGreenBg, ProfitGreen)
                StatusBadge(
                    "বাকি ${AccountingUtils.formatAmount(summary.remainingWage, currency)}",
                    if (summary.remainingWage > 0) DueAmberBg else ProfitGreenBg,
                    if (summary.remainingWage > 0) DueAmber else ProfitGreen,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onAddWork,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("কাজ যোগ", maxLines = 1)
                }
                if (summary.remainingWage > 0.0) {
                    Button(
                        onClick = onPayWage,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("মজুরি দিন", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun LaborWorkMiniRow(
    work: LaborWorkEntity,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(work.workDescription.ifBlank { "শ্রমিকের কাজ" }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (work.isDraft) DraftBadge()
                }
                Text(
                    "${AccountingUtils.formatDateBangla(work.workDate)} • ${if (work.totalWage > 0) AccountingUtils.formatAmount(work.totalWage, currency) else "মজুরি হিসাব হয়নি"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaborerFormSheet(
    initial: LaborerEntity?,
    onImportPhoto: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (LaborerEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoPath by remember { mutableStateOf(initial?.photoPath) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onImportPhoto(uri)
                if (saved != null) photoPath = saved
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initial == null) "নতুন শ্রমিক" else "শ্রমিক সম্পাদনা", style = MaterialTheme.typography.headlineSmall)
            Text("নাম, ছবি, ফোন ও ঠিকানা — সবই ঐচ্ছিক।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AvatarPhoto(photoPath = photoPath, fallbackText = name, fallbackIcon = Icons.Outlined.Badge, size = 60.dp)
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ছবি (ঐচ্ছিক)")
                }
                if (photoPath != null) TextButton(onClick = { photoPath = null }) { Text("বাদ") }
            }

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("শ্রমিকের নাম (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            SaveOrDraftBar(
                onSave = {
                    val base = initial ?: LaborerEntity()
                    onSave(base.copy(name = name.trim(), phone = phone.trim(), address = address.trim(), photoPath = photoPath, notes = notes.trim(), isDraft = false))
                },
                onSaveDraft = {
                    val base = initial ?: LaborerEntity()
                    onSave(base.copy(name = name.trim(), phone = phone.trim(), address = address.trim(), photoPath = photoPath, notes = notes.trim(), isDraft = true))
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaborWorkFormSheet(
    initial: LaborWorkEntity?,
    preselectedLaborerId: Long?,
    laborers: List<LaborerEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (LaborWorkEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedLaborerId by remember { mutableStateOf(initial?.laborerId ?: preselectedLaborerId) }
    var menuExpanded by remember { mutableStateOf(false) }
    var dateIso by remember { mutableStateOf(initial?.workDate ?: "") }
    var desc by remember { mutableStateOf(initial?.workDescription ?: "") }
    var daysText by remember { mutableStateOf(AccountingUtils.formatPlainNumber(initial?.workingDays)) }
    var wageText by remember { mutableStateOf(AccountingUtils.formatPlainNumber(initial?.dailyWage)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val days = AccountingUtils.parseOptionalDouble(daysText)
    val dailyWage = AccountingUtils.parseOptionalDouble(wageText)
    val autoTotal = AccountingUtils.calculateLaborTotalWage(days, dailyWage)
    val chosen = laborers.find { it.id == selectedLaborerId }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initial == null) "শ্রমিকের কাজ যোগ করুন" else "কাজ সম্পাদনা", style = MaterialTheme.typography.headlineSmall)
            Text("দিন ও দৈনিক মজুরি কেবল মজুরি হিসাব করার সময় প্রয়োজন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = chosen?.let { "${it.name.ifBlank { "অনামা" }} (${it.laborerCode})" } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("শ্রমিক নির্বাচন (ঐচ্ছিক)") },
                    placeholder = { Text("খালি রাখা যাবে") },
                    trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
                Box(modifier = Modifier.matchParentSize().clickable { menuExpanded = true })
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("কেউ নয় (ঐচ্ছিক)") }, onClick = { selectedLaborerId = null; menuExpanded = false })
                    laborers.forEach { l ->
                        DropdownMenuItem(
                            text = { Text("${l.name.ifBlank { "অনামা" }} • ${l.laborerCode}") },
                            onClick = { selectedLaborerId = l.id; menuExpanded = false },
                        )
                    }
                }
            }

            OptionalDatePickerField("কাজের তারিখ (ঐচ্ছিক)", dateIso, onDateSelected = { dateIso = it })
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("কাজের বিবরণ (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it },
                    label = { Text("কর্মদিবস (ঐচ্ছিক)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = wageText,
                    onValueChange = { wageText = it },
                    label = { Text("দৈনিক মজুরি (ঐচ্ছিক)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("মোট মজুরি (স্বয়ংক্রিয়)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (days != null && dailyWage != null) AccountingUtils.formatAmount(autoTotal, currency) else "হিসাব হয়নি",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            SaveOrDraftBar(
                onSave = {
                    val base = initial ?: LaborWorkEntity()
                    onSave(base.copy(laborerId = selectedLaborerId, workDate = dateIso, workDescription = desc.trim(), workingDays = days, dailyWage = dailyWage, totalWage = autoTotal, notes = notes.trim(), isDraft = false))
                },
                onSaveDraft = {
                    val base = initial ?: LaborWorkEntity()
                    onSave(base.copy(laborerId = selectedLaborerId, workDate = dateIso, workDescription = desc.trim(), workingDays = days, dailyWage = dailyWage, totalWage = autoTotal, notes = notes.trim(), isDraft = true))
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaborerDetailSheet(
    summary: LaborerSummary,
    works: List<LaborWorkEntity>,
    payments: List<LaborPaymentEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onAddWork: () -> Unit,
    onPayWage: () -> Unit,
    onOpenReceipt: (LaborPaymentEntity) -> Unit,
    onEditWork: (LaborWorkEntity) -> Unit,
    onDeleteWork: (LaborWorkEntity) -> Unit,
    onDeletePayment: (LaborPaymentEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val l = summary.laborer

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarPhoto(photoPath = l.photoPath, fallbackText = l.name.ifBlank { l.laborerCode }, fallbackIcon = Icons.Outlined.Badge, size = 54.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(l.name.ifBlank { "অনামা শ্রমিক" }, style = MaterialTheme.typography.titleLarge)
                    Text("${l.laborerCode}${if (l.phone.isNotBlank()) " • ${AccountingUtils.toBanglaDigits(l.phone)}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("মোট মজুরি", style = MaterialTheme.typography.labelSmall)
                        Text(AccountingUtils.formatAmount(summary.totalWages, currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("পরিশোধিত", style = MaterialTheme.typography.labelSmall)
                        Text(AccountingUtils.formatAmount(summary.totalPaid, currency), style = MaterialTheme.typography.titleMedium, color = ProfitGreen, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("বাকি", style = MaterialTheme.typography.labelSmall)
                        Text(AccountingUtils.formatAmount(summary.remainingWage, currency), style = MaterialTheme.typography.titleMedium, color = if (summary.remainingWage > 0) DueAmber else ProfitGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onAddWork, modifier = Modifier.weight(1f).height(48.dp)) { Text("কাজ যোগ") }
                if (summary.remainingWage > 0) {
                    Button(onClick = onPayWage, modifier = Modifier.weight(1f).height(48.dp)) { Text("মজুরি দিন") }
                }
            }

            HorizontalDivider()
            Text("কাজের তালিকা (${AccountingUtils.toBanglaDigits(works.size.toString())})", style = MaterialTheme.typography.titleMedium)
            if (works.isEmpty()) {
                Text("এখনো কোনো কাজ যোগ হয়নি।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                works.forEach { w -> LaborWorkMiniRow(w, currency, { onEditWork(w) }, { onDeleteWork(w) }) }
            }

            HorizontalDivider()
            Text("মজুরি পরিশোধের রসিদ (${AccountingUtils.toBanglaDigits(payments.size.toString())})", style = MaterialTheme.typography.titleMedium)
            if (payments.isEmpty()) {
                Text("কোনো পেমেন্ট রসিদ নেই।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                payments.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenReceipt(p) },
                    ) {
                        Row(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Receipt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.receiptNumber} • ${AccountingUtils.formatDateBangla(p.paymentDate)}", style = MaterialTheme.typography.titleSmall)
                                Text("পরবর্তী বাকি: ${AccountingUtils.formatAmount(p.remainingWageAfter, currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(AccountingUtils.formatAmount(p.amount, currency), style = MaterialTheme.typography.titleSmall, color = ProfitGreen, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onDeletePayment(p) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
