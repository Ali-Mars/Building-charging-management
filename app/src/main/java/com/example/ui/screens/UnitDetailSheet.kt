package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import com.example.engine.UnitCalculationResult
import com.example.ui.components.GlassCard
import com.example.ui.components.IosStepper
import com.example.ui.components.IosSwitchRow
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils
import com.example.viewmodel.BuildingViewModel
import org.json.JSONArray
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitDetailSheet(
    unitResult: UnitCalculationResult,
    viewModel: BuildingViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = com.example.LocalIsDark.current
    val unit = unitResult.unit

    // Sub-tab selection: 0: Profile & Specs, 1: Payment History, 2: Past Periods History, 3: Detailed Breakdown
    var selectedSubTab by remember { mutableIntStateOf(0) }

    // Editable state fields
    var residentCount by remember(unit) { mutableIntStateOf(unit.residentCount) }
    var isOccupied by remember(unit) { mutableStateOf(unit.isOccupied) }
    var isAdmin by remember(unit) { mutableStateOf(unit.isAdmin) }
    var residentName by remember(unit) { mutableStateOf(unit.residentName) }
    var phoneNumber by remember(unit) { mutableStateOf(unit.phoneNumber) }
    var areaM2Str by remember(unit) { mutableStateOf(unit.areaM2.toString()) }
    var floorNumberStr by remember(unit) { mutableStateOf(unit.floorNumber.toString()) }
    var parkingCount by remember(unit) { mutableIntStateOf(unit.parkingCount) }
    var customRatioStr by remember(unit) { mutableStateOf(unit.customRatio.toString()) }
    var previousDebtStr by remember(unit) { mutableStateOf(if (unit.previousDebt > 0) unit.previousDebt.toString() else "") }
    var previousCreditStr by remember(unit) { mutableStateOf(if (unit.previousCredit > 0) unit.previousCredit.toString() else "") }
    var note by remember(unit) { mutableStateOf(unit.note) }

    // Dialog state for full-screen receipt preview
    var previewReceiptPath by remember { mutableStateOf<String?>(null) }
    var paymentToDelete by remember { mutableStateOf<PaymentTransactionEntity?>(null) }

    // Flows
    val allPayments by viewModel.allPayments.collectAsState()
    val allPeriodArchives by viewModel.allPeriodArchives.collectAsState()

    val unitPayments = remember(allPayments, unit.unitNumber) {
        allPayments.filter { it.unitNumber == unit.unitNumber }.sortedByDescending { it.timestamp }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF0F172A) else Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF64748B))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .testTag("unit_detail_sheet")
        ) {
            // Header Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (unit.isAdmin) SystemOrange.copy(alpha = 0.2f) else SystemBlue.copy(alpha = 0.15f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianUtils.toPersianDigits(unit.unitNumber),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (unit.isAdmin) SystemOrange else if (isDark) SystemBlue else SystemBlue
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "پروفایل واحد ${PersianUtils.toPersianDigits(unit.unitNumber)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (unit.isAdmin) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SystemOrange.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "مدیر ساختمان",
                                        color = SystemOrange,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (unit.residentName.isNotBlank()) unit.residentName else "مالک / ساکن ثبت‌نشده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    // Quick PDF Export button
                    IconButton(
                        onClick = { viewModel.generateAndShareUnitPdf(context, unitResult) }
                    ) {
                        Icon(imageVector = Icons.Rounded.PictureAsPdf, contentDescription = "خروجی PDF واحد", tint = SystemBlue)
                    }

                    // Quick Call button if phone exists
                    if (unit.phoneNumber.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${unit.phoneNumber}"))
                                context.startActivity(intent)
                            }
                        ) {
                            Icon(imageVector = Icons.Rounded.Call, contentDescription = "تماس", tint = SystemGreen)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "بستن")
                    }
                }
            }

            // Quick Status Summary Box
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "وضعیت مالی دوره جاری:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (unitResult.isPaid) "تسویه کامل (${PersianUtils.formatToman(unitResult.totalPaidInPeriod)} واریزی)" else "بدهکار (${PersianUtils.formatToman(unitResult.remainingDebt)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (unitResult.isPaid) SystemGreen else SystemRed
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.openPaymentSheet(unit.unitNumber)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SystemGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ ثبت واریزی", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sub-Tabs Header
            PrimaryTabRow(
                selectedTabIndex = selectedSubTab,
                containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("مشخصات و متراژ", fontSize = 11.sp, fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("تاریخچه واریزی (${PersianUtils.toPersianDigits(unitPayments.size)})", fontSize = 11.sp, fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedSubTab == 2,
                    onClick = { selectedSubTab = 2 },
                    text = { Text("سوابق دوره‌ها", fontSize = 11.sp, fontWeight = if (selectedSubTab == 2) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedSubTab == 3,
                    onClick = { selectedSubTab = 3 },
                    text = { Text("ریز محاسبات", fontSize = 11.sp, fontWeight = if (selectedSubTab == 3) FontWeight.Bold else FontWeight.Normal) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedSubTab) {
                // ==================== TAB 0: PROFILE & SPECS ====================
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // 1. Basic Resident Info Card
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "اطلاعات مالک و ساکن",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = residentName,
                                    onValueChange = { residentName = it },
                                    label = { Text("نام و نام‌خانوادگی ساکن / مالک") },
                                    leadingIcon = { Icon(imageVector = Icons.Rounded.Person, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = phoneNumber,
                                    onValueChange = { phoneNumber = it },
                                    label = { Text("شماره تماس همراه (جهت پیامک و تماس)") },
                                    leadingIcon = { Icon(imageVector = Icons.Rounded.Phone, contentDescription = null) },
                                    trailingIcon = {
                                        if (phoneNumber.isNotBlank()) {
                                            Row {
                                                IconButton(onClick = {
                                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phoneNumber"))
                                                    context.startActivity(intent)
                                                }) {
                                                    Icon(imageVector = Icons.Rounded.Message, contentDescription = "پیامک", tint = SystemBlue)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true
                                )
                            }
                        }

                        // 2. Physical & Architectural Specs (Area, Floor, Parking, Ratio)
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "مشخصات فنی، متراژ و پارکینگ واحد",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = areaM2Str,
                                        onValueChange = { areaM2Str = it },
                                        label = { Text("متراژ (متر مربع)") },
                                        leadingIcon = { Icon(imageVector = Icons.Rounded.Straighten, contentDescription = null) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = floorNumberStr,
                                        onValueChange = { floorNumberStr = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("شماره طبقه") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Parking Count Stepper
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "تعداد پارکینگ: ${PersianUtils.toPersianDigits(parkingCount)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        IosStepper(
                                            value = parkingCount,
                                            onValueChange = { parkingCount = it },
                                            minValue = 0,
                                            maxValue = 10
                                        )
                                    }

                                    // Custom Ratio Input
                                    OutlinedTextField(
                                        value = customRatioStr,
                                        onValueChange = { customRatioStr = it },
                                        label = { Text("ضریب تسهیم (پیش‌فرض: ۱)") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true
                                    )
                                }
                            }
                        }

                        // 3. Occupancy, Resident Count & Admin Status
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                IosSwitchRow(
                                    title = "وضعیت سکونت واحد",
                                    subtitle = if (isOccupied) "واحد دارای سکنه است (شارژ کامل)" else "واحد تخلیه / خالی از سکنه (شارژ پایه خالی)",
                                    checked = isOccupied,
                                    onCheckedChange = { checked ->
                                        isOccupied = checked
                                        if (!checked) residentCount = 0
                                        else if (residentCount == 0) residentCount = 1
                                    }
                                )

                                if (isOccupied) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = if (isDark) Color(0x22FFFFFF) else Color(0x15000000))
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "تعداد نفرات ساکن",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "مبنای تقسیم هزینه‌های نفری (آب، گاز)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IosStepper(
                                            value = residentCount,
                                            onValueChange = { residentCount = it },
                                            minValue = 1,
                                            maxValue = 15
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = if (isDark) Color(0x22FFFFFF) else Color(0x15000000))
                                Spacer(modifier = Modifier.height(10.dp))

                                IosSwitchRow(
                                    title = "واحد مدیر ساختمان",
                                    subtitle = if (isAdmin) "این واحد متعلق به مدیر ساختمان است (معاف از شارژ پایه)" else "واحد عادی ساختمانی",
                                    checked = isAdmin,
                                    onCheckedChange = { isAdmin = it }
                                )
                            }
                        }

                        // 4. Past Balances (Debt & Credit)
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "مانده مالی دوره‌های گذشته",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = previousDebtStr,
                                        onValueChange = { previousDebtStr = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("بدهی قبلی (تومان)") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("debt_input"),
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SystemRed,
                                            unfocusedBorderColor = if (isDark) Color(0x33F43F5E) else Color(0xFFFECDD3)
                                        )
                                    )

                                    OutlinedTextField(
                                        value = previousCreditStr,
                                        onValueChange = { previousCreditStr = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("بستانکاری قبلی (تومان)") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("credit_input"),
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SystemGreen,
                                            unfocusedBorderColor = if (isDark) Color(0x3310B981) else Color(0xFFA7F3D0)
                                        )
                                    )
                                }
                            }
                        }

                        // 5. Notes & Observations
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "توضیحات و یادداشت اختصاصی واحد",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text("یادداشت (مثلاً: مستأجر تا پایان آبان)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }

                        // Save Button
                        Button(
                            onClick = {
                                val debt = previousDebtStr.toLongOrNull() ?: 0L
                                val credit = previousCreditStr.toLongOrNull() ?: 0L
                                val area = areaM2Str.toDoubleOrNull() ?: 100.0
                                val floor = floorNumberStr.toIntOrNull() ?: 1
                                val ratio = customRatioStr.toDoubleOrNull() ?: 1.0

                                val updated = unit.copy(
                                    residentCount = residentCount,
                                    isOccupied = isOccupied,
                                    isAdmin = isAdmin,
                                    residentName = residentName.ifBlank { "واحد ${unit.unitNumber}" },
                                    phoneNumber = phoneNumber,
                                    areaM2 = area,
                                    floorNumber = floor,
                                    parkingCount = parkingCount,
                                    customRatio = ratio,
                                    previousDebt = debt,
                                    previousCredit = credit,
                                    note = note
                                )
                                viewModel.updateUnit(updated)
                                Toast.makeText(context, "اطلاعات و پروفایل واحد ${unit.unitNumber} ذخیره شد", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_unit_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SystemBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ذخیره کلیه مشخصات و پروفایل واحد", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                // ==================== TAB 1: PAYMENT HISTORY & RECEIPTS ====================
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (unitPayments.isEmpty()) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "هیچ واریزی برای واحد ${PersianUtils.toPersianDigits(unit.unitNumber)} ثبت نشده است.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { viewModel.openPaymentSheet(unit.unitNumber) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SystemGreen, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ثبت اولین واریزی این واحد", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            unitPayments.forEach { p ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = SystemGreen.copy(alpha = 0.15f),
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CreditCard,
                                                            contentDescription = null,
                                                            tint = SystemGreen,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = PersianUtils.formatToman(p.amount),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SystemGreen
                                                    )
                                                    Text(
                                                        text = "تاریخ: ${p.paymentDate} | ${p.paymentMethod}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = { paymentToDelete = p }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "حذف پرداخت",
                                                    tint = SystemRed.copy(alpha = 0.8f)
                                                )
                                            }
                                        }

                                        if (p.trackingCode.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "کد پیگیری: ${p.trackingCode}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        if (p.payerName.isNotBlank()) {
                                            Text(
                                                text = "واریز کننده: ${p.payerName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        if (p.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "بابت: ${p.note}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        // Receipt Image preview thumbnail
                                        if (p.receiptImagePath.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                onClick = { previewReceiptPath = p.receiptImagePath },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(imageVector = Icons.Rounded.Image, contentDescription = null, tint = SystemBlue, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(text = "مشاهده تصویر فاکتور/رسید", style = MaterialTheme.typography.labelSmall, color = SystemBlue)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== TAB 2: ARCHIVED PERIODS HISTORY ====================
                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (allPeriodArchives.isEmpty()) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "هنوز هیچ دوره ماهانه‌ای بایگانی نشده است.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "در پایان هر ماه با زدن دکمه «بستن دوره و شروع ماه جدید»، سوابق این واحد در اینجا ثبت می‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            allPeriodArchives.forEach { arc ->
                                // Parse this unit's archived state if present
                                val unitArchivedJson = try {
                                    val arr = JSONArray(arc.unitsJson)
                                    var found: org.json.JSONObject? = null
                                    for (i in 0 until arr.length()) {
                                        val obj = arr.getJSONObject(i)
                                        if (obj.optInt("unitNumber") == unit.unitNumber) {
                                            found = obj
                                            break
                                        }
                                    }
                                    found
                                } catch (e: Exception) {
                                    null
                                }

                                if (unitArchivedJson != null) {
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 12.dp
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "دوره: ${arc.periodName}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) SystemBlue else SystemBlue
                                                )
                                                val isUnitPaid = unitArchivedJson.optBoolean("isPaid", false)
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isUnitPaid) SystemGreen.copy(alpha = 0.15f) else SystemRed.copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = if (isUnitPaid) "تسویه‌شده" else "بدهکار",
                                                        color = if (isUnitPaid) SystemGreen else SystemRed,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "مبلغ شارژ دوره:", style = MaterialTheme.typography.bodySmall)
                                                Text(text = PersianUtils.formatToman(unitArchivedJson.optLong("netPayable")), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "واریزی ثبت‌شده:", style = MaterialTheme.typography.bodySmall)
                                                Text(text = PersianUtils.formatToman(unitArchivedJson.optLong("totalPaidInPeriod")), style = MaterialTheme.typography.bodySmall, color = SystemGreen, fontWeight = FontWeight.SemiBold)
                                            }

                                            if (unitArchivedJson.optLong("remainingDebt") > 0) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(text = "مانده بدهی انتقال‌یافته:", style = MaterialTheme.typography.bodySmall, color = SystemRed)
                                                    Text(text = PersianUtils.formatToman(unitArchivedJson.optLong("remainingDebt")), style = MaterialTheme.typography.bodySmall, color = SystemRed, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== TAB 3: DETAILED BREAKDOWN ====================
                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "ریز تفکیک و محاسبات شارژ این دوره",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Base Charge
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "شارژ پایه (${if (unit.isAdmin) "مدیر" else if (isOccupied) "ساکن" else "خالی"})", style = MaterialTheme.typography.bodyMedium)
                                    Text(text = PersianUtils.formatToman(unitResult.baseCharge), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }

                                // Expense shares
                                unitResult.expenseShares.forEach { exp ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (exp.isCoveredByBaseCharge) {
                                                "سهم ${exp.title} (پوشش با شارژ پایه)"
                                            } else {
                                                "سهم ${exp.title} (${PersianUtils.getPersianRuleName(exp.rule.name)})"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (exp.isCoveredByBaseCharge) SystemGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (exp.isCoveredByBaseCharge) "۰ تومان" else PersianUtils.formatToman(exp.unitShareAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (exp.isCoveredByBaseCharge) SystemGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                if (unitResult.previousDebt > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "بدهی دوره‌های گذشته (+)", style = MaterialTheme.typography.bodyMedium, color = SystemRed)
                                        Text(text = "+ ${PersianUtils.formatToman(unitResult.previousDebt)}", style = MaterialTheme.typography.bodyMedium, color = SystemRed, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (unitResult.previousCredit > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "بستانکاری دوره‌های گذشته (-)", style = MaterialTheme.typography.bodyMedium, color = SystemGreen)
                                        Text(text = "- ${PersianUtils.formatToman(unitResult.previousCredit)}", style = MaterialTheme.typography.bodyMedium, color = SystemGreen, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = if (isDark) Color(0x3364748B) else Color(0xFFE2E8F0))
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "مبلغ نهایی قابل پرداخت:",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = PersianUtils.formatToman(unitResult.netPayable),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) SystemBlue else SystemBlue
                                    )
                                }
                            }
                        }

                        // PDF Statement Export Button (Primary)
                        Button(
                            onClick = { viewModel.generateAndShareUnitPdf(context, unitResult) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SystemBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("دریافت و ارسال PDF صورت‌حساب واحد", fontWeight = FontWeight.Bold)
                        }

                        // Send Statement Text Message Button (Secondary)
                        Button(
                            onClick = { viewModel.shareUnitTextMessage(context, unitResult) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                                contentColor = if (isDark) SystemBlue else SystemBlue
                            )
                        ) {
                            Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ارسال متن صورت‌حساب (پیامک / پیام‌رسان)", fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        TextButton(
                            onClick = {
                                viewModel.deleteUnit(unit.unitNumber)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف واحد", tint = SystemRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("حذف این واحد از ساختمان", color = SystemRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    // Full-screen Receipt Image Dialog
    previewReceiptPath?.let { path ->
        Dialog(onDismissRequest = { previewReceiptPath = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) Color(0xFF0F172A) else Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "تصویر رسید واریزی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { previewReceiptPath = null }) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = "بستن")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val file = File(path)
                    if (file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "رسید واریزی",
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("فایل تصویر یافت نشد.", color = SystemRed)
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    paymentToDelete?.let { payment ->
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = { Text("حذف تراکنش واریزی") },
            text = { Text("آیا از حذف این واریزی به مبلغ ${PersianUtils.formatToman(payment.amount)} اطمینان دارید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePayment(payment)
                        paymentToDelete = null
                        Toast.makeText(context, "واریزی حذف شد", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("حذف", color = SystemRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}
