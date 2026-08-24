package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatMessage
import com.example.ai.GeminiBuildingAssistant
import com.example.ai.MessageSender
import com.example.data.database.BuildingDatabase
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
import com.example.data.repository.BuildingRepository
import com.example.engine.BuildingFinancialSummary
import com.example.engine.CalculationEngine
import com.example.engine.UnitCalculationResult
import com.example.pdf.BuildingPdfGenerator
import com.example.utils.BackupRestoreManager
import com.example.utils.BankSmsParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class PaymentFilter(val titlePersian: String) {
    ALL("همه واحدها"),
    UNPAID("دریافت‌نشده (بدهکار)"),
    PAID("تسویه‌شده (واریزی)")
}

class BuildingViewModel(application: Application) : AndroidViewModel(application) {

    val repository: BuildingRepository

    val allUnits: StateFlow<List<UnitEntity>>
    val allExpenses: StateFlow<List<ExpenseEntity>>
    val allPayments: StateFlow<List<PaymentTransactionEntity>>
    val settings: StateFlow<BuildingSettingsEntity>
    val allPeriodArchives: StateFlow<List<PeriodArchiveEntity>>
    val allBankSms: StateFlow<List<BankSmsEntity>>
    val latestBankSms: StateFlow<BankSmsEntity?>
    val allActivityLogs: StateFlow<List<ActivityLogEntity>>
    val trashItems: StateFlow<List<ActivityLogEntity>>

    // Navigation & UI States
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab = _selectedTab.asStateFlow()

    private val _paymentFilter = MutableStateFlow(PaymentFilter.ALL)
    val paymentFilter = _paymentFilter.asStateFlow()

    private val _selectedUnitForEdit = MutableStateFlow<UnitEntity?>(null)
    val selectedUnitForEdit = _selectedUnitForEdit.asStateFlow()

    private val _isExpenseSheetOpen = MutableStateFlow(false)
    val isExpenseSheetOpen = _isExpenseSheetOpen.asStateFlow()

    private val _editingExpense = MutableStateFlow<ExpenseEntity?>(null)
    val editingExpense = _editingExpense.asStateFlow()

    private val _isSettingsSheetOpen = MutableStateFlow(false)
    val isSettingsSheetOpen = _isSettingsSheetOpen.asStateFlow()

    // Quick Payment Recording Sheet / Dialog
    private val _isPaymentSheetOpen = MutableStateFlow(false)
    val isPaymentSheetOpen = _isPaymentSheetOpen.asStateFlow()

    private val _targetUnitForPayment = MutableStateFlow<Int?>(null)
    val targetUnitForPayment = _targetUnitForPayment.asStateFlow()

    // Quick Rename Dialog
    private val _isRenameBuildingDialogOpen = MutableStateFlow(false)
    val isRenameBuildingDialogOpen = _isRenameBuildingDialogOpen.asStateFlow()

    // Bank SMS Sheet State
    private val _isBankSmsSheetOpen = MutableStateFlow(false)
    val isBankSmsSheetOpen = _isBankSmsSheetOpen.asStateFlow()

    // Period Archive History Sheet State
    private val _isPeriodHistorySheetOpen = MutableStateFlow(false)
    val isPeriodHistorySheetOpen = _isPeriodHistorySheetOpen.asStateFlow()

    // Activity Log & Trash Sheet State
    private val _isActivityLogSheetOpen = MutableStateFlow(false)
    val isActivityLogSheetOpen = _isActivityLogSheetOpen.asStateFlow()

    // AI Chat State
    private val _aiChatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = MessageSender.ASSISTANT,
                text = "سلام مدیر محترم 👋\nمن دستیار هوشمند مدیریت ساختمان شما هستم. می‌توانید درباره قانون تملک آپارتمان‌ها، متن اخطار و اطلاعیه، نحوه تقسیم عادلانه هزینه‌ها و استعلام تعرفه‌های انرژی از من بپرسید."
            )
        )
    )
    val aiChatMessages = _aiChatMessages.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading = _isAiLoading.asStateFlow()

    private val _lastGeneratedPdfPath = MutableStateFlow<String?>(null)
    val lastGeneratedPdfPath = _lastGeneratedPdfPath.asStateFlow()

    private val _isDataLoaded = MutableStateFlow(false)
    val isDataLoaded = _isDataLoaded.asStateFlow()

    init {
        val database = BuildingDatabase.getInstance(application)
        repository = BuildingRepository(database.buildingDao())

        viewModelScope.launch {
            repository.checkAndSeedInitialData()
            // Wait until the settings are actually loaded from the database
            try {
                repository.settings.first()
            } catch (e: Exception) {
                kotlinx.coroutines.delay(200)
            }
            _isDataLoaded.value = true
        }

        allUnits = repository.allUnits.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DefaultBuildingData.getDefaultUnits()
        )

        allExpenses = repository.allExpenses.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DefaultExpensesData.getDefaultExpenses()
        )

        allPayments = repository.allPayments.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allPeriodArchives = repository.allPeriodArchives.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allBankSms = repository.allBankSms.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        latestBankSms = repository.latestBankSms.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        allActivityLogs = repository.allActivityLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        trashItems = repository.trashItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        settings = repository.settings
            .combine(MutableStateFlow(BuildingSettingsEntity())) { savedSettings, fallback ->
                savedSettings ?: fallback
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = BuildingSettingsEntity()
            )
    }

    // Dynamic Calculated Units Flow
    val calculatedUnits: StateFlow<List<UnitCalculationResult>> = combine(
        allUnits,
        allExpenses,
        settings,
        allPayments
    ) { unitsList, expensesList, currentSettings, paymentsList ->
        CalculationEngine.calculateAllUnits(unitsList, expensesList, currentSettings, paymentsList)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Dynamic Financial Summary Flow
    val summary: StateFlow<BuildingFinancialSummary> = combine(
        calculatedUnits,
        allExpenses
    ) { calculatedList, expensesList ->
        CalculationEngine.calculateSummary(calculatedList, expensesList)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalculationEngine.calculateSummary(emptyList(), emptyList())
    )

    // --- Actions ---

    private fun notifyWidgets() {
        try {
            com.example.widget.BuildingSummaryWidgetProvider.updateAllWidgets(getApplication())
            com.example.widget.UnitsQuickGlanceWidgetProvider.updateAllWidgets(getApplication())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    fun setPaymentFilter(filter: PaymentFilter) {
        _paymentFilter.value = filter
    }

    fun selectUnitForEdit(unit: UnitEntity?) {
        _selectedUnitForEdit.value = unit
    }

    fun openAddExpense() {
        _editingExpense.value = null
        _isExpenseSheetOpen.value = true
    }

    fun openEditExpense(expense: ExpenseEntity) {
        _editingExpense.value = expense
        _isExpenseSheetOpen.value = true
    }

    fun closeExpenseSheet() {
        _isExpenseSheetOpen.value = false
        _editingExpense.value = null
    }

    fun openSettingsSheet() {
        _isSettingsSheetOpen.value = true
    }

    fun closeSettingsSheet() {
        _isSettingsSheetOpen.value = false
    }

    fun openPaymentSheet(unitNumber: Int? = null) {
        _targetUnitForPayment.value = unitNumber
        _isPaymentSheetOpen.value = true
    }

    fun closePaymentSheet() {
        _isPaymentSheetOpen.value = false
        _targetUnitForPayment.value = null
    }

    fun openBankSmsSheet() {
        _isBankSmsSheetOpen.value = true
    }

    fun closeBankSmsSheet() {
        _isBankSmsSheetOpen.value = false
    }

    fun openPeriodHistorySheet() {
        _isPeriodHistorySheetOpen.value = true
    }

    fun closePeriodHistorySheet() {
        _isPeriodHistorySheetOpen.value = false
    }

    fun openActivityLogSheet() {
        _isActivityLogSheetOpen.value = true
    }

    fun closeActivityLogSheet() {
        _isActivityLogSheetOpen.value = false
    }

    fun openRenameBuildingDialog() {
        _isRenameBuildingDialogOpen.value = true
    }

    fun closeRenameBuildingDialog() {
        _isRenameBuildingDialogOpen.value = false
    }

    fun updateBuildingName(newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            val current = settings.value
            repository.updateSettings(current.copy(buildingName = newName.trim()))
            closeRenameBuildingDialog()
            notifyWidgets()
        }
    }

    fun addUnit(unit: UnitEntity) {
        viewModelScope.launch {
            repository.insertUnit(unit)
        }
    }

    fun deleteUnit(unitNumber: Int) {
        viewModelScope.launch {
            repository.deleteUnitByNumber(unitNumber)
        }
    }

    fun updateUnit(unit: UnitEntity) {
        viewModelScope.launch {
            repository.updateUnit(unit)
            _selectedUnitForEdit.value = null
            notifyWidgets()
        }
    }

    fun togglePaidStatus(unitNumber: Int, currentStatus: Boolean) {
        viewModelScope.launch {
            repository.togglePaidStatus(unitNumber, currentStatus)
            notifyWidgets()
        }
    }

    fun markAllUnitsPaid(isPaid: Boolean) {
        viewModelScope.launch {
            repository.setAllPaidStatus(isPaid)
            notifyWidgets()
        }
    }

    fun recordPayment(
        unitNumber: Int,
        amount: Long,
        paymentDate: String,
        trackingCode: String = "",
        payerName: String = "",
        note: String = "",
        paymentMethod: String = "کارت به کارت",
        receiptImagePath: String = ""
    ) {
        viewModelScope.launch {
            val payment = PaymentTransactionEntity(
                unitNumber = unitNumber,
                amount = amount,
                paymentDate = paymentDate,
                trackingCode = trackingCode,
                payerName = payerName,
                note = note,
                paymentMethod = paymentMethod,
                billingPeriod = settings.value.billingPeriod,
                receiptImagePath = receiptImagePath
            )
            repository.recordPayment(payment)
            closePaymentSheet()
            notifyWidgets()
        }
    }

    fun deletePayment(payment: PaymentTransactionEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
            notifyWidgets()
        }
    }

    fun deletePaymentById(id: Long) {
        viewModelScope.launch {
            repository.deletePaymentById(id)
            notifyWidgets()
        }
    }

    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            if (expense.id == 0L) {
                repository.addExpense(expense)
            } else {
                repository.updateExpense(expense)
            }
            closeExpenseSheet()
            notifyWidgets()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            closeExpenseSheet()
            notifyWidgets()
        }
    }

    fun updateSettings(newSettings: BuildingSettingsEntity) {
        viewModelScope.launch {
            repository.updateSettings(newSettings)
            closeSettingsSheet()
            notifyWidgets()
        }
    }

    fun updateThemeMode(mode: Int) {
        viewModelScope.launch {
            val current = settings.value
            repository.updateSettings(current.copy(themeMode = mode))
        }
    }

    // --- Bank SMS Actions ---

    fun syncBankSms(context: Context, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val stg = settings.value
            val targetAccount = stg.bankAccountNumber.ifBlank { "83004" }
            val readList = BankSmsParser.readBankSmsFromInbox(
                context = context,
                targetAccount = targetAccount
            )
            val newCount = repository.syncBankSmsList(readList)
            onComplete(newCount)
        }
    }

    fun addManualSampleBankSms(
        body: String = "بانك ملي ايران\nانتقال:9,921,520+\nحساب:83004\nمانده:173,627,238\n0601-17:39"
    ) {
        viewModelScope.launch {
            val stg = settings.value
            val parsed = BankSmsParser.parseMelliSms(
                smsId = "manual_${System.currentTimeMillis()}",
                sender = stg.bankSmsSender.ifBlank { "+98700717" },
                body = body,
                timestamp = System.currentTimeMillis(),
                targetAccount = stg.bankAccountNumber.ifBlank { "83004" }
            )
            if (parsed != null) {
                repository.insertSingleBankSms(parsed)
            }
        }
    }

    fun classifySmsAsUnitPayment(
        sms: BankSmsEntity,
        unitNumber: Int,
        payerName: String = "",
        note: String = ""
    ) {
        viewModelScope.launch {
            val effectiveAmount = if (sms.amountToman > 0) sms.amountToman else (sms.amountRial / 10L)
            val payment = PaymentTransactionEntity(
                unitNumber = unitNumber,
                amount = effectiveAmount,
                paymentDate = sms.dateStr.ifBlank { "واریز پیامکی" },
                trackingCode = "پیامک بانک ملی (${sms.accountNumber})",
                payerName = payerName.ifBlank { "واحد $unitNumber" },
                note = (if (note.isNotBlank()) "$note - " else "") + "پیامک: ${sms.transactionTypeTitle}",
                paymentMethod = "واریز بانکی / پیامک",
                billingPeriod = settings.value.billingPeriod
            )
            repository.recordPayment(payment)
            repository.updateBankSms(
                sms.copy(
                    status = BankSmsStatus.UNIT_PAYMENT,
                    assignedUnitNumber = unitNumber,
                    note = note
                )
            )
        }
    }

    fun classifySmsAsBuildingExpense(
        sms: BankSmsEntity,
        title: String,
        category: ExpenseCategory = ExpenseCategory.OTHER,
        divisionRule: ExpenseDivisionRule = ExpenseDivisionRule.ALL_UNITS_EQUAL,
        isCoveredByBaseCharge: Boolean = false
    ) {
        viewModelScope.launch {
            val effectiveAmount = if (sms.amountToman > 0) sms.amountToman else (sms.amountRial / 10L)
            val expense = ExpenseEntity(
                title = title.ifBlank { sms.transactionTypeTitle },
                amount = effectiveAmount,
                divisionRule = divisionRule,
                isCoveredByBaseCharge = isCoveredByBaseCharge,
                category = category
            )
            val expId = repository.addExpense(expense)
            repository.updateBankSms(
                sms.copy(
                    status = BankSmsStatus.BUILDING_EXPENSE,
                    assignedExpenseId = expId,
                    note = title
                )
            )
        }
    }

    fun classifySmsAsIgnored(sms: BankSmsEntity, reason: String = "تراکنش شخصی / عدم محاسبه") {
        viewModelScope.launch {
            repository.updateBankSms(
                sms.copy(
                    status = BankSmsStatus.IGNORED,
                    note = reason
                )
            )
        }
    }

    fun resetSmsStatus(sms: BankSmsEntity) {
        viewModelScope.launch {
            repository.updateBankSms(
                sms.copy(
                    status = BankSmsStatus.PENDING,
                    assignedUnitNumber = null,
                    assignedExpenseId = null
                )
            )
        }
    }

    fun deleteBankSms(sms: BankSmsEntity) {
        viewModelScope.launch {
            repository.deleteBankSms(sms)
        }
    }

    fun clearAllBankSms() {
        viewModelScope.launch {
            repository.clearBankSms()
        }
    }

    // --- Monthly Period Archiving ---

    /**
     * Closes current month, archives all calculation results/expenses/payments to history,
     * rolls over debts/credits, resets payment statuses, clears month's active expenses/payments,
     * and sets up the clean new month!
     */
    fun archiveAndStartNewMonth(newPeriodName: String, notes: String = "") {
        viewModelScope.launch {
            val currentCalculated = calculatedUnits.value
            val currentExpenses = allExpenses.value
            val currentPayments = allPayments.value
            val sum = summary.value
            val stg = settings.value

            // Serialize snapshots to JSON
            val unitsJsonArray = JSONArray()
            currentCalculated.forEach { res ->
                val obj = JSONObject().apply {
                    put("unitNumber", res.unit.unitNumber)
                    put("residentName", res.unit.residentName)
                    put("isOccupied", res.unit.isOccupied)
                    put("residentCount", res.unit.residentCount)
                    put("baseCharge", res.baseCharge)
                    put("totalExpensesShare", res.totalExpensesShare)
                    put("previousDebt", res.previousDebt)
                    put("previousCredit", res.previousCredit)
                    put("totalPaidInPeriod", res.totalPaidInPeriod)
                    put("remainingDebt", res.remainingDebt)
                    put("excessCredit", res.excessCredit)
                    put("netPayable", res.netPayable)
                    put("isPaid", res.isPaid)
                }
                unitsJsonArray.put(obj)
            }

            val expensesJsonArray = JSONArray()
            currentExpenses.forEach { exp ->
                val obj = JSONObject().apply {
                    put("id", exp.id)
                    put("title", exp.title)
                    put("amount", exp.amount)
                    put("category", exp.category.name)
                    put("rule", exp.divisionRule.name)
                    put("isCoveredByBaseCharge", exp.isCoveredByBaseCharge)
                }
                expensesJsonArray.put(obj)
            }

            val paymentsJsonArray = JSONArray()
            currentPayments.forEach { p ->
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("unitNumber", p.unitNumber)
                    put("amount", p.amount)
                    put("paymentDate", p.paymentDate)
                    put("trackingCode", p.trackingCode)
                    put("payerName", p.payerName)
                }
                paymentsJsonArray.put(obj)
            }

            val archive = PeriodArchiveEntity(
                periodName = stg.billingPeriod,
                archivedAt = System.currentTimeMillis(),
                totalIncome = sum.totalPaidAmount,
                totalExpenses = sum.totalExpenses,
                collectionRatePercent = sum.collectionRatePercent,
                totalUnitsCount = sum.totalUnitsCount,
                paidUnitsCount = sum.paidUnitsCount,
                unitsJson = unitsJsonArray.toString(),
                expensesJson = expensesJsonArray.toString(),
                paymentsJson = paymentsJsonArray.toString(),
                notes = notes
            )

            // Roll over unit balances for new month
            val rolledUnits = currentCalculated.map { res ->
                res.unit.copy(
                    previousDebt = res.remainingDebt,
                    previousCredit = res.excessCredit,
                    isPaid = false
                )
            }

            repository.archiveCurrentPeriodAndStartNew(
                archive = archive,
                newPeriodName = newPeriodName.trim(),
                updatedUnitsWithRollover = rolledUnits
            )
            notifyWidgets()
        }
    }

    fun deletePeriodArchive(id: Long) {
        viewModelScope.launch {
            repository.deletePeriodArchiveById(id)
            notifyWidgets()
        }
    }

    // --- Activity Logs & Trash Actions ---

    fun restoreItemFromLog(log: ActivityLogEntity, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val success = repository.restoreItemFromLog(log)
            if (success) {
                notifyWidgets()
            }
            onComplete(success)
        }
    }

    fun deleteLogById(id: Long) {
        viewModelScope.launch {
            repository.deleteLogById(id)
        }
    }

    fun clearTrash() {
        viewModelScope.launch {
            repository.clearTrash()
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
        }
    }

    // --- Backup & Restore ---

    fun exportAndShareBackup(context: Context) {
        viewModelScope.launch {
            try {
                val intent = BackupRestoreManager.exportAndShareBackup(context, repository)
                val chooser = Intent.createChooser(intent, "ذخیره یا ارسال فایل پشتیبان")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در خروجی پشتیبان: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = BackupRestoreManager.restoreFromUri(context, uri, repository)
            if (res.isSuccess) {
                notifyWidgets()
                onResult(true, res.getOrDefault("بازیابی با موفقیت انجام شد."))
            } else {
                onResult(false, res.exceptionOrNull()?.localizedMessage ?: "خطا در بازیابی")
            }
        }
    }

    /**
     * Completely resets all balances, expenses, and payments to 0.
     */
    fun resetAllToZero(unitsCount: Int = 10) {
        viewModelScope.launch {
            repository.resetAllToZero(unitsCount)
            notifyWidgets()
        }
    }

    /**
     * Resets everything to the initial default 10-unit template with sample expenses.
     */
    fun resetToDefaults() {
        viewModelScope.launch {
            repository.resetAllToDefaults()
            notifyWidgets()
        }
    }

    fun sendAiPrompt(prompt: String) {
        if (prompt.isBlank() || _isAiLoading.value) return

        val userMsg = ChatMessage(sender = MessageSender.USER, text = prompt)
        _aiChatMessages.value = _aiChatMessages.value + userMsg
        _isAiLoading.value = true

        viewModelScope.launch {
            val sum = summary.value
            val stg = settings.value
            val contextSummary = """
                نام ساختمان: ${stg.buildingName} | دوره: ${stg.billingPeriod}
                تعداد واحدها: ${sum.totalUnitsCount} (ساکن: ${sum.occupiedUnitsCount}، خالی: ${sum.vacantUnitsCount})
                مجموع هزینه‌ها: ${sum.totalExpenses} تومان
                مجموع شارژ قابل دریافت: ${sum.totalBuildingPayable} تومان
                واریز شده: ${sum.totalPaidAmount} تومان (${sum.paidUnitsCount} واحد)
                بدهکار: ${sum.totalUnpaidAmount} تومان (${sum.unpaidUnitsCount} واحد)
                بستانکاری اضافه ماه‌های آتی: ${sum.totalExcessCredit} تومان
            """.trimIndent()

            val result = GeminiBuildingAssistant.askAssistant(prompt, contextSummary)
            val replyText = result.getOrDefault("خطا در دریافت پاسخ، لطفا مجددا تلاش فرمایید.")
            val assistantMsg = ChatMessage(sender = MessageSender.ASSISTANT, text = replyText)
            _aiChatMessages.value = _aiChatMessages.value + assistantMsg
            _isAiLoading.value = false
        }
    }

    fun generateAndSharePdf(context: Context) {
        viewModelScope.launch {
            val currentCalculated = calculatedUnits.value
            val currentExpenses = allExpenses.value
            val currentSettings = settings.value

            val pdfFile = BuildingPdfGenerator.generateMonthlyChargePdf(
                context = context,
                units = currentCalculated,
                expenses = currentExpenses,
                settings = currentSettings
            )
            _lastGeneratedPdfPath.value = pdfFile.absolutePath

            val shareIntent = BuildingPdfGenerator.getShareIntent(context, pdfFile)
            val chooser = Intent.createChooser(shareIntent, "ارسال و اشتراک‌گذاری گزارش شارژ (PDF)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    fun generateAndShareUnitPdf(context: Context, unitRes: UnitCalculationResult) {
        viewModelScope.launch {
            try {
                val currentExpenses = allExpenses.value
                val currentSettings = settings.value

                val pdfFile = BuildingPdfGenerator.generateUnitChargePdf(
                    context = context,
                    unitRes = unitRes,
                    expenses = currentExpenses,
                    settings = currentSettings
                )

                val shareIntent = BuildingPdfGenerator.getShareUnitPdfIntent(
                    context = context,
                    pdfFile = pdfFile,
                    unitNumber = unitRes.unit.unitNumber,
                    residentName = unitRes.unit.residentName
                )
                val chooser = Intent.createChooser(shareIntent, "ارسال صورت‌حساب PDF واحد ${unitRes.unit.unitNumber}")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در ایجاد PDF واحد: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareUnitTextMessage(context: Context, unitRes: UnitCalculationResult) {
        val message = BuildingPdfGenerator.generateUnitChargeTextMessage(unitRes, settings.value)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "ارسال صورت‌حساب واحد ${unitRes.unit.unitNumber}")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun shareBuildingGroupSummaryMessage(context: Context) {
        val message = BuildingPdfGenerator.generateBuildingGroupTextMessage(
            units = calculatedUnits.value,
            expenses = allExpenses.value,
            settings = settings.value
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "ارسال گزارش کلی به گروه ساختمان")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    // Selective Backup & Local Network Sync States
    private val _isSelectiveBackupSheetOpen = MutableStateFlow(false)
    val isSelectiveBackupSheetOpen = _isSelectiveBackupSheetOpen.asStateFlow()

    private val _isLocalNetworkSyncSheetOpen = MutableStateFlow(false)
    val isLocalNetworkSyncSheetOpen = _isLocalNetworkSyncSheetOpen.asStateFlow()

    val allDataBackup: kotlinx.coroutines.flow.Flow<BackupRestoreManager.BackupData> = kotlinx.coroutines.flow.combine(
        settings, allUnits, allExpenses, allPayments, allPeriodArchives, allBankSms, allActivityLogs
    ) { arr: Array<Any> ->
        val set = arr[0] as com.example.data.models.BuildingSettingsEntity
        @Suppress("UNCHECKED_CAST")
        val u = arr[1] as List<com.example.data.models.UnitEntity>
        @Suppress("UNCHECKED_CAST")
        val e = arr[2] as List<com.example.data.models.ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val p = arr[3] as List<com.example.data.models.PaymentTransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val a = arr[4] as List<com.example.data.models.PeriodArchiveEntity>
        @Suppress("UNCHECKED_CAST")
        val s = arr[5] as List<com.example.data.models.BankSmsEntity>
        @Suppress("UNCHECKED_CAST")
        val l = arr[6] as List<com.example.data.models.ActivityLogEntity>

        BackupRestoreManager.BackupData(
            settings = set,
            units = u,
            expenses = e,
            payments = p,
            periodArchives = a,
            bankSms = s,
            activityLogs = l
        )
    }

    fun openSelectiveBackupSheet() { _isSelectiveBackupSheetOpen.value = true }
    fun closeSelectiveBackupSheet() { _isSelectiveBackupSheetOpen.value = false }

    fun openLocalNetworkSyncSheet() { _isLocalNetworkSyncSheetOpen.value = true }
    fun closeLocalNetworkSyncSheet() { _isLocalNetworkSyncSheetOpen.value = false }
}

