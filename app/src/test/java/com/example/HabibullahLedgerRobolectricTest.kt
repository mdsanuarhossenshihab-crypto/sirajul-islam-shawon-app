package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.BusinessSettingsEntity
import com.example.data.CustomerEntity
import com.example.data.LaborWorkEntity
import com.example.data.LaborerEntity
import com.example.data.MachineWorkEntity
import com.example.data.PhotoStorageHelper
import com.example.data.TransactionEntity
import com.example.domain.PaymentValidationStatus
import com.example.domain.SaveResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HabibullahLedgerRobolectricTest {

    private fun createDiskDb(context: Context, name: String): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
    }

    @Test
    fun appNameMatchesHabibullahBanglaTitle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("হাবিবুল্লাহ ধান মাড়াই", context.getString(R.string.app_name))
    }

    @Test
    fun optionalFieldsAndDraftsPersistAcrossDatabaseRestart() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_restart_db"
        context.deleteDatabase(dbName)

        var db = createDiskDb(context, dbName)
        var repo = AppRepository(context, db)

        // Save customer with all fields blank except draft status
        val blankCustId = repo.saveCustomer(CustomerEntity(isDraft = true))
        assertTrue(blankCustId > 0)

        // Save machine work without customer, date, or cash payment (defaults to 0)
        val workId = repo.saveMachineWork(
            MachineWorkEntity(landAcres = 2.0, ratePerAcreSnapshot = 3000.0, isDraft = true)
        )
        assertTrue(workId > 0)

        // Simulate closing and restarting the app by reopening the disk SQLite database
        db.close()
        db = createDiskDb(context, dbName)
        repo = AppRepository(context, db)

        val customers = repo.customers.first()
        val works = repo.machineWorks.first()
        assertEquals(1, customers.size)
        assertEquals("CUS-0001", customers[0].customerCode)
        assertTrue(customers[0].isDraft)
        assertEquals(1, works.size)
        assertEquals(6000.0, works[0].totalCharge, 0.001)
        assertEquals(0.0, works[0].initialCashPaid, 0.001)
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun oldBillsStayUnchangedWhenDefaultRateChangesAndAccountsStayIsolated() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_isolation_db"
        context.deleteDatabase(dbName)
        val db = createDiskDb(context, dbName)
        val repo = AppRepository(context, db)

        val c1 = repo.saveCustomer(CustomerEntity(name = "রহিম"))
        val c2 = repo.saveCustomer(CustomerEntity(name = "করিম"))

        repo.saveSettings(BusinessSettingsEntity(defaultRatePerAcre = 2500.0))
        val w1 = repo.saveMachineWork(
            MachineWorkEntity(customerId = c1, workDate = "2026-12-20", landAcres = 2.0, ratePerAcreSnapshot = 2500.0, initialCashPaid = 1000.0)
        )
        // Change global default rate later
        repo.saveSettings(BusinessSettingsEntity(defaultRatePerAcre = 4000.0))
        val w2 = repo.saveMachineWork(
            MachineWorkEntity(customerId = c2, workDate = "2026-12-25", landAcres = 1.0, ratePerAcreSnapshot = 4000.0, initialCashPaid = 0.0)
        )

        val works = repo.machineWorks.first()
        val bill1 = works.first { it.id == w1 }
        val bill2 = works.first { it.id == w2 }
        assertEquals(2500.0, bill1.ratePerAcreSnapshot!!, 0.001)
        assertEquals(5000.0, bill1.totalCharge, 0.001)
        assertEquals(4000.0, bill2.totalCharge, 0.001)

        // Duplicate payment prevention + overpayment prevention
        val dupToken = "tok-fixed-123"
        val p1 = repo.recordCustomerPayment(w1, 2000.0, "2026-12-21", "প্রথম কিস্তি", dupToken)
        assertTrue(p1 is SaveResult.Success)
        val pDup = repo.recordCustomerPayment(w1, 2000.0, "2026-12-21", "ভুল ডাবল", dupToken)
        assertEquals(PaymentValidationStatus.DUPLICATE_TOKEN, (pDup as SaveResult.Error).status)

        // Remaining due on bill1 is 5000 - 1000 - 2000 = 2000; try paying 2500 -> blocked!
        val over = repo.recordCustomerPayment(w1, 2500.0, "2026-12-22", "বেশি", "tok-over")
        assertEquals(PaymentValidationStatus.OVERPAYMENT, (over as SaveResult.Error).status)

        // Pay exact remaining 2000 -> succeeds!
        val pExact = repo.recordCustomerPayment(w1, 2000.0, "2026-12-22", "চূড়ান্ত", "tok-exact")
        assertTrue(pExact is SaveResult.Success)

        // Verify customer 2's payments are strictly zero and unaffected
        val c2Payments = repo.customerPayments.first().filter { it.customerId == c2 }
        assertTrue(c2Payments.isEmpty())

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun laborAccountsPaymentsAndBackupRestoreIncludingPhotosWork() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_backup_db"
        context.deleteDatabase(dbName)
        val db = createDiskDb(context, dbName)
        val repo = AppRepository(context, db)

        // Create a dummy local photo inside filesDir/photos
        val photoFile = File(PhotoStorageHelper.getPhotosDir(context), "sample_worker.jpg")
        photoFile.writeBytes(byteArrayOf(1, 2, 3, 4, 5))

        val l1 = repo.saveLaborer(LaborerEntity(name = "জাহিদ", photoPath = "sample_worker.jpg"))
        val l2 = repo.saveLaborer(LaborerEntity(name = "সোহেল"))
        repo.saveLaborWork(LaborWorkEntity(laborerId = l1, workDate = "2026-12-25", workingDays = 3.0, dailyWage = 500.0))
        repo.saveLaborWork(LaborWorkEntity(laborerId = l2, workDate = "2026-12-25", workingDays = 2.0, dailyWage = 500.0))

        val lp = repo.recordLaborPayment(l1, 700.0, "2026-12-25", "অগ্রিম", "lab-tok-1")
        assertTrue(lp is SaveResult.Success)
        assertEquals(800.0, (lp as SaveResult.Success).data.remainingWageAfter, 0.001)

        // Overpaying l1 (remaining 800) must fail
        val lpOver = repo.recordLaborPayment(l1, 900.0, "2026-12-25", "বেশি", "lab-tok-2")
        assertEquals(PaymentValidationStatus.OVERPAYMENT, (lpOver as SaveResult.Error).status)

        // Save transaction with only required amount
        val txRes = repo.saveTransaction(TransactionEntity(type = "EXPENSE", amount = 350.0))
        assertTrue(txRes is SaveResult.Success)

        // Export ZIP backup
        val zipOut = ByteArrayOutputStream()
        val exportSummary = repo.exportBackup(zipOut)
        assertEquals(2, exportSummary.laborersCount)
        assertEquals(1, exportSummary.photosCount)
        assertEquals(1, exportSummary.transactionsCount)

        // Wipe photo and database to simulate fresh restore
        photoFile.delete()
        val db2Name = "test_restore_target_db"
        context.deleteDatabase(db2Name)
        val db2 = createDiskDb(context, db2Name)
        val repo2 = AppRepository(context, db2)

        val importSummary = repo2.importBackup(ByteArrayInputStream(zipOut.toByteArray()))
        assertEquals(2, importSummary.laborersCount)
        assertEquals(1, importSummary.photosCount)
        assertEquals(1, repo2.transactions.first().size)
        assertEquals(700.0, repo2.laborPayments.first().first().amount, 0.001)
        assertTrue(photoFile.exists())

        db.close()
        db2.close()
        photoFile.delete()
        context.deleteDatabase(dbName)
        context.deleteDatabase(db2Name)
    }

    @Test
    fun profilePhotoPersistsAcrossRestartBackupAndRemoval() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_profile_photo_db"
        context.deleteDatabase(dbName)

        val profileFile = File(PhotoStorageHelper.getPhotosDir(context), "profile_brand.jpg")
        profileFile.writeBytes(byteArrayOf(9, 8, 7, 6))

        var db = createDiskDb(context, dbName)
        var repo = AppRepository(context, db)
        repo.saveSettings(
            BusinessSettingsEntity(
                businessName = "হাবিবুল্লাহ ধান মাড়াই মেশিন",
                profilePhotoPath = "profile_brand.jpg",
            )
        )

        // Simulate app restart
        db.close()
        db = createDiskDb(context, dbName)
        repo = AppRepository(context, db)
        assertEquals("profile_brand.jpg", repo.settings.first().profilePhotoPath)

        // Export ZIP backup and verify profile photo file is included
        val zipOut = ByteArrayOutputStream()
        val exportSummary = repo.exportBackup(zipOut)
        assertEquals(1, exportSummary.photosCount)

        // Delete local file and restore into fresh DB
        profileFile.delete()
        val db2Name = "test_profile_restore_db"
        context.deleteDatabase(db2Name)
        val db2 = createDiskDb(context, db2Name)
        val repo2 = AppRepository(context, db2)
        val restoreSummary = repo2.importBackup(ByteArrayInputStream(zipOut.toByteArray()))
        assertEquals(1, restoreSummary.photosCount)
        assertEquals("profile_brand.jpg", repo2.settings.first().profilePhotoPath)
        assertTrue(profileFile.exists())

        // Remove profile photo anytime
        repo2.saveSettings(repo2.settings.first().copy(profilePhotoPath = null))
        assertEquals(null, repo2.settings.first().profilePhotoPath)

        db.close()
        db2.close()
        profileFile.delete()
        context.deleteDatabase(dbName)
        context.deleteDatabase(db2Name)
    }
}
