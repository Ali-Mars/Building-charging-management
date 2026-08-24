package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.PaymentTransactionEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.PaymentStatusPill
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils
import com.example.viewmodel.BuildingViewModel
import com.example.viewmodel.PaymentFilter

@Composable
fun FinancialTrackingScreen(
    viewModel: BuildingViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val calculatedUnits by viewModel.calculatedUnits.collectAsStateWithLifecycle()
    val allPayments by viewModel.allPayments.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val filter by viewModel.paymentFilter.collectAsStateWithLifecycle()
    val isDark = com.example.LocalIsDark.current

    var activeViewTab by remember { mutableStateOf(0) } // 0: Units Status, 1: Transaction History

    val filteredUnits = when (filter) {
        PaymentFilter.ALL -> calculatedUnits
        PaymentFilter.PAID -> calculatedUnits.filter { it.isPaid }
        PaymentFilter.UNPAID -> calculatedUnits.filter { !it.isPaid }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracking_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Summary Banner
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "وضعیت وصولی‌های این ماه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${PersianUtils.toPersianDigits(summary.paidUnitsCount)} واحد تسویه شده | ${PersianUtils.toPersianDigits(summary.unpaidUnitsCount)} واحد بدهکار",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SystemGreen.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "${PersianUtils.toPersianDigits(summary.collectionPercentage.toInt())}% وصول",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SystemGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0x1F10B981) else Color(0xFFDCFCE7),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = "مجموع واریزی‌ها", style = MaterialTheme.typography.labelSmall, color = SystemGreen)
                                Text(text = PersianUtils.formatToman(summary.totalPaidAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SystemGreen)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0x1FF43F5E) else Color(0xFFFFE4E6),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = "مانده مطالبات", style = MaterialTheme.typography.labelSmall, color = SystemRed)
                                Text(text = PersianUtils.formatToman(summary.totalUnpaidAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SystemRed)
                            }
                        }
                    }

                    if (summary.totalExcessCredit > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SystemOrange.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "مجموع بستانکاری اضافه (پیش‌پرداخت ماه‌های آتی):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SystemOrange
                                )
                                Text(
                                    text = PersianUtils.formatToman(summary.totalExcessCredit),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SystemOrange
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Action Header (+ Record Payment, Bank SMS, and Period History)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.openPaymentSheet() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("record_payment_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SystemGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت واریزی جدید", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { viewModel.openBankSmsSheet() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_bank_sms_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("پیامک‌های بانک (۸۳۰۰۴)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 3. View Switch Tabs (وضعیت واحدها vs تاریخچه واریزی‌ها)
        item {
            IosSegmentedControl(
                items = listOf("وضعیت شارژ واحدها (${PersianUtils.toPersianDigits(calculatedUnits.size)})", "تاریخچه تراکنش‌ها (${PersianUtils.toPersianDigits(allPayments.size)})"),
                selectedIndex = activeViewTab,
                onItemSelected = { activeViewTab = it },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeViewTab == 0) {
            // Filter Segmented Control for Units
            item {
                val filterItems = PaymentFilter.values().map { it.titlePersian }
                IosSegmentedControl(
                    items = filterItems,
                    selectedIndex = filter.ordinal,
                    onItemSelected = { index ->
                        viewModel.setPaymentFilter(PaymentFilter.values()[index])
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Mark All Paid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.markAllUnitsPaid(true) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تسویه همه", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { viewModel.markAllUnitsPaid(false) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حالت پرداخت‌نشده", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Units List
            items(filteredUnits, key = { it.unit.unitNumber }) { unitRes ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 12.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (unitRes.isPaid) SystemGreen.copy(alpha = 0.15f) else SystemRed.copy(alpha = 0.15f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = PersianUtils.toPersianDigits(unitRes.unit.unitNumber),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (unitRes.isPaid) SystemGreen else SystemRed
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = unitRes.unit.residentName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "شارژ این ماه: ${PersianUtils.formatToman(unitRes.netPayable)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.openPaymentSheet(unitRes.unit.unitNumber) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.CreditCard, contentDescription = "ثبت واریز", tint = SystemGreen, modifier = Modifier.size(20.dp))
                                }

                                IconButton(
                                    onClick = { viewModel.shareUnitTextMessage(context, unitRes) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Share, contentDescription = "ارسال فیش", tint = SystemBlue, modifier = Modifier.size(18.dp))
                                }

                                PaymentStatusPill(
                                    isPaid = unitRes.isPaid,
                                    onToggle = { viewModel.togglePaidStatus(unitRes.unit.unitNumber, unitRes.isPaid) }
                                )
                            }
                        }

                        // Status Info Bar
                        if (unitRes.totalPaidInPeriod > 0 || unitRes.excessCredit > 0 || unitRes.remainingDebt > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (unitRes.totalPaidInPeriod > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SystemGreen.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "واریزی: ${PersianUtils.formatToman(unitRes.totalPaidInPeriod, false)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SystemGreen,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (unitRes.excessCredit > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SystemOrange.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "بستانکار: +${PersianUtils.formatToman(unitRes.excessCredit, false)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SystemOrange,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                } else if (unitRes.remainingDebt > 0 && !unitRes.isPaid) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SystemRed.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "مانده بدهی: ${PersianUtils.formatToman(unitRes.remainingDebt, false)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SystemRed,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Transaction History Tab
            if (allPayments.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "هنوز هیچ تراکنش واریزی ثبت نشده است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "با دکمه «ثبت واریزی جدید» می‌توانید واریزی‌ها را به همراه تاریخ، شماره پیگیری و توضیحات ثبت کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(allPayments, key = { it.id }) { payment ->
                    PaymentTransactionCard(
                        payment = payment,
                        onDelete = { viewModel.deletePayment(payment) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
fun PaymentTransactionCard(
    payment: PaymentTransactionEntity,
    onDelete: () -> Unit
) {
    val isDark = com.example.LocalIsDark.current

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 12.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SystemGreen.copy(alpha = 0.15f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianUtils.toPersianDigits(payment.unitNumber),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SystemGreen
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "واحد ${PersianUtils.toPersianDigits(payment.unitNumber)} ${if (payment.payerName.isNotBlank()) "(${payment.payerName})" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "تاریخ: ${PersianUtils.toPersianDigits(payment.paymentDate)} | روش: ${payment.paymentMethod}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = PersianUtils.formatToman(payment.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SystemGreen
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف تراکنش",
                            tint = SystemRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (payment.trackingCode.isNotBlank() || payment.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0x1FFFFFFF) else Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        if (payment.trackingCode.isNotBlank()) {
                            Text(
                                text = "کد پیگیری: ${PersianUtils.toPersianDigits(payment.trackingCode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (payment.note.isNotBlank()) {
                            Text(
                                text = "بابت: ${payment.note}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
