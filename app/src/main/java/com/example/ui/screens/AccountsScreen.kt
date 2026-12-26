package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun AccountsHubScreen(
    onOpenSuppliers: () -> Unit,
    onOpenExpenseOwners: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoldBorderCard(
                modifier = Modifier.weight(1f).heightIn(min = 150.dp),
                onClick = onOpenSuppliers
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📦", fontSize = 36.sp)
                    Text("حسابات الموردين", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text("الأرصدة والسداد وفواتير المشتريات", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            GoldBorderCard(
                modifier = Modifier.weight(1f).heightIn(min = 150.dp),
                onClick = onOpenExpenseOwners
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("👷", fontSize = 36.sp)
                    Text("حسابات المصروفات للعمال والمواد", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Text("تسجيل ومتابعة مصروفات العمال والمواد", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun DistributionHubScreen(
    onOpenRentDistribute: () -> Unit,
    onOpenSellerSaudi: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoldBorderCard(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 156.dp)
                    .testTag("hub_rent_distribute"),
                onClick = onOpenRentDistribute
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🧾", fontSize = 36.sp)
                    Text(
                        text = "تقسيم خرج الاجارات جديد",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "تقسيم وتوزيع إيجارات الأسبوع على البياعين",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            GoldBorderCard(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 156.dp)
                    .testTag("hub_seller_saudi"),
                onClick = onOpenSellerSaudi
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("💱", fontSize = 36.sp)
                    Text(
                        text = "تقسيم السعودي على البياعين",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "شراء السعودي وحساب سعره وإرساله للبياعين",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountsScreen(
    kind: String, // "customer", "supplier", "expenseOwner", "rentOwner", "profitPartner"
    onOpenRemit: (String) -> Unit,
    onOpenTransferBetween: (String) -> Unit,
    onBack: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(store.settings.currency.ifBlank { "ريال يمني" }, 1.0)) }
    val folderFilteringEnabled = store.settings.accountFoldersEnabled
    val folders = StoreRepository.folderList(store, kind)
    val accounts = StoreRepository.accountList(store, kind)

    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(folderFilteringEnabled) {
        if (!folderFilteringEnabled) selectedFolderId = null
    }

    // Filters for Folder Account List matching screenshot 7c038df1
    val defaultCurName = StoreRepository.accountKindCurrency(store, kind)
    var curIdx by remember(kind, defaultCurName, currencies.size) {
        mutableIntStateOf(currencies.indexOfFirst { it.name == defaultCurName }.coerceAtLeast(0))
    }
    val cur = currencies.getOrElse(curIdx) { currencies.first() }
    val curRate = if (cur.rate > 0.0) cur.rate else 1.0
    val fmtAmt: (Double) -> String = { v -> StoreRepository.fmtAmount(v / curRate, cur.name) }
    var sortMode by remember { mutableStateOf("name") } // "name", "balanceHigh", "balanceLow"
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }

    // Dialog states
    var showAddFolder by remember { mutableStateOf(false) }
    var showAddAccount by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var addTxnMode by remember { mutableStateOf<String?>(null) }
    var showRentDistribute by remember { mutableStateOf(false) }

    // Long-press menus
    var lpFolder by remember { mutableStateOf<Folder?>(null) }
    var renameFolderTarget by remember { mutableStateOf<Folder?>(null) }
    var deleteFolderConfirm by remember { mutableStateOf<Folder?>(null) }
    var lpAccount by remember { mutableStateOf<Account?>(null) }
    var folderPickRequest by remember { mutableStateOf<Pair<String, Account>?>(null) } // "copy"/"move" to account
    var deleteAccountConfirm by remember { mutableStateOf<Account?>(null) }

    val pageTitle = when (kind) {
        "customer" -> "حسابات البياعين"
        "supplier" -> "حسابات الموردين"
        "expenseOwner" -> "حسابات المصروفات للعمال والمواد"
        "rentOwner" -> "حسابات الاجارات جديد"
        "profitPartner" -> "حسابات الارباح للمورد والبياع"
        "generalAccount" -> "الحسابات الخصوصية"
        else -> "الحسابات"
    }
    val selectedFolder = if (folderFilteringEnabled) folders.find { it.id == selectedFolderId } else null
    val selectedAccount = accounts.find { it.id == selectedAccountId }
    val showAccountList = !folderFilteringEnabled || selectedFolder != null

    BackHandler {
        when {
            showRentDistribute -> showRentDistribute = false
            selectedAccount != null -> selectedAccountId = null
            folderFilteringEnabled && selectedFolder != null -> selectedFolderId = null
            else -> onBack()
        }
    }

    // LEVEL 3: Seller Branches System (#accountBranches & #controlPage) for customers, or Ledger View for others
    if (selectedAccount != null) {
        if (showRentDistribute) {
            RentDistributeScreen(
                store = store,
                rentOwnerId = selectedAccount.id,
                onBack = { showRentDistribute = false }
            )
        } else if (kind == "customer") {
            SellerBranchesScreen(
                customer = selectedAccount,
                onBack = { selectedAccountId = null },
                onOpenRemit = onOpenRemit
            )
        } else {
            AccountLedgerView(
                kind = kind,
                account = selectedAccount,
                pageTitle = pageTitle,
                onBack = { selectedAccountId = null },
                onOpenRemit = onOpenRemit,
                onOpenTransferBetween = onOpenTransferBetween,
                onOpenEditAccount = { editingAccount = it },
                onOpenAddTxn = { mode -> addTxnMode = mode },
                onOpenRentDistribute = { showRentDistribute = true }
            )
        }
    } else {
        // LEVEL 1 (Folders) & LEVEL 2 (Folder Account List matching screenshot 7c038df1)
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header unified with active app theme
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (folderFilteringEnabled && selectedFolder != null) selectedFolderId = null else onBack()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = if (folderFilteringEnabled && selectedFolder != null) selectedFolder.name else pageTitle,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 56.dp)
                    )
                }

                if (showAccountList) {
                    // ===== Accounts List (Direct default view, or filtered by selectedFolder when folder mode is enabled) =====
                    val folderAccounts = if (folderFilteringEnabled && selectedFolder != null) {
                        accounts.filter { it.folderId == selectedFolder.id }
                    } else {
                        accounts
                    }
                    val effectiveAccounts = remember(folderAccounts, dateFrom, dateTo, sortMode, kind) {
                        val list = folderAccounts.map { acc ->
                            val bal = if (kind == "customer") {
                                if (dateFrom.isBlank() && dateTo.isBlank()) {
                                    StoreRepository.sellerControlBalance(acc, "sales")
                                } else {
                                    round2(
                                        acc.transactions
                                            .filter {
                                                StoreRepository.isSellerSalesTxn(it) &&
                                                    (dateFrom.isBlank() || it.date >= dateFrom) &&
                                                    (dateTo.isBlank() || it.date <= dateTo)
                                            }
                                            .sumOf { it.debit - it.credit }
                                    )
                                }
                            } else {
                                if (dateFrom.isBlank() && dateTo.isBlank()) acc.balance
                                else acc.transactions
                                    .filter { (dateFrom.isBlank() || it.date >= dateFrom) && (dateTo.isBlank() || it.date <= dateTo) }
                                    .sumOf { it.debit - it.credit }
                            }
                            acc to bal
                        }
                        when (sortMode) {
                            "balanceHigh" -> list.sortedByDescending { it.second }
                            "balanceLow" -> list.sortedBy { it.second }
                            else -> list.sortedBy { it.first.name }
                        }
                    }

                    val sumForYou = round2(effectiveAccounts.sumOf { if (it.second > 0) it.second else 0.0 })
                    val sumOnYou = round2(effectiveAccounts.sumOf { if (it.second < 0) -it.second else 0.0 })
                    val remaining = round2(sumForYou - sumOnYou)

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Currency selector gold-bordered card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("العملة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    CompactDropdownBox(
                                        selectedLabel = cur.displayLabel(),
                                        items = currencies.mapIndexed { i, c -> i to c.displayLabel() },
                                        onSelect = { curIdx = it.first },
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // 3 compact pill summary cards (color-coded amounts only)
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FolderPillTotal(fmtAmt(sumForYou), CashboxGreenText, Modifier.weight(1f))
                                FolderPillTotal(fmtAmt(sumOnYou), CashboxRedText, Modifier.weight(1f))
                                FolderPillTotal(
                                    fmtAmt(abs(remaining)),
                                    if (remaining >= 0) CashboxGreenText else CashboxRedText,
                                    Modifier.weight(1f)
                                )
                            }
                        }

                        // Sort card + إعادة الترتيب button
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("ترتيب حسب", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    val sorts = listOf("name" to "الاسم", "balanceHigh" to "الأعلى رصيداً", "balanceLow" to "الأقل رصيداً")
                                    CompactDropdownBox(
                                        selectedLabel = sorts.find { it.first == sortMode }?.second ?: "الاسم",
                                        items = sorts,
                                        onSelect = { sortMode = it.first },
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { sortMode = "name" },
                                        shape = RoundedCornerShape(9.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            Text("إعادة الترتيب", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                    }
                                }
                            }
                        }

                        // Date range filter card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("فلترة التواريخ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    CompactDateField(dateFrom, "سنة/شهر/يوم", { dateFrom = it }, Modifier.weight(1f))
                                    Text("إلى", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    CompactDateField(dateTo, "سنة/شهر/يوم", { dateTo = it }, Modifier.weight(1f))
                                }
                            }
                        }

                        // Account Rows matching screenshot 7c038df1
                        if (effectiveAccounts.isEmpty()) {
                            item {
                                EmptyPlaceholder(
                                    "👥",
                                    if (folderFilteringEnabled && selectedFolder != null) "لا توجد حسابات في هذا المجلد" else "لا توجد حسابات بعد",
                                    "اضغط زر ＋ لإضافة حساب جديد"
                                )
                            }
                        } else {
                            items(effectiveAccounts, key = { it.first.id }) { (acc, displayBal) ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { selectedAccountId = acc.id },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lpAccount = acc
                                            }
                                        ),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = acc.name.trim().take(1).ifBlank { "؟" },
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 18.sp
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = acc.name,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = acc.phone.ifBlank { "بدون هاتف" },
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            val balColor = if (displayBal >= 0.0) CashboxGreenText else CashboxRedText
                                            Text(
                                                text = fmtAmt(abs(displayBal)),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                color = balColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // ===== LEVEL 1: Folders Home with Long-Press =====
                    val folderBalances = accounts.map { acc ->
                        if (kind == "customer") StoreRepository.sellerControlBalance(acc, "sales") else acc.balance
                    }
                    val totalBalance = round2(folderBalances.sum())
                    val totalDebit = round2(folderBalances.sumOf { if (it > 0) it else 0.0 })
                    val totalCredit = round2(folderBalances.sumOf { if (it < 0) -it else 0.0 })
                    Column(
                        modifier = Modifier.weight(1f).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryStatCard("", StoreRepository.fmt(totalDebit), GreenSuccess, Modifier.weight(1f))
                            SummaryStatCard("", StoreRepository.fmt(totalCredit), RedDanger, Modifier.weight(1f))
                            SummaryStatCard("", StoreRepository.fmt(abs(totalBalance)), if (totalBalance >= 0) GreenSuccess else RedDanger, Modifier.weight(1f))
                        }
                        val orderedFolders = remember(folders, accounts) {
                            val activeFolderIds = accounts.map { it.folderId }.toSet()
                            val list = folders.filter { it.id in activeFolderIds || isMainFolderName(it.name) }
                            list.filterNot { isMainFolderName(it.name) } + list.filter { isMainFolderName(it.name) }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(orderedFolders, key = { it.id }) { folder ->
                                val cnt = accounts.count { it.folderId == folder.id }
                                val isMain = isMainFolderName(folder.name)
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 124.dp)
                                        .combinedClickable(
                                            onClick = { selectedFolderId = folder.id },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lpFolder = folder
                                            }
                                        )
                                        .testTag("folder_card_${folder.id}"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isMain) 1.5.dp else 1.dp,
                                        color = if (isMain) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    shadowElevation = 2.dp
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        IconButton(
                                            onClick = { lpFolder = folder },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .testTag("folder_menu_${folder.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "خيارات مجلد ${folder.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (isMain) MaterialTheme.colorScheme.secondaryContainer
                                                        else MaterialTheme.colorScheme.primaryContainer
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(if (isMain) "🗂️" else "📁", fontSize = 24.sp)
                                            }
                                            Text(
                                                folder.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                textAlign = TextAlign.Center,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text("$cnt حساب", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Separate FABs: when folder filtering is active on Level 1, add a folder; otherwise add an account directly
            if (folderFilteringEnabled && selectedFolder == null) {
                FloatingActionButton(
                    onClick = { showAddFolder = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .navigationBarsPadding()
                        .testTag("add_folder_fab"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        Icons.Default.CreateNewFolder,
                        contentDescription = "إضافة مجلد جديد",
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                FloatingActionButton(
                    onClick = { showAddAccount = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .navigationBarsPadding()
                        .testTag("add_account_fab"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "إضافة حساب جديد",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }

    // ===== Long-Press / Menu Options for Folder =====
    lpFolder?.let { folder ->
        LongPressSheetDialog(
            title = folder.name,
            items = listOf(
                LpSheetItem("✏️", "تعديل اسم المجلد") { renameFolderTarget = folder },
                LpSheetItem("🗑️", "حذف المجلد", danger = true) { deleteFolderConfirm = folder }
            ),
            onDismiss = { lpFolder = null }
        )
    }

    deleteFolderConfirm?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleteFolderConfirm = null },
            title = { Text("تأكيد حذف المجلد") },
            text = { Text("هل تريد حذف المجلد \"${folder.name}\"؟") },
            confirmButton = {
                Button(
                    onClick = {
                        val err = StoreRepository.deleteFolder(kind, folder.id)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            if (selectedFolderId == folder.id) selectedFolderId = null
                            StoreRepository.showToast("تم حذف المجلد")
                        }
                        deleteFolderConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteFolderConfirm = null }) { Text("إلغاء") } }
        )
    }

    renameFolderTarget?.let { folder ->
        var name by remember(folder.id) { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("تعديل اسم المجلد") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم المجلد") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        StoreRepository.showToast("يرجى إدخال اسم المجلد أولاً")
                        return@Button
                    }
                    StoreRepository.renameFolder(kind, folder.id, name)
                    renameFolderTarget = null
                    StoreRepository.showToast("تم تعديل اسم المجلد")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renameFolderTarget = null }) { Text("إلغاء") } }
        )
    }

    // ===== Long-Press Menu for Account Row (data.js line 1416) =====
    lpAccount?.let { acc ->
        val sheetItems = buildList {
            add(LpSheetItem("✎", "تعديل الحساب") { editingAccount = acc })
            add(LpSheetItem("🗑️", "حذف الحساب", danger = true) { deleteAccountConfirm = acc })
            add(LpSheetItem("🖨️", "طباعة كشف للفترة المحددة") {
                val html = PrintHtmlTemplates.buildAccountLedgerHtml(
                    store = store,
                    account = acc,
                    transactions = acc.transactions,
                    currencyName = defaultCurName,
                    currencyRate = currencies.find { it.name == defaultCurName }?.rate?.takeIf { it > 0 } ?: 1.0,
                    title = "كشف حساب"
                )
                AndroidActions.printHtml(context, "كشف حساب ${acc.name}", html, store.settings)
            })
            add(LpSheetItem("✔", "طباعة مصادقة حساب للفترة المحددة") {
                val html = PrintHtmlTemplates.buildAccountLedgerHtml(
                    store = store,
                    account = acc,
                    transactions = acc.transactions,
                    currencyName = defaultCurName,
                    currencyRate = currencies.find { it.name == defaultCurName }?.rate?.takeIf { it > 0 } ?: 1.0,
                    title = "مصادقة حساب"
                )
                AndroidActions.printHtml(context, "مصادقة حساب ${acc.name}", html, store.settings)
            })
            if (kind != "customer" && folderFilteringEnabled) {
                add(LpSheetItem("⎘", "نسخ الحساب إلى مجلد آخر") { folderPickRequest = "copy" to acc })
                add(LpSheetItem("📁", "نقل الحساب إلى مجلد آخر") { folderPickRequest = "move" to acc })
            }
        }
        LongPressSheetDialog(title = acc.name, items = sheetItems, onDismiss = { lpAccount = null })
    }

    folderPickRequest?.let { (mode, acc) ->
        val others = folders.filter { it.id != acc.folderId }
        if (others.isEmpty()) {
            StoreRepository.showToast("لا توجد مجلدات أخرى")
            folderPickRequest = null
        } else {
            LongPressSheetDialog(
                title = if (mode == "copy") "نسخ الحساب إلى مجلد" else "نقل الحساب إلى مجلد",
                items = others.map { f ->
                    LpSheetItem("📁", f.name) {
                        StoreRepository.moveOrCopyAccountToFolder(kind, acc.id, f.id, isCopy = mode == "copy")
                        StoreRepository.showToast(if (mode == "move") "تم نقل الحساب" else "تم نسخ الحساب")
                    }
                },
                onDismiss = { folderPickRequest = null }
            )
        }
    }

    deleteAccountConfirm?.let { acc ->
        AlertDialog(
            onDismissRequest = { deleteAccountConfirm = null },
            title = { Text("تأكيد حذف الحساب") },
            text = { Text("حذف الحساب \"${acc.name}\" وكل معاملاته؟") },
            confirmButton = {
                Button(
                    onClick = {
                        StoreRepository.deleteAccount(kind, acc.id)
                        if (selectedAccountId == acc.id) selectedAccountId = null
                        deleteAccountConfirm = null
                        StoreRepository.showToast("تم حذف الحساب")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteAccountConfirm = null }) { Text("إلغاء") } }
        )
    }

    // ===== Add Folder Dialog =====
    if (showAddFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFolder = false },
            title = { Text("إضافة مجلد جديد") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم المجلد") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isBlank()) {
                        StoreRepository.showToast("يرجى إدخال اسم المجلد أولاً")
                        return@Button
                    }
                    StoreRepository.update { st ->
                        val targetList = StoreRepository.folderList(st, kind)
                        val newFolder = Folder("f-${System.currentTimeMillis()}", cleanName)
                        val mainIdx = targetList.indexOfFirst { isMainFolderName(it.name) }
                        if (mainIdx >= 0 && !isMainFolderName(cleanName)) {
                            targetList.add(mainIdx, newFolder)
                        } else {
                            targetList.add(newFolder)
                        }
                    }
                    showAddFolder = false
                    StoreRepository.showToast("تمت إضافة المجلد")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddFolder = false }) { Text("إلغاء") } }
        )
    }

    // ===== Add / Edit Account Dialog =====
    if (showAddAccount || editingAccount != null) {
        val editing = editingAccount
        val orderedDialogFolders = remember(folders) {
            folders.filterNot { isMainFolderName(it.name) } + folders.filter { isMainFolderName(it.name) }
        }
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var phone by remember(editing) { mutableStateOf(editing?.phone ?: "") }
        var opening by remember(editing) { mutableStateOf("0") }
        var limit by remember(editing) { mutableStateOf(editing?.creditLimit?.toString() ?: "0") }
        var chosenFolderId by remember(editing, selectedFolderId) {
            mutableStateOf(
                editing?.folderId?.takeIf { id -> orderedDialogFolders.any { it.id == id } }
                    ?: selectedFolderId?.takeIf { id -> orderedDialogFolders.any { it.id == id } }
                    ?: ""
            )
        }
        var folderError by remember(editing, selectedFolderId) { mutableStateOf(false) }
        val isProfitPartner = kind == "profitPartner"
        var chosenPartnerRole by remember(editing, kind) {
            mutableStateOf(
                if (isProfitPartner) editing?.partnerRole?.takeIf { it == "supplier" || it == "seller" }.orEmpty()
                else ""
            )
        }
        var partnerRoleError by remember(editing, kind) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddAccount = false; editingAccount = null },
            title = {
                Text(
                    if (editing == null) "إضافة حساب جديد" else "تعديل الحساب",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.toEnglishDigits() },
                        label = { Text("الاسم *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("account_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.toEnglishDigits() },
                        label = { Text("رقم الهاتف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("account_phone_input")
                    )
                    if (editing == null) {
                        OutlinedTextField(
                            value = opening,
                            onValueChange = { opening = it.toEnglishDigits() },
                            label = { Text("الرصيد الافتتاحي") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("account_opening_input")
                        )
                    }
                    OutlinedTextField(
                        value = limit,
                        onValueChange = { limit = it.toEnglishDigits() },
                        label = { Text("سقف المديونية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("account_limit_input")
                    )
                    if (isProfitPartner) {
                        ProfitPartnerRoleSelector(
                            selectedRole = chosenPartnerRole,
                            onRoleSelected = {
                                chosenPartnerRole = it
                                partnerRoleError = false
                            },
                            isError = partnerRoleError,
                            testTag = "profit_partner_role"
                        )
                    }
                    FolderSelectorField(
                        folders = orderedDialogFolders,
                        selectedFolderId = chosenFolderId,
                        onFolderSelected = {
                            chosenFolderId = it
                            folderError = false
                        },
                        isError = folderError,
                        testTag = "account_folder_picker"
                    )
                    if (folderError) {
                        Text(
                            text = "يجب اختيار المجلد أولاً قبل إضافة الحساب.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) { StoreRepository.showToast("أدخل الاسم"); return@Button }
                        if (isProfitPartner && chosenPartnerRole != "supplier" && chosenPartnerRole != "seller") {
                            partnerRoleError = true
                            StoreRepository.showToast("يجب تحديد الحساب (مورد أو بياع) أولاً")
                            return@Button
                        }
                        if (chosenFolderId.isBlank() || orderedDialogFolders.none { it.id == chosenFolderId }) {
                            folderError = true
                            StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
                            return@Button
                        }
                        if (editing != null) {
                            StoreRepository.editAccount(
                                kind = kind,
                                accountId = editing.id,
                                name = name,
                                phone = phone,
                                creditLimit = limit.toDoubleOrNull() ?: 0.0,
                                folderId = chosenFolderId,
                                partnerRole = if (isProfitPartner) chosenPartnerRole else null
                            )
                            editingAccount = null
                            StoreRepository.showToast("تم تعديل الحساب")
                        } else {
                            val op = opening.toDoubleOrNull() ?: 0.0
                            StoreRepository.update { st ->
                                val targetFolders = StoreRepository.folderList(st, kind)
                                val targetFolder = chosenFolderId
                                    .takeIf { id -> id.isNotBlank() && targetFolders.any { it.id == id } }
                                    ?: return@update
                                val acc = Account(
                                    id = System.currentTimeMillis(),
                                    name = name.trim(),
                                    phone = phone.trim(),
                                    balance = op,
                                    folderId = targetFolder,
                                    creditLimit = limit.toDoubleOrNull() ?: 0.0,
                                    partnerRole = if (isProfitPartner) chosenPartnerRole else ""
                                )
                                if (op != 0.0) {
                                    acc.transactions.add(
                                        AccountTxn(
                                            id = "OP",
                                            date = todayIso(),
                                            type = "رصيد افتتاحي",
                                            note = "رصيد بداية المدة",
                                            debit = if (op > 0) op else 0.0,
                                            credit = if (op < 0) -op else 0.0,
                                            balance = op,
                                            kind = if (kind == "customer") "sales" else ""
                                        )
                                    )
                                }
                                StoreRepository.accountList(st, kind).add(acc)
                            }
                            showAddAccount = false
                            StoreRepository.showToast("تم حفظ الحساب")
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("account_save_button")
                ) { Text("💾 حفظ") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddAccount = false; editingAccount = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إلغاء") }
            }
        )
    }

    // ===== Add Transaction Dialog =====
    if (addTxnMode != null && selectedAccount != null) {
        var txnType by remember(addTxnMode) { mutableStateOf(addTxnMode!!) }
        var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(todayIso()) }
        var note by remember { mutableStateOf("") }
        var selectedBox by remember { mutableStateOf(store.cashboxes.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { addTxnMode = null },
            title = { Text("إضافة معاملة — ${selectedAccount.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = txnType == "debit", onClick = { txnType = "debit" }, label = { Text("لكم (+)") })
                        FilterChip(selected = txnType == "credit", onClick = { txnType = "credit" }, label = { Text("عليكم (−)") })
                    }
                    OutlinedTextField(value = amount, onValueChange = { amount = it.toEnglishDigits() }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = date,
                        onDateSelected = { date = it },
                        useCreamStyle = false,
                        testTag = "account_txn_date"
                    )
                    if (kind != "generalAccount") {
                        YafaceDropdown("الصندوق", store.cashboxes, selectedBox, { it.name }, { selectedBox = it })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it.toEnglishDigits() }, label = { Text("البيان") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) { StoreRepository.showToast("أدخل مبلغاً صحيحاً"); return@Button }
                    StoreRepository.update { st ->
                        val acc = StoreRepository.accountList(st, kind).find { it.id == selectedAccount.id } ?: return@update
                        val isDebit = txnType == "debit"
                        acc.balance = round2(acc.balance + if (isDebit) amt else -amt)
                        val tid = "TX-${System.currentTimeMillis().toString().takeLast(6)}"
                        acc.transactions.add(
                            AccountTxn(
                                id = tid,
                                date = date,
                                type = if (isDebit) "مديونية" else "تسديد",
                                note = note,
                                debit = if (isDebit) amt else 0.0,
                                credit = if (isDebit) 0.0 else amt,
                                balance = acc.balance,
                                ref = tid,
                                kind = if (kind == "customer") "sales" else ""
                            )
                        )
                        if (kind == "customer") StoreRepository.recomputeSellerSalesBalance(acc)
                        if (kind != "generalAccount" && !isDebit && selectedBox != null) {
                            st.cash.add(CashTransaction(date, "صرف", "${acc.name} — $note", -amt, selectedBox!!.id, StoreRepository.boxBase(st, selectedBox!!.id)))
                        }
                    }
                    addTxnMode = null
                    StoreRepository.showToast("تم حفظ المعاملة")
                }) { Text("حفظ المعاملة") }
            },
            dismissButton = { TextButton(onClick = { addTxnMode = null }) { Text("إلغاء") } }
        )
    }

}

@Composable
private fun FolderPillTotal(value: String, valueColor: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactDateField(value: String, placeholder: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    var openDialog by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clickable { openDialog = true },
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value.ifBlank { placeholder },
                fontSize = 11.sp,
                color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        }
    }
    if (openDialog) {
        EnglishDatePickerDialog(
            initialDateIso = value.ifBlank { todayIso() },
            onDateSelected = {
                onValueChange(it.toEnglishDigits())
                openDialog = false
            },
            onDismiss = { openDialog = false },
            onClear = {
                onValueChange("")
                openDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderSelectorField(
    folders: List<Folder>,
    selectedFolderId: String,
    onFolderSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    testTag: String = "folder_selector"
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = remember(folders, selectedFolderId) {
        folders.find { it.id == selectedFolderId }?.name.orEmpty()
    }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            isError = isError,
            label = { Text("اختر المجلد *") },
            placeholder = { Text("اختر مجلد...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            folders.forEach { folder ->
                val isSelected = folder.id == selectedFolderId
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = folder.name,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    onClick = {
                        onFolderSelected(folder.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun ProfitPartnerRoleSelector(
    selectedRole: String,
    onRoleSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    testTag: String = "profit_partner_role"
) {
    val options = listOf("supplier" to "مورد", "seller" to "بياع")
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "تحديد الحساب *",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (roleKey, roleLabel) ->
                val isSelected = selectedRole == roleKey
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onRoleSelected(roleKey) }
                        .testTag("${testTag}_$roleKey"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isError -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outline
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                            contentDescription = roleLabel,
                            tint = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isError -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = roleLabel,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (isError) {
            Text(
                text = "يجب تحديد الحساب (مورد أو بياع) أولاً قبل الحفظ.",
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
