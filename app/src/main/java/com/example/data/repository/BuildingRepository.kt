package com.example.data.repository

import com.example.data.dao.BuildingDao
import com.example.data.models.ActivityLogEntity
import com.example.data.models.BankSmsEntity
import com.example.data.models.BankSmsStatus
import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.DefaultBuildingData
import com.example.data.models.DefaultExpensesData
import com.example.data.models.ExpenseCategory
import com.example.data.models.ExpenseDivisionRule
import com.example.data.models.ExpenseEntity
import com.example.data.models.PeriodArchiveEntity
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import com.example.utils.BackupRestoreManager
import com.example.utils.PersianUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class BuildingRepository(private val dao: BuildingDao) {

    val allUnits: Flow<List<UnitEntity>> = dao.getAllUnits()
    val allExpenses: Flow<List<ExpenseEntity>> = dao.getAllExpenses()
    val allPayments: Flow<List<PaymentTransactionEntity>> = dao.getAllPayments()
    val settings: Flow<BuildingSettingsEntity?> = dao.getSettings()
    val allPeriodArchives: Flow<List<PeriodArchiveEntity>> = dao.getAllPeriodArchives()
    val allBankSms: Flow<List<BankSmsEntity>> = dao.getAllBankSms()
    val latestBankSms: Flow<BankSmsEntity?> = dao.getLatestBankSms()
    val allActivityLogs: Flow<List<ActivityLogEntity>> = dao.getAllActivityLogs()
    val trashItems: Flow<List<ActivityLogEntity>> = dao.getTrashItems()

    suspend fun logActivity(
        actionType: String,
        description: String,
        entityType: String,
        entityJsonData: String? = null,
        isTrashItem: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val log = ActivityLogEntity(
            actionType = actionType,
            description = description,
            entityType = entityType,
            entityJsonData = entityJsonData,
            isTrashItem = isTrashItem
        )
        dao.insertActivityLog(log)
    }

    suspend fun checkAndSeedInitialData() = withContext(Dispatchers.IO) {
        val existingSettings = dao.getSettingsDirect()
        if (existingSettings == null) {
            dao.insertOrUpdateSettings(BuildingSettingsEntity())
        }
        val unit1 = dao.getUnitByNumber(1)
        if (unit1 == null) {
            dao.insertUnits(DefaultBuildingData.getDefaultUnits())
            dao.insertExpenses(DefaultExpensesData.getDefaultExpenses())
            logActivity("SEED", "راه‌اندازی اولیه اطلاعات ساختمان و ۱۰ واحد نمادین", "SYSTEM")
        }
    }

    suspend fun insertUnit(unit: UnitEntity) = withContext(Dispatchers.IO) {
        dao.insertUnit(unit)
    }

    suspend fun deleteUnitByNumber(unitNumber: Int) = withContext(Dispatchers.IO) {
        dao.deleteUnitByNumber(unitNumber)
    }

    suspend fun updateUnit(unit: UnitEntity) = withContext(Dispatchers.IO) {
        dao.updateUnit(unit)
        logActivity("UPDATE_UNIT", "بروزرسانی اطلاعات واحد ${unit.unitNumber} (${unit.residentName})", "UNIT")
    }

    suspend fun togglePaidStatus(unitNumber: Int, currentStatus: Boolean) = withContext(Dispatchers.IO) {
        val newStatus = !currentStatus
        dao.setUnitPaidStatus(unitNumber, newStatus)
        val statusText = if (newStatus) "تسویه شد" else "بدهکار شد"
        logActivity("TOGGLE_PAID", "تغییر وضعیت تسویه واحد $unitNumber به $statusText", "UNIT")
    }

    suspend fun setAllPaidStatus(isPaid: Boolean) = withContext(Dispatchers.IO) {
        dao.setAllUnitsPaidStatus(isPaid)
        val statusText = if (isPaid) "تسویه کامل" else "بدهکار"
        logActivity("ALL_PAID", "تغییر وضعیت تمام واحدها به $statusText", "UNIT")
    }

    suspend fun addExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        val id = dao.insertExpense(expense)
        logActivity("ADD_EXPENSE", "افزودن هزینه «${expense.title}» به مبلغ ${PersianUtils.formatToman(expense.amount)}", "EXPENSE")
        id
    }

    suspend fun updateExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        dao.updateExpense(expense)
        logActivity("UPDATE_EXPENSE", "ویرایش هزینه «${expense.title}»", "EXPENSE")
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        // Serialize for trash restore
        val json = JSONObject().apply {
            put("id", expense.id)
            put("title", expense.title)
            put("amount", expense.amount)
            put("divisionRule", expense.divisionRule.name)
            put("isAdminExempt", expense.isAdminExempt)
            put("isCoveredByBaseCharge", expense.isCoveredByBaseCharge)
            put("category", expense.category.name)
            put("createdAt", expense.createdAt)
        }.toString()

        dao.deleteExpense(expense)
        logActivity(
            actionType = "DELETE_EXPENSE",
            description = "حذف هزینه «${expense.title}» به مبلغ ${PersianUtils.formatToman(expense.amount)}",
            entityType = "EXPENSE",
            entityJsonData = json,
            isTrashItem = true
        )
    }

    suspend fun deleteExpenseById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteExpenseById(id)
    }

    suspend fun clearExpenses() = withContext(Dispatchers.IO) {
        dao.clearExpenses()
    }

    // --- Payments ---
    suspend fun recordPayment(payment: PaymentTransactionEntity) = withContext(Dispatchers.IO) {
        val id = dao.insertPayment(payment)
        logActivity("ADD_PAYMENT", "ثبت واریزی مبلغ ${PersianUtils.formatToman(payment.amount)} برای واحد ${payment.unitNumber}", "PAYMENT")
        id
    }

    suspend fun deletePayment(payment: PaymentTransactionEntity) = withContext(Dispatchers.IO) {
        val json = JSONObject().apply {
            put("id", payment.id)
            put("unitNumber", payment.unitNumber)
            put("amount", payment.amount)
            put("paymentDate", payment.paymentDate)
            put("trackingCode", payment.trackingCode)
            put("payerName", payment.payerName)
            put("note", payment.note)
            put("paymentMethod", payment.paymentMethod)
            put("billingPeriod", payment.billingPeriod)
            put("receiptImagePath", payment.receiptImagePath)
            put("timestamp", payment.timestamp)
        }.toString()

        dao.deletePayment(payment)
        logActivity(
            actionType = "DELETE_PAYMENT",
            description = "حذف تراکنش واریزی ${PersianUtils.formatToman(payment.amount)} واحد ${payment.unitNumber}",
            entityType = "PAYMENT",
            entityJsonData = json,
            isTrashItem = true
        )
    }

    suspend fun deletePaymentById(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePaymentById(id)
    }

    suspend fun clearPayments() = withContext(Dispatchers.IO) {
        dao.clearPayments()
    }

    suspend fun updateSettings(settings: BuildingSettingsEntity) = withContext(Dispatchers.IO) {
        dao.insertOrUpdateSettings(settings)
        logActivity("UPDATE_SETTINGS", "بروزرسانی تنظیمات عمومی ساختمان (${settings.buildingName})", "SETTINGS")
    }

    // --- Restore & Trash ---
    suspend fun restoreItemFromLog(log: ActivityLogEntity): Boolean = withContext(Dispatchers.IO) {
        val jsonData = log.entityJsonData ?: return@withContext false
        try {
            val json = JSONObject(jsonData)
            when (log.entityType) {
                "PAYMENT" -> {
                    val payment = PaymentTransactionEntity(
                        id = 0L,
                        unitNumber = json.optInt("unitNumber", 1),
                        amount = json.optLong("amount", 0L),
                        paymentDate = json.optString("paymentDate", ""),
                        trackingCode = json.optString("trackingCode", ""),
                        payerName = json.optString("payerName", ""),
                        note = json.optString("note", ""),
                        paymentMethod = json.optString("paymentMethod", "کارت به کارت"),
                        billingPeriod = json.optString("billingPeriod", ""),
                        receiptImagePath = json.optString("receiptImagePath", ""),
                        timestamp = json.optLong("timestamp", System.currentTimeMillis())
                    )
                    dao.insertPayment(payment)
                    logActivity("RESTORE_PAYMENT", "بازیابی تراکنش واریزی ${PersianUtils.formatToman(payment.amount)} واحد ${payment.unitNumber} از سطل زباله", "PAYMENT")
                }
                "EXPENSE" -> {
                    val ruleStr = json.optString("divisionRule", ExpenseDivisionRule.ALL_UNITS_EQUAL.name)
                    val rule = try { ExpenseDivisionRule.valueOf(ruleStr) } catch (e: Exception) { ExpenseDivisionRule.ALL_UNITS_EQUAL }
                    val catStr = json.optString("category", ExpenseCategory.OTHER.name)
                    val cat = try { ExpenseCategory.valueOf(catStr) } catch (e: Exception) { ExpenseCategory.OTHER }

                    val expense = ExpenseEntity(
                        id = 0L,
                        title = json.optString("title", "هزینه"),
                        amount = json.optLong("amount", 0L),
                        divisionRule = rule,
                        isAdminExempt = json.optBoolean("isAdminExempt", false),
                        isCoveredByBaseCharge = json.optBoolean("isCoveredByBaseCharge", false),
                        category = cat,
                        createdAt = json.optLong("createdAt", System.currentTimeMillis())
                    )
                    dao.insertExpense(expense)
                    logActivity("RESTORE_EXPENSE", "بازیابی هزینه «${expense.title}» از سطل زباله", "EXPENSE")
                }
            }
            dao.markLogRestored(log.id)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun deleteLogById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteLogById(id)
    }

    suspend fun clearTrash() = withContext(Dispatchers.IO) {
        dao.clearTrash()
        logActivity("CLEAR_TRASH", "تخليه سطل زباله سیستم", "TRASH")
    }

    suspend fun clearAllLogs() = withContext(Dispatchers.IO) {
        dao.clearAllLogs()
    }

    // --- Bank SMS Transactions ---
    suspend fun syncBankSmsList(newSmsList: List<BankSmsEntity>): Int = withContext(Dispatchers.IO) {
        val existingIds = dao.getExistingSmsIds().toSet()
        val toInsert = newSmsList.filter { it.smsId.isNotEmpty() && !existingIds.contains(it.smsId) }
        if (toInsert.isNotEmpty()) {
            dao.insertBankSmsList(toInsert)
        }
        toInsert.size
    }

    suspend fun insertSingleBankSms(sms: BankSmsEntity) = withContext(Dispatchers.IO) {
        dao.insertBankSms(sms)
    }

    suspend fun updateBankSms(sms: BankSmsEntity) = withContext(Dispatchers.IO) {
        dao.updateBankSms(sms)
    }

    suspend fun deleteBankSms(sms: BankSmsEntity) = withContext(Dispatchers.IO) {
        dao.deleteBankSms(sms)
    }

    suspend fun deleteBankSmsById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteBankSmsById(id)
    }

    suspend fun clearBankSms() = withContext(Dispatchers.IO) {
        dao.clearBankSms()
    }

    // --- Period Archives ---
    suspend fun archiveCurrentPeriodAndStartNew(
        archive: PeriodArchiveEntity,
        newPeriodName: String,
        updatedUnitsWithRollover: List<UnitEntity>
    ) = withContext(Dispatchers.IO) {
        // 1. Save archive of current month
        dao.insertPeriodArchive(archive)

        // 2. Update units with rolled over debts/credits and reset isPaid
        dao.updateUnits(updatedUnitsWithRollover)

        // 3. Clear current active expenses and payment transactions
        dao.clearExpenses()
        dao.clearPayments()

        // 4. Update billing period name in settings
        val currentSettings = dao.getSettingsDirect() ?: BuildingSettingsEntity()
        dao.insertOrUpdateSettings(currentSettings.copy(billingPeriod = newPeriodName))
    }

    suspend fun deletePeriodArchiveById(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePeriodArchiveById(id)
    }

    suspend fun clearPeriodArchives() = withContext(Dispatchers.IO) {
        dao.clearPeriodArchives()
    }

    // --- Backup & Restore ---
    suspend fun getAllDataForBackup(): BackupRestoreManager.BackupData = withContext(Dispatchers.IO) {
        val settings = dao.getSettingsDirect() ?: BuildingSettingsEntity()
        val units = dao.getAllUnitsDirect()
        val expenses = dao.getAllExpensesDirect()
        val payments = dao.getAllPaymentsDirect()
        val archives = dao.getAllPeriodArchivesDirect()
        val bankSms = dao.getAllBankSmsDirect()
        val logs = dao.getAllActivityLogsDirect()

        BackupRestoreManager.BackupData(
            settings = settings,
            units = units,
            expenses = expenses,
            payments = payments,
            periodArchives = archives,
            bankSms = bankSms,
            activityLogs = logs
        )
    }

    suspend fun restoreAllData(data: BackupRestoreManager.BackupData) = withContext(Dispatchers.IO) {
        dao.clearUnits()
        dao.clearExpenses()
        dao.clearPayments()
        dao.clearPeriodArchives()
        dao.clearBankSms()
        dao.clearAllLogs()

        dao.insertOrUpdateSettings(data.settings)
        if (data.units.isNotEmpty()) dao.insertUnits(data.units)
        if (data.expenses.isNotEmpty()) dao.insertExpenses(data.expenses)
        if (data.payments.isNotEmpty()) dao.insertPayments(data.payments)
        if (data.periodArchives.isNotEmpty()) dao.insertPeriodArchives(data.periodArchives)
        if (data.bankSms.isNotEmpty()) dao.insertBankSmsList(data.bankSms)
        if (data.activityLogs.isNotEmpty()) dao.insertActivityLogs(data.activityLogs)
        logActivity("RESTORE_ALL", "بازیابی کامل اطلاعات پشتیبان انجام شد", "SYSTEM")
    }

    suspend fun restoreSelectedData(
        data: BackupRestoreManager.BackupData,
        options: BackupRestoreManager.BackupOptions,
        replaceMode: Boolean = true
    ) = withContext(Dispatchers.IO) {
        if (options.includeSettings) {
            dao.insertOrUpdateSettings(data.settings)
        }
        if (options.includeUnits && data.units.isNotEmpty()) {
            if (replaceMode) dao.clearUnits()
            dao.insertUnits(data.units)
        }
        if (options.includeExpenses && data.expenses.isNotEmpty()) {
            if (replaceMode) dao.clearExpenses()
            dao.insertExpenses(data.expenses)
        }
        if (options.includePayments && data.payments.isNotEmpty()) {
            if (replaceMode) dao.clearPayments()
            dao.insertPayments(data.payments)
        }
        if (options.includePeriodArchives && data.periodArchives.isNotEmpty()) {
            if (replaceMode) dao.clearPeriodArchives()
            dao.insertPeriodArchives(data.periodArchives)
        }
        if (options.includeBankSms && data.bankSms.isNotEmpty()) {
            if (replaceMode) dao.clearBankSms()
            dao.insertBankSmsList(data.bankSms)
        }
        if (options.includeActivityLogs && data.activityLogs.isNotEmpty()) {
            if (replaceMode) dao.clearAllLogs()
            dao.insertActivityLogs(data.activityLogs)
        }
        logActivity("RESTORE_SELECTED", "بازیابی انتخابی بخش‌های تعیین‌شده انجام شد", "SYSTEM")
    }

    /**
     * Complete wipe / zero-out:
     */
    suspend fun resetAllToZero(unitsCount: Int = 10) = withContext(Dispatchers.IO) {
        dao.clearExpenses()
        dao.clearPayments()
        val cleanUnits = (1..unitsCount).map { unitNum ->
            UnitEntity(
                unitNumber = unitNum,
                residentCount = if (unitNum == 1) 0 else 2,
                isOccupied = unitNum != 1,
                isAdmin = unitNum == 7,
                previousDebt = 0L,
                previousCredit = 0L,
                isPaid = false,
                residentName = "واحد $unitNum",
                phoneNumber = "",
                note = "",
                areaM2 = 100.0,
                parkingCount = 1,
                floorNumber = (unitNum + 1) / 2
            )
        }
        dao.insertUnits(cleanUnits)
    }

    /**
     * Reset to the predefined 10-unit template with sample expenses.
     */
    suspend fun resetAllToDefaults() = withContext(Dispatchers.IO) {
        dao.clearPayments()
        dao.clearUnits()
        dao.insertUnits(DefaultBuildingData.getDefaultUnits())
        dao.clearExpenses()
        dao.insertExpenses(DefaultExpensesData.getDefaultExpenses())
        dao.insertOrUpdateSettings(BuildingSettingsEntity())
    }
}

