package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.models.ActivityLogEntity
import com.example.data.models.BankSmsEntity
import com.example.data.models.BankSmsStatus
import com.example.data.models.BaseChargeFormula
import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.ExpenseCategory
import com.example.data.models.ExpenseDivisionRule
import com.example.data.models.ExpenseEntity
import com.example.data.models.PeriodArchiveEntity
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import com.example.data.repository.BuildingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupRestoreManager {

    private const val BACKUP_SCHEMA_VERSION = 1

    data class BackupOptions(
        val includeSettings: Boolean = true,
        val includeUnits: Boolean = true,
        val includeExpenses: Boolean = true,
        val includePayments: Boolean = true,
        val includePeriodArchives: Boolean = true,
        val includeBankSms: Boolean = true,
        val includeActivityLogs: Boolean = true
    )

    data class BackupData(
        val settings: BuildingSettingsEntity,
        val units: List<UnitEntity>,
        val expenses: List<ExpenseEntity>,
        val payments: List<PaymentTransactionEntity>,
        val periodArchives: List<PeriodArchiveEntity>,
        val bankSms: List<BankSmsEntity>,
        val activityLogs: List<ActivityLogEntity> = emptyList()
    )

    /**
     * Serializes application data to a JSON string filtered by options
     */
    fun createBackupJson(
        data: BackupData,
        options: BackupOptions = BackupOptions()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportDate", System.currentTimeMillis())
        root.put("appName", "BuildingChargeManager")

        // Settings
        if (options.includeSettings) {
            val s = data.settings
            val settingsObj = JSONObject().apply {
                put("id", s.id)
                put("buildingName", s.buildingName)
                put("managerName", s.managerName)
                put("managerCardNumber", s.managerCardNumber)
                put("managerBankName", s.managerBankName)
                put("managerIban", s.managerIban)
                put("managerPhone", s.managerPhone)
                put("adminUnitNumber", s.adminUnitNumber)
                put("billingPeriod", s.billingPeriod)
                put("paymentDeadline", s.paymentDeadline)
                put("paymentNoticeText", s.paymentNoticeText)
                put("themeMode", s.themeMode)
                put("baseChargeFormula", s.baseChargeFormula.name)
                put("occupiedBaseCharge", s.occupiedBaseCharge)
                put("vacantBaseCharge", s.vacantBaseCharge)
                put("baseChargePerSquareMeter", s.baseChargePerSquareMeter)
                put("baseChargePerPerson", s.baseChargePerPerson)
                put("adminBaseCharge", s.adminBaseCharge)
                put("bankAccountNumber", s.bankAccountNumber)
                put("bankSmsSender", s.bankSmsSender)
                put("appLockEnabled", s.appLockEnabled)
            }
            root.put("settings", settingsObj)
        }

        // Units
        if (options.includeUnits) {
            val unitsArray = JSONArray()
            data.units.forEach { u ->
                val uObj = JSONObject().apply {
                    put("unitNumber", u.unitNumber)
                    put("residentCount", u.residentCount)
                    put("isOccupied", u.isOccupied)
                    put("isAdmin", u.isAdmin)
                    put("previousDebt", u.previousDebt)
                    put("previousCredit", u.previousCredit)
                    put("isPaid", u.isPaid)
                    put("residentName", u.residentName)
                    put("phoneNumber", u.phoneNumber)
                    put("note", u.note)
                    put("areaM2", u.areaM2)
                    put("parkingCount", u.parkingCount)
                    put("floorNumber", u.floorNumber)
                    put("customRatio", u.customRatio)
                }
                unitsArray.put(uObj)
            }
            root.put("units", unitsArray)
        }

        // Expenses
        if (options.includeExpenses) {
            val expensesArray = JSONArray()
            data.expenses.forEach { e ->
                val eObj = JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("amount", e.amount)
                    put("divisionRule", e.divisionRule.name)
                    put("isAdminExempt", e.isAdminExempt)
                    put("isCoveredByBaseCharge", e.isCoveredByBaseCharge)
                    put("category", e.category.name)
                    put("createdAt", e.createdAt)
                }
                expensesArray.put(eObj)
            }
            root.put("expenses", expensesArray)
        }

        // Payments
        if (options.includePayments) {
            val paymentsArray = JSONArray()
            data.payments.forEach { p ->
                val pObj = JSONObject().apply {
                    put("id", p.id)
                    put("unitNumber", p.unitNumber)
                    put("amount", p.amount)
                    put("paymentDate", p.paymentDate)
                    put("trackingCode", p.trackingCode)
                    put("payerName", p.payerName)
                    put("note", p.note)
                    put("paymentMethod", p.paymentMethod)
                    put("billingPeriod", p.billingPeriod)
                    put("receiptImagePath", p.receiptImagePath)
                    put("timestamp", p.timestamp)
                }
                paymentsArray.put(pObj)
            }
            root.put("payments", paymentsArray)
        }

        // Period Archives
        if (options.includePeriodArchives) {
            val archivesArray = JSONArray()
            data.periodArchives.forEach { a ->
                val aObj = JSONObject().apply {
                    put("id", a.id)
                    put("periodName", a.periodName)
                    put("archivedAt", a.archivedAt)
                    put("totalIncome", a.totalIncome)
                    put("totalExpenses", a.totalExpenses)
                    put("collectionRatePercent", a.collectionRatePercent)
                    put("totalUnitsCount", a.totalUnitsCount)
                    put("paidUnitsCount", a.paidUnitsCount)
                    put("unitsJson", a.unitsJson)
                    put("expensesJson", a.expensesJson)
                    put("paymentsJson", a.paymentsJson)
                    put("notes", a.notes)
                }
                archivesArray.put(aObj)
            }
            root.put("periodArchives", archivesArray)
        }

        // Bank SMS Transactions
        if (options.includeBankSms) {
            val smsArray = JSONArray()
            data.bankSms.forEach { sms ->
                val smsObj = JSONObject().apply {
                    put("id", sms.id)
                    put("smsId", sms.smsId)
                    put("sender", sms.sender)
                    put("accountNumber", sms.accountNumber)
                    put("amountRial", sms.amountRial)
                    put("amountToman", sms.amountToman)
                    put("isDeposit", sms.isDeposit)
                    put("transactionTypeTitle", sms.transactionTypeTitle)
                    put("balanceRial", sms.balanceRial)
                    put("balanceToman", sms.balanceToman)
                    put("dateStr", sms.dateStr)
                    put("timestamp", sms.timestamp)
                    put("rawBody", sms.rawBody)
                    put("status", sms.status.name)
                    sms.assignedUnitNumber?.let { put("assignedUnitNumber", it) }
                    sms.assignedExpenseId?.let { put("assignedExpenseId", it) }
                    put("note", sms.note)
                }
                smsArray.put(smsObj)
            }
            root.put("bankSms", smsArray)
        }

        // Activity Logs
        if (options.includeActivityLogs) {
            val logsArray = JSONArray()
            data.activityLogs.forEach { log ->
                val logObj = JSONObject().apply {
                    put("id", log.id)
                    put("actionType", log.actionType)
                    put("description", log.description)
                    put("entityType", log.entityType)
                    put("entityJsonData", log.entityJsonData)
                    put("timestamp", log.timestamp)
                    put("isTrashItem", log.isTrashItem)
                    put("isRestored", log.isRestored)
                }
                logsArray.put(logObj)
            }
            root.put("activityLogs", logsArray)
        }

        return root.toString(2)
    }

    /**
     * Parses a JSON backup string back into structured BackupData
     */
    fun parseBackupJson(jsonString: String): BackupData {
        val root = JSONObject(jsonString)

        // Parse settings
        val settingsObj = root.optJSONObject("settings") ?: JSONObject()
        val formulaName = settingsObj.optString("baseChargeFormula", "FIXED_OCCUPIED_VACANT")
        val formula = try {
            BaseChargeFormula.valueOf(formulaName)
        } catch (e: Exception) {
            BaseChargeFormula.FIXED_OCCUPIED_VACANT
        }

        val settings = BuildingSettingsEntity(
            id = settingsObj.optInt("id", 1),
            buildingName = settingsObj.optString("buildingName", "مجتمع مسکونی مهر"),
            managerName = settingsObj.optString("managerName", "مجید مشهدی"),
            managerCardNumber = settingsObj.optString("managerCardNumber", "6362141809884696"),
            managerIban = settingsObj.optString("managerIban", ""),
            managerBankName = settingsObj.optString("managerBankName", "بانک صادرات / آینده"),
            managerPhone = settingsObj.optString("managerPhone", "09120000000"),
            baseChargeFormula = formula,
            themeMode = settingsObj.optInt("themeMode", 0),
            occupiedBaseCharge = settingsObj.optLong("occupiedBaseCharge", 500_000L),
            vacantBaseCharge = settingsObj.optLong("vacantBaseCharge", 300_000L),
            baseChargePerSquareMeter = settingsObj.optLong("baseChargePerSquareMeter", 5_000L),
            baseChargePerPerson = settingsObj.optLong("baseChargePerPerson", 150_000L),
            adminBaseCharge = settingsObj.optLong("adminBaseCharge", 0L),
            adminUnitNumber = settingsObj.optInt("adminUnitNumber", 7),
            billingPeriod = settingsObj.optString("billingPeriod", "مهر ۱۴۰۴"),
            paymentDeadline = settingsObj.optString("paymentDeadline", "۱۰ آبان ۱۴۰۴"),
            paymentNoticeText = settingsObj.optString("paymentNoticeText", "لطفا شارژ را به کارت ۶۳۶۲۱۴۱۸۰۹۸۸۴۶۹۶ به نام مجید مشهدی واریز نمایید."),
            bankAccountNumber = settingsObj.optString("bankAccountNumber", "83004"),
            bankSmsSender = settingsObj.optString("bankSmsSender", "+98700717"),
            appLockEnabled = settingsObj.optBoolean("appLockEnabled", false)
        )

        // Parse units
        val unitsList = mutableListOf<UnitEntity>()
        val unitsArray = root.optJSONArray("units") ?: JSONArray()
        for (i in 0 until unitsArray.length()) {
            val uObj = unitsArray.getJSONObject(i)
            unitsList.add(
                UnitEntity(
                    unitNumber = uObj.optInt("unitNumber", i + 1),
                    residentCount = uObj.optInt("residentCount", 2),
                    isOccupied = uObj.optBoolean("isOccupied", true),
                    isAdmin = uObj.optBoolean("isAdmin", false),
                    previousDebt = uObj.optLong("previousDebt", 0L),
                    previousCredit = uObj.optLong("previousCredit", 0L),
                    isPaid = uObj.optBoolean("isPaid", false),
                    residentName = uObj.optString("residentName", "واحد ${i + 1}"),
                    phoneNumber = uObj.optString("phoneNumber", ""),
                    note = uObj.optString("note", ""),
                    areaM2 = uObj.optDouble("areaM2", 100.0),
                    parkingCount = uObj.optInt("parkingCount", 1),
                    floorNumber = uObj.optInt("floorNumber", 1),
                    customRatio = uObj.optDouble("customRatio", 1.0)
                )
            )
        }

        // Parse expenses
        val expensesList = mutableListOf<ExpenseEntity>()
        val expensesArray = root.optJSONArray("expenses") ?: JSONArray()
        for (i in 0 until expensesArray.length()) {
            val eObj = expensesArray.getJSONObject(i)
            val ruleStr = eObj.optString("divisionRule", ExpenseDivisionRule.ALL_UNITS_EQUAL.name)
            val rule = try {
                ExpenseDivisionRule.valueOf(ruleStr)
            } catch (e: Exception) {
                ExpenseDivisionRule.ALL_UNITS_EQUAL
            }

            val catStr = eObj.optString("category", ExpenseCategory.OTHER.name)
            val cat = try {
                ExpenseCategory.valueOf(catStr)
            } catch (e: Exception) {
                ExpenseCategory.OTHER
            }

            expensesList.add(
                ExpenseEntity(
                    id = eObj.optLong("id", 0L),
                    title = eObj.optString("title", "هزینه"),
                    amount = eObj.optLong("amount", 0L),
                    divisionRule = rule,
                    isAdminExempt = eObj.optBoolean("isAdminExempt", false),
                    isCoveredByBaseCharge = eObj.optBoolean("isCoveredByBaseCharge", false),
                    category = cat,
                    createdAt = eObj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        // Parse payments
        val paymentsList = mutableListOf<PaymentTransactionEntity>()
        val paymentsArray = root.optJSONArray("payments") ?: JSONArray()
        for (i in 0 until paymentsArray.length()) {
            val pObj = paymentsArray.getJSONObject(i)
            paymentsList.add(
                PaymentTransactionEntity(
                    id = pObj.optLong("id", 0L),
                    unitNumber = pObj.optInt("unitNumber", 1),
                    amount = pObj.optLong("amount", 0L),
                    paymentDate = pObj.optString("paymentDate", ""),
                    trackingCode = pObj.optString("trackingCode", ""),
                    payerName = pObj.optString("payerName", ""),
                    note = pObj.optString("note", ""),
                    paymentMethod = pObj.optString("paymentMethod", "کارت به کارت"),
                    billingPeriod = pObj.optString("billingPeriod", settings.billingPeriod),
                    receiptImagePath = pObj.optString("receiptImagePath", ""),
                    timestamp = pObj.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }

        // Parse period archives
        val archivesList = mutableListOf<PeriodArchiveEntity>()
        val archivesArray = root.optJSONArray("periodArchives") ?: JSONArray()
        for (i in 0 until archivesArray.length()) {
            val aObj = archivesArray.getJSONObject(i)
            archivesList.add(
                PeriodArchiveEntity(
                    id = aObj.optLong("id", 0L),
                    periodName = aObj.optString("periodName", "دوره"),
                    archivedAt = aObj.optLong("archivedAt", System.currentTimeMillis()),
                    totalIncome = aObj.optLong("totalIncome", 0L),
                    totalExpenses = aObj.optLong("totalExpenses", 0L),
                    collectionRatePercent = aObj.optInt("collectionRatePercent", 0),
                    totalUnitsCount = aObj.optInt("totalUnitsCount", 10),
                    paidUnitsCount = aObj.optInt("paidUnitsCount", 0),
                    unitsJson = aObj.optString("unitsJson", "[]"),
                    expensesJson = aObj.optString("expensesJson", "[]"),
                    paymentsJson = aObj.optString("paymentsJson", "[]"),
                    notes = aObj.optString("notes", "")
                )
            )
        }

        // Parse bank SMS
        val smsList = mutableListOf<BankSmsEntity>()
        val smsArray = root.optJSONArray("bankSms") ?: JSONArray()
        for (i in 0 until smsArray.length()) {
            val smsObj = smsArray.getJSONObject(i)
            val statusStr = smsObj.optString("status", BankSmsStatus.PENDING.name)
            val status = try {
                BankSmsStatus.valueOf(statusStr)
            } catch (e: Exception) {
                BankSmsStatus.PENDING
            }

            smsList.add(
                BankSmsEntity(
                    id = smsObj.optLong("id", 0L),
                    smsId = smsObj.optString("smsId", ""),
                    sender = smsObj.optString("sender", "+98700717"),
                    accountNumber = smsObj.optString("accountNumber", "83004"),
                    amountRial = smsObj.optLong("amountRial", 0L),
                    amountToman = smsObj.optLong("amountToman", 0L),
                    isDeposit = smsObj.optBoolean("isDeposit", true),
                    transactionTypeTitle = smsObj.optString("transactionTypeTitle", "واریز"),
                    balanceRial = smsObj.optLong("balanceRial", 0L),
                    balanceToman = smsObj.optLong("balanceToman", 0L),
                    dateStr = smsObj.optString("dateStr", ""),
                    timestamp = smsObj.optLong("timestamp", System.currentTimeMillis()),
                    rawBody = smsObj.optString("rawBody", ""),
                    status = status,
                    assignedUnitNumber = if (smsObj.has("assignedUnitNumber")) smsObj.getInt("assignedUnitNumber") else null,
                    assignedExpenseId = if (smsObj.has("assignedExpenseId")) smsObj.getLong("assignedExpenseId") else null,
                    note = smsObj.optString("note", "")
                )
            )
        }

        // Parse activity logs
        val logsList = mutableListOf<ActivityLogEntity>()
        val logsArray = root.optJSONArray("activityLogs") ?: JSONArray()
        for (i in 0 until logsArray.length()) {
            val logObj = logsArray.getJSONObject(i)
            logsList.add(
                ActivityLogEntity(
                    id = logObj.optLong("id", 0L),
                    actionType = logObj.optString("actionType", ""),
                    description = logObj.optString("description", ""),
                    entityType = logObj.optString("entityType", ""),
                    entityJsonData = if (logObj.has("entityJsonData")) logObj.optString("entityJsonData") else null,
                    timestamp = logObj.optLong("timestamp", System.currentTimeMillis()),
                    isTrashItem = logObj.optBoolean("isTrashItem", false),
                    isRestored = logObj.optBoolean("isRestored", false)
                )
            )
        }

        return BackupData(
            settings = settings,
            units = unitsList,
            expenses = expensesList,
            payments = paymentsList,
            periodArchives = archivesList,
            bankSms = smsList,
            activityLogs = logsList
        )
    }

    /**
     * Exports backup file and returns Intent to share or save
     */
    suspend fun exportAndShareBackup(
        context: Context,
        repository: BuildingRepository,
        options: BackupOptions = BackupOptions()
    ): Intent = withContext(Dispatchers.IO) {
        val data = repository.getAllDataForBackup()
        val jsonString = createBackupJson(data, options)

        val dateFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Building_Backup_$dateFmt.zip"

        val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
        val backupJsonFile = File(backupDir, "backup.json")
        FileOutputStream(backupJsonFile).use { it.write(jsonString.toByteArray(Charsets.UTF_8)) }

        val zipFile = File(backupDir, fileName)
        
        // Collect files to zip
        val filesToZip = mutableListOf<File>()
        filesToZip.add(backupJsonFile)
        
        val receiptsDir = File(context.filesDir, "receipts")
        if (receiptsDir.exists()) {
            val receipts = receiptsDir.listFiles()
            if (receipts != null) {
                filesToZip.addAll(receipts)
            }
        }

        com.example.utils.ZipUtils.zipFiles(filesToZip, zipFile)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            zipFile
        )

        Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "پشتیبان اطلاعات شارژ ساختمان ($fileName)")
            putExtra(Intent.EXTRA_TEXT, "فایل پشتیبان اطلاعات، دوره‌ها، تنظیمات و رسیدها")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Peeks into a backup zip or json file to inspect contents before restoring
     */
    suspend fun peekBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<Pair<BackupData, File>> = withContext(Dispatchers.IO) {
        try {
            val tempExtractDir = File(context.cacheDir, "restore_temp_${System.currentTimeMillis()}").apply { 
                deleteRecursively()
                mkdirs() 
            }
            
            context.contentResolver.openInputStream(uri)?.use { stream ->
                com.example.utils.ZipUtils.unzip(stream, tempExtractDir)
            } ?: return@withContext Result.failure(Exception("امکان خواندن فایل وجود ندارد"))

            val backupJsonFile = File(tempExtractDir, "backup.json")
            if (!backupJsonFile.exists()) {
                return@withContext Result.failure(Exception("فایل backup.json در فایل زیپ یافت نشد."))
            }
            
            val jsonString = backupJsonFile.readText(Charsets.UTF_8)
            val backupData = parseBackupJson(jsonString)

            Result.success(Pair(backupData, tempExtractDir))
        } catch (e: Exception) {
            Result.failure(Exception("خطا در بررسی فایل پشتیبان: ${e.localizedMessage}"))
        }
    }

    /**
     * Restores selected parts from a pre-parsed backup
     */
    suspend fun restoreSelectedFromBackup(
        context: Context,
        extractedDir: File,
        backupData: BackupData,
        options: BackupOptions,
        replaceMode: Boolean,
        repository: BuildingRepository
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Move receipts if payments or archives selected
            if (options.includePayments || options.includePeriodArchives) {
                val destReceiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                extractedDir.listFiles()?.forEach { file ->
                    if (file.name != "backup.json" && file.isFile) {
                        val destFile = File(destReceiptsDir, file.name)
                        file.copyTo(destFile, overwrite = true)
                    }
                }
            }

            repository.restoreSelectedData(backupData, options, replaceMode)
            extractedDir.deleteRecursively()

            val summaryList = mutableListOf<String>()
            if (options.includeSettings) summaryList.add("• تنظیمات عمومی و پایه")
            if (options.includeUnits && backupData.units.isNotEmpty()) summaryList.add("• ${backupData.units.size} واحد")
            if (options.includeExpenses && backupData.expenses.isNotEmpty()) summaryList.add("• ${backupData.expenses.size} هزینه")
            if (options.includePayments && backupData.payments.isNotEmpty()) summaryList.add("• ${backupData.payments.size} تراکنش پرداخت")
            if (options.includePeriodArchives && backupData.periodArchives.isNotEmpty()) summaryList.add("• ${backupData.periodArchives.size} دوره آرشیو")
            if (options.includeBankSms && backupData.bankSms.isNotEmpty()) summaryList.add("• ${backupData.bankSms.size} پیامک بانکی")
            if (options.includeActivityLogs && backupData.activityLogs.isNotEmpty()) summaryList.add("• ${backupData.activityLogs.size} مورد لاگ و سطل زباله")

            val summary = "اطلاعات انتخابی با موفقیت بازیابی شدند:\n" + summaryList.joinToString("\n")

            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(Exception("خطا در اعمال بازیابی: ${e.localizedMessage}"))
        }
    }

    /**
     * Restores data from a backup JSON string or Uri
     */
    suspend fun restoreFromUri(
        context: Context,
        uri: Uri,
        repository: BuildingRepository
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val peek = peekBackupFromUri(context, uri).getOrThrow()
            restoreSelectedFromBackup(
                context = context,
                extractedDir = peek.second,
                backupData = peek.first,
                options = BackupOptions(),
                replaceMode = true,
                repository = repository
            )
        } catch (e: Exception) {
            Result.failure(Exception("خطا در بازیابی فایل پشتیبان: ${e.localizedMessage}"))
        }
    }
}
