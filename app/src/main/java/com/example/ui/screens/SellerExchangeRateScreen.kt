package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.EmptyPlaceholder
import com.example.ui.formatDmySlash
import com.example.ui.theme.RedDanger
import com.example.ui.theme.themeHeaderBrush
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerExchangeRateScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) } // 0 = windows, 1 = saved invoices
    var deleteInvoiceTarget by remember { mutableStateOf<SellerSaudiPurchaseInvoice?>(null) }

    val orderedGroups = remember(store.dayGroups) {
        store.dayGroups.sortedByDescending { it.start.ifBlank { it.id } }
    }
    var selectedGroupId by remember(orderedGroups) {
        mutableStateOf(orderedGroups.firstOrNull()?.id.orEmpty())
    }
    val selectedGroup = orderedGroups.find { it.id == selectedGroupId }

    val orderedCustomers = remember(store.customers) {
        store.customers.sortedBy { it.name }
    }

    val sellerRows = remember(store, selectedGroup, orderedCustomers) {
        if (selectedGroup == null) emptyList()
        else orderedCustomers.map { c ->
            c to StoreRepository.calcSellerTransfer(store, c, selectedGroup)
        }
    }

    val selectedIds = remember(selectedGroupId, orderedCustomers.map { it.id }) {
        mutableStateMapOf<Long, Boolean>().apply {
            val withData = sellerRows.filter { it.second.oldTotal > 0.0 }.map { it.first.id }.toSet()
            orderedCustomers.forEach { c ->
                put(c.id, if (withData.isNotEmpty()) c.id in withData else false)
            }
        }
    }

    val drafts = remember(selectedGroupId) { mutableStateMapOf<Long, SellerSaudiDraft>() }

    fun draftFor(customer: Account, res: StoreRepository.SellerTransferResult): SellerSaudiDraft {
        return drafts.getOrPut(customer.id) {
            val saved = store.sellerSaudiInvoices.find {
                it.groupId == selectedGroupId && it.sellerId == customer.id
            }
            if (saved != null) {
                SellerSaudiDraft(
                    oldRateStr = fmtRate3(saved.oldRate),
                    suppliedSarStr = fmtRate3(saved.suppliedSar),
                    sellerBuyRateStr = fmtRate3(saved.sellerBuyRate),
                    suppliedBoxId = saved.suppliedBoxId,
                    exchangeBuyRateStr = fmtRate3(saved.exchangeBuyRate),
                    exchangeBoxId = saved.exchangeBoxId
                )
            } else {
                SellerSaudiDraft(
                    oldRateStr = fmtRate3(res.oldPrice)
                )
            }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var weekDropdownExpanded by remember { mutableStateOf(false) }

    val filteredCustomers = remember(sellerRows, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) sellerRows
        else sellerRows.filter { (c, _) ->
            c.name.contains(q, ignoreCase = true) || c.phone.contains(q)
        }
    }

    val selectedRows = remember(sellerRows, selectedIds.toMap()) {
        sellerRows.filter { selectedIds[it.first.id] == true }
    }

    val savedForWeek = remember(store.sellerSaudiInvoices, selectedGroupId) {
        if (selectedGroupId.isBlank()) store.sellerSaudiInvoices
        else store.sellerSaudiInvoices.filter { it.groupId == selectedGroupId }
    }
    var filterSavedByWeek by remember { mutableStateOf(false) }
    val displayedSavedInvoices = remember(store.sellerSaudiInvoices, selectedGroupId, filterSavedByWeek) {
        val base = if (filterSavedByWeek && selectedGroupId.isNotBlank()) {
            store.sellerSaudiInvoices.filter { it.groupId == selectedGroupId }
        } else {
            store.sellerSaudiInvoices
        }
        base.sortedByDescending { it.date }
    }

    fun buildInvoice(customer: Account, res: StoreRepository.SellerTransferResult, grp: DayGroup): Pair<SellerSaudiPurchaseInvoice?, String?> {
        val d = draftFor(customer, res)
        val oldRate = d.oldRateStr.toDoubleOrNull() ?: 0.0
        val suppliedSar = d.suppliedSarStr.toDoubleOrNull() ?: 0.0
        val sellerBuyRate = d.sellerBuyRateStr.toDoubleOrNull() ?: 0.0
        val exchangeBuyRate = d.exchangeBuyRateStr.toDoubleOrNull() ?: 0.0
        if (oldRate <= 0.0) {
            return null to "أدخل سعر تقسيم القديم إلى سعودي للبياع ${customer.name}"
        }
        val calc = StoreRepository.calcSellerSaudiSplit(
            oldTotal = res.oldTotal,
            oldRate = oldRate,
            suppliedSar = suppliedSar,
            sellerBuyRate = sellerBuyRate,
            exchangeBuyRate = exchangeBuyRate
        )
        if (calc.suppliedSar > 0.0 && sellerBuyRate <= 0.0) {
            return null to "أدخل سعر شراء السعودي من البياع ${customer.name}"
        }
        if (calc.remainingSar > 0.0 && exchangeBuyRate <= 0.0) {
            return null to "أدخل سعر شراء السعودي من الصرافة للبياع ${customer.name}"
        }
        if (calc.effectiveNewRate <= 0.0) {
            return null to "لا يوجد مبلغ شراء صالح للبياع ${customer.name}"
        }
        val existingId = store.sellerSaudiInvoices.find {
            it.groupId == grp.id && it.sellerId == customer.id
        }?.id ?: "SSI-${UUID.randomUUID().toString().take(8)}"
        val supBoxName = store.cashboxes.find { it.id == d.suppliedBoxId }?.name.orEmpty()
        val exBoxName = store.cashboxes.find { it.id == d.exchangeBoxId }?.name.orEmpty()
        return SellerSaudiPurchaseInvoice(
            id = existingId,
            date = todayIso(),
            groupId = grp.id,
            groupName = grp.name,
            groupStart = grp.start,
            groupEnd = grp.end,
            sellerId = customer.id,
            sellerName = customer.name,
            oldTotal = calc.oldTotal,
            oldRate = calc.oldRate,
            totalSar = calc.totalSar,
            suppliedSar = calc.suppliedSar,
            sellerBuyRate = sellerBuyRate,
            suppliedBoxId = d.suppliedBoxId,
            suppliedBoxName = supBoxName,
            remainingSar = calc.remainingSar,
            exchangeBuyRate = exchangeBuyRate,
            exchangeBoxId = d.exchangeBoxId,
            exchangeBoxName = exBoxName,
            totalNewCost = calc.totalNewCost,
            effectiveNewRate = calc.effectiveNewRate
        ) to null
    }

    fun shareInvoice(inv: SellerSaudiPurchaseInvoice) {
        val msg = buildString {
            appendLine("فاتورة شراء السعودي وتقسيمه على البياعين")
            appendLine("البياع: ${inv.sellerName}")
            appendLine("الأسبوع: ${inv.groupName} (${formatDmySlash(inv.groupStart)} - ${formatDmySlash(inv.groupEnd)})")
            appendLine("إجمالي الفواتير قديم: ${fmtSar3(inv.oldTotal)}")
            appendLine("سعر تقسيم القديم إلى سعودي: ${fmtSar3(inv.oldRate)}")
            appendLine("إجمالي السعودي على البياع: ${fmtSar3(inv.totalSar)} س")
            if (inv.suppliedSar > 0.0) {
                appendLine("مبلغ سعودي مورد من البياع: ${fmtSar3(inv.suppliedSar)} × ${fmtSar3(inv.sellerBuyRate)} (${inv.suppliedBoxName.ifBlank { "—" }})")
            }
            if (inv.remainingSar > 0.0) {
                appendLine("الباقي سعودي من الصرافة: ${fmtSar3(inv.remainingSar)} × ${fmtSar3(inv.exchangeBuyRate)} (${inv.exchangeBoxName.ifBlank { "—" }})")
            }
            appendLine("سعر شراء السعودي جديد على البياع هو: ${fmtSar3(inv.effectiveNewRate)}")
        }
        AndroidActions.shareText(context, "فاتورة ${inv.sellerName}", msg)
    }

    val saveAndSendAll: () -> Unit = {
        val grp = selectedGroup
        when {
            grp == null -> StoreRepository.showToast("حدد الأسبوع أولاً")
            selectedRows.isEmpty() -> StoreRepository.showToast("حدد بياعاً واحداً على الأقل")
            else -> {
                val built = mutableListOf<SellerSaudiPurchaseInvoice>()
                var firstErr: String? = null
                for ((c, res) in selectedRows) {
                    val (inv, err) = buildInvoice(c, res, grp)
                    if (err != null) {
                        firstErr = err
                        break
                    }
                    if (inv != null) built.add(inv)
                }
                if (firstErr != null) {
                    StoreRepository.showToast(firstErr)
                } else {
                    val sent = StoreRepository.saveAndSendSellerSaudiInvoices(built)
                    StoreRepository.showToast("تم حفظ وإرسال $sent فاتورة منفصلة بنجاح")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Themed top header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeHeaderBrush())
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .testTag("seller_fx_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
            Text(
                text = "شراء السعودي وتقسيمه على البياعين",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 56.dp)
            )
            IconButton(
                onClick = {
                    val list = if (activeTab == 1) displayedSavedInvoices else savedForWeek
                    if (list.isEmpty()) {
                        StoreRepository.showToast("لا توجد فواتير محفوظة للمشاركة")
                        return@IconButton
                    }
                    val msg = buildString {
                        appendLine("فواتير شراء السعودي وتقسيمه على البياعين (${list.size})")
                        list.forEach { inv ->
                            appendLine("—")
                            appendLine("${inv.sellerName} | ${inv.groupName} | قديم: ${fmtSar3(inv.oldTotal)} | سعر قديم: ${fmtSar3(inv.oldRate)} | سعر جديد: ${fmtSar3(inv.effectiveNewRate)}")
                        }
                    }
                    AndroidActions.shareText(context, "شراء السعودي وتقسيمه على البياعين", msg)
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .testTag("seller_fx_share")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "مشاركة الفواتير",
                    tint = Color.White
                )
            }
        }

        // Tabs: Windows vs Saved Invoices
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                modifier = Modifier.heightIn(min = 48.dp).testTag("seller_fx_tab_calc"),
                text = { Text("حساب البياعين", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1) }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                modifier = Modifier.heightIn(min = 48.dp).testTag("seller_fx_tab_invoices"),
                text = { Text("الفواتير المحفوظة (${store.sellerSaudiInvoices.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1) }
            )
        }

        if (activeTab == 1) {
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !filterSavedByWeek,
                        onClick = { filterSavedByWeek = false },
                        label = { Text("كل الفواتير (${store.sellerSaudiInvoices.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    if (selectedGroup != null) {
                        FilterChip(
                            selected = filterSavedByWeek,
                            onClick = { filterSavedByWeek = true },
                            label = { Text("الأسبوع المحدد (${savedForWeek.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (displayedSavedInvoices.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        EmptyPlaceholder(
                            emoji = "🧾",
                            title = "لا توجد فواتير محفوظة بعد",
                            hint = "حدد الأسبوع والبياعين ثم اضغط «حفظ وإرسال» لحفظ فاتورة منفصلة لكل بياع"
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(displayedSavedInvoices, key = { it.id }) { inv ->
                            SavedSellerSaudiInvoiceCard(
                                invoice = inv,
                                onEdit = {
                                    selectedGroupId = inv.groupId
                                    selectedIds[inv.sellerId] = true
                                    drafts[inv.sellerId] = SellerSaudiDraft(
                                        oldRateStr = fmtRate3(inv.oldRate),
                                        suppliedSarStr = fmtRate3(inv.suppliedSar),
                                        sellerBuyRateStr = fmtRate3(inv.sellerBuyRate),
                                        suppliedBoxId = inv.suppliedBoxId,
                                        exchangeBuyRateStr = fmtRate3(inv.exchangeBuyRate),
                                        exchangeBoxId = inv.exchangeBoxId
                                    )
                                    activeTab = 0
                                },
                                onShare = { shareInvoice(inv) },
                                onDelete = { deleteInvoiceTarget = inv }
                            )
                        }
                    }
                }
            }
        } else if (orderedGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyPlaceholder(
                    emoji = "📅",
                    title = "لا توجد أسابيع مسجلة بعد",
                    hint = "أضف أسبوعاً أولاً من شاشة «الأسابيع» لاحتساب سعر الصرف على البياعين"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Step 1: Select Week
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CurrencyExchange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "1. حدد الأسبوع",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            ExposedDropdownMenuBox(
                                expanded = weekDropdownExpanded,
                                onExpandedChange = { weekDropdownExpanded = !weekDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val label = selectedGroup?.let {
                                    "${it.name} (${formatDmySlash(it.start)} - ${formatDmySlash(it.end)})"
                                }.orEmpty()
                                OutlinedTextField(
                                    value = label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("الأسبوع") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = weekDropdownExpanded)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                        .fillMaxWidth()
                                        .testTag("seller_fx_week_picker")
                                )
                                ExposedDropdownMenu(
                                    expanded = weekDropdownExpanded,
                                    onDismissRequest = { weekDropdownExpanded = false }
                                ) {
                                    orderedGroups.forEach { grp ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "${grp.name} (${formatDmySlash(grp.start)} - ${formatDmySlash(grp.end)})",
                                                    fontWeight = if (grp.id == selectedGroupId) FontWeight.ExtraBold else FontWeight.Medium
                                                )
                                            },
                                            onClick = {
                                                selectedGroupId = grp.id
                                                weekDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 2: Select Sellers
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "2. حدد البياعين (${selectedRows.size})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.toEnglishDigits() },
                                label = { Text("بحث عن بياع...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("seller_fx_search")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { orderedCustomers.forEach { selectedIds[it.id] = true } },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("seller_fx_select_all")
                                ) {
                                    Text("تحديد الكل", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { orderedCustomers.forEach { selectedIds[it.id] = false } },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("seller_fx_clear_all")
                                ) {
                                    Text("إلغاء التحديد", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                            if (filteredCustomers.isEmpty()) {
                                Text("لا يوجد بياعون", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    filteredCustomers.forEach { (customer, res) ->
                                        val checked = selectedIds[customer.id] == true
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedIds[customer.id] = !checked }
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { selectedIds[customer.id] = it }
                                            )
                                            Text(
                                                text = customer.name,
                                                fontWeight = if (checked) FontWeight.ExtraBold else FontWeight.Medium,
                                                fontSize = 13.5.sp,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = fmtSar3(res.oldTotal),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: Per-seller windows (نافذة البياع 1, 2, 3, ...)
                if (selectedRows.isEmpty()) {
                    item {
                        EmptyPlaceholder(
                            emoji = "👥",
                            title = "اختر بياعاً لإظهار نافذته",
                            hint = "ستظهر لكل بياع محدد نافذة خاصة لإدخال أسعار الشراء ثم الحفظ والإرسال من الزر بالأسفل"
                        )
                    }
                } else {
                    itemsIndexed(selectedRows, key = { _, item -> item.first.id }) { idx, (customer, res) ->
                        val grp = selectedGroup ?: return@itemsIndexed
                        val draft = draftFor(customer, res)
                        val hasSaved = store.sellerSaudiInvoices.any {
                            it.groupId == grp.id && it.sellerId == customer.id
                        }
                        SellerSaudiWindowCard(
                            windowNumber = idx + 1,
                            seller = customer,
                            week = grp,
                            oldTotal = res.oldTotal,
                            draft = draft,
                            cashboxes = store.cashboxes,
                            hasSavedInvoice = hasSaved
                        )
                    }
                }
            }

            // Sticky Bottom Save & Send All Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = saveAndSendAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("seller_fx_apply_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "حفظ وإرسال الكل (${selectedRows.size} بياع)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    deleteInvoiceTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteInvoiceTarget = null },
            title = { Text("حذف الفاتورة") },
            text = { Text("هل تريد حذف فاتورة \"${target.sellerName}\" لأسبوع \"${target.groupName}\"؟") },
            confirmButton = {
                Button(
                    onClick = {
                        StoreRepository.deleteSellerSaudiInvoice(target.id)
                        deleteInvoiceTarget = null
                        StoreRepository.showToast("تم حذف الفاتورة")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                    modifier = Modifier.testTag("confirm_delete_saudi_inv_btn")
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteInvoiceTarget = null },
                    modifier = Modifier.testTag("cancel_delete_saudi_inv_btn")
                ) { Text("إلغاء") }
            }
        )
    }
}
