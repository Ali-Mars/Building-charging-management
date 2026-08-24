package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.ExpenseEntity
import com.example.engine.CalculationEngine
import com.example.engine.UnitCalculationResult
import com.example.utils.PersianUtils
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BuildingPdfGenerator {

    /**
     * Generates a high-quality financial table PDF (Landscape A4: 842 x 595 pt)
     * with full Persian typography, RTL alignment, elegant card styles, and payment notice.
     */
    fun generateMonthlyChargePdf(
        context: Context,
        units: List<UnitCalculationResult>,
        expenses: List<ExpenseEntity>,
        settings: BuildingSettingsEntity
    ): File {
        val summary = CalculationEngine.calculateSummary(units, expenses)
        val pdfDocument = PdfDocument()

        val ravaghTypeface = try {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.ravagh_black)
                ?: Typeface.createFromAsset(context.assets, "fonts/ravagh_black.ttf")
        } catch (e: Exception) {
            try {
                Typeface.createFromAsset(context.assets, "fonts/ravagh_black.ttf")
            } catch (e2: Exception) {
                Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }
        val ravaghBold = Typeface.create(ravaghTypeface, Typeface.BOLD)
        val ravaghNormal = ravaghTypeface

        // Landscape A4 dimensions in PostScript points: 842 width x 595 height
        val pageWidth = 842
        val pageHeight = 595
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // Background
        val bgPaint = Paint().apply { color = Color.rgb(248, 250, 252) } // Slate 50
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

        val marginHorizontal = 24f
        val marginVertical = 20f
        val contentWidth = pageWidth - (marginHorizontal * 2)

        // 1. Top Header Card (iOS glassmorphism luxury dark header)
        val headerHeight = 65f
        val headerRect = RectF(marginHorizontal, marginVertical, marginHorizontal + contentWidth, marginVertical + headerHeight)
        val headerPaint = Paint().apply {
            color = Color.rgb(15, 23, 42) // Dark Slate 900
            isAntiAlias = true
        }
        canvas.drawRoundRect(headerRect, 14f, 14f, headerPaint)

        // Header Title (Persian)
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 15f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val titleText = "صورت‌حساب شارژ ماهانه ${settings.buildingName} - دوره ${settings.billingPeriod}"
        canvas.drawText(titleText, marginHorizontal + contentWidth - 16f, marginVertical + 26f, titlePaint)

        // Header Subtitle (Persian date & generator)
        val subTitlePaint = Paint().apply {
            color = Color.rgb(148, 163, 184) // Slate 400
            textSize = 9.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val nowFormatted = PersianUtils.toPersianDigits(SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date()))
        val subText = "تاریخ صدور: $nowFormatted | مدیر ساختمان: ${settings.managerName} (${settings.managerPhone})"
        canvas.drawText(subText, marginHorizontal + contentWidth - 16f, marginVertical + 46f, subTitlePaint)

        // Summary Badges on Left of Header
        val statBadgePaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            isAntiAlias = true
        }
        val badgeRect = RectF(marginHorizontal + 16f, marginVertical + 10f, marginHorizontal + 280f, marginVertical + 55f)
        canvas.drawRoundRect(badgeRect, 8f, 8f, statBadgePaint)

        val statTextPaint = Paint().apply {
            color = Color.rgb(56, 189, 248) // Sky 400
            textSize = 10f
            typeface = ravaghBold
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        val totalPayableStr = "مجموع قابل دریافت: " + PersianUtils.formatToman(summary.totalBuildingPayable)
        canvas.drawText(totalPayableStr, marginHorizontal + 26f, marginVertical + 28f, statTextPaint)

        val statSubTextPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            textSize = 8.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        val expSummaryStr = "کل هزینه‌های دوره: " + PersianUtils.formatToman(summary.totalExpenses) + " | تعداد واحد: " + PersianUtils.toPersianDigits(summary.totalUnitsCount)
        canvas.drawText(expSummaryStr, marginHorizontal + 26f, marginVertical + 44f, statSubTextPaint)

        // 2. Table Coordinates & Column Definitions (RTL: right edge to left edge)
        val tableTop = marginVertical + headerHeight + 12f
        val rowHeight = 27f
        val headerRowHeight = 28f

        // 9 Columns in RTL order:
        // Col 1 (Right): ردیف و واحد (70 pt)
        // Col 2: وضعیت و نفرات (80 pt)
        // Col 3: شارژ پایه (70 pt)
        // Col 4: سهم برق و آب (95 pt)
        // Col 5: سهم گاز و تأسیسات (95 pt)
        // Col 6: نظافت و آسانسور (95 pt)
        // Col 7: بدهی / بستانکاری (90 pt)
        // Col 8: مبلغ کل پرداختی (105 pt)
        // Col 9 (Left): وضعیت تسویه (85 pt)
        // Sum = 70 + 80 + 70 + 95 + 95 + 95 + 90 + 105 + 85 = 785 pt (~contentWidth = 794)

        val colWidths = floatArrayOf(65f, 75f, 75f, 95f, 95f, 95f, 95f, 115f, 84f)
        val colHeaders = arrayOf(
            "واحد",
            "وضعیت / نفر",
            "شارژ پایه",
            "سهم برق و آب",
            "گاز و تأسیسات",
            "نظافت و آسانسور",
            "مانده قبلی",
            "کل قابل پرداخت",
            "وضعیت واریز"
        )

        // Draw Table Header
        val tblHeaderRect = RectF(marginHorizontal, tableTop, marginHorizontal + contentWidth, tableTop + headerRowHeight)
        val tblHeaderPaint = Paint().apply {
            color = Color.rgb(30, 41, 59) // Slate 800
            isAntiAlias = true
        }
        canvas.drawRoundRect(tblHeaderRect, 6f, 6f, tblHeaderPaint)

        val thTextPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            textSize = 9f
            typeface = ravaghBold
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        var currentX = marginHorizontal + contentWidth
        for (i in colWidths.indices) {
            val w = colWidths[i]
            val cellCenterX = currentX - (w / 2)
            canvas.drawText(colHeaders[i], cellCenterX, tableTop + 18f, thTextPaint)
            currentX -= w
        }

        // Table Rows (10 units)
        var currentRowTop = tableTop + headerRowHeight + 2f

        val cellTextPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val cellBoldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9f
            typeface = ravaghBold
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val rowEvenPaint = Paint().apply { color = Color.WHITE }
        val rowOddPaint = Paint().apply { color = Color.rgb(241, 245, 249) } // Slate 100
        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240) // Slate 200
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }

        for ((index, unitRes) in units.withIndex()) {
            val rowRect = RectF(marginHorizontal, currentRowTop, marginHorizontal + contentWidth, currentRowTop + rowHeight)
            val fillPaint = if (index % 2 == 0) rowEvenPaint else rowOddPaint
            canvas.drawRoundRect(rowRect, 4f, 4f, fillPaint)
            canvas.drawRoundRect(rowRect, 4f, 4f, borderPaint)

            // Extract expense categories for columns
            val waterElec = unitRes.expenseShares.filter { it.title.contains("برق") || it.title.contains("آب") }.sumOf { it.unitShareAmount }
            val gasMaint = unitRes.expenseShares.filter { it.title.contains("گاز") || it.title.contains("تعمیر") || it.title.contains("موتورخانه") }.sumOf { it.unitShareAmount }
            val cleanElevator = unitRes.expenseShares.filter { it.title.contains("آسانسور") || it.title.contains("نظافت") || it.title.contains("سرایداری") }.sumOf { it.unitShareAmount }

            val remainingOther = unitRes.totalExpensesShare - (waterElec + gasMaint + cleanElevator)
            val adjustedGasMaint = gasMaint + remainingOther

            // Format cell texts
            val uName = if (unitRes.unit.isAdmin) "واحد ${PersianUtils.toPersianDigits(unitRes.unit.unitNumber)} (مدیر)" else "واحد ${PersianUtils.toPersianDigits(unitRes.unit.unitNumber)}"
            val statusStr = if (unitRes.unit.isOccupied) "ساکن (${PersianUtils.toPersianDigits(unitRes.unit.residentCount)} نفر)" else "خالی از سکنه"
            val baseChargeStr = PersianUtils.formatToman(unitRes.baseCharge, false)
            val waterElecStr = if (waterElec > 0) PersianUtils.formatToman(waterElec, false) else "•"
            val gasMaintStr = if (adjustedGasMaint > 0) PersianUtils.formatToman(adjustedGasMaint, false) else "•"
            val cleanElevStr = if (cleanElevator > 0) PersianUtils.formatToman(cleanElevator, false) else "•"

            val prevDebtCreditStr = when {
                unitRes.previousDebt > 0 -> "+ " + PersianUtils.formatToman(unitRes.previousDebt, false)
                unitRes.previousCredit > 0 -> "- " + PersianUtils.formatToman(unitRes.previousCredit, false)
                else -> "۰"
            }

            val netPayableStr = PersianUtils.formatToman(unitRes.netPayable, true)
            val isPaidStr = if (unitRes.isPaid) "✓ پرداخت شد" else "بدهکار"

            val rowData = arrayOf(
                uName,
                statusStr,
                baseChargeStr,
                waterElecStr,
                gasMaintStr,
                cleanElevStr,
                prevDebtCreditStr,
                netPayableStr,
                isPaidStr
            )

            currentX = marginHorizontal + contentWidth
            val textY = currentRowTop + 17f

            for (i in colWidths.indices) {
                val w = colWidths[i]
                val cellCenterX = currentX - (w / 2)

                when (i) {
                    0 -> { // Unit Name (Bold)
                        canvas.drawText(rowData[i], cellCenterX, textY, cellBoldPaint)
                    }
                    6 -> { // Previous Debt / Credit with color
                        val debtPaint = Paint().apply {
                            color = if (unitRes.previousDebt > 0) Color.rgb(225, 29, 72) else if (unitRes.previousCredit > 0) Color.rgb(16, 185, 129) else Color.rgb(100, 116, 139)
                            textSize = 8f
                            typeface = ravaghBold
                            textAlign = Paint.Align.CENTER
                            isAntiAlias = true
                        }
                        canvas.drawText(rowData[i], cellCenterX, textY, debtPaint)
                    }
                    7 -> { // Total Net Payable (Highlight)
                        val totalPaint = Paint().apply {
                            color = Color.rgb(2, 132, 199) // Sky 600
                            textSize = 9f
                            typeface = ravaghBold
                            textAlign = Paint.Align.CENTER
                            isAntiAlias = true
                        }
                        canvas.drawText(rowData[i], cellCenterX, textY, totalPaint)
                    }
                    8 -> { // Paid Status Pill
                        val pillWidth = 64f
                        val pillHeight = 16f
                        val pillRect = RectF(cellCenterX - (pillWidth / 2), textY - 11f, cellCenterX + (pillWidth / 2), textY + 5f)
                        val pillBgPaint = Paint().apply {
                            color = if (unitRes.isPaid) Color.rgb(220, 252, 231) else Color.rgb(254, 226, 226)
                            isAntiAlias = true
                        }
                        val pillTextPaint = Paint().apply {
                            color = if (unitRes.isPaid) Color.rgb(22, 101, 52) else Color.rgb(153, 27, 27)
                            textSize = 7.5f
                            typeface = ravaghBold
                            textAlign = Paint.Align.CENTER
                            isAntiAlias = true
                        }
                        canvas.drawRoundRect(pillRect, 4f, 4f, pillBgPaint)
                        canvas.drawText(rowData[i], cellCenterX, textY - 0.5f, pillTextPaint)
                    }
                    else -> {
                        canvas.drawText(rowData[i], cellCenterX, textY, cellTextPaint)
                    }
                }

                currentX -= w
            }

            currentRowTop += rowHeight + 2f
        }

        // 3. Table Summary Total Row
        val totalRowRect = RectF(marginHorizontal, currentRowTop, marginHorizontal + contentWidth, currentRowTop + rowHeight)
        val totalRowBg = Paint().apply {
            color = Color.rgb(226, 232, 240) // Slate 200
            isAntiAlias = true
        }
        canvas.drawRoundRect(totalRowRect, 6f, 6f, totalRowBg)

        val sumLabelPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("مجموع کل صورت‌حساب ساختمان:", marginHorizontal + contentWidth - 20f, currentRowTop + 18f, sumLabelPaint)

        val sumAmountPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            typeface = ravaghBold
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        val formattedGrandTotal = PersianUtils.formatToman(summary.totalBuildingPayable)
        canvas.drawText(formattedGrandTotal, marginHorizontal + 130f, currentRowTop + 18f, sumAmountPaint)

        // 4. Bottom Payment Notice Card (Card number, Manager, Payment rules)
        val bottomCardTop = currentRowTop + rowHeight + 8f
        val bottomCardHeight = 44f
        val bottomCardRect = RectF(marginHorizontal, bottomCardTop, marginHorizontal + contentWidth, bottomCardTop + bottomCardHeight)
        val bottomCardBg = Paint().apply {
            color = Color.rgb(240, 249, 255) // Sky 50
            isAntiAlias = true
        }
        val bottomCardBorder = Paint().apply {
            color = Color.rgb(186, 230, 253) // Sky 200
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawRoundRect(bottomCardRect, 8f, 8f, bottomCardBg)
        canvas.drawRoundRect(bottomCardRect, 8f, 8f, bottomCardBorder)

        val paymentTitlePaint = Paint().apply {
            color = Color.rgb(3, 105, 161) // Sky 700
            textSize = 9.5f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val formattedCard = PersianUtils.formatCardNumber(settings.managerCardNumber)
        val paymentMsg1 = "💳 ${settings.paymentNoticeText} (شماره کارت: $formattedCard به نام ${settings.managerName})"
        canvas.drawText(paymentMsg1, marginHorizontal + contentWidth - 14f, bottomCardTop + 18f, paymentTitlePaint)

        val paymentSubPaint = Paint().apply {
            color = Color.rgb(71, 85, 105) // Slate 600
            textSize = 8.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val paymentMsg2 = "⏳ حداکثر مهلت پرداخت: ${settings.paymentDeadline} | لطفا پس از واریز، شناسه پیگیری یا تصویر فیش را به شماره ${settings.managerPhone} ارسال فرمایید."
        canvas.drawText(paymentMsg2, marginHorizontal + contentWidth - 14f, bottomCardTop + 34f, paymentSubPaint)

        pdfDocument.finishPage(page)

        // Save PDF to cache directory
        val fileName = "Charge_Report_${settings.billingPeriod.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(context.cacheDir, fileName)
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }

    /**
     * Creates an Intent to share the PDF to WhatsApp, Telegram, or any other app.
     */
    fun getShareIntent(context: Context, pdfFile: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "صورت‌حساب شارژ ساختمان")
            putExtra(Intent.EXTRA_TEXT, "سلام، صورت‌حساب شارژ ماهانه ساختمان به پیوست ارسال می‌گردد.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Generates a high-quality, professional single-unit invoice PDF (Portrait A4: 595 x 842 pt)
     * with detailed expense shares, unit physical specs, previous balances, payment status, and bank instructions.
     */
    fun generateUnitChargePdf(
        context: Context,
        unitRes: UnitCalculationResult,
        expenses: List<ExpenseEntity>,
        settings: BuildingSettingsEntity
    ): File {
        val pdfDocument = PdfDocument()

        val ravaghTypeface = try {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.ravagh_black)
                ?: Typeface.createFromAsset(context.assets, "fonts/ravagh_black.ttf")
        } catch (e: Exception) {
            try {
                Typeface.createFromAsset(context.assets, "fonts/ravagh_black.ttf")
            } catch (e2: Exception) {
                Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }
        val ravaghBold = Typeface.create(ravaghTypeface, Typeface.BOLD)
        val ravaghNormal = ravaghTypeface

        // Portrait A4 dimensions in PostScript points: 595 width x 842 height
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // Background
        val bgPaint = Paint().apply { color = Color.rgb(248, 250, 252) } // Slate 50
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

        val marginX = 26f
        val marginY = 24f
        val contentWidth = pageWidth - (marginX * 2)

        // 1. Header Card (Dark Slate luxury banner)
        val headerHeight = 72f
        val headerRect = RectF(marginX, marginY, marginX + contentWidth, marginY + headerHeight)
        val headerPaint = Paint().apply {
            color = Color.rgb(15, 23, 42) // Slate 900
            isAntiAlias = true
        }
        canvas.drawRoundRect(headerRect, 12f, 12f, headerPaint)

        // Header Title
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 14f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val titleText = "صورت‌حساب اختصاصی شارژ - ${settings.buildingName}"
        canvas.drawText(titleText, marginX + contentWidth - 16f, marginY + 28f, titlePaint)

        // Header Subtitle
        val subTitlePaint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 9.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val nowFormatted = PersianUtils.toPersianDigits(SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date()))
        val subText = "دوره مالی: ${settings.billingPeriod} | تاریخ صدور: $nowFormatted"
        canvas.drawText(subText, marginX + contentWidth - 16f, marginY + 48f, subTitlePaint)

        // Unit Badge on Left of Header
        val unitBadgeRect = RectF(marginX + 14f, marginY + 12f, marginX + 150f, marginY + 60f)
        val unitBadgeBg = Paint().apply {
            color = Color.rgb(30, 41, 59)
            isAntiAlias = true
        }
        canvas.drawRoundRect(unitBadgeRect, 8f, 8f, unitBadgeBg)

        val unitBadgeTitle = Paint().apply {
            color = Color.rgb(56, 189, 248) // Sky 400
            textSize = 12f
            typeface = ravaghBold
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val unitTitleStr = "واحد " + PersianUtils.toPersianDigits(unitRes.unit.unitNumber)
        canvas.drawText(unitTitleStr, unitBadgeRect.centerX(), unitBadgeRect.top + 22f, unitBadgeTitle)

        val unitBadgeStatus = Paint().apply {
            color = if (unitRes.isPaid) Color.rgb(52, 211, 153) else Color.rgb(251, 113, 133)
            textSize = 8.5f
            typeface = ravaghBold
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val unitStatusStr = if (unitRes.isPaid) "✓ تسویه شده" else "بدهکار / در انتظار پرداخت"
        canvas.drawText(unitStatusStr, unitBadgeRect.centerX(), unitBadgeRect.top + 38f, unitBadgeStatus)

        // 2. Unit Profile & Physical Specs Box
        var currentY = marginY + headerHeight + 10f
        val profileCardHeight = 62f
        val profileRect = RectF(marginX, currentY, marginX + contentWidth, currentY + profileCardHeight)
        val profileBg = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
        }
        val profileBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawRoundRect(profileRect, 10f, 10f, profileBg)
        canvas.drawRoundRect(profileRect, 10f, 10f, profileBorder)

        val profileLabelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val profileValuePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        val col1X = marginX + contentWidth - 14f
        val col2X = marginX + (contentWidth * 0.66f)
        val col3X = marginX + (contentWidth * 0.33f)

        // Row 1
        canvas.drawText("نام ساکن / مالک: ", col1X, currentY + 20f, profileLabelPaint)
        canvas.drawText(if (unitRes.unit.residentName.isNotBlank()) unitRes.unit.residentName else "ثبت‌نشده", col1X - 72f, currentY + 20f, profileValuePaint)

        canvas.drawText("وضعیت سکونت: ", col2X, currentY + 20f, profileLabelPaint)
        val occStr = if (unitRes.unit.isOccupied) "ساکن (${PersianUtils.toPersianDigits(unitRes.unit.residentCount)} نفر)" else "خالی از سکنه"
        canvas.drawText(occStr, col2X - 65f, currentY + 20f, profileValuePaint)

        canvas.drawText("متراژ واحد: ", col3X, currentY + 20f, profileLabelPaint)
        val areaStr = "${PersianUtils.toPersianDigits(unitRes.unit.areaM2)} مترمربع"
        canvas.drawText(areaStr, col3X - 50f, currentY + 20f, profileValuePaint)

        // Row 2
        canvas.drawText("شماره تماس: ", col1X, currentY + 44f, profileLabelPaint)
        canvas.drawText(if (unitRes.unit.phoneNumber.isNotBlank()) PersianUtils.toPersianDigits(unitRes.unit.phoneNumber) else "•", col1X - 55f, currentY + 44f, profileValuePaint)

        canvas.drawText("طبقه و موقعیت: ", col2X, currentY + 44f, profileLabelPaint)
        val floorStr = "طبقه ${PersianUtils.toPersianDigits(unitRes.unit.floorNumber)} ${if (unitRes.unit.isAdmin) "(واحد مدیر)" else ""}"
        canvas.drawText(floorStr, col2X - 65f, currentY + 44f, profileValuePaint)

        canvas.drawText("تعداد پارکینگ: ", col3X, currentY + 44f, profileLabelPaint)
        val parkStr = "${PersianUtils.toPersianDigits(unitRes.unit.parkingCount)} واحد"
        canvas.drawText(parkStr, col3X - 60f, currentY + 44f, profileValuePaint)

        // 3. Itemized Calculation Breakdown Table
        currentY += profileCardHeight + 12f
        val tableTop = currentY
        val headerRowH = 26f
        val rowH = 24f

        // 5 Columns:
        // Col 1 (Right): ردیف (35 pt)
        // Col 2: شرح قلم هزینه / شارژ (175 pt)
        // Col 3: مبنای محاسبه (95 pt)
        // Col 4: کل هزینه ساختمان (115 pt)
        // Col 5 (Left): سهم اختصاصی واحد (119 pt)
        // Total = 35 + 175 + 95 + 115 + 119 = 539 pt (= contentWidth)
        val colWidths = floatArrayOf(35f, 175f, 95f, 115f, 119f)
        val colHeaders = arrayOf(
            "ردیف",
            "شرح قلم هزینه / شارژ",
            "مبنای محاسبه",
            "کل هزینه ساختمان",
            "سهم واحد (تومان)"
        )

        // Draw Table Header
        val tblHeaderRect = RectF(marginX, tableTop, marginX + contentWidth, tableTop + headerRowH)
        val tblHeaderPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            isAntiAlias = true
        }
        canvas.drawRoundRect(tblHeaderRect, 6f, 6f, tblHeaderPaint)

        val thPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = ravaghBold
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        var curX = marginX + contentWidth
        for (i in colWidths.indices) {
            val w = colWidths[i]
            canvas.drawText(colHeaders[i], curX - (w / 2), tableTop + 17f, thPaint)
            curX -= w
        }

        // Build list of row items for this unit
        data class InvoiceItem(
            val rowNum: String,
            val title: String,
            val ruleName: String,
            val totalBuildingCost: String,
            val unitShare: String,
            val isHighlight: Boolean = false
        )

        val items = mutableListOf<InvoiceItem>()
        var rowIdx = 1

        // Base charge row
        val baseChargeRuleStr = if (unitRes.unit.isAdmin) "معافیت مدیر" else if (unitRes.unit.isOccupied) "شارژ ماهانه ساکن" else "شارژ پایه خالی"
        items.add(
            InvoiceItem(
                rowNum = PersianUtils.toPersianDigits(rowIdx++),
                title = "شارژ پایه ساختمان",
                ruleName = baseChargeRuleStr,
                totalBuildingCost = "—",
                unitShare = PersianUtils.formatToman(unitRes.baseCharge, false)
            )
        )

        // Expenses shares
        for (exp in unitRes.expenseShares) {
            val ruleText = if (exp.isCoveredByBaseCharge) "پوشش شارژ پایه" else PersianUtils.getPersianRuleName(exp.rule.name)
            val unitShareStr = if (exp.isCoveredByBaseCharge) "۰ (پوشش پایه)" else PersianUtils.formatToman(exp.unitShareAmount, false)
            items.add(
                InvoiceItem(
                    rowNum = PersianUtils.toPersianDigits(rowIdx++),
                    title = exp.title,
                    ruleName = ruleText,
                    totalBuildingCost = PersianUtils.formatToman(exp.totalExpenseAmount, false),
                    unitShare = unitShareStr
                )
            )
        }

        // Draw rows
        var rowTop = tableTop + headerRowH + 2f
        val cellTxtPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val cellBoldTxt = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8.5f
            typeface = ravaghBold
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val rowEvenBg = Paint().apply { color = Color.WHITE }
        val rowOddBg = Paint().apply { color = Color.rgb(241, 245, 249) }
        val rowBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }

        for ((idx, itm) in items.withIndex()) {
            val rRect = RectF(marginX, rowTop, marginX + contentWidth, rowTop + rowH)
            val fill = if (idx % 2 == 0) rowEvenBg else rowOddBg
            canvas.drawRoundRect(rRect, 4f, 4f, fill)
            canvas.drawRoundRect(rRect, 4f, 4f, rowBorder)

            val textY = rowTop + 16f
            curX = marginX + contentWidth

            val rowCols = arrayOf(itm.rowNum, itm.title, itm.ruleName, itm.totalBuildingCost, itm.unitShare)
            for (c in colWidths.indices) {
                val w = colWidths[c]
                val cX = curX - (w / 2)
                val paintToUse = if (c == 1 || c == 4) cellBoldTxt else cellTxtPaint
                canvas.drawText(rowCols[c], cX, textY, paintToUse)
                curX -= w
            }

            rowTop += rowH + 2f
        }

        // Previous Debt / Credit rows if present
        if (unitRes.previousDebt > 0) {
            val rRect = RectF(marginX, rowTop, marginX + contentWidth, rowTop + rowH)
            val debtBg = Paint().apply { color = Color.rgb(254, 242, 242) }
            canvas.drawRoundRect(rRect, 4f, 4f, debtBg)
            canvas.drawRoundRect(rRect, 4f, 4f, rowBorder)

            val debtLabelPaint = Paint().apply {
                color = Color.rgb(185, 28, 28)
                textSize = 8.5f
                typeface = ravaghBold
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            canvas.drawText("🔺 بدهی معوقه از دوره‌های گذشته:", marginX + contentWidth - 20f, rowTop + 16f, debtLabelPaint)

            val debtValPaint = Paint().apply {
                color = Color.rgb(185, 28, 28)
                textSize = 9f
                typeface = ravaghBold
                textAlign = Paint.Align.LEFT
                isAntiAlias = true
            }
            canvas.drawText("+ " + PersianUtils.formatToman(unitRes.previousDebt), marginX + 30f, rowTop + 16f, debtValPaint)
            rowTop += rowH + 2f
        }

        if (unitRes.previousCredit > 0) {
            val rRect = RectF(marginX, rowTop, marginX + contentWidth, rowTop + rowH)
            val credBg = Paint().apply { color = Color.rgb(240, 253, 244) }
            canvas.drawRoundRect(rRect, 4f, 4f, credBg)
            canvas.drawRoundRect(rRect, 4f, 4f, rowBorder)

            val credLabelPaint = Paint().apply {
                color = Color.rgb(21, 128, 61)
                textSize = 8.5f
                typeface = ravaghBold
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            canvas.drawText("🟢 بستانکاری و اضافه واریز از دوره‌های گذشته:", marginX + contentWidth - 20f, rowTop + 16f, credLabelPaint)

            val credValPaint = Paint().apply {
                color = Color.rgb(21, 128, 61)
                textSize = 9f
                typeface = ravaghBold
                textAlign = Paint.Align.LEFT
                isAntiAlias = true
            }
            canvas.drawText("- " + PersianUtils.formatToman(unitRes.previousCredit), marginX + 30f, rowTop + 16f, credValPaint)
            rowTop += rowH + 2f
        }

        // Payments registered in current period
        if (unitRes.totalPaidInPeriod > 0) {
            val rRect = RectF(marginX, rowTop, marginX + contentWidth, rowTop + rowH)
            val payBg = Paint().apply { color = Color.rgb(236, 253, 245) }
            canvas.drawRoundRect(rRect, 4f, 4f, payBg)
            canvas.drawRoundRect(rRect, 4f, 4f, rowBorder)

            val payLabelPaint = Paint().apply {
                color = Color.rgb(4, 120, 87)
                textSize = 8.5f
                typeface = ravaghBold
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            canvas.drawText("✓ مبالغ واریز شده در این دوره:", marginX + contentWidth - 20f, rowTop + 16f, payLabelPaint)

            val payValPaint = Paint().apply {
                color = Color.rgb(4, 120, 87)
                textSize = 9f
                typeface = ravaghBold
                textAlign = Paint.Align.LEFT
                isAntiAlias = true
            }
            canvas.drawText(PersianUtils.formatToman(unitRes.totalPaidInPeriod), marginX + 30f, rowTop + 16f, payValPaint)
            rowTop += rowH + 2f
        }

        // 4. Grand Final Payable Amount Box (Hero Card)
        val grandCardHeight = 44f
        val grandRect = RectF(marginX, rowTop + 4f, marginX + contentWidth, rowTop + 4f + grandCardHeight)
        val grandBg = Paint().apply {
            color = if (unitRes.isPaid) Color.rgb(240, 253, 244) else Color.rgb(239, 246, 255) // Emerald / Blue 50
            isAntiAlias = true
        }
        val grandBorder = Paint().apply {
            color = if (unitRes.isPaid) Color.rgb(187, 247, 208) else Color.rgb(191, 219, 254)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }
        canvas.drawRoundRect(grandRect, 10f, 10f, grandBg)
        canvas.drawRoundRect(grandRect, 10f, 10f, grandBorder)

        val grandLabelPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val grandLabelStr = if (unitRes.isPaid) "مبلغ شارژ دوره (تسویه شده کامل):" else "مبلغ نهایی قابل پرداخت واحد:"
        canvas.drawText(grandLabelStr, marginX + contentWidth - 18f, rowTop + 4f + 27f, grandLabelPaint)

        val grandValPaint = Paint().apply {
            color = if (unitRes.isPaid) Color.rgb(22, 101, 52) else Color.rgb(2, 132, 199) // Sky 600
            textSize = 13f
            typeface = ravaghBold
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        val finalAmountStr = if (unitRes.isPaid) PersianUtils.formatToman(unitRes.netPayable) else PersianUtils.formatToman(unitRes.remainingDebt)
        canvas.drawText(finalAmountStr, marginX + 22f, rowTop + 4f + 28f, grandValPaint)

        // 5. Payment & Manager Bank Instructions Card
        val bankTop = rowTop + 4f + grandCardHeight + 10f
        val bankCardHeight = 64f
        val bankRect = RectF(marginX, bankTop, marginX + contentWidth, bankTop + bankCardHeight)
        val bankBg = Paint().apply {
            color = Color.rgb(254, 243, 199) // Amber 100
            isAntiAlias = true
        }
        val bankBorder = Paint().apply {
            color = Color.rgb(251, 191, 36) // Amber 400
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawRoundRect(bankRect, 10f, 10f, bankBg)
        canvas.drawRoundRect(bankRect, 10f, 10f, bankBorder)

        val bankTitlePaint = Paint().apply {
            color = Color.rgb(146, 64, 14) // Amber 800
            textSize = 9.5f
            typeface = ravaghBold
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val formattedCard = PersianUtils.formatCardNumber(settings.managerCardNumber)
        canvas.drawText("💳 اطلاعات واریز: شماره کارت $formattedCard به نام ${settings.managerName}", marginX + contentWidth - 14f, bankTop + 22f, bankTitlePaint)

        val bankSubPaint = Paint().apply {
            color = Color.rgb(180, 83, 9) // Amber 700
            textSize = 8.5f
            typeface = ravaghNormal
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("⏳ مهلت پرداخت: ${settings.paymentDeadline} | شماره تماس و هماهنگی مدیر: ${settings.managerPhone}", marginX + contentWidth - 14f, bankTop + 40f, bankSubPaint)
        canvas.drawText("لطفاً پس از واریز وجه، کد پیگیری یا تصویر فیش را در سامانه یا به مدیر ارسال فرمایید.", marginX + contentWidth - 14f, bankTop + 54f, bankSubPaint)

        // 6. Management Signature & Stamp Box
        val signTop = bankTop + bankCardHeight + 12f
        val signRect = RectF(marginX + 20f, signTop, marginX + 220f, signTop + 56f)
        val signBorder = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 4f), 0f)
            isAntiAlias = true
        }
        canvas.drawRoundRect(signRect, 6f, 6f, signBorder)

        val signTextPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8f
            typeface = ravaghNormal
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("محل مهر و امضای مدیریت ساختمان", signRect.centerX(), signTop + 20f, signTextPaint)
        canvas.drawText(settings.buildingName, signRect.centerX(), signTop + 40f, signTextPaint)

        pdfDocument.finishPage(page)

        // Save PDF to cache
        val fileName = "Unit_${unitRes.unit.unitNumber}_Invoice_${settings.billingPeriod.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(context.cacheDir, fileName)
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }

    /**
     * Creates an Intent to share an individual unit's PDF invoice.
     */
    fun getShareUnitPdfIntent(context: Context, pdfFile: File, unitNumber: Int, residentName: String): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val targetName = if (residentName.isNotBlank()) residentName else "واحد $unitNumber"
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "صورت‌حساب شارژ واحد $unitNumber")
            putExtra(Intent.EXTRA_TEXT, "سلام $targetName عزیز، صورت‌حساب شارژ ماهانه واحد شما به پیوست ارسال می‌گردد.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Formats an individual WhatsApp/SMS text bill for a specific unit.
     */
    fun generateUnitChargeTextMessage(
        unitRes: UnitCalculationResult,
        settings: BuildingSettingsEntity
    ): String {
        val uName = if (unitRes.unit.isAdmin) "واحد ${PersianUtils.toPersianDigits(unitRes.unit.unitNumber)} (مدیر)" else "واحد ${PersianUtils.toPersianDigits(unitRes.unit.unitNumber)}"
        val formattedCard = PersianUtils.formatCardNumber(settings.managerCardNumber)

        val breakdownSb = StringBuilder()
        breakdownSb.append("🔹 شارژ پایه: ${PersianUtils.formatToman(unitRes.baseCharge)}\n")
        for (exp in unitRes.expenseShares) {
            if (exp.unitShareAmount > 0) {
                breakdownSb.append("🔹 سهم ${exp.title}: ${PersianUtils.formatToman(exp.unitShareAmount)}\n")
            }
        }
        if (unitRes.previousDebt > 0) {
            breakdownSb.append("🔺 بدهی دوره قبل: ${PersianUtils.formatToman(unitRes.previousDebt)}\n")
        }
        if (unitRes.previousCredit > 0) {
            breakdownSb.append("🟢 بستانکاری دوره قبل: ${PersianUtils.formatToman(unitRes.previousCredit)}\n")
        }

        return """
            🏢 *صورت‌حساب شارژ ماهانه ${settings.buildingName}*
            📅 دوره: *${settings.billingPeriod}*
            👤 گیرنده: *${unitRes.unit.residentName}* ($uName)
            
            📋 *ریز محاسبات هزینه:*
            $breakdownSb
            💰 *مبلغ نهایی قابل پرداخت:* *${PersianUtils.formatToman(unitRes.netPayable)}*
            
            💳 *اطلاعات واریز:*
            شماره کارت: `$formattedCard`
            به نام: *${settings.managerName}*
            ⏳ مهلت پرداخت: ${settings.paymentDeadline}
            
            با تشکر - مدیریت ساختمان
        """.trimIndent()
    }

    /**
     * Formats building-wide summary text for posting into the building WhatsApp / Telegram group.
     */
    fun generateBuildingGroupTextMessage(
        units: List<UnitCalculationResult>,
        expenses: List<ExpenseEntity>,
        settings: BuildingSettingsEntity
    ): String {
        val summary = CalculationEngine.calculateSummary(units, expenses)
        val formattedCard = PersianUtils.formatCardNumber(settings.managerCardNumber)

        val expSb = StringBuilder()
        for (exp in expenses) {
            expSb.append("• ${exp.title}: ${PersianUtils.formatToman(exp.amount)}\n")
        }

        val unitsSb = StringBuilder()
        for (u in units) {
            val status = if (u.isPaid) "✅ تسویه شد" else "⏳ در انتظار پرداخت"
            unitsSb.append("واحد ${PersianUtils.toPersianDigits(u.unit.unitNumber)}: ${PersianUtils.formatToman(u.netPayable)} ($status)\n")
        }

        return """
            🏢 *گزارش شارژ ماهانه ${settings.buildingName}*
            📅 دوره: *${settings.billingPeriod}*
            
            📊 *کل هزینه‌های این دوره:*
            $expSb
            مجموع کل هزینه‌ها: *${PersianUtils.formatToman(summary.totalExpenses)}*
            
            🏢 *مبالغ شارژ واحدها:*
            $unitsSb
            
            💳 *اطلاعات واریز:*
            شماره کارت: `$formattedCard`
            به نام: *${settings.managerName}*
            مهلت پرداخت: ${settings.paymentDeadline}
            
            مدیریت ساختمان ${settings.buildingName}
        """.trimIndent()
    }
}
