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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*
import kotlin.math.max

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WarehousesScreen(
    onBack: () -> Unit,
    onOpenTransfers: () -> Unit = {}
) {
    val store by StoreRepository.store.collectAsState()
    val haptic = LocalHapticFeedback.current

    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var detailDayId by remember { mutableStateOf<Long?>(null) }
    var itemsDayId by remember { mutableStateOf<Long?>(null) }

    var showAddGroup by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<DayGroup?>(null) }
    var lpGroup by remember { mutableStateOf<DayGroup?>(null) }

    var showAddDay by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf<WarehouseDay?>(null) }
    var lpDay by remember { mutableStateOf<WarehouseDay?>(null) }
    var showWeekStatement by remember { mutableStateOf(false) }

    val selectedGroup = store.dayGroups.find { it.id == selectedGroupId }

    BackHandler {
        when {
            showWeekStatement -> showWeekStatement = false
            detailDayId != null -> detailDayId = null
            itemsDayId != null -> itemsDayId = null
            selectedGroup != null -> selectedGroupId = null
            else -> onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedGroup == null) {
            // ===== DAY GROUPS VIEW matching video 00:16-00:20 =====
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الأسابيع", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                Button(
                    onClick = { showAddGroup = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("weeks_add_button")
                ) {
                    Text("＋ إضافة أسبوع", fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onOpenTransfers,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("weeks_transfers_button")
            ) {
                Text("🔄 تحويلات بين الأسابيع", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(store.dayGroups, key = { it.id }) { g ->
                    val cnt = store.warehouses.count { it.groupId == g.id }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 136.dp)
                            .combinedClickable(
                                onClick = { selectedGroupId = g.id },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    lpGroup = g
                                }
                            ),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📁", fontSize = 26.sp)
                            }
                            Text(g.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                            if (g.start.isNotBlank() && g.end.isNotBlank()) {
                                Text(
                                    "${formatDmySlash(g.start)} ← ${formatDmySlash(g.end)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            val linkedCount = g.accountIds.size
                            Text(
                                if (linkedCount > 0) "$cnt يوم • $linkedCount بياع" else "$cnt يوم",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            // ===== DAYS TABLE inside Group matching video 00:10-00:15 =====
            val days = store.warehouses.filter { it.groupId == selectedGroup.id }.sortedBy { it.date }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { showWeekStatement = true }
                        .testTag("week_statement_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = "جدول كشف الأسبوع",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "جدول كشف الأسبوع",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Button(
                    onClick = { showAddDay = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("＋ يوم جديد داخل المجموعة", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Column {
                Text(selectedGroup.name, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color(0xFF172536))
                if (selectedGroup.start.isNotBlank() && selectedGroup.end.isNotBlank()) {
                    Text(
                        "من ${formatDmySlash(selectedGroup.start)} إلى ${formatDmySlash(selectedGroup.end)}",
                        fontSize = 12.sp,
                        color = TextMutedLight
                    )
                }
            }

            // Tabular card: اسم يوم | العدد المتوفر | إجراء (2 buttons per row)
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اسم يوم", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.36f))
                        Text("العدد المتوفر", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.18f))
                        Text("إجراء", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(0.46f))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    if (days.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text("لا توجد أيام مضافة في هذه المجموعة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            itemsIndexed(days, key = { _, d -> d.id }) { idx, day ->
                                val availItemsCount = store.items.count { StoreRepository.qtyInDay(it, day.id) > 0.0 }
                                val bg = if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg)
                                        .combinedClickable(
                                            onClick = { detailDayId = day.id },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lpDay = day
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = day.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(0.36f)
                                    )
                                    Text(
                                        text = "$availItemsCount",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.18f)
                                    )
                                    Column(
                                        modifier = Modifier.weight(0.46f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 36.dp)
                                                .clickable { detailDayId = day.id },
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                                Text("مشتريات ومخروجات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 36.dp)
                                                .clickable { itemsDayId = day.id },
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                                                Text("عرض اسم الشروات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = LineLight)
                            }
                        }
                    }
                }
            }
        }
    }

    // ===== Week Statement Table Dialog (جدول كشف الأسبوع) =====
    if (showWeekStatement && selectedGroup != null) {
        val groupDays = store.warehouses.filter { it.groupId == selectedGroup.id }.sortedBy { it.date }
        WeekStatementTableDialog(
            store = store,
            group = selectedGroup,
            days = groupDays,
            onDismiss = { showWeekStatement = false }
        )
    }

    // ===== Long-Press Action Sheet for Day Group (video 00:17-00:20) =====
    lpGroup?.let { g ->
        LongPressSheetDialog(
            title = g.name,
            items = listOf(
                LpSheetItem("✏️", "تعديل") { editingGroup = g },
                LpSheetItem("🗑️", "مسح", danger = true) {
                    val err = StoreRepository.deleteDayGroup(g.id)
                    if (err != null) StoreRepository.showToast(err)
                    else {
                        if (selectedGroupId == g.id) selectedGroupId = null
                        StoreRepository.showToast("تم مسح المجموعة")
                    }
                }
            ),
            onDismiss = { lpGroup = null }
        )
    }

    // ===== Long-Press Action Sheet for Day Row (video 00:11-00:13) =====
    lpDay?.let { day ->
        LongPressSheetDialog(
            title = day.name,
            items = listOf(
                LpSheetItem("✏️", "تعديل") { editingDay = day },
                LpSheetItem("🗑️", "مسح", danger = true) {
                    val err = StoreRepository.deleteDay(day.id)
                    if (err != null) StoreRepository.showToast(err)
                    else StoreRepository.showToast("تم مسح اليوم")
                }
            ),
            onDismiss = { lpDay = null }
        )
    }

    // ===== Add / Edit Day Group Dialog =====
    if (showAddGroup || editingGroup != null) {
        val editing = editingGroup
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var start by remember(editing) { mutableStateOf(editing?.start?.ifBlank { todayIso() } ?: todayIso()) }
        var end by remember(editing) { mutableStateOf(editing?.end?.ifBlank { todayIso() } ?: todayIso()) }
        var selectedAccountIds by remember(editing) { mutableStateOf(editing?.accountIds?.toSet() ?: emptySet()) }
        var showSellerError by remember(editing) { mutableStateOf(false) }
        val rangePreview = remember(start, end) {
            StoreRepository.expandDateRange(start, end)
        }
        AlertDialog(
            onDismissRequest = { showAddGroup = false; editingGroup = null },
            title = { Text(if (editing == null) "إضافة أسبوع" else "تعديل الأسبوع") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم الأسبوع *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    VoucherDatePickerField(
                        label = "تاريخ البداية",
                        dateIso = start,
                        onDateSelected = {
                            start = it
                            if (end.isNotBlank() && end < it) end = it
                        },
                        useCreamStyle = false,
                        testTag = "day_group_start_date"
                    )
                    VoucherDatePickerField(
                        label = "تاريخ النهاية",
                        dateIso = end,
                        onDateSelected = { end = it },
                        useCreamStyle = false,
                        testTag = "day_group_end_date"
                    )
                    rangePreview.fold(
                        onSuccess = { dates ->
                            if (dates.isNotEmpty()) {
                                val existingDates = store.warehouses.map { it.date }.toSet()
                                val newCount = dates.count { it !in existingDates }
                                val msg = if (editing == null) {
                                    "سيتم إنشاء ${dates.size} يوم تلقائياً بالترتيب داخل المجموعة" +
                                        if (newCount < dates.size) " (${dates.size - newCount} موجود مسبقاً)" else ""
                                } else {
                                    if (newCount > 0) "سيتم إنشاء $newCount يوم ناقص تلقائياً داخل المجموعة"
                                    else "جميع أيام النطاق (${dates.size} يوم) مضافة مسبقاً"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        },
                        onFailure = { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFEFEF),
                                border = BorderStroke(1.dp, Color(0xFFF3B8B8)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err.message ?: "نطاق التاريخ غير صالح",
                                    fontSize = 12.sp,
                                    color = RedDanger,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "نسخ المجموعة لحسابات البياعين *:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (showSellerError && selectedAccountIds.isEmpty()) RedDanger else Color(0xFF172536)
                    )
                    if (showSellerError && selectedAccountIds.isEmpty()) {
                        Text(
                            text = if (store.customers.isEmpty()) "أضف حساب بياع أولاً ثم حدده لحفظ الأسبوع" else "يرجى تحديد بياع واحد على الأقل قبل حفظ الأسبوع",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = RedDanger,
                            modifier = Modifier.testTag("week_seller_required_error")
                        )
                    }
                    if (store.customers.isEmpty()) {
                        Text("لا توجد حسابات بياعين بعد", fontSize = 12.sp, color = TextMutedLight)
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (showSellerError && selectedAccountIds.isEmpty()) Color(0xFFFFF5F5) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                if (showSellerError && selectedAccountIds.isEmpty()) 1.5.dp else 1.dp,
                                if (showSellerError && selectedAccountIds.isEmpty()) RedDanger else Color(0xFFD5DCE6)
                            ),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                        ) {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                                store.customers.forEach { c ->
                                    val cid = c.id.toString()
                                    val checked = cid in selectedAccountIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                selectedAccountIds = if (checked) selectedAccountIds - cid else selectedAccountIds + cid
                                                if (selectedAccountIds.isNotEmpty()) showSellerError = false
                                            }
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedAccountIds = if (isChecked) selectedAccountIds + cid else selectedAccountIds - cid
                                                if (selectedAccountIds.isNotEmpty()) showSellerError = false
                                            }
                                        )
                                        Text(c.name, fontSize = 13.sp, color = Color(0xFF172536))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    modifier = Modifier.testTag("save_week_button"),
                    onClick = {
                    if (name.isBlank()) {
                        StoreRepository.showToast("أدخل اسم الأسبوع")
                        return@Button
                    }
                    if (selectedAccountIds.isEmpty()) {
                        showSellerError = true
                        StoreRepository.showToast(
                            if (store.customers.isEmpty()) "أضف حساب بياع أولاً قبل حفظ الأسبوع"
                            else "يرجى تحديد بياع واحد على الأقل قبل حفظ الأسبوع"
                        )
                        return@Button
                    }
                    val pickedList = selectedAccountIds.toList()
                    if (editing != null) {
                        StoreRepository.editDayGroup(editing.id, name, start, end, accountIds = pickedList)
                            .onSuccess { (created, _) ->
                                editingGroup = null
                                StoreRepository.showToast(
                                    if (created > 0) "تم تعديل الأسبوع وإضافة $created يوم تلقائياً"
                                    else "تم تعديل الأسبوع"
                                )
                            }
                            .onFailure { StoreRepository.showToast(it.message ?: "تعذر تعديل الأسبوع") }
                    } else {
                        StoreRepository.createDayGroupWithDays(name, start, end, pickedList)
                            .onSuccess { (created, skipped) ->
                                showAddGroup = false
                                val msg = when {
                                    created > 0 && skipped > 0 -> "تمت إضافة الأسبوع وإنشاء $created يوم ($skipped موجود مسبقاً)"
                                    created > 0 -> "تمت إضافة الأسبوع وإنشاء $created يوم تلقائياً بالترتيب"
                                    else -> "تمت إضافة الأسبوع"
                                }
                                StoreRepository.showToast(msg)
                            }
                            .onFailure { StoreRepository.showToast(it.message ?: "تعذر إضافة الأسبوع") }
                    }
                }) { Text("حفظ الأسبوع") }
            },
            dismissButton = { TextButton(onClick = { showAddGroup = false; editingGroup = null }) { Text("إلغاء") } }
        )
    }

    // ===== Add / Edit Day Dialog =====
    if ((showAddDay && selectedGroup != null) || editingDay != null) {
        val editing = editingDay
        var date by remember(editing) { mutableStateOf(editing?.date ?: todayIso()) }
        var location by remember(editing) { mutableStateOf(editing?.location ?: "الرئيسي") }
        val groupForDay = editing?.groupId ?: selectedGroup?.id ?: store.dayGroups.first().id
        var chosenGroup by remember(editing) { mutableStateOf(store.dayGroups.find { it.id == groupForDay }) }
        val previewName = arabicDayNameFromDate(date)

        AlertDialog(
            onDismissRequest = { showAddDay = false; editingDay = null },
            title = { Text(if (editing == null) "إضافة يوم جديد" else "تعديل اليوم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = date,
                        onDateSelected = { date = it },
                        useCreamStyle = false,
                        testTag = "add_edit_day_date"
                    )
                    Text("الاسم التلقائي: $previewName", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    YafaceDropdown("المجموعة", store.dayGroups, chosenGroup, { it.name }, { chosenGroup = it })
                    OutlinedTextField(value = location, onValueChange = { location = it.toEnglishDigits() }, label = { Text("الموقع (اختياري)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val grp = chosenGroup ?: run {
                        StoreRepository.showToast("يرجى تحديد المجموعة (الأسبوع) أولاً")
                        return@Button
                    }
                    if (editing != null) {
                        val err = StoreRepository.editDay(editing.id, date.trim(), previewName, location, grp.id)
                        if (err != null) StoreRepository.showToast(err)
                        else {
                            editingDay = null
                            StoreRepository.showToast("تم تعديل اليوم")
                        }
                    } else {
                        if ((grp.start.isNotBlank() && date.trim() < grp.start) || (grp.end.isNotBlank() && date.trim() > grp.end)) {
                            StoreRepository.showToast("التاريخ خارج نطاق المجموعة المختارة")
                            return@Button
                        }
                        if (store.warehouses.any { it.date == date.trim() }) {
                            StoreRepository.showToast("يوجد يوم مسجل بهذا التاريخ مسبقاً")
                            return@Button
                        }
                        StoreRepository.update { st ->
                            st.warehouses.add(WarehouseDay(System.currentTimeMillis(), previewName, date.trim(), location.trim(), grp.id))
                        }
                        showAddDay = false
                        StoreRepository.showToast("تمت إضافة اليوم")
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddDay = false; editingDay = null }) { Text("إلغاء") } }
        )
    }

    // ===== Full Tabular Day Detail Modal (matching video 00:00-00:09) =====
    detailDayId?.let { dId ->
        DayDetailModal(dayId = dId, onDismiss = { detailDayId = null })
    }

    // ===== Warehouse Items Modal (عرض اسم الشروات) =====
    itemsDayId?.let { dId ->
        WarehouseItemsModal(dayId = dId, onDismiss = { itemsDayId = null })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemsScreen(onBack: () -> Unit) {
    val store by StoreRepository.store.collectAsState()
    val base = StoreRepository.purchaseCurrency(store)
    val haptic = LocalHapticFeedback.current
    var selectedGroup by remember { mutableStateOf<ItemGroup?>(null) }
    var search by remember { mutableStateOf("") }
    var showAddGroup by remember { mutableStateOf(false) }
    var lpGroup by remember { mutableStateOf<ItemGroup?>(null) }
    var editGroup by remember { mutableStateOf<ItemGroup?>(null) }
    var deleteGroup by remember { mutableStateOf<ItemGroup?>(null) }
    var editItem by remember { mutableStateOf<StoreItem?>(null) }
    var deleteItem by remember { mutableStateOf<StoreItem?>(null) }
    var showItemModal by remember { mutableStateOf(false) }

    BackHandler {
        if (selectedGroup != null) selectedGroup = null else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedGroup == null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مجموعات اسم الشروات", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Button(
                        onClick = { showAddGroup = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("＋ إضافة نوع قات") }
                }
                Text(
                    text = "اضغط مطولاً على النوع للتعديل أو الإزالة",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val visibleGroups = remember(store.itemGroups, store.settings.hiddenQatTypes) {
                StoreRepository.visibleItemGroups(store)
            }
            if (visibleGroups.isEmpty()) {
                EmptyPlaceholder(
                    "🌿",
                    "لا توجد شروات ظاهرة حالياً",
                    "يمكنك تفعيل الشروات من الإعدادات ← الشروات الظاهرة"
                )
            } else LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleGroups, key = { it.id }) { g ->
                    val count = store.items.count { it.category == g.name }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { selectedGroup = g },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    lpGroup = g
                                }
                            )
                            .testTag("item_group_card_${g.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("📁", fontSize = 30.sp)
                            Text(g.name, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(
                                "الوحدة: ${g.unit} — $count صنف",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            val g = selectedGroup!!
            val items = store.items.filter {
                it.category == g.name &&
                    (search.isBlank() || it.name.contains(search, ignoreCase = true) || it.barcode.contains(search))
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { selectedGroup = null }) { Text("← المجموعات", fontSize = 12.sp, maxLines = 1) }
                Button(
                    onClick = { editItem = null; showItemModal = true },
                    modifier = Modifier.weight(1f)
                ) { Text("تخصيص أسماء لنوع القات", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            OutlinedTextField(value = search, onValueChange = { search = it.toEnglishDigits() }, label = { Text("بحث باسم الصنف أو الباركود") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { itm ->
                    GoldBorderCard(onClick = { editItem = itm; showItemModal = true }) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(itm.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                val ratioText = if (itm.expenseUnitsPerPiece > 0.0 && itm.expenseUnitsPerPiece != 1.0) {
                                    " | الخرج: كل ${StoreRepository.fmt(itm.expenseUnitsPerPiece)} = 1 حبة"
                                } else ""
                                Text(
                                    "الباركود: ${itm.barcode.ifBlank { "—" }} | الرصيد: ${StoreRepository.fmt(StoreRepository.totalQty(itm))} ${itm.unit}$ratioText",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("شراء: ${StoreRepository.fmt(itm.cost)}", fontSize = 11.sp)
                                    Text(
                                        "بيع: ${StoreRepository.fmtAmount(itm.price, base)}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editItem = itm; showItemModal = true },
                                    modifier = Modifier.testTag("edit_item_${itm.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "تعديل ${itm.name}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { deleteItem = itm },
                                    modifier = Modifier.testTag("delete_item_${itm.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "حذف ${itm.name}",
                                        tint = RedDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGroup) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf(store.measureUnits.firstOrNull() ?: "حبة") }
        AlertDialog(
            onDismissRequest = { showAddGroup = false },
            title = { Text("إضافة نوع قات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم نوع القات *") })
                    YafaceDropdown("وحدة القياس", store.measureUnits, unit, { it }, { unit = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isBlank()) {
                        StoreRepository.showToast("يرجى إدخال اسم نوع القات أولاً")
                        return@Button
                    }
                    StoreRepository.update { st ->
                        val groupId = maxOf(
                            System.currentTimeMillis(),
                            (st.itemGroups.maxOfOrNull { it.id } ?: 0L) + 1L
                        )
                        st.itemGroups.add(ItemGroup(groupId, cleanName, unit))
                        val firstWh = st.warehouses.firstOrNull()?.id ?: 1L
                        var nextItemId = maxOf(
                            System.currentTimeMillis(),
                            (st.items.maxOfOrNull { it.id } ?: 0L) + 1L
                        )
                        listOf(1, 2).forEach { num ->
                            val itemName = "$cleanName رقم $num"
                            val exists = st.items.any {
                                it.category.trim() == cleanName && it.name.trim() == itemName
                            }
                            if (!exists) {
                                st.items.add(
                                    StoreItem(
                                        id = nextItemId++,
                                        name = itemName,
                                        barcode = "",
                                        category = cleanName,
                                        unit = unit,
                                        cost = 0.0,
                                        margin = 0.0,
                                        price = 0.0,
                                        min = 5.0,
                                        stock = mutableMapOf(firstWh to 0.0),
                                        expenseUnitsPerPiece = 1.0
                                    )
                                )
                            }
                        }
                    }
                    showAddGroup = false
                    StoreRepository.showToast("تمت إضافة نوع القات")
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddGroup = false }) { Text("إلغاء") } }
        )
    }

    lpGroup?.let { g ->
        AlertDialog(
            onDismissRequest = { lpGroup = null },
            title = { Text("خيارات نوع الشروة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(g.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Button(
                        onClick = {
                            lpGroup = null
                            editGroup = g
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("group_opt_edit")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تعديل النوع")
                    }
                    Button(
                        onClick = {
                            lpGroup = null
                            deleteGroup = g
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("group_opt_delete")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("إزالة النوع")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { lpGroup = null },
                    modifier = Modifier.testTag("group_opt_cancel")
                ) { Text("إلغاء") }
            }
        )
    }

    editGroup?.let { g ->
        var name by remember(g.id) { mutableStateOf(g.name) }
        var unit by remember(g.id) { mutableStateOf(g.unit.ifBlank { store.measureUnits.firstOrNull() ?: "حبة" }) }
        AlertDialog(
            onDismissRequest = { editGroup = null },
            title = { Text("تعديل نوع الشروة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.toEnglishDigits() },
                        label = { Text("اسم نوع القات *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_group_name_input")
                    )
                    YafaceDropdown("وحدة القياس", store.measureUnits, unit, { it }, { unit = it })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = name.trim()
                        if (cleanName.isBlank()) {
                            StoreRepository.showToast("أدخل اسم النوع")
                            return@Button
                        }
                        val duplicate = store.itemGroups.any {
                            it.id != g.id && it.name.trim().equals(cleanName, ignoreCase = true)
                        }
                        if (duplicate) {
                            StoreRepository.showToast("يوجد نوع بهذا الاسم مسبقاً")
                            return@Button
                        }
                        StoreRepository.update { st ->
                            StoreRepository.renameItemGroupInStore(st, g.id, cleanName, unit)
                        }
                        if (selectedGroup?.id == g.id) {
                            selectedGroup = selectedGroup?.copy(name = cleanName, unit = unit)
                        }
                        editGroup = null
                        StoreRepository.showToast("تم تعديل نوع الشروة")
                    },
                    modifier = Modifier.testTag("save_edit_group_btn")
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(
                    onClick = { editGroup = null },
                    modifier = Modifier.testTag("cancel_edit_group_btn")
                ) { Text("إلغاء") }
            }
        )
    }

    deleteGroup?.let { g ->
        val childCount = store.items.count { it.category == g.name }
        val extra = if (childCount > 0) "\nسيتم أيضاً حذف الأسماء التابعة له ($childCount)." else ""
        AlertDialog(
            onDismissRequest = { deleteGroup = null },
            title = { Text("إزالة نوع الشروة") },
            text = { Text("هل تريد إزالة نوع \"${g.name}\"؟$extra") },
            confirmButton = {
                Button(
                    onClick = {
                        StoreRepository.update { st ->
                            StoreRepository.deleteItemGroupFromStore(st, g.id)
                        }
                        if (selectedGroup?.id == g.id) {
                            selectedGroup = null
                        }
                        deleteGroup = null
                        StoreRepository.showToast("تمت إزالة ${g.name}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                    modifier = Modifier.testTag("confirm_delete_group_btn")
                ) { Text("إزالة") }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteGroup = null },
                    modifier = Modifier.testTag("cancel_delete_group_btn")
                ) { Text("إلغاء") }
            }
        )
    }

    if (showItemModal) {
        val itm = editItem
        var name by remember(itm) { mutableStateOf(itm?.name ?: "") }
        var unit by remember(itm) { mutableStateOf(itm?.unit ?: selectedGroup?.unit ?: "حبة") }
        var expenseUnitsStr by remember(itm) {
            val initVal = itm?.expenseUnitsPerPiece?.let { if (it > 0.0) it else 1.0 } ?: 1.0
            mutableStateOf(StoreRepository.fmt(initVal))
        }

        AlertDialog(
            onDismissRequest = { showItemModal = false },
            title = { Text(if (itm == null) "تخصيص اسم لنوع القات" else "تعديل الاسم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.toEnglishDigits() },
                        label = { Text("اسم الصنف *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    YafaceDropdown("الوحدة", store.measureUnits, unit, { it }, { unit = it })
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "تحديد الاحتساب في الخرج",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = expenseUnitsStr,
                                onValueChange = { expenseUnitsStr = it.toEnglishDigits() },
                                label = { Text("العدد لكل حبة") },
                                placeholder = { Text("مثال: 1 أو 2 أو 4") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("item_expense_units_input")
                            )
                            Text(
                                text = "أي كل كم حبات يساوي 1 حبة ويضاف عليها خرج حبة واحدة",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    modifier = Modifier.testTag("save_item_btn"),
                    onClick = {
                        if (name.isBlank()) { StoreRepository.showToast("أدخل اسم الصنف"); return@Button }
                        val parsedUnits = expenseUnitsStr.trim().replace(",", "").ifBlank { "1" }.toDoubleOrNull()
                        if (parsedUnits == null || parsedUnits <= 0.0) {
                            StoreRepository.showToast("أدخل عدداً صحيحاً أكبر من صفر لكل حبة")
                            return@Button
                        }
                        val cat = selectedGroup?.name ?: itm?.category ?: "عام"
                        StoreRepository.update { st ->
                            if (itm == null) {
                                val id = System.currentTimeMillis()
                                val firstWh = st.warehouses.firstOrNull()?.id ?: 1L
                                st.items.add(
                                    StoreItem(
                                        id = id,
                                        name = name.trim(),
                                        barcode = "",
                                        category = cat,
                                        unit = unit,
                                        cost = 0.0,
                                        margin = 0.0,
                                        price = 0.0,
                                        min = 5.0,
                                        stock = mutableMapOf(firstWh to 0.0),
                                        expenseUnitsPerPiece = parsedUnits
                                    )
                                )
                            } else {
                                st.items.find { it.id == itm.id }?.let { x ->
                                    x.name = name.trim()
                                    x.unit = unit
                                    x.expenseUnitsPerPiece = parsedUnits
                                }
                            }
                        }
                        showItemModal = false
                        StoreRepository.showToast("تم حفظ الصنف")
                    }
                ) { Text("حفظ الصنف") }
            },
            dismissButton = { TextButton(onClick = { showItemModal = false }) { Text("إلغاء") } }
        )
    }

    deleteItem?.let { target ->
        val qty = StoreRepository.totalQty(target)
        val extraNote = if (qty != 0.0) {
            "\nملاحظة: يوجد لهذا الاسم رصيد (${StoreRepository.fmt(qty)} ${target.unit})."
        } else ""
        AlertDialog(
            onDismissRequest = { deleteItem = null },
            title = { Text("حذف اسم نوع القات") },
            text = { Text("هل تريد حذف \"${target.name}\"؟$extraNote") },
            confirmButton = {
                Button(
                    onClick = {
                        StoreRepository.update { st ->
                            st.items.removeAll { it.id == target.id }
                        }
                        deleteItem = null
                        StoreRepository.showToast("تم حذف ${target.name}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                    modifier = Modifier.testTag("confirm_delete_item_btn")
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteItem = null },
                    modifier = Modifier.testTag("cancel_delete_item_btn")
                ) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun TransfersScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    var fromWh by remember { mutableStateOf(store.warehouses.firstOrNull()) }
    var toWh by remember { mutableStateOf(store.warehouses.getOrNull(1) ?: store.warehouses.firstOrNull()) }
    val visibleItems = remember(store.items, store.settings.hiddenQatTypes) {
        StoreRepository.visibleItems(store)
    }
    var item by remember(visibleItems) {
        mutableStateOf(visibleItems.firstOrNull())
    }
    var qtyStr by remember { mutableStateOf("1") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GoldBorderCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحويل مخزني بين الأسابيع", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown("من يوم", store.warehouses, fromWh, { it.name }, { fromWh = it }, Modifier.weight(1f))
                    YafaceDropdown("إلى يوم", store.warehouses, toWh, { it.name }, { toWh = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown("الصنف", visibleItems, item, { it.name }, { item = it }, Modifier.weight(1.3f))
                    OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it.toEnglishDigits() }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.7f), singleLine = true)
                }
                Button(onClick = {
                    val f = fromWh ?: run { StoreRepository.showToast("يرجى تحديد اليوم المصدر أولاً"); return@Button }
                    val t = toWh ?: run { StoreRepository.showToast("يرجى تحديد اليوم الهدف أولاً"); return@Button }
                    val itm = item ?: run { StoreRepository.showToast("يرجى تحديد الصنف أولاً"); return@Button }
                    val q = qtyStr.toDoubleOrNull() ?: 0.0
                    if (f.id == t.id || q <= 0.0) { StoreRepository.showToast("تحقق من الأسابيع والكمية"); return@Button }
                    val avail = StoreRepository.qtyInDay(itm, f.id)
                    if (!store.settings.negative && q > avail) { StoreRepository.showToast("الرصيد غير كافٍ ($avail)"); return@Button }
                    StoreRepository.update { st ->
                        val x = st.items.find { it.id == itm.id } ?: return@update
                        x.stock[f.id] = round2(max(0.0, (x.stock[f.id] ?: 0.0) - q))
                        x.stock[t.id] = round2((x.stock[t.id] ?: 0.0) + q)
                        st.transfers.add(StockTransfer(todayIso(), itm.id, itm.name, f.id, t.id, q))
                        StoreRepository.addMovement(st, "تحويل صادر", itm.id, f.id, 0.0, q, "إلى ${t.name}")
                        StoreRepository.addMovement(st, "تحويل وارد", itm.id, t.id, q, 0.0, "من ${f.name}")
                    }
                    StoreRepository.showToast("تم تنفيذ التحويل")
                }, modifier = Modifier.fillMaxWidth()) { Text("تنفيذ التحويل") }
            }
        }

        Text("سجل التحويلات (${store.transfers.size})", fontWeight = FontWeight.Bold)
        if (store.transfers.isEmpty()) {
            EmptyPlaceholder("🔄", "لا توجد تحويلات بين الأسابيع بعد")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(store.transfers.reversed()) { tr ->
                    GoldBorderCard {
                        Text("${tr.itemName} — ${tr.qty}", fontWeight = FontWeight.Bold)
                        Text("${tr.date}: من ${StoreRepository.dayName(store, tr.fromWh)} إلى ${StoreRepository.dayName(store, tr.toWh)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class WeekStatementRow(
    val dayId: Long,
    val dayName: String,
    val date: String,
    val purchaseTotal: Double,
    val expenseTotal: Double,
    val grandTotal: Double
)

@Composable
private fun WeekStatementTableDialog(
    store: YafaceStore,
    group: DayGroup,
    days: List<WarehouseDay>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val baseCur = StoreRepository.purchaseCurrency(store)

    val rows = remember(store, days) {
        days.map { d ->
            val pur = round2(store.purchases.filter { it.wh == d.id }.sumOf { it.total })
            val exp = round2(store.expenseInvoices.filter { it.dayId == d.id }.sumOf { it.total })
            WeekStatementRow(
                dayId = d.id,
                dayName = d.name,
                date = d.date,
                purchaseTotal = pur,
                expenseTotal = exp,
                grandTotal = round2(pur + exp)
            )
        }
    }

    val totalPurchase = round2(rows.sumOf { it.purchaseTotal })
    val totalExpense = round2(rows.sumOf { it.expenseTotal })
    val totalGrand = round2(totalPurchase + totalExpense)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.88f)
                .testTag("week_statement_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("week_statement_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 54.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "جدول كشف الأسبوع",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1
                        )
                        Text(
                            text = group.name,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            val msg = buildString {
                                appendLine("جدول كشف الأسبوع — ${group.name}")
                                if (group.start.isNotBlank() && group.end.isNotBlank()) {
                                    appendLine("من ${formatDmySlash(group.start)} إلى ${formatDmySlash(group.end)}")
                                }
                                appendLine("—")
                                rows.forEach { r ->
                                    appendLine("${r.dayName}: شراء ${StoreRepository.fmt(r.purchaseTotal)} | خرج ${StoreRepository.fmt(r.expenseTotal)} | الإجمالي ${StoreRepository.fmt(r.grandTotal)}")
                                }
                                appendLine("—")
                                appendLine("إجمالي الشراء: ${StoreRepository.fmtAmount(totalPurchase, baseCur)}")
                                appendLine("إجمالي الخرج: ${StoreRepository.fmtAmount(totalExpense, baseCur)}")
                                appendLine("الإجمالي الكلي: ${StoreRepository.fmtAmount(totalGrand, baseCur)}")
                            }
                            AndroidActions.shareText(context, "كشف الأسبوع — ${group.name}", msg)
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("week_statement_share")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة كشف الأسبوع",
                            tint = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (group.start.isNotBlank() && group.end.isNotBlank()) {
                        Text(
                            text = "الفترة: من ${formatDmySlash(group.start)} إلى ${formatDmySlash(group.end)} • العملة: ${StoreRepository.currencyLabel(baseCur, store.currencies)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Top 3 summary cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SummaryStatCard("إجمالي الشراء", StoreRepository.fmtAmount(totalPurchase, baseCur), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        SummaryStatCard("إجمالي الخرج", StoreRepository.fmtAmount(totalExpense, baseCur), Color(0xFFD97706), Modifier.weight(1f))
                        SummaryStatCard("الإجمالي الكلي", StoreRepository.fmtAmount(totalGrand, baseCur), CashboxGreenText, Modifier.weight(1f))
                    }

                    // Table card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Header row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("اليوم", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.weight(1.35f))
                                Text("الشراء", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.95f))
                                Text("الخرج", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                                Text("الإجمالي", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.05f))
                            }

                            if (rows.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "لا توجد أيام مضافة في هذا الأسبوع",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                LazyColumn(modifier = Modifier.weight(1f)) {
                                    itemsIndexed(rows, key = { _, r -> r.dayId }) { idx, r ->
                                        val rowBg = if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(rowBg)
                                                .padding(horizontal = 8.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1.35f)) {
                                                Text(
                                                    text = r.dayName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (r.date.isNotBlank()) {
                                                    Text(
                                                        text = formatDmySlash(r.date),
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Text(
                                                text = StoreRepository.fmt(r.purchaseTotal),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(0.95f)
                                            )
                                            Text(
                                                text = StoreRepository.fmt(r.expenseTotal),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = Color(0xFFB45309),
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(0.9f)
                                            )
                                            Text(
                                                text = StoreRepository.fmt(r.grandTotal),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.5.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1.05f)
                                            )
                                        }
                                        HorizontalDivider(color = LineLight)
                                    }
                                }
                            }

                            // Grand total footer row
                            HorizontalDivider(color = MaterialTheme.colorScheme.primary, thickness = 1.5.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الإجمالي",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1.35f)
                                )
                                Text(
                                    text = StoreRepository.fmt(totalPurchase),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.95f)
                                )
                                Text(
                                    text = StoreRepository.fmt(totalExpense),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF92400E),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = StoreRepository.fmt(totalGrand),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = CashboxGreenText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1.05f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("week_statement_done_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("إغلاق", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
