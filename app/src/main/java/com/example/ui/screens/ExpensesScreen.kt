package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Elevator
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.ExpenseCategory
import com.example.data.models.ExpenseDivisionRule
import com.example.data.models.ExpenseEntity
import com.example.engine.CalculationEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.IosSwitchRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils
import com.example.viewmodel.BuildingViewModel

@Composable
fun ExpensesScreen(
    viewModel: BuildingViewModel,
    modifier: Modifier = Modifier
) {
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val allUnits by viewModel.allUnits.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val totalExpensesAmount = expenses.sumOf { it.amount }
    val isDark = com.example.LocalIsDark.current

    val isSheetOpen by viewModel.isExpenseSheetOpen.collectAsStateWithLifecycle()
    val editingExpense by viewModel.editingExpense.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("expenses_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Summary Card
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
                                text = "مجموع هزینه‌های ماه جاری",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = PersianUtils.formatToman(totalExpensesAmount),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) SystemBlue else SystemBlue
                            )
                        }

                        Button(
                            onClick = { viewModel.openAddExpense() },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SystemBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("add_expense_fab")
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("هزینه جدید", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "قوانین تسهیم هزینه‌ها به صورت پویا (مساوی همه، فقط ساکنین، یا نفری) اعمال می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Expenses List Header
        item {
            Text(
                text = "لیست فاکتورها و هزینه‌های دوره (${PersianUtils.toPersianDigits(expenses.size)} مورد)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 3. Expenses Items
        items(expenses, key = { it.id }) { expense ->
            ExpenseItemCard(
                expense = expense,
                allUnitsCount = allUnits.size,
                occupiedUnitsCount = allUnits.count { it.isOccupied },
                totalResidentsCount = allUnits.sumOf { if (it.isOccupied) it.residentCount else 0 },
                adminUnitNumber = settings.adminUnitNumber,
                onEdit = { viewModel.openEditExpense(expense) },
                onDelete = { viewModel.deleteExpense(expense) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    if (isSheetOpen) {
        AddEditExpenseSheet(
            expense = editingExpense,
            onSave = { viewModel.saveExpense(it) },
            onDelete = if (editingExpense != null) { { viewModel.deleteExpense(editingExpense!!) } } else null,
            onDismiss = { viewModel.closeExpenseSheet() }
        )
    }
}

@Composable
fun ExpenseItemCard(
    expense: ExpenseEntity,
    allUnitsCount: Int,
    occupiedUnitsCount: Int,
    totalResidentsCount: Int,
    adminUnitNumber: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = com.example.LocalIsDark.current

    val (categoryIcon, iconColor) = when (expense.category) {
        ExpenseCategory.WATER -> Icons.Rounded.WaterDrop to SystemBlue
        ExpenseCategory.ELECTRICITY -> Icons.Rounded.Bolt to SystemOrange
        ExpenseCategory.GAS -> Icons.Rounded.LocalFireDepartment to SystemRed
        ExpenseCategory.ELEVATOR -> Icons.Rounded.Elevator to SystemGreen
        ExpenseCategory.CLEANING -> Icons.Rounded.CleaningServices to SystemBlue
        ExpenseCategory.MAINTENANCE -> Icons.Rounded.Build to Color(0xFF8B5CF6)
        ExpenseCategory.OTHER -> Icons.Rounded.ReceiptLong to Color.Gray
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 12.dp,
        onClick = onEdit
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
                        color = iconColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = PersianUtils.formatToman(expense.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) SystemBlue else SystemBlue
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Rounded.Edit, contentDescription = "ویرایش", tint = SystemBlue, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Rounded.Delete, contentDescription = "حذف", tint = SystemRed, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = if (isDark) Color(0x1A64748B) else Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            // Badges for rule & admin exemption & base charge coverage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (expense.isCoveredByBaseCharge) {
                    StatusBadge(
                        text = "پوشش با شارژ پایه (بدون سهم اضافه)",
                        icon = Icons.Rounded.CheckCircle,
                        badgeColor = SystemGreen,
                        textColor = SystemGreen
                    )
                } else {
                    StatusBadge(
                        text = expense.divisionRule.titlePersian,
                        badgeColor = SystemBlue,
                        textColor = if (isDark) SystemBlue else SystemBlue
                    )
                }

                if (expense.isAdminExempt && !expense.isCoveredByBaseCharge) {
                    StatusBadge(
                        text = "معافیت واحد مدیر (${PersianUtils.toPersianDigits(adminUnitNumber)})",
                        icon = Icons.Rounded.Shield,
                        badgeColor = SystemOrange,
                        textColor = SystemOrange
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseSheet(
    expense: ExpenseEntity?,
    onSave: (ExpenseEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = com.example.LocalIsDark.current
    val context = androidx.compose.ui.platform.LocalContext.current

    var title by remember { mutableStateOf(expense?.title ?: "") }
    var amountStr by remember { mutableStateOf(if (expense != null && expense.amount > 0) expense.amount.toString() else "") }
    var selectedRule by remember { mutableStateOf(expense?.divisionRule ?: ExpenseDivisionRule.ALL_UNITS_EQUAL) }
    var isAdminExempt by remember { mutableStateOf(expense?.isAdminExempt ?: false) }
    var isCoveredByBaseCharge by remember { mutableStateOf(expense?.isCoveredByBaseCharge ?: false) }
    var selectedCategory by remember { mutableStateOf(expense?.category ?: ExpenseCategory.OTHER) }

    var localImagePath by remember { mutableStateOf<String?>(expense?.receiptImagePath?.takeIf { it.isNotBlank() }) }
    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            localImagePath = com.example.utils.ImageUtils.saveUriToFile(context, uri)
        }
    }

    val quickTitles = listOf(
        "قبض برق مشاعات" to ExpenseCategory.ELECTRICITY,
        "قبض آب مصرفی" to ExpenseCategory.WATER,
        "قبض گاز مشترک" to ExpenseCategory.GAS,
        "سرویس آسانسور" to ExpenseCategory.ELEVATOR,
        "نظافت و سرایداری" to ExpenseCategory.CLEANING,
        "تعمیرات تأسیسات" to ExpenseCategory.MAINTENANCE
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF0F172A) else Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .testTag("expense_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expense == null) "ثبت هزینه جدید ساختمان" else "ویرایش هزینه و فرمول تسهیم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "بستن")
                }
            }

            HorizontalDivider(color = if (isDark) Color(0x3364748B) else Color(0xFFE2E8F0))
            Spacer(modifier = Modifier.height(14.dp))

            // Quick Category / Title Chips
            Text(
                text = "انتخاب سریع عنوان هزینه:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickTitles) { (itemTitle, cat) ->
                    val isSelected = title == itemTitle
                    Surface(
                        onClick = {
                            title = itemTitle
                            selectedCategory = cat
                            if (itemTitle.contains("آب") || itemTitle.contains("گاز")) {
                                selectedRule = ExpenseDivisionRule.PER_CAPITA
                                isCoveredByBaseCharge = false
                            } else if (itemTitle.contains("آسانسور") || itemTitle.contains("نظافت")) {
                                isCoveredByBaseCharge = true
                                selectedRule = ExpenseDivisionRule.ALL_UNITS_EQUAL
                            } else {
                                selectedRule = ExpenseDivisionRule.ALL_UNITS_EQUAL
                                isCoveredByBaseCharge = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) SystemBlue.copy(alpha = 0.2f) else if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = itemTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) SystemBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان هزینه (مثلا قبض برق مشاعات)") },
                modifier = Modifier.fillMaxWidth().testTag("expense_title_input"),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Amount Input
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("مبلغ کل هزینه (تومان)") },
                modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Division Rules Selection (CRITICAL REQUIREMENT)
            Text(
                text = "قاعده تسهیم این هزینه بین واحدها (Dynamic Calculation Rule):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            ExpenseDivisionRule.values().forEach { rule ->
                val isSelected = selectedRule == rule
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    cornerRadius = 12.dp,
                    onClick = { selectedRule = rule }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) SystemBlue else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(2.dp, if (isSelected) SystemBlue else Color.Gray),
                            modifier = Modifier.size(20.dp)
                        ) {}

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = rule.titlePersian,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) (if (isDark) SystemBlue else SystemBlue) else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = rule.descriptionPersian,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Covered by Base Charge Toggle
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    IosSwitchRow(
                        title = "پوشش با شارژ پایه (عدم دریافت مجدد از واحدها)",
                        subtitle = "این هزینه (مانند آسانسور یا نظافت) از محل شارژ پایه پرداخت شده و برای واحدها سهم مجدد محاسبه نمی‌شود.",
                        checked = isCoveredByBaseCharge,
                        onCheckedChange = { isCoveredByBaseCharge = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Admin Exemption Toggle
            if (!isCoveredByBaseCharge) {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        IosSwitchRow(
                            title = "معافیت واحد مدیر (واحد ۷) از این هزینه",
                            subtitle = "در صورت فعال بودن، هزینه فقط بین ۹ واحد دیگر تقسیم می‌شود.",
                            checked = isAdminExempt,
                            onCheckedChange = { isAdminExempt = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Attach Receipt Image
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.ReceiptLong, contentDescription = null, tint = SystemBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "تصویر رسید / فاکتور (اختیاری)", fontWeight = FontWeight.SemiBold)
                }
                
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0), contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text(if (localImagePath == null) "انتخاب عکس" else "تغییر عکس")
                }
            }
            if (localImagePath != null) {
                Text(
                    text = "عکس رسید ضمیمه شد.",
                    color = Color(0xFF10B981),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Save & Delete buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 30.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    Button(
                        onClick = onDelete,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SystemRed.copy(alpha = 0.15f),
                            contentColor = SystemRed
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف")
                    }
                }

                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (title.isNotBlank() && amt > 0) {
                            val newOrUpdated = (expense ?: ExpenseEntity(title = "", amount = 0L)).copy(
                                title = title.trim(),
                                amount = amt,
                                divisionRule = selectedRule,
                                isAdminExempt = if (isCoveredByBaseCharge) false else isAdminExempt,
                                isCoveredByBaseCharge = isCoveredByBaseCharge,
                                category = selectedCategory,
                                receiptImagePath = localImagePath ?: ""
                            )
                            onSave(newOrUpdated)
                            android.widget.Toast.makeText(context, "هزینه با موفقیت ذخیره شد", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_expense_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SystemBlue,
                        contentColor = Color.White
                    ),
                    enabled = title.isNotBlank() && (amountStr.toLongOrNull() ?: 0L) > 0
                ) {
                    Text("ثبت و اعمال در محاسبات", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
