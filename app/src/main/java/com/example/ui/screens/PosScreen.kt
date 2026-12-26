package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.DayGroupAndDaySelector
import com.example.ui.EmptyPlaceholder
import com.example.ui.YafaceDropdown
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.RedDanger
import kotlin.math.max

data class PosCartEntry(val itemId: Long, val qty: Double)

@Composable
fun PosScreen(
    onNavigateCashboxes: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val base = StoreRepository.purchaseCurrency(store)

    var selectedDayId by remember { mutableStateOf(store.warehouses.firstOrNull()?.id ?: 1L) }
    var search by remember { mutableStateOf("") }
    val cart = remember { mutableStateListOf<PosCartEntry>() }
    var payMenuOpen by remember { mutableStateOf(false) }
    var payType by remember { mutableStateOf("credit") } // Matches ui.js default: آجل تلقائياً
    var selectedCustomer by remember { mutableStateOf(store.customers.firstOrNull()) }
    var selectedBox by remember { mutableStateOf(store.cashboxes.firstOrNull { it.scope == "main" } ?: store.cashboxes.firstOrNull()) }
    var paidCurrency by remember { mutableStateOf(base) }
    var paidStr by remember { mutableStateOf("0") }
    var paidRateStr by remember { mutableStateOf("") }
    var showReturnDialog by remember { mutableStateOf(false) }

    val availableItems = remember(store.items, store.settings.hiddenQatTypes, selectedDayId, search) {
        StoreRepository.visibleItems(store).filter { item ->
            val matchesSearch = search.isBlank() ||
                item.name.contains(search, ignoreCase = true) ||
                item.barcode.contains(search, ignoreCase = true)
            matchesSearch && StoreRepository.qtyInDay(item, selectedDayId) > 0.0
        }
    }

    val subtotal = round2(cart.sumOf { e ->
        val it = store.items.find { it.id == e.itemId }
        (it?.price ?: 0.0) * e.qty
    })
    val discount = 0.0
    val grandTotal = round2(subtotal)
    val isForeign = paidCurrency != base
    val effRate = if (!isForeign) 1.0 else (paidRateStr.toDoubleOrNull() ?: 0.0)
    val paidInput = if (payType == "credit") 0.0 else (paidStr.toDoubleOrNull() ?: 0.0)
    val paidBase = round2(if (payType == "cash" && !isForeign) grandTotal else paidInput * effRate)
    val dueBase = round2(max(0.0, grandTotal - paidBase))
    val changeBase = round2(max(0.0, paidBase - grandTotal))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Action buttons matching admin.html
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = onNavigateCashboxes, modifier = Modifier.weight(1f)) {
                Text("🗄️ الصناديق", fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(onClick = { showReturnDialog = true }, modifier = Modifier.weight(1f)) {
                Text("↩ مرتجع", fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(onClick = { cart.clear() }, modifier = Modifier.weight(1f)) {
                Text("تفريغ السلة", fontSize = 11.sp, maxLines = 1)
            }
        }

        // Day Group -> Day selector & Products panel
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DayGroupAndDaySelector(
                    dayGroups = store.dayGroups,
                    days = store.warehouses,
                    selectedDayId = selectedDayId,
                    onSelectDay = { newDayId ->
                        if (newDayId != selectedDayId) {
                            selectedDayId = newDayId
                            if (cart.isNotEmpty()) {
                                cart.clear()
                                StoreRepository.showToast("تم تغيير اليوم وتفريغ السلة للتحقق من توفر الحبات")
                            }
                        }
                    }
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it.toEnglishDigits() },
                    label = { Text("بحث باسم الصنف أو الباركود") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (availableItems.isEmpty()) {
                    EmptyPlaceholder("🌿", "لا توجد أصناف متوفرة في هذا اليوم", "أضف مشتريات أو اختر يوماً آخر")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableItems) { item ->
                            val q = StoreRepository.qtyInDay(item, selectedDayId)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val idx = cart.indexOfFirst { it.itemId == item.id }
                                        val currentQty = if (idx >= 0) cart[idx].qty else 0.0
                                        if (q <= 0.0) {
                                            StoreRepository.showToast("لا تتوفر حبات في هذه الشروة")
                                        } else if (currentQty + 1.0 > q) {
                                            StoreRepository.showToast("لا تتوفر حبات كافية (المتوفر: ${StoreRepository.fmt(q)})")
                                        } else if (idx >= 0) {
                                            cart[idx] = cart[idx].copy(qty = currentQty + 1.0)
                                        } else {
                                            cart.add(PosCartEntry(item.id, 1.0))
                                        }
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("المتوفر: ${StoreRepository.fmt(q)} ${item.unit}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text(StoreRepository.fmtAmount(item.price, base), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cart Panel
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("سلة الفاتورة (${cart.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (cart.isEmpty()) {
                    Text("اضغط على صنف لإضافته للسلة", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    cart.forEachIndexed { idx, entry ->
                        val item = store.items.find { it.id == entry.itemId } ?: return@forEachIndexed
                        var qtyInput by remember(entry.qty) { mutableStateOf(entry.qty.toString()) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                Text(
                                    "${StoreRepository.fmt(entry.qty)} × ${StoreRepository.fmt(item.price)} = ${StoreRepository.fmt(entry.qty * item.price)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = qtyInput,
                                onValueChange = { s ->
                                    qtyInput = s.toEnglishDigits()
                                    val q = s.toDoubleOrNull() ?: 0.0
                                    if (q > 0.0) {
                                        val avail = StoreRepository.qtyInDay(item, selectedDayId)
                                        if (avail <= 0.0) {
                                            StoreRepository.showToast("لا تتوفر حبات في هذه الشروة")
                                        } else if (q > avail) {
                                            StoreRepository.showToast("المخزون لا يكفي (المتوفر: ${StoreRepository.fmt(avail)})")
                                        } else {
                                            cart[idx] = entry.copy(qty = q)
                                        }
                                    }
                                },
                                label = { Text("الكمية") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(96.dp)
                            )
                            IconButton(onClick = { cart.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = RedDanger)
                            }
                        }
                    }
                }

                // Totals
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        YafaceDropdown(
                            label = "العميل / البياع",
                            items = store.customers,
                            selected = selectedCustomer,
                            itemLabel = { it.name },
                            onSelect = { selectedCustomer = it }
                        )

                        val payLabel = when (payType) {
                            "cash" -> "نقداً"
                            "partial" -> "جزئي"
                            else -> "آجل"
                        }
                        OutlinedButton(
                            onClick = { payMenuOpen = !payMenuOpen },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("💳 نوع الدفع: $payLabel")
                        }
                        if (payMenuOpen) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("credit" to "آجل", "partial" to "جزئي", "cash" to "نقداً").forEach { (code, lbl) ->
                                    FilterChip(
                                        selected = payType == code,
                                        onClick = {
                                            payType = code
                                            if (code == "credit") {
                                                paidStr = "0"
                                                paidCurrency = base
                                            }
                                        },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                            if (payType != "credit") {
                                YafaceDropdown(
                                    label = "الصندوق المستلم",
                                    items = store.cashboxes,
                                    selected = selectedBox,
                                    itemLabel = { it.name },
                                    onSelect = { selectedBox = it }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    YafaceDropdown(
                                        label = "عملة الدفع",
                                        items = store.currencies,
                                        selected = store.currencies.find { it.name == paidCurrency },
                                        itemLabel = { it.displayLabel() },
                                        onSelect = { paidCurrency = it.name },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = if (payType == "cash" && !isForeign) grandTotal.toString() else paidStr,
                                        onValueChange = { paidStr = it.toEnglishDigits() },
                                        readOnly = payType == "cash" && !isForeign,
                                        label = { Text("المدفوع") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                if (isForeign) {
                                    OutlinedTextField(
                                        value = paidRateStr,
                                        onValueChange = { paidRateStr = it.toEnglishDigits() },
                                        label = { Text("سعر العملة بـ ${StoreRepository.currencyLabel(base, store.currencies)} (يدوي)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("المعادل: ${StoreRepository.fmt(paidBase)}", fontSize = 11.sp)
                                    Text("المتبقي: ${StoreRepository.fmt(dueBase)}", fontSize = 11.sp, color = RedDanger)
                                    Text("المرتجع: ${StoreRepository.fmt(changeBase)}", fontSize = 11.sp, color = GreenSuccess)
                                }
                            }
                        }

                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الصافي", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text(StoreRepository.fmtAmount(grandTotal, base), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Button(
                    onClick = {
                        if (cart.isEmpty()) {
                            StoreRepository.showToast("السلة فارغة")
                            return@Button
                        }
                        for (entry in cart) {
                            val item = store.items.find { it.id == entry.itemId }
                            if (item == null) {
                                StoreRepository.showToast("يوجد صنف غير موجود في السلة")
                                return@Button
                            }
                            val avail = StoreRepository.qtyInDay(item, selectedDayId)
                            if (avail <= 0.0) {
                                StoreRepository.showToast("لا يمكن التوزيع: لا تتوفر حبات في شروة ${item.name}")
                                return@Button
                            }
                            if (entry.qty <= 0.0 || entry.qty > avail) {
                                StoreRepository.showToast("الكمية المطلوبة من ${item.name} غير متوفرة (المتوفر: ${StoreRepository.fmt(avail)})")
                                return@Button
                            }
                        }
                        if (payType != "credit" && isForeign && effRate <= 0.0) {
                            StoreRepository.showToast("أدخل سعر العملة يدوياً")
                            return@Button
                        }
                        val cust = selectedCustomer ?: store.customers.firstOrNull()
                        if (payType == "credit" && cust == null) {
                            StoreRepository.showToast("أضف حساب بياع أولاً للبيع الآجل")
                            return@Button
                        }
                        val box = selectedBox ?: store.cashboxes.firstOrNull()
                        val invId = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
                        val dateStr = todayIso()
                        val appliedPaid = minOf(grandTotal, paidBase)
                        val appliedDue = round2(max(0.0, grandTotal - appliedPaid))

                        StoreRepository.update { st ->
                            val lines = cart.mapNotNull { entry ->
                                val item = st.items.find { it.id == entry.itemId } ?: return@mapNotNull null
                                val lots = StoreRepository.consumePurchaseLots(st, item.id, selectedDayId, entry.qty)
                                item.stock[selectedDayId] = round2((item.stock[selectedDayId] ?: 0.0) - entry.qty)
                                StoreRepository.addMovement(st, "بيع", item.id, selectedDayId, 0.0, entry.qty, invId)
                                SaleLine(item.id, item.name, entry.qty, item.price, item.cost, round2(item.price * entry.qty), lots.toMutableList())
                            }
                            val costTotal = round2(lines.sumOf { it.cost * it.qty })
                            val sale = SaleInvoice(
                                id = invId,
                                date = nowLabel(),
                                key = dateStr,
                                customerId = cust?.id ?: 0L,
                                customer = cust?.name ?: "",
                                warehouse = selectedDayId,
                                subtotal = subtotal,
                                discount = discount,
                                total = grandTotal,
                                paid = appliedPaid,
                                due = appliedDue,
                                cost = costTotal,
                                profit = round2(grandTotal - costTotal),
                                paidCurrency = if (payType != "credit") paidCurrency else "",
                                paidUnits = if (payType != "credit" && isForeign) paidInput else 0.0,
                                paidRate = effRate,
                                status = "مكتمل",
                                items = lines.toMutableList()
                            )
                            st.sales.add(sale)
                            // Daily invoices flow to تحويل الشراء via st.sales; they do not modify the seller's main balance directly.
                            if (appliedPaid > 0.0 && box != null) {
                                st.cash.add(
                                    CashTransaction(
                                        date = dateStr,
                                        type = "قبض بيع",
                                        ref = invId,
                                        amount = appliedPaid,
                                        boxId = box.id,
                                        currency = paidCurrency,
                                        units = if (isForeign) paidInput else null,
                                        rate = if (isForeign) effRate else null,
                                        cost = if (isForeign) appliedPaid else null,
                                        invoiceId = invId
                                    )
                                )
                            }
                        }
                        cart.clear()
                        paidStr = "0"
                        payType = "credit"
                        payMenuOpen = false
                        StoreRepository.showToast("تم حفظ الفاتورة $invId")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("complete_sale_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess)
                ) {
                    Text("حفظ وإتمام البيع", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showReturnDialog) {
        var selectedSale by remember { mutableStateOf(store.sales.lastOrNull { it.status != "ملغاة" }) }
        var refundMethod by remember { mutableStateOf("نقدي") }
        AlertDialog(
            onDismissRequest = { showReturnDialog = false },
            title = { Text("↩ فاتورة مرتجعة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (store.sales.isEmpty()) {
                        Text("لا توجد فواتير بيع لإرجاعها.")
                    } else {
                        YafaceDropdown(
                            label = "الفاتورة الأصلية",
                            items = store.sales.reversed(),
                            selected = selectedSale,
                            itemLabel = { "${it.id} — ${it.customer} (${StoreRepository.fmt(it.total)})" },
                            onSelect = { selectedSale = it }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("نقدي", "خصم من الدين").forEach { m ->
                                FilterChip(selected = refundMethod == m, onClick = { refundMethod = m }, label = { Text(m) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedSale != null,
                    onClick = {
                        val s = selectedSale ?: return@Button
                        val retId = "SR-${System.currentTimeMillis().toString().takeLast(6)}"
                        StoreRepository.update { st ->
                            val orig = st.sales.find { it.id == s.id } ?: return@update
                            orig.items.forEach { l ->
                                StoreRepository.restorePurchaseLots(st, l.lotAllocations)
                                st.items.find { it.id == l.itemId }?.let { item ->
                                    item.stock[orig.warehouse] = round2((item.stock[orig.warehouse] ?: 0.0) + l.qty)
                                }
                                StoreRepository.addMovement(st, "مرتجع بيع", l.itemId, orig.warehouse, l.qty, 0.0, retId)
                            }
                            val cashPart = if (refundMethod == "نقدي") orig.total else 0.0
                            st.salesReturns.add(
                                SalesReturn(retId, todayIso(), orig.id, orig.customer, orig.total, orig.cost, cashPart, refundMethod)
                            )
                            if (cashPart > 0.0) {
                                val boxId = st.cashboxes.firstOrNull()?.id ?: 1L
                                st.cash.add(CashTransaction(todayIso(), "مرتجع مبيعات", retId, -cashPart, boxId, st.settings.currency, invoiceId = orig.id))
                            }
                            // Seller main balance tracks حوالات المبيعات only; returns stay in salesReturns.
                        }
                        showReturnDialog = false
                        StoreRepository.showToast("تم تسجيل المرتجع $retId")
                    }
                ) { Text("حفظ المرتجع") }
            },
            dismissButton = { TextButton(onClick = { showReturnDialog = false }) { Text("إلغاء") } }
        )
    }
}
