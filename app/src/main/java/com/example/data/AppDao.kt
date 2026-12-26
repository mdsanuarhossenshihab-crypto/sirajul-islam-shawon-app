package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Customers
    @Query("SELECT * FROM customers ORDER BY updatedAt DESC, id DESC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomers(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    // Machine Works
    @Query("SELECT * FROM machine_works ORDER BY workDate DESC, id DESC")
    fun observeMachineWorks(): Flow<List<MachineWorkEntity>>

    @Query("SELECT * FROM machine_works")
    suspend fun getAllMachineWorks(): List<MachineWorkEntity>

    @Query("SELECT * FROM machine_works WHERE id = :id LIMIT 1")
    suspend fun getMachineWorkById(id: Long): MachineWorkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachineWork(work: MachineWorkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachineWorks(works: List<MachineWorkEntity>)

    @Update
    suspend fun updateMachineWork(work: MachineWorkEntity)

    @Delete
    suspend fun deleteMachineWork(work: MachineWorkEntity)

    @Query("DELETE FROM machine_works")
    suspend fun clearMachineWorks()

    // Customer Payments
    @Query("SELECT * FROM customer_payments ORDER BY paymentDate DESC, id DESC")
    fun observeCustomerPayments(): Flow<List<CustomerPaymentEntity>>

    @Query("SELECT * FROM customer_payments")
    suspend fun getAllCustomerPayments(): List<CustomerPaymentEntity>

    @Query("SELECT * FROM customer_payments WHERE workId = :workId ORDER BY paymentDate ASC, id ASC")
    suspend fun getPaymentsForWork(workId: Long): List<CustomerPaymentEntity>

    @Query("SELECT COUNT(*) FROM customer_payments WHERE requestToken = :token")
    suspend fun countCustomerPaymentToken(token: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomerPayment(payment: CustomerPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomerPayments(payments: List<CustomerPaymentEntity>)

    @Delete
    suspend fun deleteCustomerPayment(payment: CustomerPaymentEntity)

    @Query("DELETE FROM customer_payments")
    suspend fun clearCustomerPayments()

    // Laborers
    @Query("SELECT * FROM laborers ORDER BY updatedAt DESC, id DESC")
    fun observeLaborers(): Flow<List<LaborerEntity>>

    @Query("SELECT * FROM laborers")
    suspend fun getAllLaborers(): List<LaborerEntity>

    @Query("SELECT * FROM laborers WHERE id = :id LIMIT 1")
    suspend fun getLaborerById(id: Long): LaborerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaborer(laborer: LaborerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaborers(laborers: List<LaborerEntity>)

    @Update
    suspend fun updateLaborer(laborer: LaborerEntity)

    @Delete
    suspend fun deleteLaborer(laborer: LaborerEntity)

    @Query("DELETE FROM laborers")
    suspend fun clearLaborers()

    // Labor Works
    @Query("SELECT * FROM labor_works ORDER BY workDate DESC, id DESC")
    fun observeLaborWorks(): Flow<List<LaborWorkEntity>>

    @Query("SELECT * FROM labor_works")
    suspend fun getAllLaborWorks(): List<LaborWorkEntity>

    @Query("SELECT * FROM labor_works WHERE laborerId = :laborerId")
    suspend fun getLaborWorksForLaborer(laborerId: Long): List<LaborWorkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaborWork(work: LaborWorkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaborWorks(works: List<LaborWorkEntity>)

    @Update
    suspend fun updateLaborWork(work: LaborWorkEntity)

    @Delete
    suspend fun deleteLaborWork(work: LaborWorkEntity)

    @Query("DELETE FROM labor_works")
    suspend fun clearLaborWorks()

    // Labor Payments
    @Query("SELECT * FROM labor_payments ORDER BY paymentDate DESC, id DESC")
    fun observeLaborPayments(): Flow<List<LaborPaymentEntity>>

    @Query("SELECT * FROM labor_payments")
    suspend fun getAllLaborPayments(): List<LaborPaymentEntity>

    @Query("SELECT * FROM labor_payments WHERE laborerId = :laborerId ORDER BY paymentDate ASC, id ASC")
    suspend fun getLaborPaymentsForLaborer(laborerId: Long): List<LaborPaymentEntity>

    @Query("SELECT COUNT(*) FROM labor_payments WHERE requestToken = :token")
    suspend fun countLaborPaymentToken(token: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLaborPayment(payment: LaborPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaborPayments(payments: List<LaborPaymentEntity>)

    @Delete
    suspend fun deleteLaborPayment(payment: LaborPaymentEntity)

    @Query("DELETE FROM labor_payments")
    suspend fun clearLaborPayments()

    // Income / Expense Transactions
    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC, id DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(tx: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(tx: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    // Custom Categories
    @Query("SELECT * FROM custom_categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT * FROM custom_categories")
    suspend fun getAllCategories(): List<CustomCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CustomCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CustomCategoryEntity>)

    @Query("DELETE FROM custom_categories")
    suspend fun clearCategories()

    // Settings
    @Query("SELECT * FROM business_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<BusinessSettingsEntity?>

    @Query("SELECT * FROM business_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): BusinessSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: BusinessSettingsEntity)
}
