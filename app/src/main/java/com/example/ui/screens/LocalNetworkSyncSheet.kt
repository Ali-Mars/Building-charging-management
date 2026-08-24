package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import com.example.utils.BackupRestoreManager.BackupData
import com.example.utils.BackupRestoreManager.BackupOptions
import com.example.utils.LocalNetworkServerManager
import com.example.viewmodel.BuildingViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalNetworkSyncSheet(
    viewModel: BuildingViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val isServerRunning by LocalNetworkServerManager.isRunning.collectAsState()
    val serverIp by LocalNetworkServerManager.serverIp.collectAsState()
    val activePort by LocalNetworkServerManager.activePort.collectAsState()
    val lastTransferStatus by LocalNetworkServerManager.lastTransferStatus.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Sender/Server, 1 = Receiver/Client

    // Sender Option Toggles
    var shareSettings by remember { mutableStateOf(true) }
    var shareUnits by remember { mutableStateOf(true) }
    var shareExpenses by remember { mutableStateOf(true) }
    var sharePayments by remember { mutableStateOf(true) }
    var shareArchives by remember { mutableStateOf(true) }
    var shareBankSms by remember { mutableStateOf(true) }
    var shareActivityLogs by remember { mutableStateOf(true) }

    // Receiver State
    var targetIpInput by remember { mutableStateOf("") }
    var isConnecting by remember { mutableStateOf(false) }
    var receiverStatusMessage by remember { mutableStateOf<String?>(null) }
    var fetchedData by remember { mutableStateOf<BackupData?>(null) }

    // Receiver Import Toggles
    var importSettings by remember { mutableStateOf(true) }
    var importUnits by remember { mutableStateOf(true) }
    var importExpenses by remember { mutableStateOf(true) }
    var importPayments by remember { mutableStateOf(true) }
    var importArchives by remember { mutableStateOf(true) }
    var importBankSms by remember { mutableStateOf(true) }
    var importActivityLogs by remember { mutableStateOf(true) }

    val currentIp = remember(isServerRunning) { LocalNetworkServerManager.getLocalIpAddress(context) ?: "192.168.1.X" }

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
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "اشتراک‌گذاری شبکه محلی (مودم Wi-Fi)",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                            "دستگاه فرستنده (سرور Wi-Fi)",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) Color(0xFF38BDF8) else Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "دستگاه گیرنده (کلاینت)",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) Color(0xFF38BDF8) else Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (selectedTab == 0) {
                // SENDER TAB
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isServerRunning) Color(0xFF0369A1).copy(alpha = 0.2f) else Color(0xFF1E293B)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isServerRunning) Color(0xFF38BDF8) else Color(0xFF334155)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isServerRunning) "سرویس‌دهی شبکه محلی فعال است" else "سرویس‌دهی شبکه متوقف است",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (isServerRunning) Color(0xFF38BDF8) else Color.Gray
                                )
                                Text(
                                    text = "آدرس Wi-Fi دستگاه: http://$currentIp:$activePort",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            Switch(
                                checked = isServerRunning,
                                onCheckedChange = { start ->
                                    if (start) {
                                        val options = BackupOptions(
                                            includeSettings = shareSettings,
                                            includeUnits = shareUnits,
                                            includeExpenses = shareExpenses,
                                            includePayments = sharePayments,
                                            includePeriodArchives = shareArchives,
                                            includeBankSms = shareBankSms,
                                            includeActivityLogs = shareActivityLogs
                                        )
                                        LocalNetworkServerManager.updateServerOptions(options)
                                        LocalNetworkServerManager.startServer(context, viewModel.repository)
                                    } else {
                                        LocalNetworkServerManager.stopServer()
                                    }
                                }
                            )
                        }

                        if (isServerRunning) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val linkUrl = "http://$currentIp:$activePort"
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("URL", linkUrl))
                                    Toast.makeText(context, "آدرس شبکه کپی شد: $linkUrl", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8))
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("کپی آدرس لینک جهت باز کردن در مرورگر سایر گوشی‌ها")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "انتخاب اطلاعات مجاز برای اشتراک‌گذاری در شبکه محلی:",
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
                        SyncToggleRow("تنظیمات و فرمول عمومی", shareSettings) {
                            shareSettings = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        SyncToggleRow("مشخصات و متراژ واحدها", shareUnits) {
                            shareUnits = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        SyncToggleRow("سوابق هزینه‌های دوره", shareExpenses) {
                            shareExpenses = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        SyncToggleRow("تراکنش‌های پرداختی واحدها", sharePayments) {
                            sharePayments = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        SyncToggleRow("آرشیو دوره‌های قبلی", shareArchives) {
                            shareArchives = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        SyncToggleRow("پیامک‌های بانکی", shareBankSms) {
                            shareBankSms = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                        SyncToggleRow("سوابق لاگ و سطل زباله", shareActivityLogs) {
                            shareActivityLogs = it
                            updateServerOptions(shareSettings, shareUnits, shareExpenses, sharePayments, shareArchives, shareBankSms, shareActivityLogs)
                        }
                    }
                }

                lastTransferStatus?.let { status ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = status,
                        fontSize = 12.sp,
                        color = Color(0xFF38BDF8),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

            } else {
                // RECEIVER TAB
                Text(
                    text = "آدرس IP گوشی فرستنده (متصل به همین مودم Wi-Fi):",
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = targetIpInput,
                        onValueChange = { targetIpInput = it },
                        placeholder = { Text("مثلاً 192.168.1.55", color = Color.Gray) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF1E293B),
                            unfocusedContainerColor = Color(0xFF1E293B),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            if (targetIpInput.isBlank()) {
                                receiverStatusMessage = "لطفاً آدرس IP گوشی دیگر را وارد کنید."
                                return@Button
                            }
                            isConnecting = true
                            receiverStatusMessage = null
                            coroutineScope.launch {
                                val result = LocalNetworkServerManager.fetchFromHost(targetIpInput.trim())
                                isConnecting = false
                                result.onSuccess { data ->
                                    fetchedData = data
                                    receiverStatusMessage = "اتصال برقرار شد! لیست اطلاعات آماده دریافت است."
                                }.onFailure { err ->
                                    fetchedData = null
                                    receiverStatusMessage = err.message
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        modifier = Modifier.height(56.dp)
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("اتصال", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                receiverStatusMessage?.let { msg ->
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

                fetchedData?.let { data ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "اطلاعات دریافت شده از گوشی مبدأ (انتخاب جهت ذخیره):",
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
                            SyncToggleRow("تنظیمات عمومی (${data.settings.buildingName})", importSettings) { importSettings = it }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            SyncToggleRow("پرونده واحدها (${data.units.size} واحد)", importUnits) { importUnits = it }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            SyncToggleRow("سوابق هزینه‌ها (${data.expenses.size} مورد)", importExpenses) { importExpenses = it }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            SyncToggleRow("تراکنش‌های واریزی (${data.payments.size} مورد)", importPayments) { importPayments = it }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            SyncToggleRow("آرشیو دوره‌های قبل (${data.periodArchives.size} دوره)", importArchives) { importArchives = it }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            SyncToggleRow("پیامک‌های بانکی (${data.bankSms.size} مورد)", importBankSms) { importBankSms = it }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF334155))

                            SyncToggleRow("لاگ و سطل زباله (${data.activityLogs.size} مورد)", importActivityLogs) { importActivityLogs = it }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val options = BackupOptions(
                                includeSettings = importSettings,
                                includeUnits = importUnits,
                                includeExpenses = importExpenses,
                                includePayments = importPayments,
                                includePeriodArchives = importArchives,
                                includeBankSms = importBankSms,
                                includeActivityLogs = importActivityLogs
                            )
                            coroutineScope.launch {
                                viewModel.repository.restoreSelectedData(data, options, replaceMode = true)
                                receiverStatusMessage = "اطلاعات انتخابی با موفقیت در دیتابیس گوشی شما ذخیره و به‌روزرسانی شد."
                                fetchedData = null
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ذخیره و اعمال در دیتابیس دستگاه", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

private fun updateServerOptions(
    settings: Boolean,
    units: Boolean,
    expenses: Boolean,
    payments: Boolean,
    archives: Boolean,
    sms: Boolean,
    logs: Boolean
) {
    LocalNetworkServerManager.updateServerOptions(
        BackupOptions(
            includeSettings = settings,
            includeUnits = units,
            includeExpenses = expenses,
            includePayments = payments,
            includePeriodArchives = archives,
            includeBankSms = sms,
            includeActivityLogs = logs
        )
    )
}

@Composable
private fun SyncToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Color.White)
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
