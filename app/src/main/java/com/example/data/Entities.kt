package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerCode: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val photoPath: String? = null,
    val notes: String = "",
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "machine_works",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [Index("customerId"), Index("workDate")],
)
data class MachineWorkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String = "",
    val customerId: Long? = null,
    val customerNameSnapshot: String = "",
    val customerPhoneSnapshot: String = "",
    val customerCodeSnapshot: String = "",
    val workDate: String = "",
    val landAcres: Double? = null,
    // Rate is snapshotted at creation/edit time so changing default rate never alters old bills
    val ratePerAcreSnapshot: Double? = null,
    val totalCharge: Double = 0.0,
    val initialCashPaid: Double = 0.0,
    val notes: String = "",
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "customer_payments",
    foreignKeys = [
        ForeignKey(
            entity = MachineWorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("workId"),
        Index("customerId"),
        Index(value = ["requestToken"], unique = true),
    ],
)
data class CustomerPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String = "",
    val workId: Long,
    val customerId: Long? = null,
    val paymentDate: String = "",
    val amount: Double = 0.0,
    val notes: String = "",
    val requestToken: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "laborers")
data class LaborerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val laborerCode: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val photoPath: String? = null,
    val notes: String = "",
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "labor_works",
    foreignKeys = [
        ForeignKey(
            entity = LaborerEntity::class,
            parentColumns = ["id"],
            childColumns = ["laborerId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [Index("laborerId"), Index("workDate")],
)
data class LaborWorkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val laborerId: Long? = null,
    val laborerNameSnapshot: String = "",
    val laborerCodeSnapshot: String = "",
    val workDate: String = "",
    val workDescription: String = "",
    val workingDays: Double? = null,
    val dailyWage: Double? = null,
    val totalWage: Double = 0.0,
    val notes: String = "",
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "labor_payments",
    foreignKeys = [
        ForeignKey(
            entity = LaborerEntity::class,
            parentColumns = ["id"],
            childColumns = ["laborerId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("laborerId"),
        Index(value = ["requestToken"], unique = true),
    ],
)
data class LaborPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String = "",
    val laborerId: Long,
    val workId: Long? = null,
    val laborerNameSnapshot: String = "",
    val laborerCodeSnapshot: String = "",
    val paymentDate: String = "",
    val amount: Double = 0.0,
    val remainingWageAfter: Double = 0.0,
    val notes: String = "",
    val requestToken: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "INCOME" or "EXPENSE"
    val amount: Double,
    val category: String = "",
    val description: String = "",
    val transactionDate: String = "",
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "custom_categories",
    indices = [Index(value = ["type", "name"], unique = true)],
)
data class CustomCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "INCOME" or "EXPENSE"
    val name: String,
)

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "হাবিবুল্লাহ ধান মাড়াই মেশিন",
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val defaultRatePerAcre: Double = 0.0,
    val currencySymbol: String = "৳",
    val billFooterNote: String = "আপনার আস্থার প্রতি আমাদের সম্মান।",
    val profilePhotoPath: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)
