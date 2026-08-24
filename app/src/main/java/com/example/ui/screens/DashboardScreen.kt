package com.example.ui.screens
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.BankSmsStatus
import com.example.data.models.BuildingSettingsEntity
import com.example.engine.BuildingFinancialSummary
import com.example.engine.UnitCalculationResult
import com.example.ui.components.GlassCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils
import com.example.viewmodel.BuildingViewModel

@Composable
fun DashboardScreen(
    viewModel: BuildingViewModel,
    onOpenUnitDetail: (UnitCalculationResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val calculatedUnits by viewModel.calculatedUnits.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val latestBankSms by viewModel.latestBankSms.collectAsStateWithLifecycle()
    val bankSmsList by viewModel.allBankSms.collectAsStateWithLifecycle()
    val isDark = com.example.LocalIsDark.current

    val unreviewedSmsCount = bankSmsList.count { it.status == BankSmsStatus.PENDING }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Futuristic VisionOS Header Banner
        item {
            HeaderHeroBanner(
                settings = settings,
                summary = summary,
                onPdfClick = { viewModel.generateAndSharePdf(context) },
                onAiClick = { viewModel.setTab(4) }
            )
        }

        // Setup Required Alert
        if (settings.buildingName.isBlank() || settings.managerCardNumber.isBlank()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(SystemOrange.copy(alpha = 0.2f), SystemOrange.copy(alpha = 0.05f))))
                            .border(1.dp, SystemOrange.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = SystemOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تکمیل اطلاعات ساختمان", fontWeight = FontWeight.Bold, color = SystemOrange)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "به برنامه مدیریت شارژ خوش آمدید! لطفا قبل از هر کاری، از بخش تنظیمات نام ساختمان و شماره کارت مدیر را وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.setTab(3) }, // Go to Settings tab
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = SystemOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("رفتن به تنظیمات", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Dynamic Smart Alerts
        if (unreviewedSmsCount > 0) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                    Row(
                        modifier = Modifier.padding(16.dp).animateContentSize().fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFF59E0B))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("توجه: پیامک‌های بررسی نشده", fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                            Text("شما ${PersianUtils.toPersianDigits(unreviewedSmsCount)} پیامک بانکی دارید که هنوز ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        
        val totalDebtors = calculatedUnits.count { it.remainingDebt > 0 }
        if (totalDebtors > 0) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                    Row(
                        modifier = Modifier.padding(16.dp).animateContentSize().fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Rounded.MoneyOff, contentDescription = null, tint = Color(0xFFF43F5E))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("هشدار شارژ معوقه", fontWeight = FontWeight.Bold, color = Color(0xFFE11D48))
                            Text("تعداد ${PersianUtils.toPersianDigits(totalDebtors)} واحد هنوز بدهی خود را در این ماه تسویه نکرده‌اند.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 2. Financial Overview Cards (Glassmorphism Row)
        item {
            FinancialOverviewGrid(summary = summary)
        }

        // 3. Bank Melli SMS & Live Balance Hero Card
        item {
            BankMelliLiveCard(
                latestSms = latestBankSms,
                unreviewedCount = unreviewedSmsCount,
                accountNumber = settings.bankAccountNumber.ifBlank { "83004" },
                onOpenSmsSheet = { viewModel.openBankSmsSheet() }
            )
        }

        // 4. Quick Action Buttons Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Add Expense Button
                Button(
                    onClick = { viewModel.openAddExpense() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_expense_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
                        contentColor = if (isDark) SystemBlue else SystemBlue
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ثبت هزینه جدید", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }

                // Share to WhatsApp Group
                Button(
                    onClick = { viewModel.shareBuildingGroupSummaryMessage(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_group_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0x3010B981) else Color(0xFFE8F5E9),
                        contentColor = SystemGreen
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ارسال به گروه", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 5. Units Section Title with Quick Stats
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "لیست شارژ واحدهای ساختمان (${PersianUtils.toPersianDigits(calculatedUnits.size)} واحد)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ساکن: ${PersianUtils.toPersianDigits(summary.occupiedUnitsCount)} | خالی: ${PersianUtils.toPersianDigits(summary.vacantUnitsCount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 6. Units List
        items(calculatedUnits, key = { it.unit.unitNumber }) { unitRes ->
            UnitGlassCard(
                unitRes = unitRes,
                onClick = { onOpenUnitDetail(unitRes) },
                onTogglePaid = { viewModel.togglePaidStatus(unitRes.unit.unitNumber, unitRes.isPaid) },
                onSendSms = { viewModel.shareUnitTextMessage(context, unitRes) }
            )
        }

        item {
            Button(
                onClick = {
                    val nextUnitNum = (calculatedUnits.maxOfOrNull { it.unit.unitNumber } ?: 0) + 1
                    viewModel.addUnit(com.example.data.models.UnitEntity(unitNumber = nextUnitNum))
                },
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = SystemBlue.copy(alpha = 0.15f),
                    contentColor = SystemBlue
                ),
                elevation = null,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزودن واحد", modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("افزودن واحد جدید", fontWeight = FontWeight.Bold)
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
fun BankMelliLiveCard(
    latestSms: com.example.data.models.BankSmsEntity?,
    unreviewedCount: Int,
    accountNumber: String,
    onOpenSmsSheet: () -> Unit
) {
    val isDark = com.example.LocalIsDark.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSmsSheet() },
        cornerRadius = 12.dp
    ) {
        Column(modifier = Modifier.padding(16.dp).animateContentSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF0EA5E9)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "موجودی زنده حساب بانک ملی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "حساب: $accountNumber • سرشماره ۷۰۰۷۱۷",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (unreviewedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x30F59E0B)
                    ) {
                        Text(
                            text = "$unreviewedCount پیامک جدید",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD97706),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x200284C7)
                    ) {
                        Text(
                            text = "مدیریت پیامک‌ها",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) SystemBlue else Color(0xFF0284C7),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val balanceToman = latestSms?.balanceToman ?: 0L

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (balanceToman > 0) "${PersianUtils.formatToman(balanceToman)} تومان" else "پیامکی همگام نشده است",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (balanceToman > 0) SystemGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (latestSms != null) {
                        Text(
                            text = "آخرین تراکنش: ${latestSms.dateStr} (${latestSms.transactionTypeTitle})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HeaderHeroBanner(
    settings: BuildingSettingsEntity,
    summary: BuildingFinancialSummary,
    onPdfClick: () -> Unit,
    onAiClick: () -> Unit
) {
    val isDark = com.example.LocalIsDark.current
    val gradientColors = if (isDark) {
        listOf(
            Color(0xFF0F172A),
            Color(0xFF1E293B),
            Color(0xFF0369A1)
        )
    } else {
        listOf(
            Color(0xFF0284C7),
            Color(0xFF0369A1),
            Color(0xFF1E293B)
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 12.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = SystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = settings.buildingName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "مدیر ساختمان: ${settings.managerName} | دوره ${settings.billingPeriod}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }

                    // AI Advisor Quick Pill
                    Surface(
                        onClick = onAiClick,
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x33FFFFFF)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "مشاور هوشمند",
                                tint = SystemBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "دستیار هوشمند",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Card Number and Payment notice preview
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x24000000)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = SystemOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "شماره کارت واریز شارژ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = PersianUtils.formatCardNumber(settings.managerCardNumber),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        // PDF Action Button
                        Button(
                            onClick = onPdfClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SystemBlue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("خروجی PDF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FinancialOverviewGrid(summary: BuildingFinancialSummary) {
    val isDark = com.example.LocalIsDark.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Total Payable
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 12.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "کل شارژ قابل وصول",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = PersianUtils.formatToman(summary.totalBuildingPayable),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) SystemBlue else SystemBlue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "کل هزینه‌ها: ${PersianUtils.formatToman(summary.totalExpenses, false)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Collection Progress
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 12.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "درصد وصولی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${PersianUtils.toPersianDigits(summary.collectionPercentage.toInt())}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SystemGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = PersianUtils.formatToman(summary.totalPaidAmount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SystemGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "تسویه شده: ${PersianUtils.toPersianDigits(summary.paidUnitsCount)} از ${PersianUtils.toPersianDigits(summary.totalUnitsCount)} واحد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun UnitGlassCard(
    unitRes: UnitCalculationResult,
    onClick: () -> Unit,
    onTogglePaid: () -> Unit,
    onSendSms: () -> Unit
) {
    val isDark = com.example.LocalIsDark.current
    val unit = unitRes.unit

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 12.dp,
        onClick = onClick,
        testTag = "unit_card_${unit.unitNumber}"
    ) {
        Column(modifier = Modifier.padding(16.dp).animateContentSize()) {
            // Top Row: Unit number, Badges, Paid pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (unit.isAdmin) SystemOrange.copy(alpha = 0.2f) else SystemBlue.copy(alpha = 0.15f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianUtils.toPersianDigits(unit.unitNumber),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (unit.isAdmin) SystemOrange else if (isDark) SystemBlue else SystemBlue
                            )
                        }
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = unit.residentName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (unit.isAdmin) {
                                Spacer(modifier = Modifier.width(4.dp))
                                StatusBadge(
                                    text = "مدیر",
                                    icon = Icons.Rounded.Shield,
                                    badgeColor = SystemOrange,
                                    textColor = SystemOrange
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (unit.isOccupied) {
                                StatusBadge(
                                    text = "${PersianUtils.toPersianDigits(unit.residentCount)} نفر ساکن",
                                    icon = Icons.Rounded.People,
                                    badgeColor = SystemBlue,
                                    textColor = if (isDark) SystemBlue else SystemBlue
                                )
                            } else {
                                StatusBadge(
                                    text = "خالی از سکنه",
                                    icon = Icons.Rounded.MeetingRoom,
                                    badgeColor = Color.Gray,
                                    textColor = Color.Gray
                                )
                            }
                        }
                    }
                }

                // Payment Status Toggle
                PaymentStatusPill(
                    isPaid = unitRes.isPaid,
                    onToggle = onTogglePaid
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Middle: Expense breakdown chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0x1F38BDF8) else Color(0xFFF1F5F9),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "شارژ پایه",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = PersianUtils.formatToman(unitRes.baseCharge, false),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0x1F38BDF8) else Color(0xFFF1F5F9),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "سهم هزینه‌ها",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = PersianUtils.formatToman(unitRes.totalExpensesShare, false),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (unitRes.previousDebt > 0 || unitRes.previousCredit > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (unitRes.previousDebt > 0) SystemRed.copy(alpha = 0.12f) else SystemGreen.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = if (unitRes.previousDebt > 0) "بدهی قبلی" else "بستانکاری",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unitRes.previousDebt > 0) SystemRed else SystemGreen
                            )
                            Text(
                                text = PersianUtils.formatToman(
                                    if (unitRes.previousDebt > 0) unitRes.previousDebt else unitRes.previousCredit,
                                    false
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (unitRes.previousDebt > 0) SystemRed else SystemGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom: Total Payable & Detail link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مبلغ کل قابل پرداخت:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = PersianUtils.formatToman(unitRes.netPayable),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (unitRes.isPaid) SystemGreen else if (isDark) SystemBlue else Color(0xFF0284C7)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSendSms, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "ارسال پیامک صورتحساب",
                            tint = SystemBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowLeft,
                            contentDescription = "مشاهده و ویرایش",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
