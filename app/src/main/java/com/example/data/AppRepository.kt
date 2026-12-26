package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.domain.AccountingUtils
import com.example.domain.PaymentValidationStatus
import com.example.domain.SaveResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class AppRepository(
    context: Context,
    private val db: AppDatabase,
) {
    private val dao = db.appDao()
    private val backupManager = BackupManager(context.applicationContext, db, dao)

    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val machineWorks: Flow<List<MachineWorkEntity>> = dao.observeMachineWorks()
    val customerPayments: Flow<List<CustomerPaymentEntity>> = dao.observeCustomerPayments()
    val laborers: Flow<List<LaborerEntity>> = dao.observeLaborers()
    val laborWorks: Flow<List<LaborWorkEntity>> = dao.observeLaborWorks()
    val laborPayments: Flow<List<LaborPaymentEntity>> = dao.observeLaborPayments()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val customCategories: Flow<List<CustomCategoryEntity>> = dao.observeCategories()
    val settings: Flow<BusinessSettingsEntity> = dao.observeSettings().map { it ?: BusinessSettingsEntity() }

    // --- Customers ---
    suspend fun saveCustomer(customer: CustomerEntity): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        if (customer.id == 0L) {
            val insertedId = dao.insertCustomer(
                customer.copy(
                    customerCode = customer.customerCode.ifBlank { "TEMP" },
                    createdAt = now,
                    updatedAt = now,
                )
            )
            val finalCode = if (customer.customerCode.isBlank()) {
                AccountingUtils.codeWithPrefix("CUS", insertedId)
            } else customer.customerCode
            dao.updateCustomer(customer.copy(id = insertedId, customerCode = finalCode, createdAt = now, updatedAt = now))
            insertedId
        } else {
            val code = customer.customerCode.ifBlank { AccountingUtils.codeWithPrefix("CUS", customer.id) }
            dao.updateCustomer(customer.copy(customerCode = code, updatedAt = now))
            customer.id
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        dao.deleteCustomer(customer)
    }

    // --- Machine Works ---
    suspend fun saveMachineWork(work: MachineWorkEntity): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val computedTotal = AccountingUtils.calculateMachineTotal(work.landAcres, work.ratePerAcreSnapshot)
        val safeCash = if (work.initialCashPaid < 0.0) 0.0 else work.initialCashPaid
        // Keep customer snapshot for bill integrity
        val customer = work.customerId?.let { dao.getCustomerById(it) }
        val prepared = work.copy(
            customerNameSnapshot = customer?.name ?: work.customerNameSnapshot,
            customerPhoneSnapshot = customer?.phone ?: work.customerPhoneSnapshot,
            customerCodeSnapshot = customer?.customerCode ?: work.customerCodeSnapshot,
            totalCharge = computedTotal,
            initialCashPaid = safeCash,
            updatedAt = now,
        )

        if (prepared.id == 0L) {
            val newId = dao.insertMachineWork(
                prepared.copy(
                    billNumber = prepared.billNumber.ifBlank { "TEMP" },
                    createdAt = now,
                )
            )
            val billNo = prepared.billNumber.ifBlank { AccountingUtils.codeWithPrefix("BILL", newId) }
            dao.updateMachineWork(prepared.copy(id = newId, billNumber = billNo, createdAt = now))
            newId
        } else {
            val billNo = prepared.billNumber.ifBlank { AccountingUtils.codeWithPrefix("BILL", prepared.id) }
            dao.updateMachineWork(prepared.copy(billNumber = billNo))
            prepared.id
        }
    }

    suspend fun deleteMachineWork(work: MachineWorkEntity) {
        dao.deleteMachineWork(work)
    }

    // --- Customer Payments (Duplicate & Overpayment Safe) ---
    suspend fun recordCustomerPayment(
        workId: Long,
        amount: Double,
        paymentDate: String,
        notes: String,
        requestToken: String = UUID.randomUUID().toString(),
    ): SaveResult<CustomerPaymentEntity> {
        return try {
            db.withTransaction {
                val work = dao.getMachineWorkById(workId)
                    ?: return@withTransaction SaveResult.Error(
                        "কাজের রেকর্ড পাওয়া যায়নি।",
                        PaymentValidationStatus.RECORD_NOT_FOUND,
                    )
                val existingPayments = dao.getPaymentsForWork(workId)
                val isDup = dao.countCustomerPaymentToken(requestToken) > 0
                val totalPaid = AccountingUtils.calculateWorkPaid(
                    work.initialCashPaid,
                    existingPayments.map { it.amount },
                )
                val remainingDue = AccountingUtils.calculateDue(work.totalCharge, totalPaid)

                when (AccountingUtils.validatePayment(amount, remainingDue, isDup)) {
                    PaymentValidationStatus.DUPLICATE_TOKEN ->
                        return@withTransaction SaveResult.Error(
                            "এই পেমেন্টটি ইতিমধ্যে জমা হয়েছে (ডুপ্লিকেট রোধ করা হয়েছে)।",
                            PaymentValidationStatus.DUPLICATE_TOKEN,
                        )
                    PaymentValidationStatus.INVALID_AMOUNT ->
                        return@withTransaction SaveResult.Error(
                            "সঠিক টাকার পরিমাণ লিখুন (শূন্যের বেশি)।",
                            PaymentValidationStatus.INVALID_AMOUNT,
                        )
                    PaymentValidationStatus.OVERPAYMENT ->
                        return@withTransaction SaveResult.Error(
                            "বকেয়ার চেয়ে বেশি টাকা জমা নেওয়া যাবে না। বর্তমান বকেয়া: ${AccountingUtils.formatAmount(remainingDue)}",
                            PaymentValidationStatus.OVERPAYMENT,
                        )
                    PaymentValidationStatus.VALID, PaymentValidationStatus.RECORD_NOT_FOUND -> Unit
                }

                val safeDate = paymentDate.ifBlank { AccountingUtils.todayIso() }
                val placeholder = CustomerPaymentEntity(
                    receiptNumber = "TEMP",
                    workId = workId,
                    customerId = work.customerId,
                    paymentDate = safeDate,
                    amount = AccountingUtils.round2(amount),
                    notes = notes.trim(),
                    requestToken = requestToken,
                )
                val newId = dao.insertCustomerPayment(placeholder)
                val finalPayment = placeholder.copy(
                    id = newId,
                    receiptNumber = AccountingUtils.codeWithPrefix("PAY", newId),
                )
                dao.insertCustomerPayments(listOf(finalPayment))
                SaveResult.Success(finalPayment)
            }
        } catch (_: SQLiteConstraintException) {
            SaveResult.Error(
                "এই পেমেন্টটি ইতিমধ্যে জমা হয়েছে।",
                PaymentValidationStatus.DUPLICATE_TOKEN,
            )
        }
    }

    suspend fun deleteCustomerPayment(payment: CustomerPaymentEntity) {
        dao.deleteCustomerPayment(payment)
    }

    // --- Laborers ---
    suspend fun saveLaborer(laborer: LaborerEntity): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        if (laborer.id == 0L) {
            val insertedId = dao.insertLaborer(
                laborer.copy(
                    laborerCode = laborer.laborerCode.ifBlank { "TEMP" },
                    createdAt = now,
                    updatedAt = now,
                )
            )
            val code = laborer.laborerCode.ifBlank { AccountingUtils.codeWithPrefix("LAB", insertedId) }
            dao.updateLaborer(laborer.copy(id = insertedId, laborerCode = code, createdAt = now, updatedAt = now))
            insertedId
        } else {
            val code = laborer.laborerCode.ifBlank { AccountingUtils.codeWithPrefix("LAB", laborer.id) }
            dao.updateLaborer(laborer.copy(laborerCode = code, updatedAt = now))
            laborer.id
        }
    }

    suspend fun deleteLaborer(laborer: LaborerEntity) {
        dao.deleteLaborer(laborer)
    }

    // --- Labor Work ---
    suspend fun saveLaborWork(work: LaborWorkEntity): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val computedWage = AccountingUtils.calculateLaborTotalWage(work.workingDays, work.dailyWage)
        val laborer = work.laborerId?.let { dao.getLaborerById(it) }
        val prepared = work.copy(
            laborerNameSnapshot = laborer?.name ?: work.laborerNameSnapshot,
            laborerCodeSnapshot = laborer?.laborerCode ?: work.laborerCodeSnapshot,
            totalWage = computedWage,
            updatedAt = now,
        )
        if (prepared.id == 0L) {
            dao.insertLaborWork(prepared.copy(createdAt = now))
        } else {
            dao.updateLaborWork(prepared)
            prepared.id
        }
    }

    suspend fun deleteLaborWork(work: LaborWorkEntity) {
        dao.deleteLaborWork(work)
    }

    // --- Labor Payments (Duplicate & Overpayment Safe + Receipt Snapshot) ---
    suspend fun recordLaborPayment(
        laborerId: Long,
        amount: Double,
        paymentDate: String,
        notes: String,
        requestToken: String = UUID.randomUUID().toString(),
    ): SaveResult<LaborPaymentEntity> {
        return try {
            db.withTransaction {
                val laborer = dao.getLaborerById(laborerId)
                    ?: return@withTransaction SaveResult.Error(
                        "শ্রমিকের তথ্য পাওয়া যায়নি।",
                        PaymentValidationStatus.RECORD_NOT_FOUND,
                    )
                val isDup = dao.countLaborPaymentToken(requestToken) > 0
                val totalWages = dao.getLaborWorksForLaborer(laborerId).filter { !it.isDraft }.sumOf { it.totalWage }
                val totalPaid = dao.getLaborPaymentsForLaborer(laborerId).sumOf { it.amount }
                val remaining = AccountingUtils.calculateLaborerRemaining(totalWages, totalPaid)

                when (AccountingUtils.validatePayment(amount, remaining, isDup)) {
                    PaymentValidationStatus.DUPLICATE_TOKEN ->
                        return@withTransaction SaveResult.Error(
                            "এই মজুরি পেমেন্টটি ইতিমধ্যে জমা হয়েছে।",
                            PaymentValidationStatus.DUPLICATE_TOKEN,
                        )
                    PaymentValidationStatus.INVALID_AMOUNT ->
                        return@withTransaction SaveResult.Error(
                            "সঠিক টাকার পরিমাণ লিখুন (শূন্যের বেশি)।",
                            PaymentValidationStatus.INVALID_AMOUNT,
                        )
                    PaymentValidationStatus.OVERPAYMENT ->
                        return@withTransaction SaveResult.Error(
                            "বাকি মজুরির চেয়ে বেশি টাকা দেওয়া যাবে না। বর্তমান বাকি: ${AccountingUtils.formatAmount(remaining)}",
                            PaymentValidationStatus.OVERPAYMENT,
                        )
                    PaymentValidationStatus.VALID, PaymentValidationStatus.RECORD_NOT_FOUND -> Unit
                }

                val safeAmount = AccountingUtils.round2(amount)
                val afterRemaining = AccountingUtils.calculateLaborerRemaining(totalWages, totalPaid + safeAmount)
                val placeholder = LaborPaymentEntity(
                    receiptNumber = "TEMP",
                    laborerId = laborerId,
                    laborerNameSnapshot = laborer.name,
                    laborerCodeSnapshot = laborer.laborerCode,
                    paymentDate = paymentDate.ifBlank { AccountingUtils.todayIso() },
                    amount = safeAmount,
                    remainingWageAfter = afterRemaining,
                    notes = notes.trim(),
                    requestToken = requestToken,
                )
                val newId = dao.insertLaborPayment(placeholder)
                val finalPayment = placeholder.copy(
                    id = newId,
                    receiptNumber = AccountingUtils.codeWithPrefix("LPR", newId),
                )
                dao.insertLaborPayments(listOf(finalPayment))
                SaveResult.Success(finalPayment)
            }
        } catch (_: SQLiteConstraintException) {
            SaveResult.Error(
                "এই মজুরি পেমেন্টটি ইতিমধ্যে জমা হয়েছে।",
                PaymentValidationStatus.DUPLICATE_TOKEN,
            )
        }
    }

    suspend fun deleteLaborPayment(payment: LaborPaymentEntity) {
        dao.deleteLaborPayment(payment)
    }

    // --- Income & Expense ---
    suspend fun saveTransaction(tx: TransactionEntity): SaveResult<Long> {
        if (tx.amount <= 0.0 || tx.amount.isNaN() || tx.amount.isInfinite()) {
            return SaveResult.Error("লেনদেনের জন্য সঠিক টাকার পরিমাণ আবশ্যক।")
        }
        val cleanCategory = tx.category.trim()
        val id = db.withTransaction {
            if (cleanCategory.isNotEmpty()) {
                dao.insertCategory(CustomCategoryEntity(type = tx.type, name = cleanCategory))
            }
            val prepared = tx.copy(
                amount = AccountingUtils.round2(tx.amount),
                category = cleanCategory,
                description = tx.description.trim(),
            )
            if (prepared.id == 0L) {
                dao.insertTransaction(prepared)
            } else {
                dao.updateTransaction(prepared)
                prepared.id
            }
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteTransaction(tx: TransactionEntity) {
        dao.deleteTransaction(tx)
    }

    // --- Settings ---
    suspend fun saveSettings(settings: BusinessSettingsEntity) {
        dao.saveSettings(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    // --- Backup & Restore ---
    suspend fun exportBackup(outputStream: OutputStream): BackupSummary =
        backupManager.exportBackup(outputStream)

    suspend fun importBackup(inputStream: InputStream): BackupSummary =
        backupManager.importBackup(inputStream)
}
