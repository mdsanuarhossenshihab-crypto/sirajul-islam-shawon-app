package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessSettingsEntity
import com.example.data.CustomerPaymentEntity
import com.example.data.LaborPaymentEntity
import com.example.domain.AccountingUtils
import com.example.ui.MachineWorkSummary
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.ProfitGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerBillSheet(
    summary: MachineWorkSummary,
    settings: BusinessSettingsEntity,
    onDismiss: () -> Unit,
    onPrint: () -> Unit,
    onSharePdf: () -> Unit,
    onDeletePayment: (CustomerPaymentEntity) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentToDelete by remember { mutableStateOf<CustomerPaymentEntity?>(null) }
    val w = summary.work
    val sym = settings.currencySymbol.ifBlank { "৳" }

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
            // Printable Bangla Bill Header
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PaddyGreen,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = settings.businessName.ifBlank { "হাবিবুল্লাহ ধান মাড়াই মেশিন" },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    if (settings.address.isNotBlank()) {
                        Text(settings.address, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.88f))
                    }
                    if (settings.phone.isNotBlank()) {
                        Text("মোবাইল: ${AccountingUtils.toBanglaDigits(settings.phone)}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.88f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "কাস্টমার বিল • #${w.billNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF4B942),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BillRow("কাস্টমার:", w.customerNameSnapshot.ifBlank { "অনামা কাস্টমার" })
                    if (w.customerCodeSnapshot.isNotBlank()) {
                        BillRow("কাস্টমার আইডি:", w.customerCodeSnapshot)
                    }
                    BillRow("তারিখ:", AccountingUtils.formatDateBangla(w.workDate))
                    BillRow("জমির পরিমাণ:", w.landAcres?.let { "${AccountingUtils.formatNumber(it)} একর" } ?: "—")
                    BillRow("দর (প্রতি একর):", w.ratePerAcreSnapshot?.let { AccountingUtils.formatAmount(it, sym) } ?: "—")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    BillRow("মোট চার্জ:", AccountingUtils.formatAmount(w.totalCharge, sym), bold = true)
                    BillRow("প্রাথমিক নগদ:", AccountingUtils.formatAmount(w.initialCashPaid, sym))
                    BillRow("মোট পরিশোধিত:", AccountingUtils.formatAmount(summary.paidAmount, sym), valueColor = ProfitGreen)
                    BillRow(
                        label = if (summary.dueAmount > 0.0) "বকেয়া:" else "অবস্থা:",
                        value = if (summary.dueAmount > 0.0) AccountingUtils.formatAmount(summary.dueAmount, sym) else "সম্পূর্ণ পরিশোধিত",
                        bold = true,
                        valueColor = if (summary.dueAmount > 0.0) ExpenseRed else ProfitGreen,
                    )
                }
            }

            if (summary.payments.isNotEmpty()) {
                Text("পেমেন্ট ইতিহাস", style = MaterialTheme.typography.titleMedium)
                summary.payments.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.receiptNumber} • ${AccountingUtils.formatDateBangla(p.paymentDate)}", style = MaterialTheme.typography.titleSmall)
                                if (p.notes.isNotBlank()) {
                                    Text(p.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                AccountingUtils.formatAmount(p.amount, sym),
                                style = MaterialTheme.typography.titleSmall,
                                color = ProfitGreen,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { paymentToDelete = p }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "পেমেন্ট মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("share_bill_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF সেভ")
                }
                Button(
                    onClick = onPrint,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("print_bill_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("প্রিন্ট")
                }
            }
        }
    }

    paymentToDelete?.let { p ->
        ConfirmDeleteDialog(
            title = "পেমেন্ট মুছবেন?",
            message = "${p.receiptNumber} (${AccountingUtils.formatAmount(p.amount, sym)}) মুছে ফেললে বিল বকেয়া পুনরায় বাড়বে। নিশ্চিত?",
            onConfirm = {
                onDeletePayment(p)
                paymentToDelete = null
            },
            onDismiss = { paymentToDelete = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaborReceiptSheet(
    payment: LaborPaymentEntity,
    settings: BusinessSettingsEntity,
    onDismiss: () -> Unit,
    onPrint: () -> Unit,
    onSharePdf: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = settings.currencySymbol.ifBlank { "৳" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PaddyGreen,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = settings.businessName.ifBlank { "হাবিবুল্লাহ ধান মাড়াই মেশিন" },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "শ্রমিকের মজুরি রসিদ • #${payment.receiptNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF4B942),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BillRow("শ্রমিকের নাম:", payment.laborerNameSnapshot.ifBlank { "অনামা শ্রমিক" })
                    BillRow("শ্রমিক আইডি:", payment.laborerCodeSnapshot.ifBlank { "LAB-${payment.laborerId}" })
                    BillRow("পরিশোধের তারিখ:", AccountingUtils.formatDateBangla(payment.paymentDate))
                    BillRow("পরিশোধিত টাকা:", AccountingUtils.formatAmount(payment.amount, sym), bold = true, valueColor = ProfitGreen)
                    BillRow(
                        label = "পরবর্তী বাকি মজুরি:",
                        value = AccountingUtils.formatAmount(payment.remainingWageAfter, sym),
                        bold = true,
                        valueColor = if (payment.remainingWageAfter > 0) ExpenseRed else ProfitGreen,
                    )
                    if (payment.notes.isNotBlank()) {
                        BillRow("নোট:", payment.notes)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("share_receipt_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF সেভ")
                }
                Button(
                    onClick = onPrint,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("print_receipt_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("প্রিন্ট")
                }
            }
        }
    }
}

@Composable
private fun BillRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
