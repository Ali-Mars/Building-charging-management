package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BankSmsStatus(val titlePersian: String) {
    PENDING("در انتظار بررسی"),
    UNIT_PAYMENT("واریزی شارژ واحد"),
    BUILDING_EXPENSE("هزینه ساختمان"),
    IGNORED("شخصی (محاسبه نشود)")
}

@Entity(tableName = "bank_sms_transactions")
data class BankSmsEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val smsId: String = "", // SMS ID from telephony provider
    val sender: String = "+98700717",
    val accountNumber: String = "83004",
    val amountRial: Long = 0L,
    val amountToman: Long = 0L,
    val isDeposit: Boolean = true, // true = deposit (+), false = withdrawal/transfer (-)
    val transactionTypeTitle: String = "واریز",
    val balanceRial: Long = 0L,
    val balanceToman: Long = 0L,
    val dateStr: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val rawBody: String = "",
    val status: BankSmsStatus = BankSmsStatus.PENDING,
    val assignedUnitNumber: Int? = null,
    val assignedExpenseId: Long? = null,
    val note: String = ""
)
