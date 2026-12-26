package com.example

import com.example.domain.AccountingUtils
import com.example.domain.PaymentValidationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountingUnitTest {

    @Test
    fun machineTotalCalculatesProperlyAndHandlesOptionalBlankFields() {
        assertEquals(7500.0, AccountingUtils.calculateMachineTotal(2.5, 3000.0), 0.001)
        assertEquals(0.0, AccountingUtils.calculateMachineTotal(null, 3000.0), 0.001)
        assertEquals(0.0, AccountingUtils.calculateMachineTotal(2.5, null), 0.001)
        assertEquals(0.0, AccountingUtils.calculateMachineTotal(null, null), 0.001)
        assertEquals(0.0, AccountingUtils.calculateMachineTotal(-2.0, 3000.0), 0.001)
    }

    @Test
    fun partialPaymentsAndRemainingDueCalculateCorrectly() {
        val paid = AccountingUtils.calculateWorkPaid(initialCashPaid = 2000.0, additionalPayments = listOf(1500.0, 1000.0))
        assertEquals(4500.0, paid, 0.001)
        val due = AccountingUtils.calculateDue(totalCharge = 7500.0, paidAmount = paid)
        assertEquals(3000.0, due, 0.001)
        assertEquals(0.0, AccountingUtils.calculateDue(totalCharge = 3000.0, paidAmount = 3500.0), 0.001)
    }

    @Test
    fun laborWagesAndRemainingCalculateCorrectly() {
        val total = AccountingUtils.calculateLaborTotalWage(workingDays = 4.5, dailyWage = 600.0)
        assertEquals(2700.0, total, 0.001)
        assertEquals(0.0, AccountingUtils.calculateLaborTotalWage(workingDays = 4.5, dailyWage = null), 0.001)
        assertEquals(1200.0, AccountingUtils.calculateLaborerRemaining(totalWages = total, totalPaid = 1500.0), 0.001)
    }

    @Test
    fun paymentValidationBlocksDuplicatesInvalidAndOverpayment() {
        assertEquals(
            PaymentValidationStatus.DUPLICATE_TOKEN,
            AccountingUtils.validatePayment(amount = 500.0, remainingDue = 1000.0, isDuplicateToken = true),
        )
        assertEquals(
            PaymentValidationStatus.OVERPAYMENT,
            AccountingUtils.validatePayment(amount = 1500.0, remainingDue = 1000.0, isDuplicateToken = false),
        )
        assertEquals(
            PaymentValidationStatus.INVALID_AMOUNT,
            AccountingUtils.validatePayment(amount = 0.0, remainingDue = 1000.0, isDuplicateToken = false),
        )
        assertEquals(
            PaymentValidationStatus.VALID,
            AccountingUtils.validatePayment(amount = 1000.0, remainingDue = 1000.0, isDuplicateToken = false),
        )
    }

    @Test
    fun banglaAndEnglishDigitNormalizationWorks() {
        assertEquals(2.5, AccountingUtils.parseOptionalDouble("২.৫")!!, 0.001)
        assertNull(AccountingUtils.parseOptionalDouble("   "))
        assertEquals("২৫/১২/২০২৬", AccountingUtils.formatDateBangla("2026-12-25"))
        assertEquals("তারিখ নেই", AccountingUtils.formatDateBangla(""))
    }
}
