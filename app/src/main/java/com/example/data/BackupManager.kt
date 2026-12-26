package com.example.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val customersCount: Int,
    val machineWorksCount: Int,
    val customerPaymentsCount: Int,
    val laborersCount: Int,
    val laborWorksCount: Int,
    val laborPaymentsCount: Int,
    val transactionsCount: Int,
    val photosCount: Int,
)

class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val dao: AppDao,
) {
    companion object {
        private const val DATA_FILE = "backup_data.json"
        private const val PHOTOS_PREFIX = "photos/"
        private const val BACKUP_VERSION = 1
    }

    suspend fun exportBackup(outputStream: OutputStream): BackupSummary =
        withContext(Dispatchers.IO) {
            val customers = dao.getAllCustomers()
            val machineWorks = dao.getAllMachineWorks()
            val customerPayments = dao.getAllCustomerPayments()
            val laborers = dao.getAllLaborers()
            val laborWorks = dao.getAllLaborWorks()
            val laborPayments = dao.getAllLaborPayments()
            val transactions = dao.getAllTransactions()
            val categories = dao.getAllCategories()
            val settings = dao.getSettings() ?: BusinessSettingsEntity()

            val root = JSONObject().apply {
                put("backupVersion", BACKUP_VERSION)
                put("exportedAt", System.currentTimeMillis())
                put("customers", JSONArray().apply {
                    customers.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("customerCode", c.customerCode)
                            put("name", c.name)
                            put("phone", c.phone)
                            put("address", c.address)
                            put("photoPath", c.photoPath ?: JSONObject.NULL)
                            put("notes", c.notes)
                            put("isDraft", c.isDraft)
                            put("createdAt", c.createdAt)
                            put("updatedAt", c.updatedAt)
                        })
                    }
                })
                put("machineWorks", JSONArray().apply {
                    machineWorks.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("billNumber", w.billNumber)
                            put("customerId", w.customerId ?: JSONObject.NULL)
                            put("customerNameSnapshot", w.customerNameSnapshot)
                            put("customerPhoneSnapshot", w.customerPhoneSnapshot)
                            put("customerCodeSnapshot", w.customerCodeSnapshot)
                            put("workDate", w.workDate)
                            put("landAcres", w.landAcres ?: JSONObject.NULL)
                            put("ratePerAcreSnapshot", w.ratePerAcreSnapshot ?: JSONObject.NULL)
                            put("totalCharge", w.totalCharge)
                            put("initialCashPaid", w.initialCashPaid)
                            put("notes", w.notes)
                            put("isDraft", w.isDraft)
                            put("createdAt", w.createdAt)
                            put("updatedAt", w.updatedAt)
                        })
                    }
                })
                put("customerPayments", JSONArray().apply {
                    customerPayments.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("receiptNumber", p.receiptNumber)
                            put("workId", p.workId)
                            put("customerId", p.customerId ?: JSONObject.NULL)
                            put("paymentDate", p.paymentDate)
                            put("amount", p.amount)
                            put("notes", p.notes)
                            put("requestToken", p.requestToken)
                            put("createdAt", p.createdAt)
                        })
                    }
                })
                put("laborers", JSONArray().apply {
                    laborers.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("laborerCode", l.laborerCode)
                            put("name", l.name)
                            put("phone", l.phone)
                            put("address", l.address)
                            put("photoPath", l.photoPath ?: JSONObject.NULL)
                            put("notes", l.notes)
                            put("isDraft", l.isDraft)
                            put("createdAt", l.createdAt)
                            put("updatedAt", l.updatedAt)
                        })
                    }
                })
                put("laborWorks", JSONArray().apply {
                    laborWorks.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("laborerId", w.laborerId ?: JSONObject.NULL)
                            put("laborerNameSnapshot", w.laborerNameSnapshot)
                            put("laborerCodeSnapshot", w.laborerCodeSnapshot)
                            put("workDate", w.workDate)
                            put("workDescription", w.workDescription)
                            put("workingDays", w.workingDays ?: JSONObject.NULL)
                            put("dailyWage", w.dailyWage ?: JSONObject.NULL)
                            put("totalWage", w.totalWage)
                            put("notes", w.notes)
                            put("isDraft", w.isDraft)
                            put("createdAt", w.createdAt)
                            put("updatedAt", w.updatedAt)
                        })
                    }
                })
                put("laborPayments", JSONArray().apply {
                    laborPayments.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("receiptNumber", p.receiptNumber)
                            put("laborerId", p.laborerId)
                            put("workId", p.workId ?: JSONObject.NULL)
                            put("laborerNameSnapshot", p.laborerNameSnapshot)
                            put("laborerCodeSnapshot", p.laborerCodeSnapshot)
                            put("paymentDate", p.paymentDate)
                            put("amount", p.amount)
                            put("remainingWageAfter", p.remainingWageAfter)
                            put("notes", p.notes)
                            put("requestToken", p.requestToken)
                            put("createdAt", p.createdAt)
                        })
                    }
                })
                put("transactions", JSONArray().apply {
                    transactions.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("type", t.type)
                            put("amount", t.amount)
                            put("category", t.category)
                            put("description", t.description)
                            put("transactionDate", t.transactionDate)
                            put("isDraft", t.isDraft)
                            put("createdAt", t.createdAt)
                        })
                    }
                })
                put("categories", JSONArray().apply {
                    categories.forEach { cat ->
                        put(JSONObject().apply {
                            put("id", cat.id)
                            put("type", cat.type)
                            put("name", cat.name)
                        })
                    }
                })
                put("settings", JSONObject().apply {
                    put("businessName", settings.businessName)
                    put("ownerName", settings.ownerName)
                    put("phone", settings.phone)
                    put("address", settings.address)
                    put("defaultRatePerAcre", settings.defaultRatePerAcre)
                    put("currencySymbol", settings.currencySymbol)
                    put("billFooterNote", settings.billFooterNote)
                    put("profilePhotoPath", settings.profilePhotoPath ?: JSONObject.NULL)
                    put("updatedAt", settings.updatedAt)
                })
            }

            val referencedPhotos = (
                customers.mapNotNull { it.photoPath } +
                    laborers.mapNotNull { it.photoPath } +
                    listOfNotNull(settings.profilePhotoPath)
                ).toSet()
            var photosCount = 0

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                zip.putNextEntry(ZipEntry(DATA_FILE))
                zip.write(root.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                for (photoName in referencedPhotos) {
                    val file = PhotoStorageHelper.resolvePhotoFile(context, photoName)
                    if (file != null && file.exists()) {
                        val safeName = File(photoName).name
                        zip.putNextEntry(ZipEntry(PHOTOS_PREFIX + safeName))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        photosCount++
                    }
                }
                zip.finish()
            }

            BackupSummary(
                customersCount = customers.size,
                machineWorksCount = machineWorks.size,
                customerPaymentsCount = customerPayments.size,
                laborersCount = laborers.size,
                laborWorksCount = laborWorks.size,
                laborPaymentsCount = laborPayments.size,
                transactionsCount = transactions.size,
                photosCount = photosCount,
            )
        }

    suspend fun importBackup(inputStream: InputStream): BackupSummary =
        withContext(Dispatchers.IO) {
            val tempPhotos = mutableMapOf<String, ByteArray>()
            var jsonString: String? = null

            ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name
                        // Guard against zip-slip paths
                        when {
                            name == DATA_FILE -> {
                                jsonString = zip.readBytes().toString(Charsets.UTF_8)
                            }
                            name.startsWith(PHOTOS_PREFIX) -> {
                                val safeName = File(name.removePrefix(PHOTOS_PREFIX)).name
                                if (safeName.isNotBlank() && !safeName.contains("..")) {
                                    tempPhotos[safeName] = zip.readBytes()
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val raw = jsonString ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে ডেটা পাওয়া যায়নি")
            val root = JSONObject(raw)

            val customers = parseCustomers(root.optJSONArray("customers"))
            val machineWorks = parseMachineWorks(root.optJSONArray("machineWorks"))
            val customerPayments = parseCustomerPayments(root.optJSONArray("customerPayments"))
            val laborers = parseLaborers(root.optJSONArray("laborers"))
            val laborWorks = parseLaborWorks(root.optJSONArray("laborWorks"))
            val laborPayments = parseLaborPayments(root.optJSONArray("laborPayments"))
            val transactions = parseTransactions(root.optJSONArray("transactions"))
            val categories = parseCategories(root.optJSONArray("categories"))
            val settings = parseSettings(root.optJSONObject("settings"))

            // Restore photos first to internal storage
            val photosDir = PhotoStorageHelper.getPhotosDir(context)
            tempPhotos.forEach { (safeName, bytes) ->
                File(photosDir, safeName).writeBytes(bytes)
            }

            // Replace database atomically in a single transaction so partial corruption never occurs
            db.withTransaction {
                dao.clearCustomerPayments()
                dao.clearMachineWorks()
                dao.clearCustomers()
                dao.clearLaborPayments()
                dao.clearLaborWorks()
                dao.clearLaborers()
                dao.clearTransactions()
                dao.clearCategories()

                if (customers.isNotEmpty()) dao.insertCustomers(customers)
                if (machineWorks.isNotEmpty()) dao.insertMachineWorks(machineWorks)
                if (customerPayments.isNotEmpty()) dao.insertCustomerPayments(customerPayments)
                if (laborers.isNotEmpty()) dao.insertLaborers(laborers)
                if (laborWorks.isNotEmpty()) dao.insertLaborWorks(laborWorks)
                if (laborPayments.isNotEmpty()) dao.insertLaborPayments(laborPayments)
                if (transactions.isNotEmpty()) dao.insertTransactions(transactions)
                if (categories.isNotEmpty()) dao.insertCategories(categories)
                dao.saveSettings(settings)
            }

            BackupSummary(
                customersCount = customers.size,
                machineWorksCount = machineWorks.size,
                customerPaymentsCount = customerPayments.size,
                laborersCount = laborers.size,
                laborWorksCount = laborWorks.size,
                laborPaymentsCount = laborPayments.size,
                transactionsCount = transactions.size,
                photosCount = tempPhotos.size,
            )
        }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeUnless { it.isNaN() }

    private fun parseCustomers(arr: JSONArray?): List<CustomerEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CustomerEntity(
                id = o.optLong("id"),
                customerCode = o.optString("customerCode"),
                name = o.optString("name"),
                phone = o.optString("phone"),
                address = o.optString("address"),
                photoPath = o.optNullableString("photoPath"),
                notes = o.optString("notes"),
                isDraft = o.optBoolean("isDraft"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseMachineWorks(arr: JSONArray?): List<MachineWorkEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            MachineWorkEntity(
                id = o.optLong("id"),
                billNumber = o.optString("billNumber"),
                customerId = o.optNullableLong("customerId"),
                customerNameSnapshot = o.optString("customerNameSnapshot"),
                customerPhoneSnapshot = o.optString("customerPhoneSnapshot"),
                customerCodeSnapshot = o.optString("customerCodeSnapshot"),
                workDate = o.optString("workDate"),
                landAcres = o.optNullableDouble("landAcres"),
                ratePerAcreSnapshot = o.optNullableDouble("ratePerAcreSnapshot"),
                totalCharge = o.optDouble("totalCharge", 0.0),
                initialCashPaid = o.optDouble("initialCashPaid", 0.0),
                notes = o.optString("notes"),
                isDraft = o.optBoolean("isDraft"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseCustomerPayments(arr: JSONArray?): List<CustomerPaymentEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CustomerPaymentEntity(
                id = o.optLong("id"),
                receiptNumber = o.optString("receiptNumber"),
                workId = o.optLong("workId"),
                customerId = o.optNullableLong("customerId"),
                paymentDate = o.optString("paymentDate"),
                amount = o.optDouble("amount", 0.0),
                notes = o.optString("notes"),
                requestToken = o.optString("requestToken"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseLaborers(arr: JSONArray?): List<LaborerEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            LaborerEntity(
                id = o.optLong("id"),
                laborerCode = o.optString("laborerCode"),
                name = o.optString("name"),
                phone = o.optString("phone"),
                address = o.optString("address"),
                photoPath = o.optNullableString("photoPath"),
                notes = o.optString("notes"),
                isDraft = o.optBoolean("isDraft"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseLaborWorks(arr: JSONArray?): List<LaborWorkEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            LaborWorkEntity(
                id = o.optLong("id"),
                laborerId = o.optNullableLong("laborerId"),
                laborerNameSnapshot = o.optString("laborerNameSnapshot"),
                laborerCodeSnapshot = o.optString("laborerCodeSnapshot"),
                workDate = o.optString("workDate"),
                workDescription = o.optString("workDescription"),
                workingDays = o.optNullableDouble("workingDays"),
                dailyWage = o.optNullableDouble("dailyWage"),
                totalWage = o.optDouble("totalWage", 0.0),
                notes = o.optString("notes"),
                isDraft = o.optBoolean("isDraft"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseLaborPayments(arr: JSONArray?): List<LaborPaymentEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            LaborPaymentEntity(
                id = o.optLong("id"),
                receiptNumber = o.optString("receiptNumber"),
                laborerId = o.optLong("laborerId"),
                workId = o.optNullableLong("workId"),
                laborerNameSnapshot = o.optString("laborerNameSnapshot"),
                laborerCodeSnapshot = o.optString("laborerCodeSnapshot"),
                paymentDate = o.optString("paymentDate"),
                amount = o.optDouble("amount", 0.0),
                remainingWageAfter = o.optDouble("remainingWageAfter", 0.0),
                notes = o.optString("notes"),
                requestToken = o.optString("requestToken"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseTransactions(arr: JSONArray?): List<TransactionEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            TransactionEntity(
                id = o.optLong("id"),
                type = o.optString("type", "EXPENSE"),
                amount = o.optDouble("amount", 0.0),
                category = o.optString("category"),
                description = o.optString("description"),
                transactionDate = o.optString("transactionDate"),
                isDraft = o.optBoolean("isDraft"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
    }

    private fun parseCategories(arr: JSONArray?): List<CustomCategoryEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CustomCategoryEntity(
                id = o.optLong("id"),
                type = o.optString("type", "EXPENSE"),
                name = o.optString("name"),
            )
        }
    }

    private fun parseSettings(o: JSONObject?): BusinessSettingsEntity {
        if (o == null) return BusinessSettingsEntity()
        return BusinessSettingsEntity(
            id = 1,
            businessName = o.optString("businessName", "হাবিবুল্লাহ ধান মাড়াই মেশিন"),
            ownerName = o.optString("ownerName"),
            phone = o.optString("phone"),
            address = o.optString("address"),
            defaultRatePerAcre = o.optDouble("defaultRatePerAcre", 0.0),
            currencySymbol = o.optString("currencySymbol", "৳"),
            billFooterNote = o.optString("billFooterNote"),
            profilePhotoPath = o.optNullableString("profilePhotoPath"),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
        )
    }
}
