package com.example.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object PersianUtils {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(text: String): String {
        val sb = StringBuilder()
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Number): String {
        return toPersianDigits(number.toString())
    }

    fun formatToman(amount: Long, includeUnit: Boolean = true): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
        }
        val df = DecimalFormat("#,###", symbols)
        val formatted = df.format(amount)
        val persianFormatted = toPersianDigits(formatted)
        return if (includeUnit) "$persianFormatted تومان" else persianFormatted
    }

    fun formatAmountWithCommas(amount: Long): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
        }
        val df = DecimalFormat("#,###", symbols)
        return toPersianDigits(df.format(amount))
    }

    fun formatPersianDate(timestamp: Long): String {
        try {
            val sdf = java.text.SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.getDefault())
            val dateStr = sdf.format(java.util.Date(timestamp))
            return toPersianDigits(dateStr)
        } catch (e: Exception) {
            return toPersianDigits(timestamp.toString())
        }
    }

    fun formatCardNumber(cardNumber: String, useDashes: Boolean = false): String {
        val clean = cardNumber.replace(" ", "").replace("-", "")
        if (clean.length != 16) return toPersianDigits(cardNumber.replace("-", " "))
        return if (useDashes) {
            val formatted = "${clean.substring(0, 4)}-${clean.substring(4, 8)}-${clean.substring(8, 12)}-${clean.substring(12, 16)}"
            toPersianDigits(formatted)
        } else {
            toPersianDigits(clean)
        }
    }

    fun getPersianRuleName(ruleName: String): String {
        return when (ruleName) {
            "ALL_UNITS_EQUAL" -> "مساوی همه واحدها"
            "OCCUPIED_ONLY_EQUAL" -> "مساوی واحدهای ساکن"
            "PER_CAPITA" -> "بر اساس تعداد نفرات"
            else -> ruleName
        }
    }
}
