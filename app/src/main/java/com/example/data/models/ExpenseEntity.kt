package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Rules for dividing an expense among units:
 * 1. ALL_UNITS_EQUAL: Divide equally among all 10 units.
 * 2. OCCUPIED_ONLY_EQUAL: Divide equally among occupied units only.
 * 3. PER_CAPITA: Divide proportionally by number of people/residents.
 */
enum class ExpenseDivisionRule(val titlePersian: String, val descriptionPersian: String) {
    ALL_UNITS_EQUAL(
        titlePersian = "تقسیم مساوی بین همه واحدها",
        descriptionPersian = "هزینه به طور مساوی بین تمام واحدهای ساختمان (ساکن و خالی) تقسیم می‌شود."
    ),
    OCCUPIED_ONLY_EQUAL(
        titlePersian = "تقسیم مساوی فقط بین واحدهای ساکن",
        descriptionPersian = "واحدهای خالی معاف هستند و هزینه بین واحدهای مسکونی تقسیم می‌شود."
    ),
    PER_CAPITA(
        titlePersian = "تقسیم بر اساس تعداد نفرات (نفری)",
        descriptionPersian = "هزینه به نسبت تعداد نفرات ساکن در هر واحد محاسبه می‌شود."
    ),
    AREA_BASED(
        titlePersian = "تقسیم بر اساس متراژ هر واحد (متری)",
        descriptionPersian = "هزینه بر اساس نسبت مساحت هر واحد به کل متراژ زیربنای ساختمان تقسیم می‌شود."
    ),
    PARKING_BASED(
        titlePersian = "تقسیم بر اساس تعداد پارکینگ",
        descriptionPersian = "هزینه متناسب با تعداد پارکینگ‌های اختصاصی هر واحد تسهیم می‌گردد."
    ),
    CUSTOM_RATIO(
        titlePersian = "تقسیم بر اساس ضریب اختصاصی واحد",
        descriptionPersian = "هزینه بر اساس ضریب تعریف‌شده برای هر واحد (مثلاً ضریب طبقات) تسهیم می‌شود."
    )
}

enum class ExpenseCategory(val titlePersian: String, val defaultIconName: String) {
    WATER("آب مصرفی", "water_drop"),
    ELECTRICITY("برق عمومی و مشاعات", "bolt"),
    GAS("گاز مشترک", "local_fire_department"),
    ELEVATOR("سرویس و نگهداری آسانسور", "elevator"),
    CLEANING("نظافت و سرایداری", "cleaning_services"),
    MAINTENANCE("تعمیرات و تأسیسات", "build"),
    OTHER("سایر هزینه‌های متفرقه", "receipt_long")
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Long, // in Toman
    val divisionRule: ExpenseDivisionRule = ExpenseDivisionRule.ALL_UNITS_EQUAL,
    val isAdminExempt: Boolean = false, // Unit 7 exemption toggle
    val isCoveredByBaseCharge: Boolean = false, // Covered by base charge (no extra charge for units)
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val receiptImagePath: String = "", // Path to local file if uploaded
    val createdAt: Long = System.currentTimeMillis()
)

object DefaultExpensesData {
    fun getDefaultExpenses(): List<ExpenseEntity> = listOf(
        ExpenseEntity(
            title = "قبض برق مشاعات و آسانسور",
            amount = 1_850_000L,
            divisionRule = ExpenseDivisionRule.ALL_UNITS_EQUAL,
            isAdminExempt = false,
            isCoveredByBaseCharge = false,
            category = ExpenseCategory.ELECTRICITY
        ),
        ExpenseEntity(
            title = "قبض آب مصرفی ساختمان",
            amount = 2_400_000L,
            divisionRule = ExpenseDivisionRule.PER_CAPITA,
            isAdminExempt = false,
            isCoveredByBaseCharge = false,
            category = ExpenseCategory.WATER
        ),
        ExpenseEntity(
            title = "قبض گاز مشترک موتورخانه",
            amount = 1_600_000L,
            divisionRule = ExpenseDivisionRule.PER_CAPITA,
            isAdminExempt = false,
            isCoveredByBaseCharge = false,
            category = ExpenseCategory.GAS
        ),
        ExpenseEntity(
            title = "سرویس ماهیانه و بیمه آسانسور",
            amount = 1_200_000L,
            divisionRule = ExpenseDivisionRule.ALL_UNITS_EQUAL,
            isAdminExempt = false,
            isCoveredByBaseCharge = true, // Covered by base charge
            category = ExpenseCategory.ELEVATOR
        ),
        ExpenseEntity(
            title = "نظافت راه‌پله و پارکینگ و زباله",
            amount = 1_500_000L,
            divisionRule = ExpenseDivisionRule.OCCUPIED_ONLY_EQUAL,
            isAdminExempt = false,
            isCoveredByBaseCharge = true, // Covered by base charge
            category = ExpenseCategory.CLEANING
        )
    )
}
