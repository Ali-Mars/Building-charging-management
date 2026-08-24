package com.example

import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.DefaultBuildingData
import com.example.data.models.DefaultExpensesData
import com.example.data.models.ExpenseCategory
import com.example.data.models.ExpenseDivisionRule
import com.example.data.models.ExpenseEntity
import com.example.data.models.UnitEntity
import com.example.engine.CalculationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculationEngineTest {

    private val defaultSettings = BuildingSettingsEntity(
        occupiedBaseCharge = 500_000L,
        vacantBaseCharge = 300_000L,
        adminBaseCharge = 0L,
        adminUnitNumber = 7
    )

    @Test
    fun testExpenseDivisionEqualAllUnits() {
        val units = DefaultBuildingData.getDefaultUnits() // 10 units
        val expense = ExpenseEntity(
            title = "برق مشاعات",
            amount = 1_000_000L,
            divisionRule = ExpenseDivisionRule.ALL_UNITS_EQUAL,
            category = ExpenseCategory.ELECTRICITY
        )

        // Equal among 10 units = 100,000 each
        for (unit in units) {
            val share = CalculationEngine.calculateSingleExpenseShare(expense, unit, units, defaultSettings.adminUnitNumber)
            assertEquals(100_000L, share)
        }
    }

    @Test
    fun testExpenseDivisionOccupiedOnly() {
        val units = DefaultBuildingData.getDefaultUnits() // 10 units, 8 occupied, 2 vacant (units 3 & 8)
        val expense = ExpenseEntity(
            title = "نظافت و سرایداری",
            amount = 800_000L,
            divisionRule = ExpenseDivisionRule.OCCUPIED_ONLY_EQUAL,
            category = ExpenseCategory.CLEANING
        )

        val unit1 = units.first { it.unitNumber == 1 } // occupied
        val unit3 = units.first { it.unitNumber == 3 } // vacant

        val shareUnit1 = CalculationEngine.calculateSingleExpenseShare(expense, unit1, units, defaultSettings.adminUnitNumber)
        val shareUnit3 = CalculationEngine.calculateSingleExpenseShare(expense, unit3, units, defaultSettings.adminUnitNumber)

        // 8 occupied units -> 800,000 / 8 = 100,000 each
        assertEquals(100_000L, shareUnit1)
        // Vacant unit pays 0
        assertEquals(0L, shareUnit3)
    }

    @Test
    fun testExpenseDivisionPerCapita() {
        val units = listOf(
            UnitEntity(unitNumber = 1, residentCount = 2, isOccupied = true),
            UnitEntity(unitNumber = 2, residentCount = 3, isOccupied = true),
            UnitEntity(unitNumber = 3, residentCount = 0, isOccupied = false)
        )
        // Total residents = 5
        val expense = ExpenseEntity(
            title = "آب مصرفی",
            amount = 500_000L,
            divisionRule = ExpenseDivisionRule.PER_CAPITA,
            category = ExpenseCategory.WATER
        )

        val share1 = CalculationEngine.calculateSingleExpenseShare(expense, units[0], units, defaultSettings.adminUnitNumber)
        val share2 = CalculationEngine.calculateSingleExpenseShare(expense, units[1], units, defaultSettings.adminUnitNumber)
        val share3 = CalculationEngine.calculateSingleExpenseShare(expense, units[2], units, defaultSettings.adminUnitNumber)

        // Rate per person = 500,000 / 5 = 100,000
        assertEquals(200_000L, share1) // 2 persons
        assertEquals(300_000L, share2) // 3 persons
        assertEquals(0L, share3)       // 0 persons
    }

    @Test
    fun testAdminExemption() {
        val units = DefaultBuildingData.getDefaultUnits() // 10 units
        val expense = ExpenseEntity(
            title = "هزینه آسانسور",
            amount = 900_000L,
            divisionRule = ExpenseDivisionRule.ALL_UNITS_EQUAL,
            isAdminExempt = true,
            category = ExpenseCategory.ELEVATOR
        )

        val adminUnit = units.first { it.unitNumber == 7 }
        val normalUnit = units.first { it.unitNumber == 1 }

        val shareAdmin = CalculationEngine.calculateSingleExpenseShare(expense, adminUnit, units, defaultSettings.adminUnitNumber)
        val shareNormal = CalculationEngine.calculateSingleExpenseShare(expense, normalUnit, units, defaultSettings.adminUnitNumber)

        // Admin pays 0
        assertEquals(0L, shareAdmin)
        // Remaining 9 units share 900,000 / 9 = 100,000
        assertEquals(100_000L, shareNormal)
    }

    @Test
    fun testFullBuildingCalculationAndSummary() {
        val units = DefaultBuildingData.getDefaultUnits()
        val expenses = DefaultExpensesData.getDefaultExpenses()

        val results = CalculationEngine.calculateAllUnits(units, expenses, defaultSettings)
        val summary = CalculationEngine.calculateSummary(results, expenses)

        assertEquals(10, results.size)
        assertEquals(10, summary.totalUnitsCount)
        assertEquals(8, summary.occupiedUnitsCount)
        assertEquals(2, summary.vacantUnitsCount)

        // Unit 7 is admin -> base charge = 0
        val adminResult = results.first { it.unit.unitNumber == 7 }
        assertEquals(0L, adminResult.baseCharge)

        // Unit 3 is vacant -> base charge = 300,000
        val vacantResult = results.first { it.unit.unitNumber == 3 }
        assertEquals(300_000L, vacantResult.baseCharge)

        // Unit 1 is occupied -> base charge = 500,000
        val occupiedResult = results.first { it.unit.unitNumber == 1 }
        assertEquals(500_000L, occupiedResult.baseCharge)

        assertTrue(summary.totalBuildingPayable > 0)
        assertTrue(summary.totalExpenses > 0)
    }
}
