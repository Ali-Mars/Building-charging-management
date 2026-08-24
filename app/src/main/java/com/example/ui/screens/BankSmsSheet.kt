package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.LocalIsDark
import com.example.data.models.BankSmsEntity
import com.example.data.models.BankSmsStatus
import com.example.data.models.ExpenseCategory
import com.example.data.models.ExpenseDivisionRule
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemRed
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils
import com.example.viewmodel.BuildingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankSmsSheet(
    viewModel: BuildingViewModel,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current
    val isDark = LocalIsDark.current
    val bankSmsList by viewModel.allBankSms.collectAsStateWithLifecycle()
    val latestSms by viewModel.latestBankSms.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val calculatedUnits by viewModel.calculatedUnits.collectAsStateWithLifecycle()

    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var selectedSmsForUnitPayment by remember { mutableStateOf<BankSmsEntity?>(null) }
    var selectedSmsForExpense by remember { mutableStateOf<BankSmsEntity?>(null) }
    var isTestSmsDialogOpen by remember { mutableStateOf(false) }

    // SMS Permission Request Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.syncBankSms(context) { newCount ->
                Toast.makeText(
                    context,
                    if (newCount > 0) "$newCount پیامک جدید بانک ملی همگام‌سازی شد." else "پیامک جدیدی یافت نشد.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                "برای خواندن خودکار پیامک‌های بانک ملی به دسترسی پیامک نیاز است.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val filteredList = when (selectedFilterIndex) {
        1 -> bankSmsList.filter { it.status == BankSmsStatus.PENDING }
        2 -> bankSmsList.filter { it.status == BankSmsStatus.UNIT_PAYMENT }
        3 -> bankSmsList.filter { it.status == BankSmsStatus.BUILDING_EXPENSE }
        4 -> bankSmsList.filter { it.status == BankSmsStatus.IGNORED }
        else -> bankSmsList
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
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
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "پیامک‌های بانکی و موجودی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "بانک ملی • حساب ${settings.bankAccountNumber.ifBlank { "83004" }} • سرشماره ${settings.bankSmsSender.ifBlank { "+98700717" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_bank_sms")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "بستن",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Balance & Account Hero Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                ),
                border = BorderStroke(1.dp, if (isDark) Color(0x3038BDF8) else Color(0x300284C7))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "موجودی زنده حساب (بر اساس آخرین پیامک)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x200284C7)
                        ) {
                            Text(
                                text = "حساب ۸۳۰۰۴",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) SystemBlue else Color(0xFF0284C7),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val balanceToman = latestSms?.balanceToman ?: 0L
                    val balanceRial = latestSms?.balanceRial ?: 0L

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = if (balanceToman > 0) "${PersianUtils.formatToman(balanceToman)} تومان" else "هنوز پیامکی خوانده نشده",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (balanceToman > 0) SystemGreen else MaterialTheme.colorScheme.onSurface
                            )
                            if (balanceRial > 0) {
                                Text(
                                    text = "معادل ${PersianUtils.formatAmountWithCommas(balanceRial)} ریال",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (latestSms != null) {
                            Text(
                                text = latestSms?.dateStr ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.READ_SMS
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasPermission) {
                                    viewModel.syncBankSms(context) { count ->
                                        Toast.makeText(
                                            context,
                                            if (count > 0) "$count پیامک جدید دریافت شد" else "تمام پیامک‌ها همگام هستند",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.READ_SMS)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_sync_sms"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0284C7)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "خواندن پیامک‌ها", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { isTestSmsDialogOpen = true },
                            modifier = Modifier.testTag("btn_add_test_sms"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "تست پیامک")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Filter Chips
            val filterOptions = listOf(
                "همه (${bankSmsList.size})",
                "در انتظار (${bankSmsList.count { it.status == BankSmsStatus.PENDING }})",
                "واریزی واحد (${bankSmsList.count { it.status == BankSmsStatus.UNIT_PAYMENT }})",
                "هزینه (${bankSmsList.count { it.status == BankSmsStatus.BUILDING_EXPENSE }})",
                "شخصی (${bankSmsList.count { it.status == BankSmsStatus.IGNORED }})"
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterOptions.size) { index ->
                    FilterChip(
                        selected = selectedFilterIndex == index,
                        onClick = { selectedFilterIndex = index },
                        label = {
                            Text(
                                text = filterOptions[index],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selectedFilterIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isDark) Color(0x3338BDF8) else Color(0x200284C7),
                            selectedLabelColor = if (isDark) SystemBlue else Color(0xFF0284C7)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Transactions List
            if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (bankSmsList.isEmpty()) "هنوز پیامکی از سرشماره ۷۰۰۷۱۷ ثبت نشده است.\nدکمه «خواندن پیامک‌ها» یا «تست پیامک» را بزنید." else "تراکنشی در این دسته‌بندی یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredList, key = { it.id }) { sms ->
                        BankSmsItemCard(
                            sms = sms,
                            onAssignUnit = { selectedSmsForUnitPayment = sms },
                            onAssignExpense = { selectedSmsForExpense = sms },
                            onMarkIgnored = {
                                viewModel.classifySmsAsIgnored(sms)
                                Toast.makeText(context, "به عنوان مبلغ شخصی ثبت شد", Toast.LENGTH_SHORT).show()
                            },
                            onResetStatus = { viewModel.resetSmsStatus(sms) },
                            onDelete = { viewModel.deleteBankSms(sms) }
                        )
                    }
                }
            }
        }
    }

    // Modal Dialog: Assign SMS to Unit Payment
    selectedSmsForUnitPayment?.let { sms ->
        AssignToUnitDialog(
            sms = sms,
            units = calculatedUnits.map { it.unit },
            onDismiss = { selectedSmsForUnitPayment = null },
            onConfirm = { unitNumber, payerName, note ->
                viewModel.classifySmsAsUnitPayment(sms, unitNumber, payerName, note)
                selectedSmsForUnitPayment = null
                Toast.makeText(context, "واریزی برای واحد $unitNumber ثبت شد.", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Modal Dialog: Assign SMS to Expense
    selectedSmsForExpense?.let { sms ->
        AssignToExpenseDialog(
            sms = sms,
            onDismiss = { selectedSmsForExpense = null },
            onConfirm = { title, category, rule, isCovered ->
                viewModel.classifySmsAsBuildingExpense(sms, title, category, rule, isCovered)
                selectedSmsForExpense = null
                Toast.makeText(context, "هزینه «$title» ثبت شد.", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Modal Dialog: Add Manual / Test SMS
    if (isTestSmsDialogOpen) {
        AddTestSmsDialog(
            defaultAccount = settings.bankAccountNumber.ifBlank { "83004" },
            onDismiss = { isTestSmsDialogOpen = false },
            onConfirm = { smsText ->
                viewModel.addManualSampleBankSms(smsText)
                isTestSmsDialogOpen = false
                Toast.makeText(context, "پیامک نمونه با موفقیت ثبت شد.", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun BankSmsItemCard(
    sms: BankSmsEntity,
    onAssignUnit: () -> Unit,
    onAssignExpense: () -> Unit,
    onMarkIgnored: () -> Unit,
    onResetStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalIsDark.current
    var isExpanded by remember { mutableStateOf(false) }

    val statusBg = when (sms.status) {
        BankSmsStatus.PENDING -> if (isDark) Color(0x30F59E0B) else Color(0x20F59E0B)
        BankSmsStatus.UNIT_PAYMENT -> if (isDark) Color(0x3010B981) else Color(0x2010B981)
        BankSmsStatus.BUILDING_EXPENSE -> if (isDark) Color(0x300284C7) else Color(0x200284C7)
        BankSmsStatus.IGNORED -> if (isDark) Color(0x3064748B) else Color(0x2064748B)
    }

    val statusTextColor = when (sms.status) {
        BankSmsStatus.PENDING -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        BankSmsStatus.UNIT_PAYMENT -> SystemGreen
        BankSmsStatus.BUILDING_EXPENSE -> if (isDark) SystemBlue else Color(0xFF0284C7)
        BankSmsStatus.IGNORED -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    }

    val statusText = when (sms.status) {
        BankSmsStatus.PENDING -> "در انتظار بررسی"
        BankSmsStatus.UNIT_PAYMENT -> "واریزی واحد ${sms.assignedUnitNumber ?: ""}"
        BankSmsStatus.BUILDING_EXPENSE -> "هزینه ساختمان"
        BankSmsStatus.IGNORED -> "شخصی (محاسبه نشود)"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF1E293B) else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (sms.status == BankSmsStatus.PENDING) Color(0x40F59E0B) else if (isDark) Color(0x2038BDF8) else Color(0x200284C7)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                            .background(if (sms.isDeposit) Color(0x2010B981) else Color(0x20EF4444)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (sms.isDeposit) "+" else "-",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (sms.isDeposit) SystemGreen else SystemRed
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = sms.transactionTypeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = sms.dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    val amtToman = if (sms.amountToman > 0) sms.amountToman else (sms.amountRial / 10L)
                    Text(
                        text = "${if (sms.isDeposit) "+" else "-"}${PersianUtils.formatToman(amtToman)} ت",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (sms.isDeposit) SystemGreen else SystemRed
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTextColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Expanded details & action buttons
            AnimatedVisibility(visible = isExpanded || sms.status == BankSmsStatus.PENDING) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    // Raw SMS Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = sms.rawBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 3 Actions: Unit Payment / Building Expense / Ignored
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Action 1: Unit Payment
                        Button(
                            onClick = onAssignUnit,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SystemGreen
                            )
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("واریز واحد", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Action 2: Expense
                        Button(
                            onClick = onAssignExpense,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0284C7)
                            )
                        ) {
                            Icon(Icons.Rounded.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("هزینه", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Action 3: Ignored (Personal)
                        OutlinedButton(
                            onClick = onMarkIgnored,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("شخصی", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (sms.status != BankSmsStatus.PENDING) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onResetStatus) {
                                Text("بازنشانی به حالت بررسی", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = onDelete) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "حذف پیامک",
                                    tint = SystemRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssignToUnitDialog(
    sms: BankSmsEntity,
    units: List<com.example.data.models.UnitEntity>,
    onDismiss: () -> Unit,
    onConfirm: (unitNumber: Int, payerName: String, note: String) -> Unit
) {
    var selectedUnitNumber by remember { mutableIntStateOf(sms.assignedUnitNumber ?: 1) }
    var payerName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val amtToman = if (sms.amountToman > 0) sms.amountToman else (sms.amountRial / 10L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ثبت واریزی پیامک برای واحد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "مبلغ واریزی: ${PersianUtils.formatToman(amtToman)} تومان",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = SystemGreen
                )
                Text(
                    text = "تاریخ: ${sms.dateStr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "انتخاب واحد واریزکننده:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(units.size) { idx ->
                        val u = units[idx]
                        val isSelected = selectedUnitNumber == u.unitNumber
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) SystemGreen else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clickable {
                                    selectedUnitNumber = u.unitNumber
                                    payerName = u.residentName
                                }
                        ) {
                            Text(
                                text = "واحد ${u.unitNumber}",
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = payerName,
                    onValueChange = { payerName = it },
                    label = { Text("نام واریزکننده (اختیاری)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیحات (اختیاری)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedUnitNumber, payerName, note) },
                colors = ButtonDefaults.buttonColors(containerColor = SystemGreen)
            ) {
                Text("ثبت قطعی واریزی", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun AssignToExpenseDialog(
    sms: BankSmsEntity,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: ExpenseCategory, rule: ExpenseDivisionRule, isCovered: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(sms.transactionTypeTitle) }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.OTHER) }
    var selectedRule by remember { mutableStateOf(ExpenseDivisionRule.ALL_UNITS_EQUAL) }

    val amtToman = if (sms.amountToman > 0) sms.amountToman else (sms.amountRial / 10L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ثبت پیامک به عنوان هزینه ساختمان",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "مبلغ هزینه: ${PersianUtils.formatToman(amtToman)} تومان",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0284C7)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان هزینه (مثلا قبض گاز، نظافت، تعمیر آسانسور)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "دسته‌بندی هزینه:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ExpenseCategory.entries) { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) Color(0xFF0284C7) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat.titlePersian,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedCategory, selectedRule, false) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
            ) {
                Text("ثبت هزینه", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun AddTestSmsDialog(
    defaultAccount: String = "83004",
    onDismiss: () -> Unit,
    onConfirm: (smsText: String) -> Unit
) {
    var smsText by remember {
        mutableStateOf(
            "بانك ملي ايران\nانتقال:9,921,520+\nحساب:$defaultAccount\nمانده:173,627,238\n0601-17:39"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "افزودن پیامک آزمایشی بانک ملی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "متن پیامک بانک ملی را وارد یا ویرایش نمایید (حتما باید شامل حساب $defaultAccount باشد):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = smsText,
                    onValueChange = { smsText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(smsText) }) {
                Text("افزودن پیامک")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
