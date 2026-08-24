package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.utils.BackupRestoreManager
import com.example.utils.BackupRestoreManager.BackupData
import com.example.utils.BackupRestoreManager.BackupOptions
import com.example.viewmodel.BuildingViewModel
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectiveBackupSheet(
    viewModel: BuildingViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Create Selective Backup, 1 = Restore Selective

    val currentData by viewModel.allDataBackup.collectAsState(initial = null)

    // Selective Options for Backup Export
    var backupSettings by remember { mutableStateOf(true) }
    var backupUnits by remember { mutableStateOf(true) }
    var backupExpenses by remember { mutableStateOf(true) }
    var backupPayments by remember { mutableStateOf(true) }
    var backupArchives by remember { mutableStateOf(true) }
    var backupBankSms by remember { mutableStateOf(true) }
    var backupActivityLogs by remember { mutableStateOf(true) }

    // Restore State
    var selectedRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var peekedData by remember { mutableStateOf<BackupData?>(null) }
    var tempExtractDir by remember { mutableStateOf<File?>(null) }
    var isAnalyzingFile by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var replaceMode by remember { mutableStateOf(true) }

    // Restore Options
    var restoreSettings by remember { mutableStateOf(true) }
    var restoreUnits by remember { mutableStateOf(true) }
    var restoreExpenses by remember { mutableStateOf(true) }
    var restorePayments by remember { mutableStateOf(true) }
    var restoreArchives by remember { mutableStateOf(true) }
    var restoreBankSms by remember { mutableStateOf(true) }
    var restoreActivityLogs by remember { mutableStateOf(true) }

    // File Picker Launcher for restore
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedRestoreUri = uri
            isAnalyzingFile = true
            statusMessage = null
            coroutineScope.launch {
                val result = BackupRestoreManager.peekBackupFromUri(context, uri)
                isAnalyzingFile = false
                result.onSuccess { pair ->
                    peekedData = pair.first
                    tempExtractDir = pair.second
                    statusMessage = "فایل با موفقیت آنالیز شد. بخش‌های مورد نظر برای بازیابی را انتخاب کنید."
                }.onFailure { err ->
                    statusMessage = err.message
                    peekedData = null
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xFF0F172A),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "مدیریت پشتیبان‌گیری و بازیابی انتخابی",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF1E293B),
                contentColor = Color(0xFF38BDF8)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "پشتیبان‌گیری انتخابی",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) Color(0xFF38BDF8) else Color.Gray
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "بازیابی انتخابی فایل",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) Color(0xFF38BDF8) else Color.Gray
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (selectedTab == 0) {
                // EXPORT TAB
                Text(
                    text = "انتخاب آیتم‌های مورد نظر جهت ساخت فایل پشتیبان:",
                    fontSize = 14.sp,
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        BackupOptionRow(
                            title = "تنظیمات عمومی و فرمول شارژ",
                            subtitle = "نام ساختمان، شماره کارت، فرمول پایه",
                            checked = backupSettings,
                            onCheckedChange = { backupSettings = it },
                            badgeText = "فعال"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        BackupOptionRow(
                            title = "اطلاعات و پرونده واحدها",
                            subtitle = "متراژ، نفرات، شماره تماس، سوابق تسویه",
                            checked = backupUnits,
                            onCheckedChange = { backupUnits = it },
                            badgeText = "${currentData?.units?.size ?: 0} واحد"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        BackupOptionRow(
                            title = "سوابق هزینه‌ها",
                            subtitle = "قبوض، تعمیرات، آسانسور و نظافت",
                            checked = backupExpenses,
                            onCheckedChange = { backupExpenses = it },
                            badgeText = "${currentData?.expenses?.size ?: 0} مورد"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        BackupOptionRow(
                            title = "تراکنش‌های پرداختی و رسیدها",
                            subtitle = "واریزی‌های واحدها و عکس رسیدها",
                            checked = backupPayments,
                            onCheckedChange = { backupPayments = it },
                            badgeText = "${currentData?.payments?.size ?: 0} تراکنش"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        BackupOptionRow(
                            title = "آرشیو دوره‌های قبلی",
                            subtitle = "صورت‌حساب‌ها و آرشیو ماه‌های گذشته",
                            checked = backupArchives,
                            onCheckedChange = { backupArchives = it },
                            badgeText = "${currentData?.periodArchives?.size ?: 0} دوره"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        BackupOptionRow(
                            title = "پیامک‌های بانکی",
                            subtitle = "تاریخچه پیامک‌های واریزی و برچسب‌گذاری",
                            checked = backupBankSms,
                            onCheckedChange = { backupBankSms = it },
                            badgeText = "${currentData?.bankSms?.size ?: 0} پیامک"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        BackupOptionRow(
                            title = "تاریخچه تغییرات و سطل زباله",
                            subtitle = "لاگ فعالیت‌های سیستم و آیتم‌های حذف‌شده",
                            checked = backupActivityLogs,
                            onCheckedChange = { backupActivityLogs = it },
                            badgeText = "${currentData?.activityLogs?.size ?: 0} لاگ"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        val options = BackupOptions(
                            includeSettings = backupSettings,
                            includeUnits = backupUnits,
                            includeExpenses = backupExpenses,
                            includePayments = backupPayments,
                            includePeriodArchives = backupArchives,
                            includeBankSms = backupBankSms,
                            includeActivityLogs = backupActivityLogs
                        )
                        coroutineScope.launch {
                            val intent = BackupRestoreManager.exportAndShareBackup(context, viewModel.repository, options)
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ساخت و اشتراک‌گذاری فایل پشتیبان انتخابی", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

            } else {
                // RESTORE TAB
                Button(
                    onClick = { filePickerLauncher.launch("application/zip") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("انتخاب فایل پشتیبان ZIP / JSON", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }

                if (isAnalyzingFile) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("در حال بررسی و آنالیز محتوای فایل...", color = Color.Gray)
                    }
                }

                statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = msg,
                            color = Color(0xFF38BDF8),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                peekedData?.let { data ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "اطلاعات موجود در فایل پشتیبان (انتخاب جهت بازیابی):",
                        fontSize = 14.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            BackupOptionRow(
                                title = "تنظیمات عمومی ساختمان",
                                subtitle = data.settings.buildingName,
                                checked = restoreSettings,
                                onCheckedChange = { restoreSettings = it },
                                badgeText = "موجود"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            BackupOptionRow(
                                title = "اطلاعات و پرونده واحدها",
                                subtitle = "مشخصات واحدها و بدهی‌ها",
                                checked = restoreUnits,
                                onCheckedChange = { restoreUnits = it },
                                badgeText = "${data.units.size} واحد"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            BackupOptionRow(
                                title = "سوابق هزینه‌ها",
                                subtitle = "قبوض و هزینه‌های ثبت‌شده",
                                checked = restoreExpenses,
                                onCheckedChange = { restoreExpenses = it },
                                badgeText = "${data.expenses.size} مورد"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            BackupOptionRow(
                                title = "تراکنش‌های پرداختی واحدها",
                                subtitle = "رسیدها و تاریخچه واریز",
                                checked = restorePayments,
                                onCheckedChange = { restorePayments = it },
                                badgeText = "${data.payments.size} تراکنش"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            BackupOptionRow(
                                title = "آرشیو دوره‌های گذشته",
                                subtitle = "صورت‌حساب‌های دوره‌ای بسته‌شده",
                                checked = restoreArchives,
                                onCheckedChange = { restoreArchives = it },
                                badgeText = "${data.periodArchives.size} دوره"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            BackupOptionRow(
                                title = "پیامک‌های بانکی",
                                subtitle = "پیامک‌های ذخیره‌شده واریز",
                                checked = restoreBankSms,
                                onCheckedChange = { restoreBankSms = it },
                                badgeText = "${data.bankSms.size} پیامک"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            BackupOptionRow(
                                title = "تاریخچه تغییرات و سطل زباله",
                                subtitle = "لاگ تغییرات و موارد قابل بازیابی",
                                checked = restoreActivityLogs,
                                onCheckedChange = { restoreActivityLogs = it },
                                badgeText = "${data.activityLogs.size} لاگ"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("روش اعمال داده‌ها:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = replaceMode,
                                onClick = { replaceMode = true },
                                label = { Text("جایگزینی کامل") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF0284C7),
                                    selectedLabelColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = !replaceMode,
                                onClick = { replaceMode = false },
                                label = { Text("ادغام / افزودن") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF0284C7),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val dir = tempExtractDir ?: return@Button
                            val options = BackupOptions(
                                includeSettings = restoreSettings,
                                includeUnits = restoreUnits,
                                includeExpenses = restoreExpenses,
                                includePayments = restorePayments,
                                includePeriodArchives = restoreArchives,
                                includeBankSms = restoreBankSms,
                                includeActivityLogs = restoreActivityLogs
                            )
                            coroutineScope.launch {
                                val res = BackupRestoreManager.restoreSelectedFromBackup(
                                    context = context,
                                    extractedDir = dir,
                                    backupData = data,
                                    options = options,
                                    replaceMode = replaceMode,
                                    repository = viewModel.repository
                                )
                                res.onSuccess { msg ->
                                    statusMessage = msg
                                    peekedData = null
                                }.onFailure { err ->
                                    statusMessage = err.message
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اعمال و بازیابی بخش‌های انتخاب‌شده", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun BackupOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badgeText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0284C7).copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0284C7))
                ) {
                    Text(
                        text = badgeText,
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(text = subtitle, fontSize = 12.sp, color = Color(0xFF94A3B8))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF0284C7)
            )
        )
    }
}
