package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import com.example.data.models.getCurrentPersianDate
import com.example.engine.UnitCalculationResult
import com.example.ui.components.GlassCard
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemBlue
import com.example.utils.PersianUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentSheet(
    units: List<UnitCalculationResult>,
    initialUnitNumber: Int? = null,
    onDismiss: () -> Unit,
    onSavePayment: (unitNumber: Int, amount: Long, paymentDate: String, trackingCode: String, payerName: String, note: String, method: String, imagePath: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = com.example.LocalIsDark.current
    val context = LocalContext.current

    var selectedUnitNum by remember {
        mutableStateOf(initialUnitNumber ?: units.firstOrNull()?.unit?.unitNumber ?: 1)
    }

    val selectedUnitRes = units.find { it.unit.unitNumber == selectedUnitNum }

    var amountText by remember(selectedUnitNum) {
        val defaultAmount = selectedUnitRes?.let {
            if (it.remainingDebt > 0) it.remainingDebt else it.netPayable
        } ?: 0L
        mutableStateOf(if (defaultAmount > 0) defaultAmount.toString() else "")
    }

    var paymentDate by remember { mutableStateOf(getCurrentPersianDate()) }
    var trackingCode by remember { mutableStateOf("") }
    var payerName by remember(selectedUnitNum) {
        mutableStateOf(selectedUnitRes?.unit?.residentName ?: "")
    }
    var note by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("کارت به کارت") }
    
    var localImagePath by remember { mutableStateOf<String?>(null) }
    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            localImagePath = com.example.utils.ImageUtils.saveUriToFile(context, uri)
        }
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
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
                .testTag("record_payment_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = SystemGreen.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = SystemGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ثبت واریزی جدید",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ثبت مبالغ واریزی، پیش‌پرداخت یا اضافه‌پرداخت واحدها",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "بستن")
                }
            }

            // 1. Select Unit
            Text(
                text = "انتخاب واحد:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(units, key = { it.unit.unitNumber }) { unitRes ->
                    val isSelected = unitRes.unit.unitNumber == selectedUnitNum
                    Surface(
                        onClick = {
                            selectedUnitNum = unitRes.unit.unitNumber
                            payerName = unitRes.unit.residentName
                            val targetAmt = if (unitRes.remainingDebt > 0) unitRes.remainingDebt else unitRes.netPayable
                            if (targetAmt > 0) amountText = targetAmt.toString()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            if (isDark) SystemBlue else SystemBlue
                        } else {
                            if (isDark) Color(0xFF1E293B) else Color.White
                        },
                        shadowElevation = if (isSelected) 4.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "واحد ${PersianUtils.toPersianDigits(unitRes.unit.unitNumber)}",
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (unitRes.isPaid) "تسویه" else PersianUtils.formatToman(unitRes.netPayable, false),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Current Unit Financial Summary Box
            selectedUnitRes?.let { res ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 12.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${res.unit.residentName} (واحد ${PersianUtils.toPersianDigits(res.unit.unitNumber)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مجموع شارژ این دوره: ${PersianUtils.formatToman(res.netPayable)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (res.totalPaidInPeriod > 0) {
                                Text(
                                    text = "تاکنون واریز شده: ${PersianUtils.formatToman(res.totalPaidInPeriod)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SystemGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (res.excessCredit > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SystemGreen.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "+${PersianUtils.formatToman(res.excessCredit)} بستانکار ماه بعد",
                                    color = SystemGreen,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("مبلغ واریزی (تومان)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_amount_input"),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.CreditCard, contentDescription = null, tint = SystemGreen)
                },
                supportingText = {
                    val amountLong = amountText.toLongOrNull() ?: 0L
                    if (amountLong > 0) {
                        val selectedPayable = selectedUnitRes?.netPayable ?: 0L
                        if (amountLong > selectedPayable && selectedPayable > 0) {
                            val extra = amountLong - selectedPayable
                            Text(
                                text = "مبلغ وارد شده: ${PersianUtils.formatToman(amountLong)} (شامل ${PersianUtils.formatToman(extra)} اضافه واریز به عنوان بستانکاری ماه بعد)",
                                color = SystemGreen,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(text = PersianUtils.formatToman(amountLong), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )

            // Quick Amount Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "کل شارژ" to (selectedUnitRes?.netPayable ?: 0L),
                    "۱ میلیون" to 1_000_000L,
                    "۱.۵ میلیون" to 1_500_000L,
                    "۲ میلیون" to 2_000_000L
                ).forEach { (label, amt) ->
                    if (amt > 0) {
                        Surface(
                            onClick = { amountText = amt.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Payment Date & Method
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = paymentDate,
                    onValueChange = { paymentDate = it },
                    label = { Text("تاریخ واریز") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.CalendarToday, contentDescription = null)
                    }
                )

                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = { paymentMethod = it },
                    label = { Text("روش پرداخت") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // 4. Tracking Code / Reference Number
            OutlinedTextField(
                value = trackingCode,
                onValueChange = { trackingCode = it },
                label = { Text("کد پیگیری یا شماره ارجاع بانکی (اختیاری)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("مثلاً: ۴۹۲۸۱۷۲۹") }
            )

            // 5. Payer Name
            OutlinedTextField(
                value = payerName,
                onValueChange = { payerName = it },
                label = { Text("نام واریز کننده") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Person, contentDescription = null)
                }
            )

            // 6. Note (بابت)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیحات و بابت (اختیاری)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("مثلاً: واریز شارژ مهر + ۵۰۰ هزار تومان اضافه برای ماه بعد") },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.EditNote, contentDescription = null)
                }
            )

            // 7. Attach Receipt Image
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.ReceiptLong, contentDescription = null, tint = SystemBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "تصویر رسید (اختیاری)", fontWeight = FontWeight.SemiBold)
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
                    color = SystemGreen,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Save Payment Button
            Button(
                onClick = {
                    val amountLong = amountText.toLongOrNull() ?: 0L
                    if (amountLong > 0) {
                        onSavePayment(
                            selectedUnitNum,
                            amountLong,
                            paymentDate,
                            trackingCode,
                            payerName,
                            note,
                            paymentMethod,
                            localImagePath ?: ""
                        )
                        Toast.makeText(context, "پرداخت با موفقیت ثبت شد", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_payment_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SystemGreen,
                    contentColor = Color.White
                ),
                enabled = (amountText.toLongOrNull() ?: 0L) > 0
            ) {
                Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ثبت نهایی واریزی و به‌روزرسانی مانده",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
