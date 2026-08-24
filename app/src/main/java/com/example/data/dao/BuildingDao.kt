package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.models.ActivityLogEntity
import com.example.data.models.BankSmsEntity
import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.ExpenseEntity
import com.example.data.models.PeriodArchiveEntity
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BuildingDao {

    // --- Units ---
    @Query("SELECT * FROM units ORDER BY unitNumber ASC")
    fun getAllUnits(): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units ORDER BY unitNumber ASC")
    suspend fun getAllUnitsDirect(): List<UnitEntity>

    @Query("SELECT * FROM units WHERE unitNumber = :unitNumber LIMIT 1")
    suspend fun getUnitByNumber(unitNumber: Int): UnitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(unit: UnitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnits(units: List<UnitEntity>)

    @Update
    suspend fun updateUnit(unit: UnitEntity)

    @Update
    suspend fun updateUnits(units: List<UnitEntity>)

    @Query("DELETE FROM units WHERE unitNumber = :unitNumber")
    suspend fun deleteUnitByNumber(unitNumber: Int)

    @Query("UPDATE units SET isPaid = :isPaid WHERE unitNumber = :unitNumber")
    suspend fun setUnitPaidStatus(unitNumber: Int, isPaid: Boolean)

    @Query("UPDATE units SET isPaid = :isPaid")
    suspend fun setAllUnitsPaidStatus(isPaid: Boolean)

    @Query("DELETE FROM units")
    suspend fun clearUnits()

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY id ASC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY id ASC")
    suspend fun getAllExpensesDirect(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    // --- Payments / Transactions ---
    @Query("SELECT * FROM payment_transactions ORDER BY timestamp DESC, id DESC")
    fun getAllPayments(): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT * FROM payment_transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllPaymentsDirect(): List<PaymentTransactionEntity>

    @Query("SELECT * FROM payment_transactions WHERE unitNumber = :unitNumber ORDER BY timestamp DESC")
    fun getPaymentsForUnit(unitNumber: Int): Flow<List<PaymentTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentTransactionEntity>)

    @Update
    suspend fun updatePayment(payment: PaymentTransactionEntity)

    @Delete
    suspend fun deletePayment(payment: PaymentTransactionEntity)

    @Query("DELETE FROM payment_transactions WHERE id = :id")
    suspend fun deletePaymentById(id: Long)

    @Query("DELETE FROM payment_transactions")
    suspend fun clearPayments()

    // --- Settings ---
    @Query("SELECT * FROM building_settings WHERE id = 1 LIMIT 1")
    fun getSettings(): Flow<BuildingSettingsEntity?>

    @Query("SELECT * FROM building_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsDirect(): BuildingSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSettings(settings: BuildingSettingsEntity)

    // --- Period Archives ---
    @Query("SELECT * FROM period_archives ORDER BY archivedAt DESC, id DESC")
    fun getAllPeriodArchives(): Flow<List<PeriodArchiveEntity>>

    @Query("SELECT * FROM period_archives ORDER BY archivedAt DESC, id DESC")
    suspend fun getAllPeriodArchivesDirect(): List<PeriodArchiveEntity>

    @Query("SELECT * FROM period_archives WHERE id = :id LIMIT 1")
    suspend fun getPeriodArchiveById(id: Long): PeriodArchiveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriodArchive(archive: PeriodArchiveEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriodArchives(archives: List<PeriodArchiveEntity>)

    @Delete
    suspend fun deletePeriodArchive(archive: PeriodArchiveEntity)

    @Query("DELETE FROM period_archives WHERE id = :id")
    suspend fun deletePeriodArchiveById(id: Long)

    @Query("DELETE FROM period_archives")
    suspend fun clearPeriodArchives()

    // --- Bank SMS Transactions ---
    @Query("SELECT * FROM bank_sms_transactions ORDER BY timestamp DESC, id DESC")
    fun getAllBankSms(): Flow<List<BankSmsEntity>>

    @Query("SELECT * FROM bank_sms_transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllBankSmsDirect(): List<BankSmsEntity>

    @Query("SELECT smsId FROM bank_sms_transactions WHERE smsId != ''")
    suspend fun getExistingSmsIds(): List<String>

    @Query("SELECT * FROM bank_sms_transactions ORDER BY timestamp DESC LIMIT 1")
    fun getLatestBankSms(): Flow<BankSmsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankSms(sms: BankSmsEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBankSmsList(smsList: List<BankSmsEntity>)

    @Update
    suspend fun updateBankSms(sms: BankSmsEntity)

    @Delete
    suspend fun deleteBankSms(sms: BankSmsEntity)

    @Query("DELETE FROM bank_sms_transactions WHERE id = :id")
    suspend fun deleteBankSmsById(id: Long)

    @Query("DELETE FROM bank_sms_transactions")
    suspend fun clearBankSms()

    // --- Activity Logs & Trash ---
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC, id DESC")
    fun getAllActivityLogs(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC, id DESC")
    suspend fun getAllActivityLogsDirect(): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_logs WHERE isTrashItem = 1 AND isRestored = 0 ORDER BY timestamp DESC")
    fun getTrashItems(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLogs(logs: List<ActivityLogEntity>)

    @Query("UPDATE activity_logs SET isRestored = 1 WHERE id = :id")
    suspend fun markLogRestored(id: Long)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM activity_logs WHERE isTrashItem = 1")
    suspend fun clearTrash()

    @Query("DELETE FROM activity_logs")
    suspend fun clearAllLogs()
}

