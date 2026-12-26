package com.example.domain

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class PaymentValidationStatus {
    VALID,
    INVALID_AMOUNT,
    OVERPAYMENT,
    DUPLICATE_TOKEN,
    RECORD_NOT_FOUND,
}

sealed class SaveResult<out T> {
    data class Success<T>(val data: T) : SaveResult<T>()
    data class Error(val messageBn: String, val status: PaymentValidationStatus? = null) : SaveResult<Nothing>()
}

object AccountingUtils {
    private const val EPSILON = 0.005

    val defaultIncomeCategories = listOf("ধান মাড়াই", "যন্ত্র ভাড়া", "অগ্রিম জমা", "অন্যান্য আয়")
    val defaultExpenseCategories = listOf("ডিজেল/তেল", "মেশিন মেরামত", "পার্টস ক্রয়", "শ্রমিক খাবার", "যাতায়াত", "অন্যান্য খরচ")

    fun calculateMachineTotal(landAcres: Double?, ratePerAcre: Double?): Double {
        if (landAcres == null || ratePerAcre == null) return 0.0
        if (landAcres < 0.0 || ratePerAcre < 0.0) return 0.0
        return round2(landAcres * ratePerAcre)
    }

    fun calculateWorkPaid(initialCashPaid: Double, additionalPayments: List<Double>): Double {
        val safeInitial = if (initialCashPaid > 0.0) initialCashPaid else 0.0
        val extra = additionalPayments.filter { it > 0.0 }.sum()
        return round2(safeInitial + extra)
    }

    fun calculateDue(totalCharge: Double, paidAmount: Double): Double {
        val diff = round2(totalCharge - paidAmount)
        return if (diff < 0.0) 0.0 else diff
    }

    fun calculateLaborTotalWage(workingDays: Double?, dailyWage: Double?): Double {
        if (workingDays == null || dailyWage == null) return 0.0
        if (workingDays < 0.0 || dailyWage < 0.0) return 0.0
        return round2(workingDays * dailyWage)
    }

    fun calculateLaborerRemaining(totalWages: Double, totalPaid: Double): Double {
        val diff = round2(totalWages - totalPaid)
        return if (diff < 0.0) 0.0 else diff
    }

    fun validatePayment(
        amount: Double,
        remainingDue: Double,
        isDuplicateToken: Boolean,
    ): PaymentValidationStatus {
        if (isDuplicateToken) return PaymentValidationStatus.DUPLICATE_TOKEN
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) return PaymentValidationStatus.INVALID_AMOUNT
        if (amount > remainingDue + EPSILON) return PaymentValidationStatus.OVERPAYMENT
        return PaymentValidationStatus.VALID
    }

    fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun formatAmount(amount: Double, symbol: String = "৳"): String {
        val fmt = DecimalFormat("#,##0.##")
        val absVal = abs(round2(amount))
        val formatted = toBanglaDigits(fmt.format(absVal))
        return if (amount < -EPSILON) "-$symbol $formatted" else "$symbol $formatted"
    }

    fun formatNumber(value: Double?): String {
        if (value == null) return "—"
        val fmt = DecimalFormat("0.##")
        return toBanglaDigits(fmt.format(round2(value)))
    }

    fun formatPlainNumber(value: Double?): String {
        if (value == null) return ""
        val fmt = DecimalFormat("0.##")
        return fmt.format(round2(value))
    }

    fun formatDateBangla(iso: String): String {
        if (iso.isBlank()) return "তারিখ নেই"
        val parts = iso.trim().split("-")
        return if (parts.size == 3) {
            toBanglaDigits("${parts[2]}/${parts[1]}/${parts[0]}")
        } else {
            toBanglaDigits(iso)
        }
    }

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '0' -> sb.append('০')
                '1' -> sb.append('১')
                '2' -> sb.append('২')
                '3' -> sb.append('৩')
                '4' -> sb.append('৪')
                '5' -> sb.append('৫')
                '6' -> sb.append('৬')
                '7' -> sb.append('৭')
                '8' -> sb.append('৮')
                '9' -> sb.append('৯')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseOptionalDouble(raw: String): Double? {
        val cleaned = normalizeDigits(raw).trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    fun codeWithPrefix(prefix: String, id: Long): String {
        return "$prefix-${id.toString().padStart(4, '0')}"
    }
}
