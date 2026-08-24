package com.example.utils

import java.util.Calendar

object JalaliCalendar {
    fun getCurrentJalaliMonthYear(): String {
        val c = Calendar.getInstance()
        val gYear = c.get(Calendar.YEAR)
        val gMonth = c.get(Calendar.MONTH) + 1
        val gDay = c.get(Calendar.DAY_OF_MONTH)
        
        val j = gregorianToJalali(gYear, gMonth, gDay)
        val persianMonth = getMonthName(j[1])
        return "$persianMonth ${PersianUtils.toPersianDigits(j[0].toString())}"
    }

    private fun getMonthName(month: Int): String {
        return when (month) {
            1 -> "فروردین"; 2 -> "اردیبهشت"; 3 -> "خرداد"
            4 -> "تیر"; 5 -> "مرداد"; 6 -> "شهریور"
            7 -> "مهر"; 8 -> "آبان"; 9 -> "آذر"
            10 -> "دی"; 11 -> "بهمن"; 12 -> "اسفند"
            else -> ""
        }
    }

    private fun gregorianToJalali(gY: Int, gM: Int, gD: Int): IntArray {
        val d4 = intArrayOf(0, 1, 0, 1)
        val gDaysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        val jDaysInMonth = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
        var gy = gY - 1600
        var gm = gM - 1
        var gd = gD - 1
        var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
        for (i in 0 until gm) gDayNo += gDaysInMonth[i]
        if (gm > 1 && ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0))) gDayNo++
        gDayNo += gd
        var jDayNo = gDayNo - 79
        val jNp = jDayNo / 12053
        jDayNo %= 12053
        var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
        jDayNo %= 1461
        if (jDayNo >= 366) {
            jy += (jDayNo - 1) / 365
            jDayNo = (jDayNo - 1) % 365
        }
        var jm = 0
        while (jm < 11 && jDayNo >= jDaysInMonth[jm]) {
            jDayNo -= jDaysInMonth[jm]
            jm++
        }
        return intArrayOf(jy, jm + 1, jDayNo + 1)
    }
}
