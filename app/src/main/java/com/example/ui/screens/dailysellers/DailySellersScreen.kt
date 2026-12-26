package com.example.ui.screens.dailysellers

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.theme.RedDanger
import com.example.ui.theme.darken
import com.example.ui.theme.themeHeaderBrush

private enum class DailyView {
    HOME, ACCOUNTS, TYPES, ACCOUNT_WEEKS, WEEK, SELLER
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailySellersScreen(
    onBack: () -> Unit
) {
    val store by StoreRepository.store.collectAsState()
    if (!store.settings.dailySellersSetupCompleted) {
        DailySellersSetupGuide(
            accounts = store.dailySellerAccounts,
            weeks = store.dailySellerWeeks,
            onBack = onBack,
            onFinish = {
                StoreRepository.update { it.settings.dailySellersSetupCompleted = true }
            }
        )
        return
    }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val curLabel = StoreRepository.currencyLabel(store.settings.currency, store.currencies)

    var currentView by remember { mutableStateOf(DailyView.HOME) }
    var currentWeekId by remember { mutableStateOf<String?>(null) }
    var currentAccountId by remember { mutableStateOf<String?>(null) }
    var sellerBackTarget by remember { mutableStateOf(DailyView.WEEK) }

    // Multi-select CAB state
    var selectionActive by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    // Dialog states
    var showMenuDialog by remember { mutableStateOf(false) }
    var weekDialogTarget by remember { mutableStateOf<Pair<Boolean, DailySellerWeek?>>(false to null) }
    var accountDialogTarget by remember { mutableStateOf<Pair<Boolean, DailySellerAccount?>>(false to null) }
    var typeDialogTarget by remember { mutableStateOf<Pair<Boolean, DailySellerType?>>(false to null) }
    var typeActionsTarget by remember { mutableStateOf<DailySellerType?>(null) }
    var showSelectAccountsDialog by remember { mutableStateOf(false) }
    var entryDialogTarget by remember { mutableStateOf<Pair<Boolean, DailySellerEntry?>>(false to null) }
    var moveCopyMode by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun clearSelection() {
        selectionActive = false
        selectedIds = emptySet()
    }

    fun navigateView(v: DailyView, weekId: String? = null, accountId: String? = null, backTo: DailyView = DailyView.WEEK) {
        clearSelection()
        currentView = v
        currentWeekId = weekId
        currentAccountId = accountId
        sellerBackTarget = backTo
    }

    fun handleBackAction() {
        if (showMenuDialog) {
            showMenuDialog = false
            return
        }
        if (selectionActive) {
            clearSelection()
            return
        }
        when (currentView) {
            DailyView.HOME -> onBack()
            DailyView.ACCOUNTS, DailyView.TYPES, DailyView.WEEK -> navigateView(DailyView.HOME)
            DailyView.ACCOUNT_WEEKS -> navigateView(DailyView.ACCOUNTS)
            DailyView.SELLER -> {
                if (sellerBackTarget == DailyView.ACCOUNT_WEEKS) {
                    navigateView(DailyView.ACCOUNT_WEEKS, accountId = currentAccountId)
                } else {
                    navigateView(DailyView.WEEK, weekId = currentWeekId)
                }
            }
        }
    }

    BackHandler(onBack = ::handleBackAction)

    fun toggleOrOpen(id: String, onOpen: () -> Unit) {
        if (selectionActive) {
            val next = if (id in selectedIds) selectedIds - id else selectedIds + id
            if (next.isEmpty()) clearSelection() else selectedIds = next
        } else {
            onOpen()
        }
    }

    fun startSelection(id: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        selectionActive = true
        selectedIds = selectedIds + id
    }

    val activeWeek = currentWeekId?.let { id -> store.dailySellerWeeks.find { it.id == id } }
    val activeAccount = currentAccountId?.let { id -> store.dailySellerAccounts.find { it.id == id } }

    val allIdsInContext: List<String> = when (currentView) {
        DailyView.HOME -> store.dailySellerWeeks.map { it.id }
        DailyView.ACCOUNTS -> store.dailySellerAccounts.map { it.id }
        DailyView.TYPES -> store.dailySellerTypes.map { it.id }
        DailyView.ACCOUNT_WEEKS -> store.dailySellerWeeks.filter { currentAccountId in it.accountIds }.map { it.id }
        DailyView.WEEK -> activeWeek?.accountIds.orEmpty()
        DailyView.SELLER -> if (activeWeek != null && currentAccountId != null) {
            sellerEntries(activeWeek, currentAccountId!!).map { it.id }
        } else emptyList()
    }

    val topTitle = when (currentView) {
        DailyView.HOME -> "تفصيل البياعين اليومي"
        DailyView.ACCOUNTS -> "الحسابات"
        DailyView.TYPES -> "الأنواع"
        DailyView.ACCOUNT_WEEKS -> activeAccount?.let { "معاملات: ${it.name}" } ?: "معاملات الحساب"
        DailyView.WEEK -> activeWeek?.name ?: "الأسبوع"
        DailyView.SELLER -> "${activeAccount?.name ?: "حساب"} - ${activeWeek?.name ?: ""}"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar or Contextual Action Bar (CAB)
            if (selectionActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary.darken(0.45f))
                        .statusBarsPadding()
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = ::clearSelection) {
                        Icon(Icons.Default.Close, contentDescription = "إلغاء التحديد", tint = Color.White)
                    }
                    Text(
                        text = "${selectedIds.size} محدد",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedIds.size == 1) {
                        CabChip("تعديل") {
                            val id = selectedIds.first()
                            when (currentView) {
                                DailyView.HOME, DailyView.ACCOUNT_WEEKS ->
                                    weekDialogTarget = true to store.dailySellerWeeks.find { it.id == id }
                                DailyView.ACCOUNTS, DailyView.WEEK ->
                                    accountDialogTarget = true to store.dailySellerAccounts.find { it.id == id }
                                DailyView.SELLER ->
                                    entryDialogTarget = true to activeWeek?.let { w ->
                                        sellerEntries(w, currentAccountId.orEmpty()).find { it.id == id }
                                    }
                                DailyView.TYPES -> Unit
                            }
                        }
                    }
                    CabChip("الكل") {
                        if (allIdsInContext.isNotEmpty()) {
                            if (selectedIds.size == allIdsInContext.size) clearSelection()
                            else selectedIds = allIdsInContext.toSet()
                        }
                    }
                    if (currentView == DailyView.SELLER) {
                        CabChip("نقل") { moveCopyMode = "move" }
                        CabChip("نسخ") { moveCopyMode = "copy" }
                    }
                    CabChip("طباعة") {
                        val key = when (currentView) {
                            DailyView.HOME -> "home"
                            DailyView.ACCOUNTS -> "accounts"
                            DailyView.ACCOUNT_WEEKS -> "accountWeeks"
                            DailyView.WEEK -> "week"
                            DailyView.SELLER -> "seller"
                            DailyView.TYPES -> return@CabChip
                        }
                        val html = buildDailySellersPrintHtml(store, key, selectedIds, currentWeekId, currentAccountId)
                        AndroidActions.printHtml(context, "تفصيل البياعين اليومي", html, store.settings)
                    }
                    CabChip("مسح", danger = true) { confirmDelete = true }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = ::handleBackAction,
                        modifier = Modifier.testTag("daily_sellers_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = topTitle,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                    )
                    if (currentView == DailyView.HOME) {
                        IconButton(
                            onClick = { showMenuDialog = !showMenuDialog },
                            modifier = Modifier.testTag("daily_sellers_menu_button")
                        ) {
                            Icon(
                                imageVector = if (showMenuDialog) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Menu,
                                contentDescription = if (showMenuDialog) "إغلاق القائمة" else "القائمة",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Content body + FAB + side drawer cleanly underneath the top bar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Content body per view
                    when (currentView) {
                DailyView.HOME -> {
                    val list = remember(store.dailySellerWeeks) { store.dailySellerWeeks.reversed() }
                    if (list.isEmpty()) {
                        DailyEmptyState("📅", "لا توجد أسابيع بيعية بعد.\nاضغط على زر ＋ لإضافة أسبوع جديد.")
                    } else {
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
                            SectionHeader("الأسابيع البيعية (${list.size})", "اضغط مطولاً للتحديد")
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 96.dp)
                            ) {
                                items(list, key = { it.id }) { week ->
                                    DailyWeekGridCard(
                                        week = week,
                                        badgeLabel = "${week.accountIds.size} حساب",
                                        totals = weekTotals(week),
                                        selectionMode = selectionActive,
                                        selected = week.id in selectedIds,
                                        onClick = { toggleOrOpen(week.id) { navigateView(DailyView.WEEK, weekId = week.id) } },
                                        onLongClick = { startSelection(week.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                DailyView.ACCOUNTS -> {
                    val allEntries = remember(store.dailySellerWeeks) {
                        store.dailySellerWeeks.flatMap { w -> w.accountIds.flatMap { sellerEntries(w, it) } }
                    }
                    val allAgg = remember(allEntries) { aggregateEntries(allEntries) }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DailySummaryCard(
                            title = "ملخص جميع الحسابات حسب النوع (منفصل ومجمع)",
                            currencyLabel = curLabel,
                            agg = allAgg
                        )
                        if (store.dailySellerAccounts.isEmpty()) {
                            DailyEmptyState("👥", "لا توجد حسابات مضافة.\nاضغط على زر ＋ لإضافة حساب جديد.")
                        } else {
                            SectionHeader("قائمة الحسابات (${store.dailySellerAccounts.size})", "اضغط مطولاً للتحديد")
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 96.dp)
                            ) {
                                items(store.dailySellerAccounts, key = { it.id }) { acc ->
                                    val (gt, wCount) = accountGrandTotals(store, acc.id)
                                    DailyAccountRow(
                                        title = acc.name,
                                        badgeText = "$wCount أسبوع",
                                        totalQty = gt.totalQty,
                                        totalAmount = gt.totalAmount,
                                        selectionMode = selectionActive,
                                        selected = acc.id in selectedIds,
                                        onClick = { toggleOrOpen(acc.id) { navigateView(DailyView.ACCOUNT_WEEKS, accountId = acc.id) } },
                                        onLongClick = { startSelection(acc.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                DailyView.TYPES -> {
                    val visibleTypes = remember(store.dailySellerTypes, store.settings.hiddenQatTypes) {
                        StoreRepository.visibleDailySellerTypes(store)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (visibleTypes.isEmpty()) {
                            DailyEmptyState("🏷️", "لا توجد أنواع ظاهرة حالياً.\nفعّلها من الإعدادات ← الشروات الظاهرة أو اضغط ＋ لإضافة نوع.")
                        } else {
                            SectionHeader("قائمة الأنواع (${visibleTypes.size})", "اضغط على النوع للتعديل أو المسح")
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 96.dp)
                            ) {
                                items(visibleTypes, key = { it.id }) { t ->
                                    val used = countTypeUsage(store, t.name)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(onClick = { typeActionsTarget = t }),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("🏷️ ${t.name}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = if (used > 0) "مستخدم ($used)" else "غير مستخدم",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DailyView.ACCOUNT_WEEKS -> {
                    val accId = currentAccountId.orEmpty()
                    val (gt, _) = accountGrandTotals(store, accId)
                    val accWeeks = store.dailySellerWeeks.reversed().filter { accId in it.accountIds }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DailySummaryCard(
                            title = "ملخص معاملات الحساب حسب النوع",
                            currencyLabel = curLabel,
                            agg = gt
                        )
                        if (accWeeks.isEmpty()) {
                            DailyEmptyState("📊", "لا توجد أسابيع مسجلة لهذا الحساب بعد.")
                        } else {
                            SectionHeader("الأسابيع المنفصلة لهذا الحساب (${accWeeks.size})", "اضغط مطولاً للتحديد")
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 32.dp)
                            ) {
                                items(accWeeks, key = { it.id }) { week ->
                                    val t = sellerTotals(week, accId)
                                    DailyWeekGridCard(
                                        week = week,
                                        badgeLabel = "${t.count} حركة",
                                        totals = t,
                                        selectionMode = selectionActive,
                                        selected = week.id in selectedIds,
                                        onClick = {
                                            toggleOrOpen(week.id) {
                                                navigateView(DailyView.SELLER, weekId = week.id, accountId = accId, backTo = DailyView.ACCOUNT_WEEKS)
                                            }
                                        },
                                        onLongClick = { startSelection(week.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                DailyView.WEEK -> {
                    val week = activeWeek
                    if (week == null) {
                        LaunchedEffect(Unit) { navigateView(DailyView.HOME) }
                    } else {
                        val wt = weekTotals(week)
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "من ${formatDateWithDay(week.startDate)} إلى ${formatDateWithDay(week.endDate)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            DailySummaryCard(
                                title = "ملخص الأسبوع حسب النوع (منفصل ومجمع)",
                                currencyLabel = curLabel,
                                agg = wt
                            )
                            if (week.accountIds.isEmpty()) {
                                DailyEmptyState("🧾", "لم يتم تحديد أي حسابات لهذا الأسبوع بعد.\nاضغط على زر ＋ لتحديد الحسابات.")
                            } else {
                                SectionHeader("حسابات البياعين في الأسبوع (${week.accountIds.size})", "اضغط مطولاً للتحديد")
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 96.dp)
                                ) {
                                    items(week.accountIds, key = { it }) { accId ->
                                        val st = sellerTotals(week, accId)
                                        DailyAccountRow(
                                            title = accountNameById(store, accId),
                                            badgeText = "${st.count} يوم",
                                            totalQty = st.totalQty,
                                            totalAmount = st.totalAmount,
                                            selectionMode = selectionActive,
                                            selected = accId in selectedIds,
                                            onClick = {
                                                toggleOrOpen(accId) {
                                                    navigateView(DailyView.SELLER, weekId = week.id, accountId = accId, backTo = DailyView.WEEK)
                                                }
                                            },
                                            onLongClick = { startSelection(accId) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DailyView.SELLER -> {
                    val week = activeWeek
                    val accId = currentAccountId.orEmpty()
                    if (week == null) {
                        LaunchedEffect(Unit) { navigateView(DailyView.HOME) }
                    } else {
                        val entries = sellerEntries(week, accId).sortedByDescending { it.date }
                        val st = sellerTotals(week, accId)
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DailySummaryCard(
                                title = "إجمالي أنواع البياع في هذا الأسبوع",
                                currencyLabel = curLabel,
                                agg = st
                            )
                            if (entries.isEmpty()) {
                                DailyEmptyState("📝", "لا توجد معاملات يومية مسجلة لـ ${accountNameById(store, accId)}.\nاضغط على زر ＋ لإضافة تفصيل اليوم.")
                            } else {
                                SectionHeader("سجل الأيام (${entries.size})", "اضغط مطولاً للتحديد")
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 96.dp)
                                ) {
                                    items(entries, key = { it.id }) { entry ->
                                        val agg = aggregateEntries(listOf(entry))
                                        val isSel = entry.id in selectedIds
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = { toggleOrOpen(entry.id) { entryDialogTarget = true to entry } },
                                                    onLongClick = { startSelection(entry.id) }
                                                ),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (isSel) 2.dp else 1.2.dp,
                                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            shadowElevation = 2.dp
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        if (selectionActive) SelectionCircle(selected = isSel)
                                                        Text(
                                                            "📅 ${formatDateWithDay(entry.date)}",
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 14.sp,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            "${agg.byType.size} نوع",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                DailyTypesTable(agg = agg, darkStyle = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                    }
                }

                // FAB (hidden during selection and on ACCOUNT_WEEKS)
                if (!selectionActive && currentView != DailyView.ACCOUNT_WEEKS) {
                    FloatingActionButton(
                        onClick = {
                            when (currentView) {
                                DailyView.HOME -> weekDialogTarget = true to null
                                DailyView.ACCOUNTS -> accountDialogTarget = true to null
                                DailyView.TYPES -> typeDialogTarget = true to null
                                DailyView.WEEK -> showSelectAccountsDialog = true
                                DailyView.SELLER -> entryDialogTarget = true to null
                                DailyView.ACCOUNT_WEEKS -> Unit
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(18.dp)
                            .navigationBarsPadding()
                            .testTag("daily_sellers_fab"),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "إضافة", modifier = Modifier.size(28.dp))
                    }
                }
                // Slide-over Side Drawer Page below top bar (closes by swipe or tapping outside)
                DailySellersSideDrawer(
                    visible = showMenuDialog,
                    onGoAccounts = { navigateView(DailyView.ACCOUNTS) },
                    onGoTypes = { navigateView(DailyView.TYPES) },
                    onDismiss = { showMenuDialog = false }
                )
            }
        }
    }

    // ===== Modals =====

    if (weekDialogTarget.first) {
        val editing = weekDialogTarget.second
        WeekFormDialog(
            existing = editing,
            onSave = { name, start, end ->
                StoreRepository.update { st ->
                    if (editing != null) {
                        st.dailySellerWeeks.find { it.id == editing.id }?.apply {
                            this.name = name; this.startDate = start; this.endDate = end
                        }
                    } else {
                        st.dailySellerWeeks.add(DailySellerWeek(newDailySellerId("dsw"), name, start, end))
                    }
                }
                weekDialogTarget = false to null
                clearSelection()
                StoreRepository.showToast("تم حفظ الأسبوع")
            },
            onDismiss = { weekDialogTarget = false to null }
        )
    }

    if (accountDialogTarget.first) {
        val editing = accountDialogTarget.second
        AccountNameDialog(
            existing = editing,
            onSave = { name ->
                StoreRepository.update { st ->
                    if (editing != null) {
                        st.dailySellerAccounts.find { it.id == editing.id }?.name = name
                    } else {
                        st.dailySellerAccounts.add(DailySellerAccount(newDailySellerId("dsa"), name))
                    }
                }
                accountDialogTarget = false to null
                clearSelection()
                StoreRepository.showToast("تم حفظ الحساب")
            },
            onDismiss = { accountDialogTarget = false to null }
        )
    }

    if (typeDialogTarget.first) {
        val editing = typeDialogTarget.second
        TypeFormDialog(
            existing = editing,
            allTypes = store.dailySellerTypes,
            onSave = { name ->
                StoreRepository.update { st ->
                    if (editing != null) {
                        val target = st.dailySellerTypes.find { it.id == editing.id }
                        if (target != null) {
                            val oldName = target.name
                            target.name = name
                            st.dailySellerWeeks.forEach { w ->
                                w.entries.values.forEach { list ->
                                    list.forEach { e ->
                                        e.items.forEach { itLine ->
                                            if (itLine.type.trim() == oldName) itLine.type = name
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        st.dailySellerTypes.add(DailySellerType(newDailySellerId("dst"), name))
                    }
                }
                typeDialogTarget = false to null
                StoreRepository.showToast("تم حفظ النوع")
            },
            onDismiss = { typeDialogTarget = false to null }
        )
    }

    typeActionsTarget?.let { t ->
        TypeActionsDialog(
            typeObj = t,
            usedCount = countTypeUsage(store, t.name),
            onEdit = { typeDialogTarget = true to t },
            onDelete = {
                StoreRepository.update { st -> st.dailySellerTypes.removeAll { it.id == t.id } }
                typeActionsTarget = null
                StoreRepository.showToast("تم حذف النوع")
            },
            onDismiss = { typeActionsTarget = null }
        )
    }

    if (showSelectAccountsDialog && activeWeek != null) {
        SelectAccountsChecklistDialog(
            accounts = store.dailySellerAccounts,
            initialSelectedIds = activeWeek.accountIds,
            onGoAccounts = { navigateView(DailyView.ACCOUNTS) },
            onSave = { picked ->
                StoreRepository.update { st ->
                    val w = st.dailySellerWeeks.find { it.id == activeWeek.id } ?: return@update
                    w.accountIds.clear()
                    w.accountIds.addAll(picked)
                    picked.forEach { aid -> w.entries.getOrPut(aid) { mutableListOf() } }
                }
                showSelectAccountsDialog = false
                StoreRepository.showToast("تم تحديث حسابات الأسبوع")
            },
            onDismiss = { showSelectAccountsDialog = false }
        )
    }

    if (entryDialogTarget.first && activeWeek != null && currentAccountId != null) {
        val editing = entryDialogTarget.second
        val accId = currentAccountId!!
        DayEntryFormDialog(
            existing = editing,
            types = StoreRepository.visibleDailySellerTypes(store),
            onSave = { dateIso, items ->
                StoreRepository.update { st ->
                    val w = st.dailySellerWeeks.find { it.id == activeWeek.id } ?: return@update
                    val list = w.entries.getOrPut(accId) { mutableListOf() }
                    if (editing != null) {
                        val idx = list.indexOfFirst { it.id == editing.id }
                        if (idx != -1) {
                            list[idx] = DailySellerEntry(editing.id, dateIso, items.toMutableList())
                        }
                    } else {
                        list.add(DailySellerEntry(newDailySellerId("dse"), dateIso, items.toMutableList()))
                    }
                }
                entryDialogTarget = false to null
                clearSelection()
                StoreRepository.showToast("تم حفظ معاملة اليوم")
            },
            onDismiss = { entryDialogTarget = false to null }
        )
    }

    moveCopyMode?.let { mode ->
        val others = store.dailySellerAccounts.filter { it.id != currentAccountId }
        MoveCopyEntriesDialog(
            mode = mode,
            targetAccounts = others,
            onConfirm = { targetAccId ->
                val wId = currentWeekId ?: return@MoveCopyEntriesDialog
                val srcAccId = currentAccountId ?: return@MoveCopyEntriesDialog
                StoreRepository.update { st ->
                    val w = st.dailySellerWeeks.find { it.id == wId } ?: return@update
                    if (targetAccId !in w.accountIds) w.accountIds.add(targetAccId)
                    val srcList = w.entries.getOrPut(srcAccId) { mutableListOf() }
                    val dstList = w.entries.getOrPut(targetAccId) { mutableListOf() }
                    srcList.filter { it.id in selectedIds }.forEach { e ->
                        dstList.add(
                            DailySellerEntry(
                                id = newDailySellerId("dse"),
                                date = e.date,
                                items = e.items.map { it.copy() }.toMutableList()
                            )
                        )
                    }
                    if (mode == "move") {
                        srcList.removeAll { it.id in selectedIds }
                    }
                }
                moveCopyMode = null
                clearSelection()
                StoreRepository.showToast(if (mode == "move") "تم نقل المعاملات" else "تم نسخ المعاملات")
            },
            onDismiss = { moveCopyMode = null }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("تأكيد المسح", fontWeight = FontWeight.ExtraBold) },
            text = { Text("هل أنت متأكد من مسح ${selectedIds.size} عنصر محدد؟ لا يمكن التراجع عن هذه العملية.") },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = selectedIds
                        StoreRepository.update { st ->
                            when (currentView) {
                                DailyView.HOME -> st.dailySellerWeeks.removeAll { it.id in ids }
                                DailyView.ACCOUNTS -> {
                                    st.dailySellerAccounts.removeAll { it.id in ids }
                                    st.dailySellerWeeks.forEach { w ->
                                        w.accountIds.removeAll { it in ids }
                                        ids.forEach { w.entries.remove(it) }
                                    }
                                }
                                DailyView.ACCOUNT_WEEKS -> {
                                    val accId = currentAccountId.orEmpty()
                                    ids.forEach { wId ->
                                        st.dailySellerWeeks.find { it.id == wId }?.let { w ->
                                            w.accountIds.remove(accId)
                                            w.entries.remove(accId)
                                        }
                                    }
                                }
                                DailyView.WEEK -> {
                                    val wId = currentWeekId.orEmpty()
                                    st.dailySellerWeeks.find { it.id == wId }?.let { w ->
                                        w.accountIds.removeAll { it in ids }
                                        ids.forEach { w.entries.remove(it) }
                                    }
                                }
                                DailyView.SELLER -> {
                                    val wId = currentWeekId.orEmpty()
                                    val accId = currentAccountId.orEmpty()
                                    st.dailySellerWeeks.find { it.id == wId }?.entries?.get(accId)?.removeAll { it.id in ids }
                                }
                                DailyView.TYPES -> Unit
                            }
                        }
                        confirmDelete = false
                        clearSelection()
                        StoreRepository.showToast("تم المسح")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) { Text("مسح") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun CabChip(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (danger) RedDanger else Color.White.copy(alpha = 0.16f)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SectionHeader(left: String, right: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(left, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(right, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
