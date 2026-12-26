package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AccountingUtils
import com.example.ui.LedgerUiState
import com.example.ui.MachineWorkSummary
import com.example.ui.components.DraftBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OptionalDatePickerField
import com.example.ui.theme.DueAmber
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ProfitGreen

@Composable
fun ReportsScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onOpenBill: (MachineWorkSummary) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    BackHandler(onBack = onBack)

    // ALL filters are strictly optional — default shows ALL records!
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var includeDrafts by remember { mutableStateOf(false) }
    var customerMenuExpanded by remember { mutableStateOf(false) }

    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    val filteredWorks = remember(state.machineWorks, fromDate, toDate, selectedCustomerId, includeDrafts) {
        state.machineWorks.filter { ws ->
            val w = ws.work
            val draftOk = includeDrafts || !w.isDraft
            val custOk = selectedCustomerId == null || w.customerId == selectedCustomerId
            val fromOk = fromDate.isBlank() || (w.workDate.isNotBlank() && w.workDate >= fromDate)
            val toOk = toDate.isBlank() || (w.workDate.isNotBlank() && w.workDate <= toDate)
            draftOk && custOk && fromOk && toOk
        }
    }

    val filteredTx = remember(state.transactions, fromDate, toDate, includeDrafts) {
        state.transactions.filter { tx ->
            val draftOk = includeDrafts || !tx.isDraft
            val fromOk = fromDate.isBlank() || (tx.transactionDate.isNotBlank() && tx.transactionDate >= fromDate)
            val toOk = toDate.isBlank() || (tx.transactionDate.isNotBlank() && tx.transactionDate <= toDate)
            draftOk && fromOk && toOk
        }
    }

    val filteredLaborPays = remember(state.laborPayments, fromDate, toDate) {
        state.laborPayments.filter { p ->
            val fromOk = fromDate.isBlank() || (p.paymentDate.isNotBlank() && p.paymentDate >= fromDate)
            val toOk = toDate.isBlank() || (p.paymentDate.isNotBlank() && p.paymentDate <= toDate)
            fromOk && toOk
        }
    }

    val totalAcres = AccountingUtils.round2(filteredWorks.sumOf { it.work.landAcres ?: 0.0 })
    val totalBilled = AccountingUtils.round2(filteredWorks.sumOf { it.work.totalCharge })
    val totalCollected = AccountingUtils.round2(filteredWorks.sumOf { it.paidAmount })
    val totalDue = AccountingUtils.round2(filteredWorks.sumOf { it.dueAmount })
    val totalExtraIncome = AccountingUtils.round2(filteredTx.filter { it.type == "INCOME" }.sumOf { it.amount })
    val totalTxExpense = AccountingUtils.round2(filteredTx.filter { it.type == "EXPENSE" }.sumOf { it.amount })
    val totalLaborPaid = AccountingUtils.round2(filteredLaborPays.sumOf { it.amount })
    val netIncome = AccountingUtils.round2(totalCollected + totalExtraIncome)
    val netExpense = AccountingUtils.round2(totalTxExpense + totalLaborPaid)
    val netProfit = AccountingUtils.round2(netIncome - netExpense)

    val selectedCustomerName = state.customers.find { it.id == selectedCustomerId }
        ?.let { "${it.name.ifBlank { "অনামা" }} (${it.customerCode})" }
        ?: "সব কাস্টমার"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                    Text("নমনীয় রিপোর্ট", style = MaterialTheme.typography.headlineSmall)
                }
                if (fromDate.isNotBlank() || toDate.isNotBlank() || selectedCustomerId != null || includeDrafts) {
                    TextButton(
                        onClick = {
                            fromDate = ""
                            toDate = ""
                            selectedCustomerId = null
                            includeDrafts = false
                        },
                        modifier = Modifier.testTag("clear_report_filters_button"),
                    ) {
                        Text("ফিল্টার মুছুন")
                    }
                }
            }
            Text(
                text = "সব ফিল্টার ঐচ্ছিক। কোনো ফিল্টার না দিয়েই সকল রেকর্ড দেখা যাবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Optional Filter Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedCustomerName,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("কাস্টমার ফিল্টার (ঐচ্ছিক)") },
                            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { customerMenuExpanded = true })
                        DropdownMenu(expanded = customerMenuExpanded, onDismissRequest = { customerMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("সব কাস্টমার (ফিল্টার নেই)") },
                                onClick = { selectedCustomerId = null; customerMenuExpanded = false },
                            )
                            state.customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name.ifBlank { "অনামা" }} • ${c.customerCode}") },
                                    onClick = { selectedCustomerId = c.id; customerMenuExpanded = false },
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OptionalDatePickerField("শুরু (ঐচ্ছিক)", fromDate, { fromDate = it }, Modifier.weight(1f))
                        OptionalDatePickerField("শেষ (ঐচ্ছিক)", toDate, { toDate = it }, Modifier.weight(1f))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { includeDrafts = !includeDrafts },
                    ) {
                        Checkbox(checked = includeDrafts, onCheckedChange = { includeDrafts = it })
                        Text("খসড়া রেকর্ডসহ দেখুন", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Report Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("হিসাবের সারসংক্ষেপ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ReportLine("মোট কাজ:", "${AccountingUtils.toBanglaDigits(filteredWorks.size.toString())} টি")
                    ReportLine("মোট জমি:", "${AccountingUtils.formatNumber(totalAcres)} একর")
                    ReportLine("মোট বিল:", AccountingUtils.formatAmount(totalBilled, sym))
                    ReportLine("কাস্টমার আদায়:", AccountingUtils.formatAmount(totalCollected, sym), ProfitGreen)
                    ReportLine("কাস্টমার বকেয়া:", AccountingUtils.formatAmount(totalDue, sym), DueAmber)
                    ReportLine("মোট আয় (আদায় + অন্যান্য):", AccountingUtils.formatAmount(netIncome, sym), ProfitGreen)
                    ReportLine("মোট খরচ (খরচ + শ্রমিক মজুরি):", AccountingUtils.formatAmount(netExpense, sym), ExpenseRed)
                    ReportLine(
                        "নিট লাভ:",
                        AccountingUtils.formatAmount(netProfit, sym),
                        if (netProfit >= 0) ProfitGreen else ExpenseRed,
                        bold = true,
                    )
                }
            }
        }

        item {
            Text(
                text = "মেশিনের কাজের তালিকা (${AccountingUtils.toBanglaDigits(filteredWorks.size.toString())})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (filteredWorks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Analytics,
                    title = "এই ফিল্টারে কোনো কাজ নেই",
                    subtitle = "ফিল্টার মুছে দিলে সব রেকর্ড একসাথে দেখা যাবে।",
                )
            }
        } else {
            items(filteredWorks, key = { "rw_${it.work.id}" }) { ws ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenBill(ws) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(ws.work.customerNameSnapshot.ifBlank { "অনামা কাস্টমার" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (ws.work.isDraft) DraftBadge()
                            }
                            Text(
                                "#${ws.work.billNumber} • ${AccountingUtils.formatDateBangla(ws.work.workDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(AccountingUtils.formatAmount(ws.work.totalCharge, sym), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (ws.dueAmount > 0) "বাকি ${AccountingUtils.formatAmount(ws.dueAmount, sym)}" else "পরিশোধিত",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ws.dueAmount > 0) DueAmber else ProfitGreen,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportLine(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onPrimaryContainer,
    bold: Boolean = false,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
