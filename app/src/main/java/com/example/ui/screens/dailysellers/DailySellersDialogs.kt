package com.example.ui.screens.dailysellers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.screens.EnglishDatePickerDialog
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.RedDanger
import com.example.ui.theme.themeHeaderBrush

@Composable
internal fun BoxScope.DailySellersSideDrawer(
    visible: Boolean,
    onGoAccounts: () -> Unit,
    onGoTypes: () -> Unit,
    onDismiss: () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    // Scrim backdrop with fade + tap/swipe to close
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.matchParentSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6B0A0F1E))
                .pointerInput(isRtl) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        val shouldClose = if (isRtl) dragAmount < -15f else dragAmount > 15f
                        if (shouldClose) onDismiss()
                    }
                }
                .clickable(onClick = onDismiss)
        )
    }

    // Full-height side drawer page (left edge in RTL, matching menu button side) closing by swipe
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { if (isRtl) -it else it }),
        exit = slideOutHorizontally(targetOffsetX = { if (isRtl) -it else it }),
        modifier = Modifier.align(Alignment.CenterEnd)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .widthIn(max = 320.dp)
                .fillMaxHeight()
                .clickable(enabled = false) {}
                .pointerInput(isRtl) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        val shouldClose = if (isRtl) dragAmount < -15f else dragAmount > 15f
                        if (shouldClose) onDismiss()
                    }
                }
                .testTag("daily_sellers_side_drawer"),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "تفصيل البياعين اليومي",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "اسحب القائمة لإغلاقها",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(6.dp))

                MenuActionRow("👥", "الحسابات") {
                    onDismiss()
                    onGoAccounts()
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuActionRow("🏷️", "الأنواع") {
                    onDismiss()
                    onGoTypes()
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun MenuActionRow(icon: String, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(icon, fontSize = 20.sp)
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
internal fun WeekFormDialog(
    existing: DailySellerWeek?,
    onSave: (name: String, startDate: String, endDate: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var startDate by remember(existing?.id) { mutableStateOf(existing?.startDate?.ifBlank { todayIso() } ?: todayIso()) }
    var endDate by remember(existing?.id) { mutableStateOf(existing?.endDate?.ifBlank { todayIso() } ?: todayIso()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة أسبوع بيعي" else "تعديل الأسبوع البيعي", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                errorMsg?.let { err ->
                    Text(err, color = RedDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.toEnglishDigits(); errorMsg = null },
                    label = { Text("اسم الأسبوع") },
                    placeholder = { Text("مثال: الأسبوع الأول") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("daily_week_name_input")
                )
                DatePickerPreviewRow(
                    label = "تاريخ بداية الأسبوع",
                    dateIso = startDate,
                    onClick = { pickingStart = true }
                )
                DatePickerPreviewRow(
                    label = "تاريخ نهاية الأسبوع",
                    dateIso = endDate,
                    onClick = { pickingEnd = true }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isBlank() || startDate.isBlank() || endDate.isBlank()) {
                        errorMsg = "الرجاء تعبئة جميع الحقول."
                        return@Button
                    }
                    onSave(clean, startDate, endDate)
                },
                modifier = Modifier.testTag("daily_week_save_button")
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )

    if (pickingStart) {
        EnglishDatePickerDialog(
            initialDateIso = startDate,
            onDateSelected = { startDate = it.toEnglishDigits(); pickingStart = false },
            onDismiss = { pickingStart = false },
            onClear = { startDate = todayIso(); pickingStart = false }
        )
    }
    if (pickingEnd) {
        EnglishDatePickerDialog(
            initialDateIso = endDate,
            onDateSelected = { endDate = it.toEnglishDigits(); pickingEnd = false },
            onDismiss = { pickingEnd = false },
            onClear = { endDate = todayIso(); pickingEnd = false }
        )
    }
}

@Composable
private fun DatePickerPreviewRow(label: String, dateIso: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(dateIso, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    val day = arabicDayName(dateIso)
                    if (day.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                day,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Icon(Icons.Default.CalendarToday, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun AccountNameDialog(
    existing: DailySellerAccount?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة حساب جديد" else "تعديل الحساب", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                errorMsg?.let { Text(it, color = RedDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.toEnglishDigits(); errorMsg = null },
                    label = { Text("اسم الحساب / البياع") },
                    placeholder = { Text("مثال: أحمد علي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("daily_account_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isBlank()) {
                        errorMsg = "الرجاء إدخال اسم الحساب."
                        return@Button
                    }
                    onSave(clean)
                },
                modifier = Modifier.testTag("daily_account_save_button")
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
internal fun TypeFormDialog(
    existing: DailySellerType?,
    allTypes: List<DailySellerType>,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة نوع جديد" else "تعديل النوع", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                errorMsg?.let { Text(it, color = RedDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.toEnglishDigits(); errorMsg = null },
                    label = { Text("اسم النوع") },
                    placeholder = { Text("مثال: نقفه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("daily_type_name_input")
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val clean = name.trim()
                if (clean.isBlank()) {
                    errorMsg = "الرجاء إدخال اسم النوع."
                    return@Button
                }
                if (allTypes.any { it.name == clean && it.id != existing?.id }) {
                    errorMsg = "هذا النوع موجود مسبقاً."
                    return@Button
                }
                onSave(clean)
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
internal fun TypeActionsDialog(
    typeObj: DailySellerType,
    usedCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🏷️ ${typeObj.name}", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                err?.let { Text(it, color = RedDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Text(
                    if (usedCount > 0)
                        "هذا النوع مستخدم في $usedCount معاملة، لذا لا يمكن حذفه ولكن يمكنك تعديل اسمه."
                    else "يمكنك تعديل اسم هذا النوع أو مسحه.",
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onDismiss(); onEdit() }) { Text("تعديل") }
                Button(
                    onClick = {
                        if (usedCount > 0) {
                            err = "لا يمكن حذف النوع \"${typeObj.name}\" لأنه مستخدم في $usedCount معاملة."
                        } else {
                            onDelete()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) { Text("مسح") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
internal fun SelectAccountsChecklistDialog(
    accounts: List<DailySellerAccount>,
    initialSelectedIds: List<String>,
    onGoAccounts: () -> Unit,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    if (accounts.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("تحديد حسابات الأسبوع", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text("لا توجد حسابات مضافة بعد. يرجى الذهاب إلى القائمة (☰) ← الحسابات لإضافة حسابات البياعين أولاً.")
            },
            confirmButton = {
                Button(onClick = { onDismiss(); onGoAccounts() }) { Text("فتح الحسابات") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
        )
        return
    }

    val checked = remember(initialSelectedIds) {
        mutableStateListOf<String>().apply { addAll(initialSelectedIds) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حدد الحسابات التي تفصل البيع", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                accounts.forEach { acc ->
                    val isChecked = acc.id in checked
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                if (isChecked) checked.remove(acc.id) else checked.add(acc.id)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { v ->
                                if (v) { if (acc.id !in checked) checked.add(acc.id) }
                                else checked.remove(acc.id)
                            }
                        )
                        Text(acc.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(checked.toList()) }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

private data class DraftLine(
    val id: String,
    var type: String,
    var qty: String,
    var amount: String
)

@Composable
internal fun DayEntryFormDialog(
    existing: DailySellerEntry?,
    types: List<DailySellerType>,
    onSave: (dateIso: String, items: List<DailySellerItemLine>) -> Unit,
    onDismiss: () -> Unit
) {
    var dateIso by remember(existing?.id) { mutableStateOf(existing?.date?.ifBlank { todayIso() } ?: todayIso()) }
    var pickingDate by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val draftLines = remember(existing?.id) {
        mutableStateListOf<DraftLine>().apply {
            if (existing != null && existing.items.isNotEmpty()) {
                existing.items.forEach {
                    add(
                        DraftLine(
                            id = newDailySellerId("dl"),
                            type = it.type,
                            qty = if (it.qty == 0.0) "" else fmtDailyNum(it.qty).replace(",", ""),
                            amount = if (it.amount == 0.0) "" else fmtDailyNum(it.amount).replace(",", "")
                        )
                    )
                }
            } else {
                add(DraftLine(id = newDailySellerId("dl"), type = "", qty = "", amount = ""))
            }
        }
    }

    val totalQty = draftLines.sumOf { it.qty.toDoubleOrNull() ?: 0.0 }
    val totalAmount = draftLines.sumOf { it.amount.toDoubleOrNull() ?: 0.0 }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = if (existing == null) "إضافة معاملة اليوم" else "تعديل معاملة اليوم",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    errorMsg?.let { Text(it, color = RedDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                    DatePickerPreviewRow(
                        label = "التاريخ",
                        dateIso = dateIso,
                        onClick = { pickingDate = true }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("الأنواع", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Button(
                            onClick = {
                                draftLines.add(DraftLine(id = newDailySellerId("dl"), type = "", qty = "", amount = ""))
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("＋ إضافة نوع", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Labels row
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("النوع", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                        Text("الكمية", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f))
                        Text("المبلغ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.1f))
                        Spacer(Modifier.width(48.dp))
                    }

                    draftLines.forEachIndexed { idx, line ->
                        var typeMenuOpen by remember(line.id) { mutableStateOf(false) }
                        val allNames = remember(types, line.type) {
                            val list = types.map { it.name }.toMutableList()
                            if (line.type.isNotBlank() && line.type !in list) list.add(0, line.type)
                            list
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.weight(1.4f)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { typeMenuOpen = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = line.type.ifBlank { "اختر النوع" },
                                            fontSize = 12.5.sp,
                                            fontWeight = if (line.type.isNotBlank()) FontWeight.Bold else FontWeight.Normal,
                                            color = if (line.type.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = typeMenuOpen,
                                    onDismissRequest = { typeMenuOpen = false }
                                ) {
                                    allNames.forEach { n ->
                                        DropdownMenuItem(
                                            text = { Text(n) },
                                            onClick = {
                                                draftLines[idx] = line.copy(type = n)
                                                typeMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = line.qty,
                                onValueChange = { raw ->
                                    val clean = raw.toEnglishDigits()
                                    if (clean.isEmpty() || clean.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        draftLines[idx] = line.copy(qty = clean)
                                    }
                                },
                                placeholder = { Text("كمية", fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.9f)
                            )

                            OutlinedTextField(
                                value = line.amount,
                                onValueChange = { raw ->
                                    val clean = raw.toEnglishDigits()
                                    if (clean.isEmpty() || clean.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        draftLines[idx] = line.copy(amount = clean)
                                    }
                                },
                                placeholder = { Text("مبلغ", fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1.1f)
                            )

                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (draftLines.size <= 1) {
                                            draftLines[0] = DraftLine(line.id, "", "", "")
                                        } else {
                                            draftLines.removeAt(idx)
                                        }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = RedDanger.copy(alpha = 0.14f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف السطر", tint = RedDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Live voucher total bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("آخر السند (الإجمالي)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            Text("كمية: ${fmtDailyNum(totalQty)}", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("مبلغ: ${fmtDailyNum(totalAmount)}", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = GreenSuccess)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val parsed = draftLines.mapNotNull { l ->
                                    if (l.type.isBlank() && l.qty.isBlank() && l.amount.isBlank()) null
                                    else DailySellerItemLine(
                                        type = l.type.trim().ifBlank { "عام" },
                                        qty = l.qty.toDoubleOrNull() ?: 0.0,
                                        amount = l.amount.toDoubleOrNull() ?: 0.0
                                    )
                                }
                                if (parsed.isEmpty()) {
                                    errorMsg = "الرجاء اختيار نوع واحد على الأقل مع الكمية أو المبلغ."
                                    return@Button
                                }
                                onSave(dateIso, parsed)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("حفظ", fontWeight = FontWeight.Bold) }

                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("إلغاء", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (pickingDate) {
        EnglishDatePickerDialog(
            initialDateIso = dateIso,
            onDateSelected = { dateIso = it.toEnglishDigits(); pickingDate = false },
            onDismiss = { pickingDate = false },
            onClear = { dateIso = todayIso(); pickingDate = false }
        )
    }
}

@Composable
internal fun MoveCopyEntriesDialog(
    mode: String, // "move" or "copy"
    targetAccounts: List<DailySellerAccount>,
    onConfirm: (targetAccountId: String) -> Unit,
    onDismiss: () -> Unit
) {
    if (targetAccounts.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(if (mode == "move") "نقل إلى حساب" else "نسخ إلى حساب", fontWeight = FontWeight.ExtraBold) },
            text = { Text("لا توجد حسابات أخرى متاحة.") },
            confirmButton = { Button(onClick = onDismiss) { Text("إغلاق") } }
        )
        return
    }
    var selectedTarget by remember(targetAccounts) { mutableStateOf(targetAccounts.first().id) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (mode == "move") "نقل المعاملات المحددة إلى حساب" else "نسخ المعاملات المحددة إلى حساب",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("اختر الحساب المستهدف", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                targetAccounts.forEach { acc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { selectedTarget = acc.id },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedTarget == acc.id, onClick = { selectedTarget = acc.id })
                        Text(acc.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedTarget) }) {
                Text(if (mode == "move") "نقل" else "نسخ")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
