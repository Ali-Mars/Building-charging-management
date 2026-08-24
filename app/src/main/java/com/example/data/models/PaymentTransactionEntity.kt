package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.utils.PersianUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "payment_transactions")
data class PaymentTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val unitNumber: Int,
    val amount: Long, // in Toman
    val paymentDate: String = getCurrentPersianDate(), // e.g. 1404/07/15
    val trackingCode: String = "", // شماره پیگیری یا ارجاع بانکی
    val payerName: String = "", // نام واریز کننده
    val note: String = "", // توضیحات بابت (مثلا: واریز شارژ + پیش‌پرداخت ماه بعد)
    val paymentMethod: String = "کارت به کارت", // کارت به کارت، پایا، ساتنا، نقدی
    val billingPeriod: String = "مهر ۱۴۰۴",
    val receiptImagePath: String = "", // Path to local file if uploaded
    val timestamp: Long = System.currentTimeMillis()
)

fun getCurrentPersianDate(): String {
    // Generates current date format or default Shamsi representation
    val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
    return PersianUtils.toPersianDigits(sdf.format(Date()))
}
