package com.example

import androidx.compose.animation.core.animateFloat
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.compositionLocalOf
import com.example.engine.UnitCalculationResult
import com.example.ui.screens.ActivityLogSheet
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AnalyticsDashboardScreen
import com.example.ui.screens.BankSmsSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FinancialTrackingScreen
import com.example.ui.screens.PdfReportScreen
import com.example.ui.screens.PeriodHistorySheet
import com.example.ui.screens.RecordPaymentSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UnitDetailSheet
import com.example.ui.theme.SystemBlue
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SystemBlue
import com.example.viewmodel.BuildingViewModel

val LocalIsDark = compositionLocalOf { false }

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BuildingViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            
            val isDark = when (settings.themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            
            val isDataLoaded by viewModel.isDataLoaded.collectAsStateWithLifecycle()
            var isAuthenticated by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            val context = androidx.compose.ui.platform.LocalContext.current

            // Check if launched from Widget to record payment
            androidx.compose.runtime.LaunchedEffect(intent) {
                if (intent.getBooleanExtra("OPEN_PAYMENT_SHEET", false)) {
                    viewModel.openPaymentSheet()
                }
            }
            
            // Request Notification Permission (Android 13+)
            val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) {}

            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    if (androidx.core.content.ContextCompat.checkSelfPermission(
                            context, android.Manifest.permission.POST_NOTIFICATIONS
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
            
            // Handle lifecycle for background/foreground
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                        if (settings.appLockEnabled) {
                            isAuthenticated = false // Lock app when backgrounded
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            androidx.compose.runtime.LaunchedEffect(isDataLoaded, isAuthenticated) {
                if (isDataLoaded && !isAuthenticated) {
                    if (settings.appLockEnabled) {
                        com.example.utils.BiometricHelper.authenticate(
                            activity = this@MainActivity,
                            onSuccess = { isAuthenticated = true },
                            onError = { }
                        )
                    } else {
                        isAuthenticated = true
                    }
                }
            }
            
            MyApplicationTheme(darkTheme = isDark) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalIsDark provides isDark
                ) {
                    if (!isDataLoaded) {
                        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.CircularProgressIndicator()
                        }
                    } else if (isAuthenticated || !settings.appLockEnabled) {
                        BuildingChargeApp(viewModel)
                    } else {
                        // Lock screen UI
                        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("برنامه قفل است", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(24.dp))
                                androidx.compose.material3.Button(onClick = {
                                    com.example.utils.BiometricHelper.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = { isAuthenticated = true },
                                        onError = { }
                                    )
                                }) {
                                    Text("تلاش مجدد")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class NavItem(
    val title: String,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BuildingChargeApp(
    viewModel: BuildingViewModel = viewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedUnitForEdit by viewModel.selectedUnitForEdit.collectAsStateWithLifecycle()
    val calculatedUnits by viewModel.calculatedUnits.collectAsStateWithLifecycle()
    val isPaymentSheetOpen by viewModel.isPaymentSheetOpen.collectAsStateWithLifecycle()
    val isBankSmsSheetOpen by viewModel.isBankSmsSheetOpen.collectAsStateWithLifecycle()
    val isPeriodHistorySheetOpen by viewModel.isPeriodHistorySheetOpen.collectAsStateWithLifecycle()
    val isActivityLogSheetOpen by viewModel.isActivityLogSheetOpen.collectAsStateWithLifecycle()
    val isSelectiveBackupSheetOpen by viewModel.isSelectiveBackupSheetOpen.collectAsStateWithLifecycle()
    val isLocalNetworkSyncSheetOpen by viewModel.isLocalNetworkSyncSheetOpen.collectAsStateWithLifecycle()
    val targetUnitForPayment by viewModel.targetUnitForPayment.collectAsStateWithLifecycle()
    val isDark = com.example.LocalIsDark.current

    val navItems = listOf(
        NavItem("داشبورد", Icons.Rounded.Dashboard, "tab_dashboard"),
        NavItem("آنالیز", Icons.Rounded.Assessment, "tab_analytics"),
        NavItem("هزینه‌ها", Icons.Rounded.Receipt, "tab_expenses"),
        NavItem("وصولی‌ها", Icons.Rounded.CheckCircle, "tab_tracking"),
        NavItem("گزارش PDF", Icons.Rounded.PictureAsPdf, "tab_pdf"),
        NavItem("مشاور AI", Icons.Rounded.AutoAwesome, "tab_ai"),
        NavItem("تنظیمات", Icons.Rounded.Settings, "tab_settings")
    )

    // Liquid Glass Animated Gradient Background
    val color1 = if (isDark) Color(0xFF140D2B) else Color(0xFFF3E8FF) // Deep Violet / Pastel Purple
    val color2 = if (isDark) Color(0xFF0F1E29) else Color(0xFFE0F2FE) // Deep Blue / Pastel Blue
    val color3 = if (isDark) Color(0xFF21101E) else Color(0xFFFCE7F3) // Deep Pink / Pastel Pink
    val color4 = if (isDark) Color(0xFF05050A) else Color(0xFFF8FAFC) // Dark Base / Light Base

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "bg_anim")
    val animatedOffset1 by infiniteTransition.animateFloat(label = "anim_float", 
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(15000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    )
    val animatedOffset2 by infiniteTransition.animateFloat(label = "anim_float", 
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(18000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    )

    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = size.maxDimension * 1.2f
            
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color1, color4),
                    center = androidx.compose.ui.geometry.Offset(size.width * animatedOffset1, size.height * 0.2f),
                    radius = maxRadius
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color2, Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * animatedOffset2, size.height * 0.8f),
                    radius = maxRadius * 0.8f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color3, Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * animatedOffset1),
                    radius = maxRadius * 0.7f
                )
            )
        }

        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
            bottomBar = {
                VisionOsFloatingNavBar(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onItemSelected = { viewModel.setTab(it) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "ScreenTransition"
            ) { tabIndex ->
                when (tabIndex) {
                    0 -> DashboardScreen(
                        viewModel = viewModel,
                        onOpenUnitDetail = { unitRes ->
                            viewModel.selectUnitForEdit(unitRes.unit)
                        }
                    )
                    1 -> AnalyticsDashboardScreen(viewModel = viewModel)
                    2 -> ExpensesScreen(viewModel = viewModel)
                    3 -> FinancialTrackingScreen(viewModel = viewModel)
                    4 -> PdfReportScreen(viewModel = viewModel)
                    5 -> AiAdvisorScreen(viewModel = viewModel)
                    6 -> SettingsScreen(viewModel = viewModel)
                }
            }
        }
    }

    // Modal Bottom Sheet when a unit is selected for viewing/editing
    selectedUnitForEdit?.let { unit ->
        val unitResult = calculatedUnits.find { it.unit.unitNumber == unit.unitNumber }
            ?: UnitCalculationResult(
                unit = unit,
                baseCharge = 0L,
                expenseShares = emptyList(),
                totalExpensesShare = 0L,
                previousDebt = unit.previousDebt,
                previousCredit = unit.previousCredit,
                totalPaidInPeriod = 0L,
                remainingDebt = 0L,
                excessCredit = 0L,
                netPayable = 0L,
                isPaid = unit.isPaid
            )

        UnitDetailSheet(
            unitResult = unitResult,
            viewModel = viewModel,
            onDismiss = { viewModel.selectUnitForEdit(null) }
        )
    }

    // Quick Payment Recording Sheet
    if (isPaymentSheetOpen) {
        RecordPaymentSheet(
            units = calculatedUnits,
            initialUnitNumber = targetUnitForPayment,
            onDismiss = { viewModel.closePaymentSheet() },
            onSavePayment = { unitNum, amt, date, code, payer, note, method, imagePath ->
                viewModel.recordPayment(
                    unitNumber = unitNum,
                    amount = amt,
                    paymentDate = date,
                    trackingCode = code,
                    payerName = payer,
                    note = note,
                    paymentMethod = method,
                    receiptImagePath = imagePath
                )
            }
        )
    }

    // Bank SMS & Live Balance Management Sheet
    if (isBankSmsSheetOpen) {
        BankSmsSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.closeBankSmsSheet() }
        )
    }

    // Period History & Archives Sheet
    if (isPeriodHistorySheetOpen) {
        PeriodHistorySheet(
            viewModel = viewModel,
            onDismiss = { viewModel.closePeriodHistorySheet() }
        )
    }

    // Activity Log & Trash System Sheet
    if (isActivityLogSheetOpen) {
        ActivityLogSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.closeActivityLogSheet() }
        )
    }

    // Selective Backup Sheet
    if (isSelectiveBackupSheetOpen) {
        com.example.ui.screens.SelectiveBackupSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.closeSelectiveBackupSheet() }
        )
    }

    // Local Network Wi-Fi Sync Sheet
    if (isLocalNetworkSyncSheetOpen) {
        com.example.ui.screens.LocalNetworkSyncSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.closeLocalNetworkSyncSheet() }
        )
    }
    
    } // End of CompositionLocalProvider
    } // End of LiquidBackground Box
}

@Composable
fun VisionOsFloatingNavBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = com.example.LocalIsDark.current

    val navBarBg = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x701C1C1E),
                Color(0x401C1C1E)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xD9FFFFFF),
                Color(0x99FFFFFF)
            )
        )
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x60FFFFFF),
                Color(0x10FFFFFF)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0x40FFFFFF)
            )
        )
    }

    val shadowColor = if (isDark) Color(0x80000000) else Color(0x20000000)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = shadowColor, spotColor = shadowColor)
                .clip(RoundedCornerShape(32.dp))
                .background(navBarBg)
                .border(BorderStroke(1.5.dp, borderBrush), RoundedCornerShape(32.dp)),
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val iconColor = if (isSelected) {
                        SystemBlue
                    } else {
                        if (isDark) Color(0x99FFFFFF) else Color(0x99000000)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .then(
                                if (isSelected) {
                                    Modifier.background(if (isDark) Color(0x25FFFFFF) else Color(0x15000000))
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onItemSelected(index) }
                            )
                            .padding(vertical = 6.dp)
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = iconColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = iconColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
