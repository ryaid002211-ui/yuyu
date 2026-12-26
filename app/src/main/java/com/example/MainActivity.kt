package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.WindowManager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import com.example.data.StoreRepository
import com.example.data.toEnglishDigits
import com.example.drive.GoogleDriveManager
import com.example.drive.safeDeviceLabel
import com.example.ui.ThemedQatLogo
import com.example.ui.screens.*
import com.example.ui.screens.dailysellers.DailySellersScreen
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PAGE_TITLES = mapOf(
    "dashboard" to "الرئيسية",
    "pos" to "موزع القات",
    "purchases" to "الشرائ من الرعيه",
    "expenseInvoice" to "تقسيم الخرج قديم",
    "expenseAccountsPage" to "فواتير المصروفات",
    "customers" to "حسابات البياعين",
    "suppliers" to "حسابات الموردين",
    "expenseOwners" to "حسابات المصروفات للعمال والمواد",
    "rentAccounts" to "حسابات الاجارات جديد",
    "rentDistribute" to "تقسيم خرج الاجارات",
    "distributionHub" to "تقسيم الإيجارات والسعودي",
    "profitAccounts" to "حسابات الارباح للمورد والبياع",
    "generalAccounts" to "الحسابات الخصوصية",
    "chartOfAccounts" to "دليل الحسابات",
    "sellerExchangeRate" to "شراء السعودي وتقسيمه على البياعين",
    "accountsHub" to "حسابات الموردين / والمصروفات",
    "cashboxes" to "الصرافين شمال",
    "cashboxesSouth" to "الصرافين جنوب",
    "warehouses" to "الاسابيع",
    "items" to "اسم الشروات",
    "transfers" to "تحويلات بين الاسابيع",
    "reports" to "تقارير الأرباح",
    "dailySellers" to "تفصيل البياعين اليومي",
    "activity" to "ملخص النشاط",
    "fxAccounts" to "حساب تنقيص من حسابات الرعيه",
    "sales" to "المبيعات والمرتجعات",
    "annualInventory" to "الجرد السنوي",
    "movement" to "حركة المخزون"
)

private val FOCUS_HEADER_PAGES = setOf(
    "customers", "suppliers", "expenseOwners", "rentAccounts", "rentDistribute", "profitAccounts", "generalAccounts", "chartOfAccounts", "sellerExchangeRate", "dailySellers", "cashboxes", "cashboxesSouth"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, java.util.Locale.US)
        StoreRepository.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            val store by StoreRepository.store.collectAsState()
            val toastMsg by StoreRepository.toast.collectAsState()
            val toastSeq by StoreRepository.toastSeq.collectAsState()

            MyApplicationTheme(
                darkTheme = store.settings.darkMode,
                primaryHex = store.settings.themeColor,
                backgroundColorHex = store.settings.backgroundColor,
                designStyle = store.settings.designStyle,
                frameShape = store.settings.frameShape,
                language = store.settings.language,
                fontFamily = store.settings.fontFamily,
                fontWeight = store.settings.fontWeight
            ) {
                var showSplash by remember { mutableStateOf(true) }
                var unlocked by remember {
                    mutableStateOf(!store.settings.appLockEnabled || store.settings.appPin.isBlank())
                }

                LaunchedEffect(toastMsg, toastSeq) {
                    if (toastMsg != null) {
                        delay(2600)
                        StoreRepository.clearToast()
                    }
                }

                androidx.compose.animation.Crossfade(
                    targetState = showSplash,
                    animationSpec = androidx.compose.animation.core.tween(450),
                    label = "splash_transition"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else if (!unlocked) {
                        AppLockGate(
                            expectedPin = store.settings.appPin,
                            onUnlocked = { unlocked = true }
                        )
                    } else if (!store.settings.setupWizardCompleted) {
                        SetupWizardScreen(
                            toastMsg = toastMsg,
                            onFinish = {
                                StoreRepository.update { it.settings.setupWizardCompleted = true }
                            }
                        )
                    } else {
                        YafaceAppShell(toastMsg = toastMsg)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockGate(expectedPin: String, onUnlocked: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeHeaderBrush())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("🔒", fontSize = 40.sp)
                Text("الإداري الشامل برو", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                Text("أدخل رمز القفل للمتابعة", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.toEnglishDigits(); error = false },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text("رمز القفل") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    Text("رمز القفل غير صحيح", color = RedDanger, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        if (input == expectedPin) onUnlocked() else error = true
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("دخول", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun YafaceAppShell(toastMsg: String?) {
    var currentPage by remember { mutableStateOf("dashboard") }
    var navOpen by remember { mutableStateOf(false) }
    var settingsDrawerOpen by remember { mutableStateOf(false) }
    var settingsPageKey by remember { mutableStateOf<String?>(null) }

    // Global modal dialogs
    var remitRequest by remember { mutableStateOf<Pair<String, Long?>?>(null) }
    var showReceiveFromProfitDialog by remember { mutableStateOf(false) }
    var xferRequest by remember { mutableStateOf<Pair<Boolean, Long?>>(false to null) }
    var boxTransferRequest by remember { mutableStateOf<Long?>(null) }
    var exchangeRequest by remember { mutableStateOf<Pair<Boolean, Long?>>(false to null) }
    var transferBetweenRequest by remember { mutableStateOf<Pair<Boolean, String?>>(false to null) }
    var showHomeSearch by remember { mutableStateOf(false) }
    var showHomeNotifications by remember { mutableStateOf(false) }
    var showHomeQuickAdd by remember { mutableStateOf(false) }

    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val exitScope = rememberCoroutineScope()
    var showExitBackupDialog by remember { mutableStateOf(false) }
    var exitBackupBusy by remember { mutableStateOf(false) }
    var exitPromptShownOnce by remember { mutableStateOf(false) }
    val homeAlertCount = remember(store) { computeHomeAlerts(store).size }

    val navigate: (String) -> Unit = { route ->
        currentPage = route
        navOpen = false
    }

    val shouldPromptExitBackup = currentPage == "dashboard" &&
        !navOpen && !showHomeQuickAdd && !settingsDrawerOpen && settingsPageKey == null &&
        remitRequest == null && !showReceiveFromProfitDialog && !xferRequest.first &&
        boxTransferRequest == null && !exchangeRequest.first && !transferBetweenRequest.first &&
        !showHomeSearch && !showHomeNotifications &&
        store.settings.gdriveConnected && store.settings.gdriveBackupOnExit &&
        (store.settings.gdriveRepeatExitPrompt || !exitPromptShownOnce)

    if (shouldPromptExitBackup) {
        BackHandler {
            exitPromptShownOnce = true
            showExitBackupDialog = true
        }
    }

    if (navOpen) {
        BackHandler { navOpen = false }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Custom royal-blue Home top bar matching user screenshot on dashboard
            if (currentPage == "dashboard") {
                HomeTopBar(
                    alertCount = homeAlertCount,
                    isMenuOpen = navOpen,
                    isQuickOpen = showHomeQuickAdd,
                    onOpenMenu = {
                        showHomeQuickAdd = false
                        navOpen = !navOpen
                    },
                    onOpenSearch = { showHomeSearch = true },
                    onOpenNotifications = { showHomeNotifications = true },
                    onOpenSmart = { StoreRepository.showToast("الذكي — قريباً") },
                    onOpenQuickAdd = {
                        navOpen = false
                        showHomeQuickAdd = !showHomeQuickAdd
                    }
                )
            } else if (currentPage !in FOCUS_HEADER_PAGES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentPage != "dashboard") {
                        IconButton(
                            onClick = { navigate("dashboard") },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("back_to_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "الرجوع للرئيسية",
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { navOpen = !navOpen },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("open_nav_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "فتح القائمة", tint = Color.White)
                        }
                    }
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.primary.darken(0.60f),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        ThemedQatLogo(
                            contentDescription = "شعار التطبيق",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = PAGE_TITLES[currentPage] ?: "الرئيسية",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "إدارة التحويلات للقات شمال وجنوب",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

            // Main content area (drawers appear cleanly underneath the top bar)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .clipToBounds()
            ) {
                when (currentPage) {
                    "dashboard" -> HomeScreen(
                        onNavigate = navigate,
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenXfer = { xferRequest = true to null },
                        onOpenRentDistribute = { navigate("distributionHub") },
                        onOpenReceiveFromProfit = { showReceiveFromProfitDialog = true }
                    )
                    "pos" -> PosScreen(
                        onNavigateCashboxes = { navigate("cashboxes") },
                        onBack = { navigate("dashboard") }
                    )
                    "purchases" -> PurchasesScreen(onBack = { navigate("dashboard") })
                    "expenseInvoice" -> ExpenseInvoiceScreen(onBack = { navigate("dashboard") })
                    "expenseAccountsPage" -> ExpensesScreen(
                        onOpenExpenseInvoice = { navigate("expenseInvoice") },
                        onBack = { navigate("dashboard") }
                    )
                    "accountsHub" -> AccountsHubScreen(
                        onOpenSuppliers = { navigate("suppliers") },
                        onOpenExpenseOwners = { navigate("expenseOwners") },
                        onBack = { navigate("dashboard") }
                    )
                    "distributionHub" -> DistributionHubScreen(
                        onOpenRentDistribute = { navigate("rentDistribute") },
                        onOpenSellerSaudi = { navigate("sellerExchangeRate") },
                        onBack = { navigate("dashboard") }
                    )
                    "customers" -> AccountsScreen(
                        kind = "customer",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "suppliers" -> AccountsScreen(
                        kind = "supplier",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("accountsHub") }
                    )
                    "expenseOwners" -> AccountsScreen(
                        kind = "expenseOwner",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("accountsHub") }
                    )
                    "rentAccounts" -> AccountsScreen(
                        kind = "rentOwner",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "rentDistribute" -> RentDistributeScreen(
                        store = store,
                        rentOwnerId = null,
                        onBack = { navigate("distributionHub") }
                    )
                    "profitAccounts" -> AccountsScreen(
                        kind = "profitPartner",
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "generalAccounts" -> AccountsScreen(
                        kind = "generalAccount",
                        onOpenRemit = {},
                        onOpenTransferBetween = {},
                        onBack = { navigate("dashboard") }
                    )
                    "chartOfAccounts" -> ChartOfAccountsScreen(
                        onNavigate = navigate,
                        onBack = { navigate("dashboard") }
                    )
                    "sellerExchangeRate" -> SellerExchangeRateScreen(
                        onBack = { navigate("distributionHub") }
                    )
                    "cashboxes" -> CashboxesScreen(
                        scope = "main",
                        onOpenRemit = { kind, boxId -> remitRequest = kind to boxId },
                        onOpenXfer = { boxId -> xferRequest = true to boxId },
                        onOpenBoxTransfer = { boxId -> boxTransferRequest = boxId },
                        onOpenExchange = { boxId -> exchangeRequest = true to boxId },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "cashboxesSouth" -> CashboxesScreen(
                        scope = "south",
                        onOpenRemit = { kind, boxId -> remitRequest = kind to boxId },
                        onOpenXfer = { boxId -> xferRequest = true to boxId },
                        onOpenBoxTransfer = { boxId -> boxTransferRequest = boxId },
                        onOpenExchange = { boxId -> exchangeRequest = true to boxId },
                        onOpenTransferBetween = { key -> transferBetweenRequest = true to key },
                        onBack = { navigate("dashboard") }
                    )
                    "warehouses" -> WarehousesScreen(
                        onBack = { navigate("dashboard") },
                        onOpenTransfers = { navigate("transfers") }
                    )
                    "items" -> ItemsScreen(onBack = { navigate("dashboard") })
                    "transfers" -> TransfersScreen(onBack = { navigate("warehouses") })
                    "reports" -> ReportsScreen(onBack = { navigate("dashboard") })
                    "dailySellers" -> DailySellersScreen(onBack = { navigate("dashboard") })
                    "activity" -> ActivityScreen(onBack = { navigate("dashboard") })
                    "fxAccounts" -> FxAccountsScreen(onBack = { navigate("dashboard") })
                    "sales" -> SalesScreen(onBack = { navigate("dashboard") })
                    "annualInventory" -> AnnualInventoryScreen(onBack = { navigate("dashboard") })
                    "movement" -> MovementScreen(onBack = { navigate("dashboard") })
                    else -> HomeScreen(
                        onNavigate = navigate,
                        onOpenRemit = { kind -> remitRequest = kind to null },
                        onOpenXfer = { xferRequest = true to null },
                        onOpenRentDistribute = { navigate("rentDistribute") },
                        onOpenReceiveFromProfit = { showReceiveFromProfitDialog = true }
                    )
                }

                // Side Navigation Drawer appearing below the top bar
                androidx.compose.animation.AnimatedVisibility(
                    visible = navOpen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x6B0A0F1E))
                            .pointerInput(isRtl) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    val shouldClose = if (isRtl) dragAmount > 15f else dragAmount < -15f
                                    if (shouldClose) navOpen = false
                                }
                            }
                            .clickable { navOpen = false }
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = navOpen,
                    enter = slideInHorizontally(initialOffsetX = { if (isRtl) it else -it }),
                    exit = slideOutHorizontally(targetOffsetX = { if (isRtl) it else -it }),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Box(modifier = Modifier.fillMaxHeight()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .widthIn(max = 360.dp)
                                .fillMaxHeight()
                                .clickable(enabled = false) {}
                                .pointerInput(isRtl) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        val shouldClose = if (isRtl) dragAmount > 15f else dragAmount < -15f
                                        if (shouldClose) navOpen = false
                                    }
                                },
                            shape = RectangleShape,
                            color = Color(0xFFF8F4EA),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 16.dp
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Header banner with light square frame matching user request
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shadowElevation = 1.dp
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 18.dp, horizontal = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    modifier = Modifier.size(76.dp),
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                        ThemedQatLogo(
                                                            contentDescription = "شعار التطبيق",
                                                            modifier = Modifier.size(68.dp).clip(RoundedCornerShape(14.dp))
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "الإداري الشامل للقات",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 17.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Designer3DText(
                                                    text = "تصميم رياض اليافعي"
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val topItems = listOf(
                                        SidebarItemEntry("appearance", "🌗", "اللغة ومظهر التطبيق", settingsKey = "appearance"),
                                        SidebarItemEntry("currencies", "🪙", "العملات", settingsKey = "currencies"),
                                        SidebarItemEntry("trash", "♻️", "سلة المحذوفات", settingsKey = "trash"),
                                        SidebarItemEntry("settings", "⚙️", "الإعدادات", actionKey = "settings")
                                    )

                                    val categories = listOf(
                                        Triple("النسخ الاحتياطي", "💾", listOf(
                                            SidebarItemEntry("backupPhone", "💾", "حفظ نسخة احتياطية على الهاتف", settingsKey = "backup"),
                                            SidebarItemEntry("backupTelegram", "✈️", "حفظ نسخة احتياطية على التليجرام", comingSoon = true),
                                            SidebarItemEntry("shareBackup", "🔗", "مشاركة نسخة احتياطية", settingsKey = "backup"),
                                            SidebarItemEntry("restoreBackup", "📥", "إستعادة نسخة احتياطية", settingsKey = "backup")
                                        )),
                                        Triple("جوجل درايف", "☁️", listOf(
                                            SidebarItemEntry("gdrive", "☁️", "جوجل درايف", settingsKey = "gdriveBackup"),
                                            SidebarItemEntry("gdriveSettings", "⚙️", "إعدادات جوجل درايف", settingsKey = "gdriveBackup"),
                                            SidebarItemEntry("gdriveRestore", "☁️📥", "إستعادة نسخة احتياطية من جوجل درايف", settingsKey = "gdriveBackup")
                                        )),
                                        Triple("عن التطبيق", "ℹ️", listOf(
                                            SidebarItemEntry("catalog", "📖", "كتالوج النظام", comingSoon = true),
                                            SidebarItemEntry("tutorial", "▶️", "شرح عن التطبيق على اليوتيوب", settingsKey = "tutorial"),
                                            SidebarItemEntry("terms", "📄", "شروط الخدمة", settingsKey = "terms"),
                                            SidebarItemEntry("privacy", "🔐", "سياسة الخصوصية", settingsKey = "privacy"),
                                            SidebarItemEntry("contact", "📞", "تواصل معنا", settingsKey = "contact"),
                                            SidebarItemEntry("update", "🔄", "تحديث التطبيق", comingSoon = true),
                                            SidebarItemEntry("share", "↗️", "مشاركة التطبيق", settingsKey = "share"),
                                            SidebarItemEntry("about", "ℹ️", "عن التطبيق", settingsKey = "about"),
                                            SidebarItemEntry("rate", "⭐", "قيم التطبيق", comingSoon = true)
                                        ))
                                    )

                                    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }

                                    topItems.forEach { entry ->
                                        SidebarItemRow(
                                            entry = entry,
                                            currentPage = currentPage,
                                            navigate = navigate,
                                            onOpenSettingsPage = { settingsPageKey = it },
                                            onOpenSettingsDrawer = { settingsDrawerOpen = true },
                                            onCloseDrawer = { navOpen = false }
                                        )
                                    }

                                    categories.forEach { (catName, catIcon, subItems) ->
                                        val isExpanded = expandedMap[catName] == true
                                        Spacer(Modifier.height(4.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { expandedMap[catName] = !isExpanded }
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(text = catIcon, fontSize = 18.sp)
                                                Text(
                                                    text = catName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = if (isExpanded) "▲" else "▼",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        if (isExpanded) {
                                            subItems.forEach { subEntry ->
                                                SidebarItemRow(
                                                    entry = subEntry,
                                                    currentPage = currentPage,
                                                    navigate = navigate,
                                                    onOpenSettingsPage = { settingsPageKey = it },
                                                    onOpenSettingsDrawer = { settingsDrawerOpen = true },
                                                    onCloseDrawer = { navOpen = false },
                                                    isSubItem = true
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Opposite-side Quick Drawer appearing below the top bar
                BackHandler(enabled = showHomeQuickAdd) { showHomeQuickAdd = false }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHomeQuickAdd,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x6B0A0F1E))
                            .pointerInput(isRtl) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    val shouldClose = if (isRtl) dragAmount < -15f else dragAmount > 15f
                                    if (shouldClose) showHomeQuickAdd = false
                                }
                            }
                            .clickable { showHomeQuickAdd = false }
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHomeQuickAdd,
                    enter = slideInHorizontally(initialOffsetX = { if (isRtl) -it else it }),
                    exit = slideOutHorizontally(targetOffsetX = { if (isRtl) -it else it }),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .widthIn(max = 340.dp)
                            .fillMaxHeight()
                            .clickable(enabled = false) {}
                            .pointerInput(isRtl) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    val shouldClose = if (isRtl) dragAmount < -15f else dragAmount > 15f
                                    if (shouldClose) showHomeQuickAdd = false
                                }
                            }
                            .testTag("home_quick_drawer"),
                        shape = RectangleShape,
                        color = Color(0xFFF8F4EA),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 16.dp
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            val quickDrawerItems = listOf(
                                SidebarItemEntry("chartOfAccounts", "📑", "دليل الحسابات", route = "chartOfAccounts"),
                                SidebarItemEntry("fxAccounts", "💱", "حسابات تنقيص من حسابات الرعية", route = "fxAccounts"),
                                SidebarItemEntry("expenseAccountsPage", "💵", "فواتير المصروفات", route = "expenseAccountsPage"),
                                SidebarItemEntry("generalAccounts", "📒", "الحسابات الخصوصية", route = "generalAccounts"),
                                SidebarItemEntry("reports", "📊", "تقارير الأرباح", comingSoon = true)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                quickDrawerItems.forEachIndexed { idx, entry ->
                                    SidebarItemRow(
                                        entry = entry,
                                        currentPage = currentPage,
                                        navigate = navigate,
                                        onOpenSettingsPage = { settingsPageKey = it },
                                        onOpenSettingsDrawer = { settingsDrawerOpen = true },
                                        onCloseDrawer = { showHomeQuickAdd = false }
                                    )
                                    if (idx < quickDrawerItems.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Remittance & Cashbox Operation Pages (replacing modal dialogs)
        remitRequest?.let { (kind, boxId) ->
            RemitScreen(
                kind = kind,
                initialBoxId = boxId,
                onOpenSettings = { settingsDrawerOpen = true },
                onBack = { remitRequest = null }
            )
        }
        if (showReceiveFromProfitDialog) {
            PaySellerFromProfitPartnerDialog(
                customer = null,
                store = store,
                onSaved = {},
                onDismiss = { showReceiveFromProfitDialog = false }
            )
        }
        if (xferRequest.first) {
            XferScreen(
                initialBoxId = xferRequest.second,
                onOpenSettings = { settingsDrawerOpen = true },
                onBack = { xferRequest = false to null }
            )
        }
        boxTransferRequest?.let { srcId ->
            BoxTransferScreen(
                srcBoxId = srcId,
                onOpenSettings = { settingsDrawerOpen = true },
                onBack = { boxTransferRequest = null }
            )
        }
        if (exchangeRequest.first) {
            ExchangeWindowScreen(
                initialBoxId = exchangeRequest.second,
                onOpenSettings = { settingsDrawerOpen = true },
                onBack = { exchangeRequest = false to null }
            )
        }
        if (transferBetweenRequest.first) {
            TransferBetweenScreen(
                initialFromKey = transferBetweenRequest.second,
                onOpenSettings = { settingsDrawerOpen = true },
                onBack = { transferBetweenRequest = false to null }
            )
        }

        // Crimson Settings Drawer
        if (settingsDrawerOpen) {
            SettingsDrawerSheet(
                onSelectPage = { key ->
                    settingsDrawerOpen = false
                    settingsPageKey = key
                },
                onClose = { settingsDrawerOpen = false }
            )
        }

        // Settings Sub-page Full Overlay
        settingsPageKey?.let { key ->
            SettingsSubPageScreen(
                pageKey = key,
                onClose = { settingsPageKey = null }
            )
        }

        // Global Operation Modals
        if (showHomeSearch) {
            HomeQuickSearchDialog(
                store = store,
                onNavigate = navigate,
                onDismiss = { showHomeSearch = false }
            )
        }
        if (showHomeNotifications) {
            HomeNotificationsDialog(
                store = store,
                onNavigate = navigate,
                onDismiss = { showHomeNotifications = false }
            )
        }

        // Exit backup prompt for Google Drive RYH folder
        if (showExitBackupDialog) {
            val activeFolder = store.settings.gdriveFolderName.ifBlank { GoogleDriveManager.DEFAULT_FOLDER_NAME }
            val activePrefix = store.settings.gdriveBackupPrefix.ifBlank { GoogleDriveManager.DEFAULT_BACKUP_PREFIX }
            AlertDialog(
                onDismissRequest = { if (!exitBackupBusy) showExitBackupDialog = false },
                title = { Text("النسخ الاحتياطي قبل الخروج", fontWeight = FontWeight.ExtraBold) },
                text = {
                    if (exitBackupBusy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("جاري رفع النسخة إلى مجلد $activeFolder في Google Drive...")
                        }
                    } else {
                        Text("هل تريد رفع نسخة احتياطية الآن إلى مجلد $activeFolder في Google Drive قبل إغلاق التطبيق؟")
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !exitBackupBusy,
                        onClick = {
                            exitBackupBusy = true
                            exitScope.launch {
                                val token = GoogleDriveManager.requestSilentToken(context, store.settings.gdriveEmail)
                                if (token.isNullOrBlank()) {
                                    exitBackupBusy = false
                                    showExitBackupDialog = false
                                    settingsPageKey = "gdriveBackup"
                                    StoreRepository.showToast("يرجى إعادة ربط Google Drive لإتمام الرفع")
                                } else {
                                    val devLabel = safeDeviceLabel(context, store.settings.deviceId)
                                    val res = GoogleDriveManager.uploadDataBackup(
                                        token = token,
                                        folderName = activeFolder,
                                        prefix = activePrefix,
                                        deviceId = devLabel
                                    )
                                    exitBackupBusy = false
                                    showExitBackupDialog = false
                                    if (res.isSuccess) {
                                        activity?.finish()
                                    } else {
                                        StoreRepository.showToast(res.exceptionOrNull()?.message ?: "تعذر الرفع إلى Google Drive")
                                    }
                                }
                            }
                        }
                    ) {
                        Text("نسخ وخروج")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            enabled = !exitBackupBusy,
                            onClick = { showExitBackupDialog = false }
                        ) { Text("إلغاء") }
                        TextButton(
                            enabled = !exitBackupBusy,
                            onClick = {
                                showExitBackupDialog = false
                                activity?.finish()
                            }
                        ) { Text("خروج بدون نسخ") }
                    }
                }
            )
        }

        // Floating auto-dismissing guidance popup rendered above all dialogs/modals
        toastMsg?.let { msg ->
            GuidancePopupDialog(
                message = msg,
                onDismiss = { StoreRepository.clearToast() }
            )
        }
    }
}

@Composable
private fun GuidancePopupDialog(
    message: String,
    onDismiss: () -> Unit
) {
    val trimmed = message.trim()
    val isSuccess = trimmed.startsWith("تم ") || trimmed.startsWith("تمت ") || trimmed == "تم"
    val isWarning = !isSuccess && listOf(
        "أدخل", "ادخل", "اختر", "حدد", "يرجى", "يجب", "تحقق",
        "لا يوجد", "لا توجد", "لا يمكن", "غير", "تعذر", "خطأ",
        "موجود", "أضف", "خارج", "فشل", "ناقص", "مطلوب"
    ).any { trimmed.contains(it) }

    val accent = when {
        isSuccess -> Color(0xFF1B8A4B)
        isWarning -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = when {
        isSuccess -> Icons.Rounded.CheckCircle
        isWarning -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.Info
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window?.setDimAmount(0f)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clickable(onClick = onDismiss)
                    .testTag("guidance_popup_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.8.dp, accent.copy(alpha = 0.65f)),
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = trimmed,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

data class SidebarItemEntry(
    val key: String = "",
    val icon: String = "",
    val label: String,
    val route: String? = null,
    val settingsKey: String? = null,
    val actionKey: String? = null,
    val comingSoon: Boolean = false,
    val isHeader: Boolean = false
)

@Composable
fun SidebarItemRow(
    entry: SidebarItemEntry,
    currentPage: String,
    navigate: (String) -> Unit,
    onOpenSettingsPage: (String) -> Unit,
    onOpenSettingsDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    isSubItem: Boolean = false
) {
    val active = entry.route != null && currentPage == entry.route
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onCloseDrawer()
                when {
                    entry.comingSoon -> {
                        StoreRepository.showToast("قريباً — ${entry.label}")
                    }
                    entry.route != null -> {
                        navigate(entry.route)
                    }
                    entry.settingsKey != null -> {
                        onOpenSettingsPage(entry.settingsKey)
                    }
                    entry.actionKey == "settings" -> {
                        onOpenSettingsDrawer()
                    }
                }
            }
            .background(if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent)
            .padding(horizontal = if (isSubItem) 28.dp else 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = entry.icon, fontSize = 20.sp)
        }
        Text(
            text = entry.label,
            fontWeight = FontWeight.Medium,
            fontSize = if (isSubItem) 13.5.sp else 14.sp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Designer3DText(text: String) {
    val primary = MaterialTheme.colorScheme.primary
    val baseStyle = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        lineHeight = 26.sp
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(top = 2.dp, bottom = 5.dp)
    ) {
        // Deepest extrusion layer with soft cast shadow
        Text(
            text = text,
            style = baseStyle.copy(
                color = primary.darken(0.28f),
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.30f),
                    offset = Offset(2f, 8f),
                    blurRadius = 10f
                )
            ),
            modifier = Modifier.offset(x = 2.8.dp, y = 3.2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // Mid 3D depth layers
        Text(
            text = text,
            style = baseStyle.copy(color = primary.darken(0.42f)),
            modifier = Modifier.offset(x = 2.1.dp, y = 2.4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = text,
            style = baseStyle.copy(color = primary.darken(0.55f)),
            modifier = Modifier.offset(x = 1.4.dp, y = 1.6.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = text,
            style = baseStyle.copy(color = primary.darken(0.70f)),
            modifier = Modifier.offset(x = 0.7.dp, y = 0.8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // Top-left bevel highlight for embossed 3D shine
        Text(
            text = text,
            style = baseStyle.copy(color = Color.White.copy(alpha = 0.9f)),
            modifier = Modifier.offset(x = (-0.6).dp, y = (-0.6).dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // Main glossy gradient front face
        Text(
            text = text,
            style = baseStyle.copy(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primary,
                        primary.darken(0.84f)
                    )
                )
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
