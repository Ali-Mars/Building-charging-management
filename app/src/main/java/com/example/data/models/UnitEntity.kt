package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents one of the 10 building units.
 */
@Entity(tableName = "units")
data class UnitEntity(
    @PrimaryKey val unitNumber: Int,
    val residentCount: Int = 1,
    val isOccupied: Boolean = true,
    val isAdmin: Boolean = false,
    val previousDebt: Long = 0L,
    val previousCredit: Long = 0L,
    val isPaid: Boolean = false,
    val residentName: String = "واحد $unitNumber",
    val phoneNumber: String = "",
    val note: String = "",
    val areaM2: Double = 100.0, // متراژ به متر مربع
    val parkingCount: Int = 1, // تعداد پارکینگ
    val floorNumber: Int = 1, // شماره طبقه
    val customRatio: Double = 1.0 // ضریب تسهیم دلخواه
)

/**
 * Predefined default unit data as strictly requested:
 * Unit 1: 0 people (Vacant), Previous Debt: 300,000, Previous Credit: 0
 * Unit 2: 1 person
 * Unit 3: 2 people
 * Unit 4: 4 people
 * Unit 5: 4 people
 * Unit 6: 2 people
 * Unit 7 (Admin): 5 people (Default Base Charge = 0)
 * Unit 8: 2 people
 * Unit 9: 4 people
 * Unit 10: 3 people, Previous Debt: 0, Previous Credit: 61,978
 */
object DefaultBuildingData {
    fun getDefaultUnits(): List<UnitEntity> = listOf(
        UnitEntity(unitNumber = 1, residentCount = 0, isOccupied = false, isAdmin = false, previousDebt = 300_000L, previousCredit = 0L, residentName = "واحد ۱ (خالی)", areaM2 = 95.0, parkingCount = 1, floorNumber = 1),
        UnitEntity(unitNumber = 2, residentCount = 1, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۲", areaM2 = 95.0, parkingCount = 1, floorNumber = 1),
        UnitEntity(unitNumber = 3, residentCount = 2, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۳", areaM2 = 105.0, parkingCount = 1, floorNumber = 2),
        UnitEntity(unitNumber = 4, residentCount = 4, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۴", areaM2 = 105.0, parkingCount = 1, floorNumber = 2),
        UnitEntity(unitNumber = 5, residentCount = 4, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۵", areaM2 = 110.0, parkingCount = 1, floorNumber = 3),
        UnitEntity(unitNumber = 6, residentCount = 2, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۶", areaM2 = 110.0, parkingCount = 1, floorNumber = 3),
        UnitEntity(unitNumber = 7, residentCount = 5, isOccupied = true, isAdmin = true, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۷ (مدیر ساختمان)", areaM2 = 120.0, parkingCount = 2, floorNumber = 4),
        UnitEntity(unitNumber = 8, residentCount = 2, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۸", areaM2 = 120.0, parkingCount = 1, floorNumber = 4),
        UnitEntity(unitNumber = 9, residentCount = 4, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 0L, residentName = "واحد ۹", areaM2 = 125.0, parkingCount = 2, floorNumber = 5),
        UnitEntity(unitNumber = 10, residentCount = 3, isOccupied = true, isAdmin = false, previousDebt = 0L, previousCredit = 61_978L, residentName = "واحد ۱۰", areaM2 = 125.0, parkingCount = 2, floorNumber = 5)
    )
}
