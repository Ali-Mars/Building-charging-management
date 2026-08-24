package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BaseChargeFormula(val titlePersian: String, val descriptionPersian: String) {
    FIXED_OCCUPIED_VACANT("مبلغ ثابت (ساکن و خالی)", "مبلغ معین برای واحدهای ساکن و مبلغ معین برای واحدهای خالی"),
    PER_SQUARE_METER("بر اساس متراژ واحد (متری)", "محاسبه شارژ بر اساس ضرب متراژ هر واحد در نرخ پایه هر متر"),
    PER_PERSON("بر اساس تعداد نفرات (نفری)", "محاسبه شارژ بر اساس ضرب تعداد ساکنین هر واحد در نرخ پایه هر نفر"),
    NONE("بدون شارژ پایه (فقط هزینه‌ها)", "شارژ پایه صفر منظور شده و فقط هزینه‌های ثبت‌شده تسهیم می‌گردند")
}

@Entity(tableName = "building_settings")
data class BuildingSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val buildingName: String = "",
    val managerName: String = "",
    val managerCardNumber: String = "",
    val managerIban: String = "",
    val managerBankName: String = "",
    val managerPhone: String = "",
    val baseChargeFormula: BaseChargeFormula = BaseChargeFormula.FIXED_OCCUPIED_VACANT,
    val themeMode: Int = 0, // 0: Auto, 1: Light, 2: Dark
    val occupiedBaseCharge: Long = 500_000L, // 500,000 Toman
    val vacantBaseCharge: Long = 300_000L,   // 300,000 Toman
    val baseChargePerSquareMeter: Long = 5_000L, // 5,000 Toman per m2
    val baseChargePerPerson: Long = 150_000L, // 150,000 Toman per person
    val adminBaseCharge: Long = 0L,         // 0 Toman for Unit 7
    val adminUnitNumber: Int = 7,
    val billingPeriod: String = com.example.utils.JalaliCalendar.getCurrentJalaliMonthYear(),
    val paymentDeadline: String = "۵ ماه بعد",
    val paymentNoticeText: String = "",
    val bankAccountNumber: String = "",
    val bankSmsSender: String = "",
    val appLockEnabled: Boolean = false
)
