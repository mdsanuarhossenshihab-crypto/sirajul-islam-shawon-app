package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.domain.AccountingUtils
import com.example.ui.CustomerSummary
import com.example.ui.LedgerUiState
import com.example.ui.MachineWorkSummary
import com.example.ui.components.AvatarPhoto
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DraftBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaveOrDraftBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DueAmber
import com.example.ui.theme.DueAmberBg
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import kotlinx.coroutines.launch

@Composable
fun CustomersScreen(
    state: LedgerUiState,
    openEditorTrigger: Boolean = false,
    onConsumeEditorTrigger: () -> Unit = {},
    onImportPhoto: suspend (Uri) -> String?,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onOpenBill: (MachineWorkSummary) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<CustomerSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    if (openEditorTrigger) {
        editingCustomer = null
        showForm = true
        onConsumeEditorTrigger()
    }

    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showForm = true
                },
                modifier = Modifier
                    .padding(bottom = contentPadding.calculateBottomPadding())
                    .testTag("add_customer_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন কাস্টমার")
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
            if (state.customerSummaries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Person,
                        title = "কোনো কাস্টমার যুক্ত হয়নি",
                        subtitle = "নাম, ছবি, ফোন বা ঠিকানা সবই ঐচ্ছিক — যে তথ্য আছে তা দিয়েই সেভ করতে পারবেন।",
                        actionLabel = "কাস্টমার যোগ করুন",
                        onAction = {
                            editingCustomer = null
                            showForm = true
                        },
                    )
                }
            } else {
                items(state.customerSummaries, key = { it.customer.id }) { summary ->
                    CustomerCard(
                        summary = summary,
                        currency = sym,
                        onClick = { selectedCustomer = summary },
                        onEdit = {
                            editingCustomer = summary.customer
                            showForm = true
                        },
                        onDelete = { deleteTarget = summary.customer },
                    )
                }
            }
        }
    }

    if (showForm) {
        CustomerFormSheet(
            initial = editingCustomer,
            onImportPhoto = onImportPhoto,
            onDismiss = { showForm = false },
            onSave = { cust ->
                onSaveCustomer(cust)
                showForm = false
            },
        )
    }

    selectedCustomer?.let { current ->
        val fresh = state.customerSummaries.find { it.customer.id == current.customer.id } ?: current
        val custWorks = state.machineWorks.filter { it.work.customerId == fresh.customer.id }
        CustomerDetailSheet(
            summary = fresh,
            works = custWorks,
            currency = sym,
            onDismiss = { selectedCustomer = null },
            onOpenBill = onOpenBill,
        )
    }

    deleteTarget?.let { c ->
        ConfirmDeleteDialog(
            title = "কাস্টমার মুছবেন?",
            message = "${c.name.ifBlank { c.customerCode }} এর প্রোফাইল মুছে যাবে। তবে পুরনো বিল সংরক্ষিত থাকবে। নিশ্চিত?",
            onConfirm = {
                onDeleteCustomer(c)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun CustomerCard(
    summary: CustomerSummary,
    currency: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = summary.customer
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("customer_card_${c.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarPhoto(
                photoPath = c.photoPath,
                fallbackText = c.name.ifBlank { c.customerCode },
                fallbackIcon = Icons.Outlined.Person,
                size = 52.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = c.name.ifBlank { "অনামা কাস্টমার" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (c.isDraft) DraftBadge()
                }
                Text(
                    text = buildString {
                        append(c.customerCode)
                        if (c.phone.isNotBlank()) append("  •  ${AccountingUtils.toBanglaDigits(c.phone)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(
                        text = "কাজ ${AccountingUtils.toBanglaDigits(summary.totalWorks.toString())}",
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (summary.totalDue > 0.0) {
                        StatusBadge(
                            text = "বকেয়া ${AccountingUtils.formatAmount(summary.totalDue, currency)}",
                            backgroundColor = DueAmberBg,
                            contentColor = DueAmber,
                        )
                    } else if (summary.totalBilled > 0.0) {
                        StatusBadge(
                            text = "পরিশোধিত",
                            backgroundColor = ProfitGreenBg,
                            contentColor = ProfitGreen,
                        )
                    }
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerFormSheet(
    initial: CustomerEntity?,
    onImportPhoto: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoPath by remember { mutableStateOf(initial?.photoPath) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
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
            Text(
                text = if (initial == null) "নতুন কাস্টমার" else "কাস্টমার সম্পাদনা",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "সব তথ্যই ঐচ্ছিক — শুধু যা জানা আছে তা লিখে সেভ করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AvatarPhoto(
                    photoPath = photoPath,
                    fallbackText = name,
                    fallbackIcon = Icons.Outlined.Person,
                    size = 64.dp,
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.height(48.dp).testTag("customer_pick_photo_button"),
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ছবি নির্বাচন (ঐচ্ছিক)")
                }
                if (photoPath != null) {
                    TextButton(onClick = { photoPath = null }) { Text("বাদ দিন") }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("কাস্টমারের নাম (ঐচ্ছিক)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("customer_name_input"),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("customer_phone_input"),
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("ঠিকানা / গ্রাম (ঐচ্ছিক)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("নোট (ঐচ্ছিক)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            SaveOrDraftBar(
                onSave = {
                    val base = initial ?: CustomerEntity()
                    onSave(base.copy(name = name.trim(), phone = phone.trim(), address = address.trim(), photoPath = photoPath, notes = notes.trim(), isDraft = false))
                },
                onSaveDraft = {
                    val base = initial ?: CustomerEntity()
                    onSave(base.copy(name = name.trim(), phone = phone.trim(), address = address.trim(), photoPath = photoPath, notes = notes.trim(), isDraft = true))
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerDetailSheet(
    summary: CustomerSummary,
    works: List<MachineWorkSummary>,
    currency: String,
    onDismiss: () -> Unit,
    onOpenBill: (MachineWorkSummary) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val c = summary.customer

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
                AvatarPhoto(photoPath = c.photoPath, fallbackText = c.name.ifBlank { c.customerCode }, fallbackIcon = Icons.Outlined.Person, size = 56.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(c.name.ifBlank { "অনামা কাস্টমার" }, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${c.customerCode}${if (c.phone.isNotBlank()) " • ${AccountingUtils.toBanglaDigits(c.phone)}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (c.address.isNotBlank()) {
                        Text(c.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("মোট বিল", style = MaterialTheme.typography.labelSmall)
                        Text(AccountingUtils.formatAmount(summary.totalBilled, currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("পরিশোধিত", style = MaterialTheme.typography.labelSmall)
                        Text(AccountingUtils.formatAmount(summary.totalPaid, currency), style = MaterialTheme.typography.titleMedium, color = ProfitGreen, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("বকেয়া", style = MaterialTheme.typography.labelSmall)
                        Text(AccountingUtils.formatAmount(summary.totalDue, currency), style = MaterialTheme.typography.titleMedium, color = if (summary.totalDue > 0) DueAmber else ProfitGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }

            HorizontalDivider()
            Text("আলাদা কাজের খাতা (${AccountingUtils.toBanglaDigits(works.size.toString())} টি)", style = MaterialTheme.typography.titleMedium)

            if (works.isEmpty()) {
                Text("এই কাস্টমারের এখনো কোনো কাজের রেকর্ড নেই।", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                works.forEach { w ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenBill(w) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${w.work.billNumber} • ${AccountingUtils.formatDateBangla(w.work.workDate)}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${w.work.landAcres?.let { "${AccountingUtils.formatNumber(it)} একর" } ?: "জমি উল্লেখ নেই"} • মোট ${AccountingUtils.formatAmount(w.work.totalCharge, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (w.work.isDraft) {
                                DraftBadge()
                            } else {
                                Text(
                                    if (w.dueAmount > 0) "বকেয়া ${AccountingUtils.formatAmount(w.dueAmount, currency)}" else "পরিশোধিত",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (w.dueAmount > 0) DueAmber else ProfitGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
