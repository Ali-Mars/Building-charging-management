package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.BaseChargeFormula
import com.example.data.models.BuildingSettingsEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.IosSegmentedControl
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils
import com.example.viewmodel.BuildingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: BuildingViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentSettings by viewModel.settings.collectAsStateWithLifecycle()
    val isDark = com.example.LocalIsDark.current

    var buildingName by remember(currentSettings) { mutableStateOf(currentSettings.buildingName) }
    var billingPeriod by remember(currentSettings) { mutableStateOf(currentSettings.billingPeriod) }
    var adminUnitNumberStr by remember(currentSettings) { mutableStateOf(currentSettings.adminUnitNumber.toString()) }
    var managerName by remember(currentSettings) { mutableStateOf(currentSettings.managerName) }
    var managerPhone by remember(currentSettings) { mutableStateOf(currentSettings.managerPhone) }
    var managerCardNumber by remember(currentSettings) { mutableStateOf(currentSettings.managerCardNumber) }
    var managerBankName by remember(currentSettings) { mutableStateOf(currentSettings.managerBankName) }
    var paymentDeadline by remember(currentSettings) { mutableStateOf(currentSettings.paymentDeadline) }
    var paymentNoticeText by remember(currentSettings) { mutableStateOf(currentSettings.paymentNoticeText) }
    var themeMode by remember(currentSettings) { mutableStateOf(currentSettings.themeMode) }

    // Bank Account & SMS Settings
    var bankAccountNumber by remember(currentSettings) { mutableStateOf(currentSettings.bankAccountNumber.ifBlank { "83004" }) }
    var bankSmsSender by remember(currentSettings) { mutableStateOf(currentSettings.bankSmsSender.ifBlank { "+98700717" }) }

    // App Lock
    var appLockEnabled by remember(currentSettings) { mutableStateOf(currentSettings.appLockEnabled) }

    // Formula states
    var baseChargeFormula by remember(currentSettings) { mutableStateOf(currentSettings.baseChargeFormula) }
    var occupiedBaseChargeStr by remember(currentSettings) { mutableStateOf(currentSettings.occupiedBaseCharge.toString()) }
    var vacantBaseChargeStr by remember(currentSettings) { mutableStateOf(currentSettings.vacantBaseCharge.toString()) }
    var baseChargePerMeterStr by remember(currentSettings) { mutableStateOf(currentSettings.baseChargePerSquareMeter.toString()) }
    var baseChargePerPersonStr by remember(currentSettings) { mutableStateOf(currentSettings.baseChargePerPerson.toString()) }
    var formulaDropdownExpanded by remember { mutableStateOf(false) }

    // Dialog states
    var showZeroResetDialog by remember { mutableStateOf(false) }
    var showDefaultResetDialog by remember { mutableStateOf(false) }

    // File Restore Launcher
    val fileRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackupFromUri(context, uri) { success, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Theme and Security Setting Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, tint = if (isDark) SystemBlue else SystemBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تم برنامه و امنیت",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    IosSegmentedControl(
                        items = listOf("سیستم", "روز (روشن)", "شب (تاریک)"),
                        selectedIndex = themeMode,
                        onItemSelected = {
                            themeMode = it
                            viewModel.updateThemeMode(it)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Shield, contentDescription = null, tint = SystemGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("قفل بیومتریک / رمز عبور ورود", fontWeight = FontWeight.Bold)
                        }
                        androidx.compose.material3.Switch(
                            checked = appLockEnabled,
                            onCheckedChange = { 
                                appLockEnabled = it
                                viewModel.updateSettings(currentSettings.copy(appLockEnabled = it))
                            }
                        )
                    }
                    if (appLockEnabled) {
                        Text(
                            text = "برای ورود به برنامه نیاز به احراز هویت (اثر انگشت یا رمز گوشی) خواهد بود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Base Charge Formula Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Calculate, contentDescription = null, tint = SystemOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "فرمول محاسبه شارژ ثابت پایه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ExposedDropdownMenuBox(
                        expanded = formulaDropdownExpanded,
                        onExpandedChange = { formulaDropdownExpanded = !formulaDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = baseChargeFormula.titlePersian,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("روش محاسبه شارژ پایه") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = formulaDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(14.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = formulaDropdownExpanded,
                            onDismissRequest = { formulaDropdownExpanded = false }
                        ) {
                            BaseChargeFormula.values().forEach { formula ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(text = formula.titlePersian, fontWeight = FontWeight.Bold)
                                            Text(text = formula.descriptionPersian, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        baseChargeFormula = formula
                                        formulaDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (baseChargeFormula) {
                        BaseChargeFormula.FIXED_OCCUPIED_VACANT -> {
                            OutlinedTextField(
                                value = occupiedBaseChargeStr,
                                onValueChange = { occupiedBaseChargeStr = it.filter { ch -> ch.isDigit() } },
                                label = { Text("شارژ ثابت واحدهای ساکن (تومان)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = vacantBaseChargeStr,
                                onValueChange = { vacantBaseChargeStr = it.filter { ch -> ch.isDigit() } },
                                label = { Text("شارژ ثابت واحدهای خالی (تومان)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                        BaseChargeFormula.PER_SQUARE_METER -> {
                            OutlinedTextField(
                                value = baseChargePerMeterStr,
                                onValueChange = { baseChargePerMeterStr = it.filter { ch -> ch.isDigit() } },
                                label = { Text("نرخ شارژ به ازای هر متر مربع (تومان)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                        BaseChargeFormula.PER_PERSON -> {
                            OutlinedTextField(
                                value = baseChargePerPersonStr,
                                onValueChange = { baseChargePerPersonStr = it.filter { ch -> ch.isDigit() } },
                                label = { Text("نرخ شارژ به ازای هر نفر سکونت (تومان)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                        BaseChargeFormula.NONE -> {
                            Text(
                                text = "در این حالت شارژ پایه ثابت منظور نمی‌شود و فقط هزینه‌های ثبت‌شده بین واحدها تسهیم می‌گردد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. Building Info & Bank Card Details
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Home, contentDescription = null, tint = SystemGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "اطلاعات ساختمان و حساب بانکی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = buildingName,
                        onValueChange = { buildingName = it },
                        label = { Text("نام ساختمان / آپارتمان") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = billingPeriod,
                        onValueChange = { billingPeriod = it },
                        label = { Text("دوره جاری (مثلا مهر ۱۴۰۴)") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = managerName,
                        onValueChange = { managerName = it },
                        label = { Text("نام مدیر ساختمان") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = managerCardNumber,
                        onValueChange = { managerCardNumber = it.filter { ch -> ch.isDigit() } },
                        label = { Text("شماره کارت واریز (۶۳۶۲۱۴۱۸۰۹۸۸۴۶۹۶)") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.CreditCard, contentDescription = null, tint = SystemOrange) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = managerBankName,
                        onValueChange = { managerBankName = it },
                        label = { Text("نام بانک") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.AccountBalance, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Bank Account Number for SMS
                    OutlinedTextField(
                        value = bankAccountNumber,
                        onValueChange = { bankAccountNumber = it.trim() },
                        label = { Text("شماره حساب بانک ملی جهت رصد پیامک (پیش‌فرض: ۸۳۰۰۴)") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.AccountBalance, contentDescription = null, tint = SystemBlue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Bank SMS Sender Number
                    OutlinedTextField(
                        value = bankSmsSender,
                        onValueChange = { bankSmsSender = it.trim() },
                        label = { Text("سرشماره پیامک بانک (پیش‌فرض: +98700717)") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.Sms, contentDescription = null, tint = SystemBlue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = managerPhone,
                        onValueChange = { managerPhone = it },
                        label = { Text("شماره همراه مدیر ساختمان") },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.Phone, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = paymentDeadline,
                        onValueChange = { paymentDeadline = it },
                        label = { Text("مهلت پرداخت (مثلا ۱۰ آبان ۱۴۰۴)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = paymentNoticeText,
                        onValueChange = { paymentNoticeText = it },
                        label = { Text("متن راهنمای واریز در فاکتور و پیامک") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }

        // 4. Save Changes Button
        item {
            Button(
                onClick = {
                    val newSettings = currentSettings.copy(
                        buildingName = buildingName.trim(),
                        billingPeriod = billingPeriod.trim(),
                        adminUnitNumber = adminUnitNumberStr.toIntOrNull() ?: 7,
                        managerName = managerName.trim(),
                        managerPhone = managerPhone.trim(),
                        managerCardNumber = managerCardNumber.trim(),
                        managerBankName = managerBankName.trim(),
                        bankAccountNumber = bankAccountNumber.trim(),
                        bankSmsSender = bankSmsSender.trim(),
                        paymentDeadline = paymentDeadline.trim(),
                        paymentNoticeText = paymentNoticeText.trim(),
                        themeMode = themeMode,
                        baseChargeFormula = baseChargeFormula,
                        occupiedBaseCharge = occupiedBaseChargeStr.toLongOrNull() ?: 500000L,
                        vacantBaseCharge = vacantBaseChargeStr.toLongOrNull() ?: 300000L,
                        baseChargePerSquareMeter = baseChargePerMeterStr.toLongOrNull() ?: 5000L,
                        baseChargePerPerson = baseChargePerPersonStr.toLongOrNull() ?: 150000L,
                        appLockEnabled = appLockEnabled
                    )
                    viewModel.updateSettings(newSettings)
                    Toast.makeText(context, "تنظیمات با موفقیت ذخیره شد.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDark) SystemBlue else SystemBlue,
                    contentColor = if (isDark) Color.Black else Color.White
                )
            ) {
                Icon(imageVector = Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ذخیره تنظیمات و فرمول‌ها", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }

        // 5. Backup, Restore & Local Network Sharing
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Backup, contentDescription = null, tint = SystemGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "پشتیبان‌گیری، بازیابی و انتقال شبکه محلی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "انتقال مستقیم اطلاعات با اتصال دو گوشی به یک مودم Wi-Fi و ساخت بکاپ انتخابی (تنظیمات، واحدها، هزینه‌ها، تراکنش‌ها، پیامک‌ها).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Local Wi-Fi Network Sync Button
                    Button(
                        onClick = { viewModel.openLocalNetworkSyncSheet() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_network_sync"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                    ) {
                        Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اشتراک‌گذاری و انتقال مستقیم شبکه محلی (مودم Wi-Fi)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }

                    // Selective Backup & Restore Button
                    Button(
                        onClick = { viewModel.openSelectiveBackupSheet() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_selective_backup"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                    ) {
                        Icon(imageVector = Icons.Rounded.List, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("پشتیبان‌گیری و بازیابی با انتخاب موارد دلخواه", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Export File Quick Button
                        OutlinedButton(
                            onClick = { viewModel.exportAndShareBackup(context) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_export_backup"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("خروجی زیپ کامل", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }

                        // Restore File Quick Button
                        OutlinedButton(
                            onClick = { fileRestoreLauncher.launch("*/*") },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_restore_backup"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازیابی مستقیم فایل", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 6. Period History & Reset Management Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.History, contentDescription = null, tint = Color(0xFF8B5CF6))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "مدیریت دوره‌های ماهانه و بازنشانی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // View Period Archives
                    Button(
                        onClick = { viewModel.openPeriodHistorySheet() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6D28D9)
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.History, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مشاهده سوابق و آرشیو ماه‌های قبلی", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }

                    // Activity Logger & Trash System
                    Button(
                        onClick = { viewModel.openActivityLogSheet() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0284C7)
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.History, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تاریخچه تغییرات سیستم و سطل زباله (بازیابی)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }

                    // Complete Wipe / Reset to Zero
                    OutlinedButton(
                        onClick = { showZeroResetDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = SystemRed
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.CleaningServices, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("صفر کردن تمام مبالغ و شروع از اول", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }

                    // Reset to default 10 units
                    OutlinedButton(
                        onClick = { showDefaultResetDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("بازنشانی به الگوی پیش‌فرض اولیه (۱۰ واحد)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    // Dialog: Reset All to Zero
    if (showZeroResetDialog) {
        AlertDialog(
            onDismissRequest = { showZeroResetDialog = false },
            title = { Text("صفر کردن تمام اطلاعات و شروع از اول") },
            text = {
                Text("آیا مطمئن هستید؟ با این کار تمام بدهی‌ها، بستانکاری‌ها، هزینه‌ها و فیش‌های واریزی صفر می‌شوند تا بتوانید همه چیز را از اول وارد کنید.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllToZero(10)
                        showZeroResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SystemRed, contentColor = Color.White)
                ) {
                    Text("بله، همه صفر شوند", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showZeroResetDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    // Dialog: Reset to Default 10 units
    if (showDefaultResetDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultResetDialog = false },
            title = { Text("بازنشانی به الگوی اولیه ۱۰ واحد") },
            text = { Text("آیا مایلید تمام واحدها و قبوض به مقادیر پیش‌فرض اولیه برگردند؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        showDefaultResetDialog = false
                    }
                ) {
                    Text("بله، بازنشانی شود", color = SystemRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultResetDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}
