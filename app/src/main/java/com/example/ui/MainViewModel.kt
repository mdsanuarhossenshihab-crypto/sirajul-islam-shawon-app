package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.BackupSummary
import com.example.data.BusinessSettingsEntity
import com.example.data.CustomerEntity
import com.example.data.CustomerPaymentEntity
import com.example.data.LaborPaymentEntity
import com.example.data.LaborWorkEntity
import com.example.data.LaborerEntity
import com.example.data.MachineWorkEntity
import com.example.data.PhotoStorageHelper
import com.example.data.TransactionEntity
import com.example.domain.AccountingUtils
import com.example.domain.SaveResult
import com.example.pdf.PdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream

data class MachineWorkSummary(
    val work: MachineWorkEntity,
    val payments: List<CustomerPaymentEntity>,
    val paidAmount: Double,
    val dueAmount: Double,
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalWorks: Int,
    val totalLandAcres: Double,
    val totalBilled: Double,
    val totalPaid: Double,
    val totalDue: Double,
)

data class LaborerSummary(
    val laborer: LaborerEntity,
    val totalDays: Double,
    val totalWages: Double,
    val totalPaid: Double,
    val remainingWage: Double,
    val workCount: Int,
    val paymentCount: Int,
)

data class DashboardMetrics(
    val todayIncome: Double = 0.0,
    val todayExpense: Double = 0.0,
    val todayProfit: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalProfit: Double = 0.0,
    val totalCustomerDue: Double = 0.0,
    val totalMachineWorks: Int = 0,
    val totalLandAcres: Double = 0.0,
    val totalLaborWages: Double = 0.0,
    val totalLaborPaid: Double = 0.0,
    val totalLaborRemaining: Double = 0.0,
    val totalDrafts: Int = 0,
    val customerCount: Int = 0,
    val laborerCount: Int = 0,
)

data class LedgerUiState(
    val customers: List<CustomerEntity> = emptyList(),
    val customerSummaries: List<CustomerSummary> = emptyList(),
    val machineWorks: List<MachineWorkSummary> = emptyList(),
    val customerPayments: List<CustomerPaymentEntity> = emptyList(),
    val laborers: List<LaborerEntity> = emptyList(),
    val laborerSummaries: List<LaborerSummary> = emptyList(),
    val laborWorks: List<LaborWorkEntity> = emptyList(),
    val laborPayments: List<LaborPaymentEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val incomeCategories: List<String> = AccountingUtils.defaultIncomeCategories,
    val expenseCategories: List<String> = AccountingUtils.defaultExpenseCategories,
    val settings: BusinessSettingsEntity = BusinessSettingsEntity(),
    val dashboard: DashboardMetrics = DashboardMetrics(),
)

private data class BaseDataBundle(
    val customers: List<CustomerEntity>,
    val works: List<MachineWorkEntity>,
    val custPayments: List<CustomerPaymentEntity>,
    val laborers: List<LaborerEntity>,
    val laborWorks: List<LaborWorkEntity>,
)

private data class ExtraDataBundle(
    val laborPayments: List<LaborPaymentEntity>,
    val transactions: List<TransactionEntity>,
    val customCats: List<com.example.data.CustomCategoryEntity>,
    val settings: BusinessSettingsEntity,
)

class MainViewModel(
    private val appContext: Context,
    private val repository: AppRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val baseFlow = combine(
        repository.customers,
        repository.machineWorks,
        repository.customerPayments,
        repository.laborers,
        repository.laborWorks,
    ) { customers, works, custPayments, laborers, laborWorks ->
        BaseDataBundle(customers, works, custPayments, laborers, laborWorks)
    }

    private val extraFlow = combine(
        repository.laborPayments,
        repository.transactions,
        repository.customCategories,
        repository.settings,
    ) { laborPayments, transactions, customCats, settings ->
        ExtraDataBundle(laborPayments, transactions, customCats, settings)
    }

    val uiState: StateFlow<LedgerUiState> = combine(baseFlow, extraFlow) { base, extra ->
        val paymentsByWork = base.custPayments.groupBy { it.workId }
        val workSummaries = base.works.map { work ->
            val wPayments = paymentsByWork[work.id].orEmpty().sortedBy { it.paymentDate }
            val paid = AccountingUtils.calculateWorkPaid(work.initialCashPaid, wPayments.map { it.amount })
            val due = if (work.isDraft) {
                AccountingUtils.calculateDue(work.totalCharge, paid)
            } else {
                AccountingUtils.calculateDue(work.totalCharge, paid)
            }
            MachineWorkSummary(work = work, payments = wPayments, paidAmount = paid, dueAmount = due)
        }

        // Strict per-customer account grouping
        val customerSummaries = base.customers.map { customer ->
            val cWorks = workSummaries.filter { it.work.customerId == customer.id && !it.work.isDraft }
            CustomerSummary(
                customer = customer,
                totalWorks = cWorks.size,
                totalLandAcres = AccountingUtils.round2(cWorks.sumOf { it.work.landAcres ?: 0.0 }),
                totalBilled = AccountingUtils.round2(cWorks.sumOf { it.work.totalCharge }),
                totalPaid = AccountingUtils.round2(cWorks.sumOf { it.paidAmount }),
                totalDue = AccountingUtils.round2(cWorks.sumOf { it.dueAmount }),
            )
        }

        // Strict per-laborer account grouping
        val laborWorksByLaborer = base.laborWorks.filter { !it.isDraft }.groupBy { it.laborerId }
        val laborPaymentsByLaborer = extra.laborPayments.groupBy { it.laborerId }
        val laborerSummaries = base.laborers.map { laborer ->
            val lWorks = laborWorksByLaborer[laborer.id].orEmpty()
            val lPays = laborPaymentsByLaborer[laborer.id].orEmpty()
            val totalWages = AccountingUtils.round2(lWorks.sumOf { it.totalWage })
            val totalPaid = AccountingUtils.round2(lPays.sumOf { it.amount })
            LaborerSummary(
                laborer = laborer,
                totalDays = AccountingUtils.round2(lWorks.sumOf { it.workingDays ?: 0.0 }),
                totalWages = totalWages,
                totalPaid = totalPaid,
                remainingWage = AccountingUtils.calculateLaborerRemaining(totalWages, totalPaid),
                workCount = lWorks.size,
                paymentCount = lPays.size,
            )
        }

        val today = AccountingUtils.todayIso()
        val nonDraftWorks = workSummaries.filter { !it.work.isDraft }
        val nonDraftTx = extra.transactions.filter { !it.isDraft }

        val todayInitialPaid = nonDraftWorks.filter { it.work.workDate == today }.sumOf { it.work.initialCashPaid }
        val todaySubsequentPaid = base.custPayments.filter { it.paymentDate == today }.sumOf { it.amount }
        val todayTxIncome = nonDraftTx.filter { it.type == "INCOME" && it.transactionDate == today }.sumOf { it.amount }
        val todayIncome = AccountingUtils.round2(todayInitialPaid + todaySubsequentPaid + todayTxIncome)

        val todayTxExpense = nonDraftTx.filter { it.type == "EXPENSE" && it.transactionDate == today }.sumOf { it.amount }
        val todayLaborPaid = extra.laborPayments.filter { it.paymentDate == today }.sumOf { it.amount }
        val todayExpense = AccountingUtils.round2(todayTxExpense + todayLaborPaid)

        val totalWorkCollected = nonDraftWorks.sumOf { it.paidAmount }
        val totalTxIncome = nonDraftTx.filter { it.type == "INCOME" }.sumOf { it.amount }
        val totalIncome = AccountingUtils.round2(totalWorkCollected + totalTxIncome)

        val totalTxExpense = nonDraftTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val totalLaborPaid = AccountingUtils.round2(extra.laborPayments.sumOf { it.amount })
        val totalExpense = AccountingUtils.round2(totalTxExpense + totalLaborPaid)

        val totalLaborWages = AccountingUtils.round2(base.laborWorks.filter { !it.isDraft }.sumOf { it.totalWage })
        val totalLaborRemaining = AccountingUtils.calculateLaborerRemaining(totalLaborWages, totalLaborPaid)

        val totalDrafts = base.customers.count { it.isDraft } +
            base.works.count { it.isDraft } +
            base.laborers.count { it.isDraft } +
            base.laborWorks.count { it.isDraft } +
            extra.transactions.count { it.isDraft }

        val customIncome = extra.customCats.filter { it.type == "INCOME" }.map { it.name }
        val customExpense = extra.customCats.filter { it.type == "EXPENSE" }.map { it.name }

        LedgerUiState(
            customers = base.customers,
            customerSummaries = customerSummaries,
            machineWorks = workSummaries,
            customerPayments = base.custPayments,
            laborers = base.laborers,
            laborerSummaries = laborerSummaries,
            laborWorks = base.laborWorks,
            laborPayments = extra.laborPayments,
            transactions = extra.transactions,
            incomeCategories = (AccountingUtils.defaultIncomeCategories + customIncome).distinct(),
            expenseCategories = (AccountingUtils.defaultExpenseCategories + customExpense).distinct(),
            settings = extra.settings,
            dashboard = DashboardMetrics(
                todayIncome = todayIncome,
                todayExpense = todayExpense,
                todayProfit = AccountingUtils.round2(todayIncome - todayExpense),
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                totalProfit = AccountingUtils.round2(totalIncome - totalExpense),
                totalCustomerDue = AccountingUtils.round2(nonDraftWorks.sumOf { it.dueAmount }),
                totalMachineWorks = nonDraftWorks.size,
                totalLandAcres = AccountingUtils.round2(nonDraftWorks.sumOf { it.work.landAcres ?: 0.0 }),
                totalLaborWages = totalLaborWages,
                totalLaborPaid = totalLaborPaid,
                totalLaborRemaining = totalLaborRemaining,
                totalDrafts = totalDrafts,
                customerCount = base.customers.size,
                laborerCount = base.laborers.size,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerUiState(),
    )

    fun clearMessage() {
        _message.value = null
    }

    fun showMessage(msg: String) {
        _message.value = msg
    }

    // --- Photos ---
    suspend fun importPhoto(uri: Uri): String? {
        return PhotoStorageHelper.copyPhotoToInternal(appContext, uri)
    }

    fun updateProfilePhotoFromGallery(uri: Uri) {
        viewModelScope.launch {
            val saved = PhotoStorageHelper.copyPhotoToInternal(appContext, uri)
            if (saved != null) {
                val current = uiState.value.settings
                repository.saveSettings(current.copy(profilePhotoPath = saved))
                _message.value = "প্রোফাইল ছবি সংরক্ষিত হয়েছে"
            } else {
                _message.value = "ছবি সংরক্ষণ করা যায়নি"
            }
        }
    }

    fun updateProfilePhotoFromCamera(tempFile: File) {
        viewModelScope.launch {
            val saved = PhotoStorageHelper.persistCameraPhoto(appContext, tempFile)
            if (saved != null) {
                val current = uiState.value.settings
                repository.saveSettings(current.copy(profilePhotoPath = saved))
                _message.value = "ক্যামেরার ছবি সংরক্ষিত হয়েছে"
            } else {
                _message.value = "ক্যামেরার ছবি সংরক্ষণ করা যায়নি"
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch {
            val current = uiState.value.settings
            repository.saveSettings(current.copy(profilePhotoPath = null))
            _message.value = "প্রোফাইল ছবি সরিয়ে ডিফল্ট লোগো দেওয়া হয়েছে"
        }
    }

    // --- Customers ---
    fun saveCustomer(customer: CustomerEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveCustomer(customer)
            _message.value = if (customer.isDraft) "কাস্টমার খসড়া সংরক্ষিত হয়েছে" else "কাস্টমার সংরক্ষিত হয়েছে"
            onDone(id)
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _message.value = "কাস্টমার মুছে ফেলা হয়েছে"
        }
    }

    // --- Machine Work ---
    fun saveMachineWork(work: MachineWorkEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveMachineWork(work)
            _message.value = if (work.isDraft) "মেশিনের কাজ খসড়া হিসেবে সংরক্ষিত হয়েছে" else "মেশিনের কাজ সংরক্ষিত হয়েছে"
            onDone(id)
        }
    }

    fun deleteMachineWork(work: MachineWorkEntity) {
        viewModelScope.launch {
            repository.deleteMachineWork(work)
            _message.value = "মেশিনের কাজের রেকর্ড মুছে ফেলা হয়েছে"
        }
    }

    fun recordCustomerPayment(
        workId: Long,
        amount: Double,
        date: String,
        notes: String,
        requestToken: String,
        onResult: (SaveResult<CustomerPaymentEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.recordCustomerPayment(workId, amount, date, notes, requestToken)
            when (res) {
                is SaveResult.Success -> _message.value = "পেমেন্ট জমা হয়েছে (${res.data.receiptNumber})"
                is SaveResult.Error -> _message.value = res.messageBn
            }
            onResult(res)
        }
    }

    fun deleteCustomerPayment(payment: CustomerPaymentEntity) {
        viewModelScope.launch {
            repository.deleteCustomerPayment(payment)
            _message.value = "পেমেন্ট মুছে ফেলা হয়েছে"
        }
    }

    // --- Labor ---
    fun saveLaborer(laborer: LaborerEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveLaborer(laborer)
            _message.value = if (laborer.isDraft) "শ্রমিক খসড়া সংরক্ষিত হয়েছে" else "শ্রমিক সংরক্ষিত হয়েছে"
            onDone(id)
        }
    }

    fun deleteLaborer(laborer: LaborerEntity) {
        viewModelScope.launch {
            repository.deleteLaborer(laborer)
            _message.value = "শ্রমিক মুছে ফেলা হয়েছে"
        }
    }

    fun saveLaborWork(work: LaborWorkEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveLaborWork(work)
            _message.value = if (work.isDraft) "শ্রমিকের কাজ খসড়া হিসেবে সংরক্ষিত হয়েছে" else "শ্রমিকের কাজ সংরক্ষিত হয়েছে"
            onDone(id)
        }
    }

    fun deleteLaborWork(work: LaborWorkEntity) {
        viewModelScope.launch {
            repository.deleteLaborWork(work)
            _message.value = "শ্রমিকের কাজের রেকর্ড মুছে ফেলা হয়েছে"
        }
    }

    fun recordLaborPayment(
        laborerId: Long,
        amount: Double,
        date: String,
        notes: String,
        requestToken: String,
        onResult: (SaveResult<LaborPaymentEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.recordLaborPayment(laborerId, amount, date, notes, requestToken)
            when (res) {
                is SaveResult.Success -> _message.value = "মজুরি পরিশোধ হয়েছে (${res.data.receiptNumber})"
                is SaveResult.Error -> _message.value = res.messageBn
            }
            onResult(res)
        }
    }

    fun deleteLaborPayment(payment: LaborPaymentEntity) {
        viewModelScope.launch {
            repository.deleteLaborPayment(payment)
            _message.value = "মজুরি পেমেন্ট মুছে ফেলা হয়েছে"
        }
    }

    // --- Income & Expense ---
    fun saveTransaction(tx: TransactionEntity, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.saveTransaction(tx)) {
                is SaveResult.Success -> {
                    _message.value = when {
                        tx.isDraft -> "লেনদেন খসড়া সংরক্ষিত হয়েছে"
                        tx.type == "INCOME" -> "আয় সংরক্ষিত হয়েছে"
                        else -> "খরচ সংরক্ষিত হয়েছে"
                    }
                    onDone(true)
                }
                is SaveResult.Error -> {
                    _message.value = res.messageBn
                    onDone(false)
                }
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _message.value = "লেনদেন মুছে ফেলা হয়েছে"
        }
    }

    // --- Settings ---
    fun saveSettings(settings: BusinessSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            _message.value = "সেটিংস সংরক্ষিত হয়েছে (পুরনো বিল অপরিবর্তিত থাকবে)"
        }
    }

    // --- PDF Bills & Receipts ---
    fun createCustomerBillPdf(
        context: Context,
        summary: MachineWorkSummary,
        printDirectly: Boolean,
        onReady: (File) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val file = withContext(Dispatchers.IO) {
                    PdfGenerator.generateCustomerBillPdf(
                        context = context,
                        settings = uiState.value.settings,
                        work = summary.work,
                        payments = summary.payments,
                    )
                }
                onReady(file)
                if (printDirectly) {
                    PdfGenerator.printPdfFile(context, file, "Bill_${summary.work.billNumber}")
                } else {
                    PdfGenerator.sharePdfFile(context, file, "কাস্টমার বিল ${summary.work.billNumber}")
                }
            } catch (e: Exception) {
                _message.value = "PDF তৈরিতে সমস্যা হয়েছে: ${e.message ?: "অজানা ত্রুটি"}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createLaborReceiptPdf(
        context: Context,
        payment: LaborPaymentEntity,
        printDirectly: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val laborSummary = uiState.value.laborerSummaries.find { it.laborer.id == payment.laborerId }
                val file = withContext(Dispatchers.IO) {
                    PdfGenerator.generateLaborReceiptPdf(
                        context = context,
                        settings = uiState.value.settings,
                        payment = payment,
                        totalLaborWages = laborSummary?.totalWages ?: payment.amount,
                        totalLaborPaid = laborSummary?.totalPaid ?: payment.amount,
                    )
                }
                if (printDirectly) {
                    PdfGenerator.printPdfFile(context, file, "Receipt_${payment.receiptNumber}")
                } else {
                    PdfGenerator.sharePdfFile(context, file, "মজুরি রসিদ ${payment.receiptNumber}")
                }
            } catch (e: Exception) {
                _message.value = "রসিদ PDF তৈরিতে সমস্যা হয়েছে: ${e.message ?: "অজানা ত্রুটি"}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Backup & Restore ---
    fun exportBackup(outputStreamProvider: () -> OutputStream?) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val summary: BackupSummary = withContext(Dispatchers.IO) {
                    val stream = outputStreamProvider()
                        ?: throw IllegalStateException("ব্যাকআপ ফাইল খোলা যায়নি")
                    stream.use { repository.exportBackup(it) }
                }
                _message.value = "ব্যাকআপ সফল: কাস্টমার ${AccountingUtils.toBanglaDigits(summary.customersCount.toString())}, কাজ ${AccountingUtils.toBanglaDigits(summary.machineWorksCount.toString())}, ছবি ${AccountingUtils.toBanglaDigits(summary.photosCount.toString())}"
            } catch (e: Exception) {
                _message.value = "ব্যাকআপ ব্যর্থ: ${e.message ?: "ত্রুটি"}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importBackup(inputStreamProvider: () -> InputStream?) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val summary: BackupSummary = withContext(Dispatchers.IO) {
                    val stream = inputStreamProvider()
                        ?: throw IllegalStateException("ফাইল পড়া যায়নি")
                    stream.use { repository.importBackup(it) }
                }
                _message.value = "রিস্টোর সফল: কাস্টমার ${AccountingUtils.toBanglaDigits(summary.customersCount.toString())}, শ্রমিক ${AccountingUtils.toBanglaDigits(summary.laborersCount.toString())}, ছবি ${AccountingUtils.toBanglaDigits(summary.photosCount.toString())}"
            } catch (e: Exception) {
                _message.value = "রিস্টোর ব্যর্থ: ${e.message ?: "ভুল ব্যাকআপ ফাইল"}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    class Factory(
        private val context: Context,
        private val repository: AppRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(context.applicationContext, repository) as T
        }
    }
}
