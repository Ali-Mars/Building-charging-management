package com.example.engine

import com.example.data.models.BaseChargeFormula
import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.ExpenseDivisionRule
import com.example.data.models.ExpenseEntity
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import kotlin.math.roundToLong

data class ExpenseShareItem(
    val expenseId: Long,
    val title: String,
    val totalExpenseAmount: Long,
    val unitShareAmount: Long,
    val rule: ExpenseDivisionRule,
    val isAdminExempt: Boolean,
    val isCoveredByBaseCharge: Boolean = false
)

data class UnitCalculationResult(
    val unit: UnitEntity,
    val baseCharge: Long,
    val expenseShares: List<ExpenseShareItem>,
    val totalExpensesShare: Long,
    val previousDebt: Long,
    val previousCredit: Long,
    val netPayable: Long, // کل مبلغ شارژ این ماه قبل از کسر واریزی‌های ماه جاری
    val totalPaidInPeriod: Long, // کل مبالغ واریز شده ثبت شده در این ماه برای این واحد
    val remainingDebt: Long, // مانده بدهی قابل وصول (اگر کمتر واریز شده)
    val excessCredit: Long, // اضافه واریزی / بستانکاری برای ماه بعد (اگر بیشتر واریز شده)
    val isPaid: Boolean, // وضعیت تسویه
    val payments: List<PaymentTransactionEntity> = emptyList()
)

data class BuildingFinancialSummary(
    val totalExpenses: Long,
    val totalBaseCharges: Long,
    val totalPreviousDebts: Long,
    val totalPreviousCredits: Long,
    val totalBuildingPayable: Long,
    val totalPaidAmount: Long, // مجموع کل دریافتی‌ها و وصولی‌ها
    val totalUnpaidAmount: Long, // مجموع مانده بدهی‌های معوق
    val totalExcessCredit: Long, // مجموع مبالغ اضافه پرداخت شده (پیش‌پرداخت ماه‌های آتی)
    val totalUnitsCount: Int,
    val occupiedUnitsCount: Int,
    val vacantUnitsCount: Int,
    val totalResidentsCount: Int,
    val paidUnitsCount: Int,
    val unpaidUnitsCount: Int,
    val collectionPercentage: Float
) {
    val collectionRatePercent: Int
        get() = collectionPercentage.toInt()
}

object CalculationEngine {

    /**
     * Calculates the share of a single expense for a given unit based on the selected division rule.
     */
    fun calculateSingleExpenseShare(
        expense: ExpenseEntity,
        targetUnit: UnitEntity,
        allUnits: List<UnitEntity>,
        adminUnitNumber: Int
    ): Long {
        // If the expense is already covered by the base charge, units are not charged additionally
        if (expense.isCoveredByBaseCharge) {
            return 0L
        }

        val isTargetAdmin = targetUnit.unitNumber == adminUnitNumber || targetUnit.isAdmin

        // If admin exemption is enabled for this expense and this is the admin unit -> 0 share
        if (expense.isAdminExempt && isTargetAdmin) {
            return 0L
        }

        val eligibleUnits = if (expense.isAdminExempt) {
            allUnits.filter { it.unitNumber != adminUnitNumber && !it.isAdmin }
        } else {
            allUnits
        }

        return when (expense.divisionRule) {
            ExpenseDivisionRule.ALL_UNITS_EQUAL -> {
                val count = eligibleUnits.size
                if (count <= 0) 0L else (expense.amount.toDouble() / count).roundToLong()
            }

            ExpenseDivisionRule.OCCUPIED_ONLY_EQUAL -> {
                if (!targetUnit.isOccupied) {
                    0L
                } else {
                    val occupiedCount = eligibleUnits.count { it.isOccupied }
                    if (occupiedCount <= 0) 0L else (expense.amount.toDouble() / occupiedCount).roundToLong()
                }
            }

            ExpenseDivisionRule.PER_CAPITA -> {
                if (targetUnit.residentCount <= 0 || !targetUnit.isOccupied) {
                    0L
                } else {
                    val totalResidents = eligibleUnits.sumOf { if (it.isOccupied) it.residentCount else 0 }
                    if (totalResidents <= 0) {
                        0L
                    } else {
                        val perPerson = expense.amount.toDouble() / totalResidents
                        (perPerson * targetUnit.residentCount).roundToLong()
                    }
                }
            }

            ExpenseDivisionRule.AREA_BASED -> {
                val totalArea = eligibleUnits.sumOf { it.areaM2 }
                if (totalArea <= 0.0) {
                    0L
                } else {
                    val perSquareMeter = expense.amount.toDouble() / totalArea
                    (perSquareMeter * targetUnit.areaM2).roundToLong()
                }
            }

            ExpenseDivisionRule.PARKING_BASED -> {
                if (targetUnit.parkingCount <= 0) {
                    0L
                } else {
                    val totalParkings = eligibleUnits.sumOf { it.parkingCount }
                    if (totalParkings <= 0) {
                        0L
                    } else {
                        val perParking = expense.amount.toDouble() / totalParkings
                        (perParking * targetUnit.parkingCount).roundToLong()
                    }
                }
            }

            ExpenseDivisionRule.CUSTOM_RATIO -> {
                val totalRatios = eligibleUnits.sumOf { it.customRatio }
                if (totalRatios <= 0.0) {
                    0L
                } else {
                    val perRatio = expense.amount.toDouble() / totalRatios
                    (perRatio * targetUnit.customRatio).roundToLong()
                }
            }
        }
    }

    /**
     * Calculates base charge for a unit based on building settings and unit properties.
     */
    fun calculateBaseCharge(
        unit: UnitEntity,
        settings: BuildingSettingsEntity
    ): Long {
        val isAdmin = unit.unitNumber == settings.adminUnitNumber || unit.isAdmin
        if (isAdmin) {
            return settings.adminBaseCharge
        }

        return when (settings.baseChargeFormula) {
            BaseChargeFormula.FIXED_OCCUPIED_VACANT -> {
                if (unit.isOccupied) settings.occupiedBaseCharge else settings.vacantBaseCharge
            }
            BaseChargeFormula.PER_SQUARE_METER -> {
                (unit.areaM2 * settings.baseChargePerSquareMeter).roundToLong()
            }
            BaseChargeFormula.PER_PERSON -> {
                if (unit.isOccupied) {
                    (unit.residentCount * settings.baseChargePerPerson)
                } else {
                    settings.vacantBaseCharge
                }
            }
            BaseChargeFormula.NONE -> 0L
        }
    }

    /**
     * Calculates full charge breakdown and payment balances for all units.
     */
    fun calculateAllUnits(
        units: List<UnitEntity>,
        expenses: List<ExpenseEntity>,
        settings: BuildingSettingsEntity,
        payments: List<PaymentTransactionEntity> = emptyList()
    ): List<UnitCalculationResult> {
        val adminUnitNum = settings.adminUnitNumber

        return units.map { unit ->
            val baseCharge = calculateBaseCharge(unit, settings)

            // Calculate each expense share
            val expenseShares = expenses.map { expense ->
                val share = calculateSingleExpenseShare(expense, unit, units, adminUnitNum)
                ExpenseShareItem(
                    expenseId = expense.id,
                    title = expense.title,
                    totalExpenseAmount = expense.amount,
                    unitShareAmount = share,
                    rule = expense.divisionRule,
                    isAdminExempt = expense.isAdminExempt,
                    isCoveredByBaseCharge = expense.isCoveredByBaseCharge
                )
            }

            val totalExpensesShare = expenseShares.sumOf { it.unitShareAmount }
            val netPayable = (baseCharge + totalExpensesShare + unit.previousDebt - unit.previousCredit).coerceAtLeast(0L)

            // Find all payments registered for this unit
            val unitPayments = payments.filter { it.unitNumber == unit.unitNumber }
            val totalPaidInPeriod = if (unitPayments.isNotEmpty()) {
                unitPayments.sumOf { it.amount }
            } else if (unit.isPaid) {
                netPayable // If manually marked paid without explicit transactions
            } else {
                0L
            }

            val isPaidEffective = unit.isPaid || (totalPaidInPeriod >= netPayable && netPayable > 0) || (netPayable == 0L && totalPaidInPeriod >= 0)
            val excessCredit = if (totalPaidInPeriod > netPayable) totalPaidInPeriod - netPayable else 0L
            val remainingDebt = if (isPaidEffective) 0L else (netPayable - totalPaidInPeriod).coerceAtLeast(0L)

            UnitCalculationResult(
                unit = unit,
                baseCharge = baseCharge,
                expenseShares = expenseShares,
                totalExpensesShare = totalExpensesShare,
                previousDebt = unit.previousDebt,
                previousCredit = unit.previousCredit,
                netPayable = netPayable,
                totalPaidInPeriod = totalPaidInPeriod,
                remainingDebt = remainingDebt,
                excessCredit = excessCredit,
                isPaid = isPaidEffective,
                payments = unitPayments
            )
        }
    }

    /**
     * Calculates the comprehensive financial summary of the building for the month.
     */
    fun calculateSummary(
        calculatedUnits: List<UnitCalculationResult>,
        expenses: List<ExpenseEntity>
    ): BuildingFinancialSummary {
        val totalExpenses = expenses.sumOf { it.amount }
        val totalBaseCharges = calculatedUnits.sumOf { it.baseCharge }
        val totalPreviousDebts = calculatedUnits.sumOf { it.previousDebt }
        val totalPreviousCredits = calculatedUnits.sumOf { it.previousCredit }
        val totalBuildingPayable = calculatedUnits.sumOf { it.netPayable }

        val paidUnits = calculatedUnits.filter { it.isPaid }
        val unpaidUnits = calculatedUnits.filter { !it.isPaid }

        val totalPaidAmount = calculatedUnits.sumOf { it.totalPaidInPeriod }
        val totalUnpaidAmount = calculatedUnits.sumOf { it.remainingDebt }
        val totalExcessCredit = calculatedUnits.sumOf { it.excessCredit }

        val totalUnitsCount = calculatedUnits.size
        val occupiedUnitsCount = calculatedUnits.count { it.unit.isOccupied }
        val vacantUnitsCount = totalUnitsCount - occupiedUnitsCount
        val totalResidentsCount = calculatedUnits.sumOf { if (it.unit.isOccupied) it.unit.residentCount else 0 }

        val paidUnitsCount = paidUnits.size
        val unpaidUnitsCount = unpaidUnits.size

        val effectiveCollected = calculatedUnits.sumOf { it.totalPaidInPeriod.coerceAtMost(it.netPayable) }
        val collectionPercentage = if (totalBuildingPayable > 0) {
            ((effectiveCollected.toDouble() / totalBuildingPayable) * 100).toFloat().coerceIn(0f, 100f)
        } else {
            100f
        }

        return BuildingFinancialSummary(
            totalExpenses = totalExpenses,
            totalBaseCharges = totalBaseCharges,
            totalPreviousDebts = totalPreviousDebts,
            totalPreviousCredits = totalPreviousCredits,
            totalBuildingPayable = totalBuildingPayable,
            totalPaidAmount = totalPaidAmount,
            totalUnpaidAmount = totalUnpaidAmount,
            totalExcessCredit = totalExcessCredit,
            totalUnitsCount = totalUnitsCount,
            occupiedUnitsCount = occupiedUnitsCount,
            vacantUnitsCount = vacantUnitsCount,
            totalResidentsCount = totalResidentsCount,
            paidUnitsCount = paidUnitsCount,
            unpaidUnitsCount = unpaidUnitsCount,
            collectionPercentage = collectionPercentage
        )
    }
}
