package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.LaborPaymentEntity
import com.example.domain.AccountingUtils
import com.example.ui.LedgerUiState
import com.example.ui.MachineWorkSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OptionalDatePickerField
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ProfitGreen

@Composable
fun SmartSearchScreen(
    state: LedgerUiState,
    onBack: () -> Unit,
    onOpenBill: (MachineWorkSummary) -> Unit,
    onOpenLaborReceipt: (LaborPaymentEntity) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    BackHandler(onBack = onBack)

    var query by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf("ALL") } // ALL, CUSTOMER, LABORER, WORK, PAYMENT, TX

    val q = remember(query) { AccountingUtils.normalizeDigits(query.trim()).lowercase() }
    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    val matchedCustomers = remember(state.customers, q, scopeFilter) {
        if (scopeFilter != "ALL" && scopeFilter != "CUSTOMER") emptyList()
        else state.customers.filter { c ->
            q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                AccountingUtils.normalizeDigits(c.phone).lowercase().contains(q) ||
                c.customerCode.lowercase().contains(q) ||
                c.address.lowercase().contains(q)
        }
    }

    val matchedLaborers = remember(state.laborers, q, scopeFilter) {
        if (scopeFilter != "ALL" && scopeFilter != "LABORER") emptyList()
        else state.laborers.filter { l ->
            q.isEmpty() ||
                l.name.lowercase().contains(q) ||
                l.laborerCode.lowercase().contains(q) ||
                AccountingUtils.normalizeDigits(l.phone).lowercase().contains(q)
        }
    }

    val matchedWorks = remember(state.machineWorks, q, dateFilter, scopeFilter) {
        if (scopeFilter != "ALL" && scopeFilter != "WORK") emptyList()
        else state.machineWorks.filter { ws ->
            val w = ws.work
            val dateOk = dateFilter.isBlank() || w.workDate == dateFilter
            val textOk = q.isEmpty() ||
                w.billNumber.lowercase().contains(q) ||
                w.customerNameSnapshot.lowercase().contains(q) ||
                w.customerCodeSnapshot.lowercase().contains(q) ||
                AccountingUtils.normalizeDigits(w.customerPhoneSnapshot).lowercase().contains(q) ||
                w.workDate.lowercase().contains(q) ||
                AccountingUtils.formatDateBangla(w.workDate).lowercase().contains(q) ||
                w.notes.lowercase().contains(q)
            dateOk && textOk
        }
    }

    val matchedCustPayments = remember(state.customerPayments, q, dateFilter, scopeFilter) {
        if (scopeFilter != "ALL" && scopeFilter != "PAYMENT") emptyList()
        else state.customerPayments.filter { p ->
            val dateOk = dateFilter.isBlank() || p.paymentDate == dateFilter
            val textOk = q.isEmpty() ||
                p.receiptNumber.lowercase().contains(q) ||
                p.paymentDate.lowercase().contains(q) ||
                p.notes.lowercase().contains(q) ||
                AccountingUtils.normalizeDigits(p.amount.toString()).contains(q)
            dateOk && textOk
        }
    }

    val matchedLaborPayments = remember(state.laborPayments, q, dateFilter, scopeFilter) {
        if (scopeFilter != "ALL" && scopeFilter != "PAYMENT") emptyList()
        else state.laborPayments.filter { p ->
            val dateOk = dateFilter.isBlank() || p.paymentDate == dateFilter
            val textOk = q.isEmpty() ||
                p.receiptNumber.lowercase().contains(q) ||
                p.laborerNameSnapshot.lowercase().contains(q) ||
                p.laborerCodeSnapshot.lowercase().contains(q) ||
                p.paymentDate.lowercase().contains(q) ||
                p.notes.lowercase().contains(q)
            dateOk && textOk
        }
    }

    val matchedTx = remember(state.transactions, q, dateFilter, scopeFilter) {
        if (scopeFilter != "ALL" && scopeFilter != "TX") emptyList()
        else state.transactions.filter { tx ->
            val dateOk = dateFilter.isBlank() || tx.transactionDate == dateFilter
            val textOk = q.isEmpty() ||
                tx.category.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.transactionDate.lowercase().contains(q) ||
                AccountingUtils.normalizeDigits(tx.amount.toString()).contains(q)
            dateOk && textOk
        }
    }

    val totalResults = matchedCustomers.size + matchedLaborers.size + matchedWorks.size +
        matchedCustPayments.size + matchedLaborPayments.size + matchedTx.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                }
                Text("স্মার্ট সার্চ", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("নাম, মোবাইল, আইডি, বিল নং বা নোট খুঁজুন") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "মুছুন")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("smart_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OptionalDatePickerField("তারিখ দিয়ে খুঁজুন (ঐচ্ছিক)", dateFilter, onDateSelected = { dateFilter = it })
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "ALL" to "সব",
                    "CUSTOMER" to "কাস্টমার",
                    "LABORER" to "শ্রমিক",
                    "WORK" to "মেশিনের কাজ",
                    "PAYMENT" to "পেমেন্ট/রসিদ",
                    "TX" to "আয়/খরচ",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = scopeFilter == key,
                        onClick = { scopeFilter = key },
                        label = { Text(label) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ফলাফল: ${AccountingUtils.toBanglaDigits(totalResults.toString())} টি",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (totalResults == 0) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Search,
                    title = "কোনো তথ্য পাওয়া যায়নি",
                    subtitle = "অন্য নাম, ফোন, আইডি বা তারিখ লিখে আবার খুঁজুন।",
                )
            }
        }

        if (matchedCustomers.isNotEmpty()) {
            item { Text("কাস্টমার (${AccountingUtils.toBanglaDigits(matchedCustomers.size.toString())})", style = MaterialTheme.typography.titleMedium) }
            items(matchedCustomers, key = { "sc_${it.id}" }) { c ->
                SearchRowCard(
                    icon = Icons.Outlined.Person,
                    title = c.name.ifBlank { "অনামা কাস্টমার" },
                    subtitle = "${c.customerCode}${if (c.phone.isNotBlank()) " • ${AccountingUtils.toBanglaDigits(c.phone)}" else ""}",
                    trailing = if (c.isDraft) "খসড়া" else "",
                )
            }
        }

        if (matchedLaborers.isNotEmpty()) {
            item { Text("শ্রমিক (${AccountingUtils.toBanglaDigits(matchedLaborers.size.toString())})", style = MaterialTheme.typography.titleMedium) }
            items(matchedLaborers, key = { "sl_${it.id}" }) { l ->
                SearchRowCard(
                    icon = Icons.Outlined.Badge,
                    title = l.name.ifBlank { "অনামা শ্রমিক" },
                    subtitle = "${l.laborerCode}${if (l.phone.isNotBlank()) " • ${AccountingUtils.toBanglaDigits(l.phone)}" else ""}",
                    trailing = if (l.isDraft) "খসড়া" else "",
                )
            }
        }

        if (matchedWorks.isNotEmpty()) {
            item { Text("মেশিনের কাজ (${AccountingUtils.toBanglaDigits(matchedWorks.size.toString())})", style = MaterialTheme.typography.titleMedium) }
            items(matchedWorks, key = { "sw_${it.work.id}" }) { ws ->
                SearchRowCard(
                    icon = Icons.Outlined.Agriculture,
                    title = "${ws.work.customerNameSnapshot.ifBlank { "অনামা কাস্টমার" }} • #${ws.work.billNumber}",
                    subtitle = "${AccountingUtils.formatDateBangla(ws.work.workDate)} • বকেয়া ${AccountingUtils.formatAmount(ws.dueAmount, sym)}",
                    trailing = AccountingUtils.formatAmount(ws.work.totalCharge, sym),
                    onClick = { onOpenBill(ws) },
                )
            }
        }

        if (matchedCustPayments.isNotEmpty()) {
            item { Text("কাস্টমার পেমেন্ট (${AccountingUtils.toBanglaDigits(matchedCustPayments.size.toString())})", style = MaterialTheme.typography.titleMedium) }
            items(matchedCustPayments, key = { "scp_${it.id}" }) { p ->
                SearchRowCard(
                    icon = Icons.Outlined.Receipt,
                    title = "পেমেন্ট #${p.receiptNumber}",
                    subtitle = "${AccountingUtils.formatDateBangla(p.paymentDate)}${if (p.notes.isNotBlank()) " • ${p.notes}" else ""}",
                    trailing = AccountingUtils.formatAmount(p.amount, sym),
                )
            }
        }

        if (matchedLaborPayments.isNotEmpty()) {
            item { Text("মজুরি রসিদ (${AccountingUtils.toBanglaDigits(matchedLaborPayments.size.toString())})", style = MaterialTheme.typography.titleMedium) }
            items(matchedLaborPayments, key = { "slp_${it.id}" }) { p ->
                SearchRowCard(
                    icon = Icons.Outlined.Receipt,
                    title = "${p.laborerNameSnapshot.ifBlank { "অনামা শ্রমিক" }} • ${p.receiptNumber}",
                    subtitle = "${AccountingUtils.formatDateBangla(p.paymentDate)} • বাকি ${AccountingUtils.formatAmount(p.remainingWageAfter, sym)}",
                    trailing = AccountingUtils.formatAmount(p.amount, sym),
                    onClick = { onOpenLaborReceipt(p) },
                )
            }
        }

        if (matchedTx.isNotEmpty()) {
            item { Text("আয় ও খরচ (${AccountingUtils.toBanglaDigits(matchedTx.size.toString())})", style = MaterialTheme.typography.titleMedium) }
            items(matchedTx, key = { "stx_${it.id}" }) { tx ->
                val isInc = tx.type == "INCOME"
                SearchRowCard(
                    icon = Icons.Outlined.Payments,
                    title = tx.category.ifBlank { if (isInc) "আয়" else "খরচ" },
                    subtitle = "${AccountingUtils.formatDateBangla(tx.transactionDate)}${if (tx.description.isNotBlank()) " • ${tx.description}" else ""}",
                    trailing = AccountingUtils.formatAmount(tx.amount, sym),
                    trailingColor = if (isInc) ProfitGreen else ExpenseRed,
                )
            }
        }
    }
}

@Composable
private fun SearchRowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailing: String,
    trailingColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailing.isNotBlank()) {
                Text(trailing, style = MaterialTheme.typography.labelLarge, color = trailingColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}
