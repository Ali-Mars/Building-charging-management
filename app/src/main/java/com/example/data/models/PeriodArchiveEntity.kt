package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "period_archives")
data class PeriodArchiveEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val periodName: String, // e.g. "مرداد ۱۴۰۲"
    val archivedAt: Long = System.currentTimeMillis(),
    val totalIncome: Long = 0L,
    val totalExpenses: Long = 0L,
    val collectionRatePercent: Int = 0,
    val totalUnitsCount: Int = 10,
    val paidUnitsCount: Int = 0,
    val unitsJson: String = "[]",
    val expensesJson: String = "[]",
    val paymentsJson: String = "[]",
    val notes: String = ""
)
