package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import kotlin.math.abs
import kotlin.math.min

// ===== 1. Full-screen North ↔ South Exchange Transfer =====
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XferScreen(
    initialBoxId: Long? = null,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val store by StoreRepository.store.collectAsState()

    val initBox = initialBoxId?.let { id -> store.cashboxes.find { it.id == id } }
    var dir by remember { mutableStateOf(if (initBox?.scope == "south") "sn" else "ns") }
    val fromScope = if (dir == "ns") "main" else "south"
    val toScope = if (dir == "ns") "south" else "main"
    val fromBoxes = store.cashboxes.filter { it.scope == fromScope }
    val toBoxes = store.cashboxes.filter { it.scope == toScope }
    val bf = StoreRepository.scopeBase(store, fromScope)
    val bt = StoreRepository.scopeBase(store, toScope)
    val bfLbl = StoreRepository.currencyLabel(bf, store.currencies)
    val btLbl = StoreRepository.currencyLabel(bt, store.currencies)

    var fromBoxId by remember(dir, initialBoxId) {
        mutableStateOf(
            if (initBox != null && initBox.scope == fromScope) initBox.id else fromBoxes.firstOrNull()?.id
        )
    }
    var toBoxId by remember(dir) { mutableStateOf(toBoxes.firstOrNull()?.id) }
    val fromBox = fromBoxes.find { it.id == fromBoxId } ?: fromBoxes.firstOrNull()
    val toBox = toBoxes.find { it.id == toBoxId } ?: toBoxes.firstOrNull()

    var dateIso by remember { mutableStateOf(todayIso()) }
    var sender by remember { mutableStateOf("") }
    var receiver by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var dest by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var receiptDataUrl by remember { mutableStateOf<String?>(null) }

    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(bf, 1.0)) }
    val picked = remember(dir) { mutableStateListOf(bf) }
    val amounts = remember(dir) { mutableStateMapOf<String, String>() }
    val rates = remember(dir) { mutableStateMapOf<String, String>() }

    var fromMenuOpen by remember { mutableStateOf(false) }
    var toMenuOpen by remember { mutableStateOf(false) }
    var addBoxScope by remember { mutableStateOf<String?>(null) }
    var calcTargetCur by remember { mutableStateOf<String?>(null) }

    val pickPhoto = rememberReceiptPhotoPicker(context) { receiptDataUrl = it }
    val voiceSender = rememberVoiceInputLauncher { sender = it }
    val voiceReceiver = rememberVoiceInputLauncher { receiver = it }

    val sendTotal = round2(
        picked.sumOf { cur ->
            val amt = amounts[cur]?.toDoubleOrNull() ?: 0.0
            if (cur == bf) amt else (fromBox?.let { StoreRepository.currencyLotsFor(store, it.id, cur).rate * amt } ?: 0.0)
        }
    )
    val recvTotal = round2(
        picked.sumOf { cur ->
            val amt = amounts[cur]?.toDoubleOrNull() ?: 0.0
            if (cur == bt) amt else amt * (rates[cur]?.toDoubleOrNull() ?: 0.0)
        }
    )
    val feeVal = fee.toDoubleOrNull() ?: 0.0

    val doSave: () -> Unit = save@{
        val fb = fromBox ?: run { StoreRepository.showToast("اختر الصندوق المرسِل"); return@save }
        val tb = toBox ?: run { StoreRepository.showToast("اختر الصندوق المستلِم"); return@save }
        if (dateIso.isBlank()) { StoreRepository.showToast("اختر التاريخ"); return@save }
        val lines = picked.map { cur ->
            RemitLineInput(cur, amounts[cur]?.toDoubleOrNull() ?: 0.0, rates[cur]?.toDoubleOrNull() ?: 0.0)
        }
        val err = StoreRepository.saveXfer(dir, fb.id, tb.id, dateIso, sender, receiver, ref, dest, feeVal, lines, receiptDataUrl)
        if (err != null) StoreRepository.showToast(err)
        else {
            StoreRepository.showToast("تم حفظ سند التحويل بين الصرافين")
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemitBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        OpScreenTopBar(
            title = "تحويل بين صرافين الشمال والجنوب",
            onBack = onBack,
            onOpenSettings = onOpenSettings,
            backTestTag = "xfer_close_button"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OpDateBadge(
                dateIso = dateIso,
                onClick = { openNativeDatePicker(context, dateIso) { dateIso = it } },
                testTag = "xfer_date_button"
            )
            OpScopeTab(
                line1 = "من شمال إلى جنوب",
                line2 = "${StoreRepository.currencyLabel(StoreRepository.scopeBase(store, "main"), store.currencies)} ← ${StoreRepository.currencyLabel(StoreRepository.scopeBase(store, "south"), store.currencies)}",
                active = dir == "ns",
                modifier = Modifier.weight(1f).testTag("xfer_dir_ns"),
                onClick = { dir = "ns" }
            )
            OpScopeTab(
                line1 = "من جنوب إلى شمال",
                line2 = "${StoreRepository.currencyLabel(StoreRepository.scopeBase(store, "south"), store.currencies)} ← ${StoreRepository.currencyLabel(StoreRepository.scopeBase(store, "main"), store.currencies)}",
                active = dir == "sn",
                modifier = Modifier.weight(1f).testTag("xfer_dir_sn"),
                onClick = { dir = "sn" }
            )
        }

        HorizontalDivider(color = Color(0xFFD8E1EC))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val text = clipboard.getText()?.text.orEmpty().trim()
                    if (text.isBlank()) {
                        StoreRepository.showToast("الحافظة فارغة — انسخ رسالة الحوالة أولاً")
                    } else {
                        val parsed = parseRemitMessage(text)
                        if (parsed.amount != null && picked.isNotEmpty()) amounts[picked.first()] = parsed.amount
                        if (!parsed.ref.isNullOrBlank()) ref = parsed.ref
                        if (!parsed.sender.isNullOrBlank()) sender = parsed.sender
                        if (!parsed.receiver.isNullOrBlank()) receiver = parsed.receiver
                        if (!parsed.company.isNullOrBlank()) dest = parsed.company
                        StoreRepository.showToast("تم لصق الرسالة وتعبئة البيانات المتاحة")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RemitActionBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("لصق رسالة وتعبئة البيانات", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White)
            }

            OpSectionLabel("من صندوق (${if (dir == "ns") "شمال" else "جنوب"} — $bfLbl)")
            OpDropdownCard(
                text = fromBox?.name ?: "لا توجد صناديق",
                isPlaceholder = fromBox == null,
                expanded = fromMenuOpen,
                onExpandedChange = { fromMenuOpen = it },
                onAddClick = { addBoxScope = fromScope },
                addDescription = "إضافة صندوق",
                dropdownTestTag = "xfer_from_box"
            ) {
                fromBoxes.forEach { box ->
                    DropdownMenuItem(
                        text = { Text(box.name, fontWeight = FontWeight.Bold) },
                        onClick = { fromBoxId = box.id; fromMenuOpen = false }
                    )
                }
            }

            OpSectionLabel("إلى صندوق (${if (dir == "ns") "جنوب" else "شمال"} — $btLbl)")
            OpDropdownCard(
                text = toBox?.name ?: "لا توجد صناديق",
                isPlaceholder = toBox == null,
                expanded = toMenuOpen,
                onExpandedChange = { toMenuOpen = it },
                onAddClick = { addBoxScope = toScope },
                addDescription = "إضافة صندوق",
                dropdownTestTag = "xfer_to_box"
            ) {
                toBoxes.forEach { box ->
                    DropdownMenuItem(
                        text = { Text(box.name, fontWeight = FontWeight.Bold) },
                        onClick = { toBoxId = box.id; toMenuOpen = false }
                    )
                }
            }

            OpBalanceBanner(
                text = "عند المرسِل: ${StoreRepository.fmtAmount(sendTotal, bf)}  |  عند المستلِم: ${StoreRepository.fmtAmount(recvTotal, bt)}"
            )

            OpSectionLabel("اختيار العملات")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currencies.forEach { c ->
                    val isOn = c.name in picked
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clickable {
                                if (isOn) picked.remove(c.name) else picked.add(c.name)
                            },
                        shape = CircleShape,
                        color = if (isOn) RemitHeaderBlue else Color.White,
                        border = BorderStroke(1.2.dp, if (isOn) RemitHeaderBlue else RemitBorder)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                c.displayLabel(),
                                color = if (isOn) Color.White else RemitHeaderBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Clean blue-header multi-currency table
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RemitHeaderBlue)
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("العملة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.05f))
                        Text("المبلغ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.15f))
                        Text("سعر الاستلام ($btLbl)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                    if (picked.isEmpty()) {
                        Text("اختر عملة واحدة على الأقل", fontSize = 12.sp, color = RemitMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    } else {
                        picked.forEachIndexed { idx, cur ->
                            val bal = fromBox?.let { StoreRepository.boxCurrencyBalance(store, it.id, cur) } ?: 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1.05f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(StoreRepository.currencyLabel(cur, store.currencies), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = RemitTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("الرصيد: ${StoreRepository.fmt(bal)}", fontSize = 10.sp, color = RemitMuted, maxLines = 1)
                                }
                                Row(modifier = Modifier.weight(1.15f), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { calcTargetCur = cur },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = RemitHeaderBlue, modifier = Modifier.size(20.dp))
                                    }
                                    VoucherTableInput(
                                        value = amounts[cur] ?: "",
                                        onValueChange = { amounts[cur] = it.toEnglishDigits() },
                                        placeholder = "0",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (cur == bt) {
                                    Text("—", color = RemitMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                } else {
                                    VoucherTableInput(
                                        value = rates[cur] ?: "",
                                        onValueChange = { rates[cur] = it.toEnglishDigits() },
                                        placeholder = "السعر",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (idx < picked.lastIndex) HorizontalDivider(color = Color(0xFFE2E8F0))
                        }
                    }
                }
            }

            // Commission row
            OpIconTextRow(
                value = fee,
                onValueChange = { fee = it.toEnglishDigits() },
                placeholder = "العمولة ($bfLbl) — من المرسِل",
                testTag = "xfer_fee_input",
                onCameraClick = pickPhoto,
                hasPhoto = !receiptDataUrl.isNullOrBlank(),
                keyboardType = KeyboardType.Decimal
            )
            if (!receiptDataUrl.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✔ تم إرفاق صورة السند", fontSize = 12.sp, color = RemitGreen, fontWeight = FontWeight.Bold)
                    Text("إزالة", fontSize = 12.sp, color = RemitRed, modifier = Modifier.clickable { receiptDataUrl = null }.padding(4.dp))
                }
            }

            OpIconTextRow(value = sender, onValueChange = { sender = it }, placeholder = "اسم المرسل", testTag = "xfer_sender", onMicClick = voiceSender)
            OpIconTextRow(value = receiver, onValueChange = { receiver = it }, placeholder = "اسم المستلم", testTag = "xfer_receiver", onMicClick = voiceReceiver)

            // Optional company & ref combined card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                        if (dest.isEmpty()) Text("شركة التحويل", color = RemitMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = dest,
                            onValueChange = { dest = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RemitTextDark, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFFD0D8E2)))
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                        if (ref.isEmpty()) Text("رقم الحوالة", color = RemitMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = ref,
                            onValueChange = { ref = it.toEnglishDigits() },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RemitTextDark, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        OpBottomActions(
            onSave = doSave,
            onCancel = onBack,
            saveTestTag = "xfer_save_button",
            cancelTestTag = "xfer_cancel_button"
        )
    }

    calcTargetCur?.let { cur ->
        SimpleAmountCalculatorDialog(
            initial = amounts[cur] ?: "",
            onApply = { amounts[cur] = it; calcTargetCur = null },
            onDismiss = { calcTargetCur = null }
        )
    }

    addBoxScope?.let { sc ->
        QuickAddCashboxDialog(
            scope = sc,
            onCreated = { id ->
                if (sc == fromScope) fromBoxId = id else toBoxId = id
                addBoxScope = null
            },
            onDismiss = { addBoxScope = null }
        )
    }
}

// ===== 2. Full-screen Same-Scope Box Transfer =====
@Composable
fun BoxTransferScreen(
    srcBoxId: Long,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store by StoreRepository.store.collectAsState()
    val srcBox = store.cashboxes.find { it.id == srcBoxId }
    if (srcBox == null) {
        LaunchedEffect(Unit) {
            StoreRepository.showToast("افتح الصندوق أولاً")
            onBack()
        }
        return
    }
    val others = store.cashboxes.filter { it.id != srcBox.id && it.scope == srcBox.scope }
    val base = StoreRepository.boxBase(store, srcBox.id)
    val currencies = remember(store.currencies, base) {
        buildList {
            add(base)
            store.currencies.forEach { c -> if (c.name.isNotBlank() && c.name != base && c.name !in this) add(c.name) }
        }
    }

    var dateIso by remember { mutableStateOf(todayIso()) }
    var dstBoxId by remember(others) { mutableStateOf(others.firstOrNull()?.id) }
    val dstBox = others.find { it.id == dstBoxId } ?: others.firstOrNull()
    val amounts = remember { mutableStateMapOf<String, String>() }
    var dstMenuOpen by remember { mutableStateOf(false) }
    var showAddBox by remember { mutableStateOf(false) }
    var calcTargetCur by remember { mutableStateOf<String?>(null) }

    val totalMovedCount = currencies.count { (amounts[it]?.toDoubleOrNull() ?: 0.0) > 0.0 }
    val srcBaseBal = StoreRepository.baseCashOf(store, srcBox.id)

    val doSave: () -> Unit = save@{
        val dst = dstBox ?: run { StoreRepository.showToast("اختر صندوقاً مختلفاً"); return@save }
        val moves = currencies.map { cur -> cur to (amounts[cur]?.toDoubleOrNull() ?: 0.0) }
        val err = StoreRepository.saveBoxTransfer(srcBox.id, dst.id, dateIso, moves)
        if (err != null) StoreRepository.showToast(err)
        else {
            StoreRepository.showToast("تم تسجيل الترحيل بين الصندوقين")
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemitBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        OpScreenTopBar(
            title = "سند ترحيل إلى صندوق آخر",
            onBack = onBack,
            onOpenSettings = onOpenSettings,
            backTestTag = "box_transfer_close_button"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpDateBadge(
                dateIso = dateIso,
                onClick = { openNativeDatePicker(context, dateIso) { dateIso = it } },
                testTag = "box_transfer_date"
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFEBF2FC),
                border = BorderStroke(1.dp, Color(0xFF9EB9E3)),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("من صندوق", fontSize = 10.sp, color = RemitMuted, fontWeight = FontWeight.Bold)
                    Text(srcBox.name, fontSize = 13.sp, color = RemitHeaderBlue, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        HorizontalDivider(color = Color(0xFFD8E1EC))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (others.isEmpty()) {
                OpBalanceBanner(
                    text = "لا يوجد صندوق آخر في نفس النطاق — اضغط + لإضافة صندوق",
                    background = Color(0xFFFFEFEF),
                    contentColor = RemitRed
                )
            }

            OpSectionLabel("إلى صندوق")
            OpDropdownCard(
                text = dstBox?.name ?: "اختر الصندوق المستلم",
                isPlaceholder = dstBox == null,
                expanded = dstMenuOpen,
                onExpandedChange = { dstMenuOpen = it },
                onAddClick = { showAddBox = true },
                addDescription = "إضافة صندوق",
                dropdownTestTag = "box_transfer_to_box"
            ) {
                others.forEach { box ->
                    DropdownMenuItem(
                        text = { Text(box.name, fontWeight = FontWeight.Bold) },
                        onClick = { dstBoxId = box.id; dstMenuOpen = false }
                    )
                }
            }

            OpBalanceBanner(
                text = "رصيد الصندوق المصدر ($base): ${StoreRepository.fmtAmount(srcBaseBal, base)}  |  عملات محددة: $totalMovedCount"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, RemitBorder),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RemitHeaderBlue)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("العملة والرصيد", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1.2f))
                        Text("المبلغ المرحّل", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                    currencies.forEachIndexed { idx, cur ->
                        val bal = if (cur == base) StoreRepository.baseCashOf(store, srcBox.id)
                        else StoreRepository.boxCurrencyBalance(store, srcBox.id, cur)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(StoreRepository.currencyLabel(cur, store.currencies), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RemitTextDark)
                                Text("الرصيد: ${StoreRepository.fmtAmount(bal, cur)}", fontSize = 11.sp, color = RemitMuted)
                            }
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { calcTargetCur = cur },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = RemitHeaderBlue, modifier = Modifier.size(20.dp))
                                }
                                VoucherTableInput(
                                    value = amounts[cur] ?: "",
                                    onValueChange = { amounts[cur] = it.toEnglishDigits() },
                                    placeholder = "0",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (idx < currencies.lastIndex) HorizontalDivider(color = Color(0xFFE2E8F0))
                    }
                }
            }
        }

        OpBottomActions(
            onSave = doSave,
            onCancel = onBack,
            saveText = "حفظ السند",
            saveTestTag = "box_transfer_save",
            cancelTestTag = "box_transfer_cancel"
        )
    }

    calcTargetCur?.let { cur ->
        SimpleAmountCalculatorDialog(
            initial = amounts[cur] ?: "",
            onApply = { amounts[cur] = it; calcTargetCur = null },
            onDismiss = { calcTargetCur = null }
        )
    }

    if (showAddBox) {
        QuickAddCashboxDialog(
            scope = srcBox.scope,
            onCreated = { id -> dstBoxId = id; showAddBox = false },
            onDismiss = { showAddBox = false }
        )
    }
}

// ===== 3. Full-screen Currency Exchange (Buy / Sell) =====
@Composable
fun ExchangeWindowScreen(
    initialBoxId: Long? = null,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store by StoreRepository.store.collectAsState()

    var mode by remember { mutableStateOf("sell") }
    var selectedBoxId by remember {
        mutableStateOf(initialBoxId ?: store.cashboxes.firstOrNull()?.id)
    }
    val selectedBox = store.cashboxes.find { it.id == selectedBoxId } ?: store.cashboxes.firstOrNull()
    val base = selectedBox?.let { StoreRepository.boxBase(store, it.id) } ?: store.settings.currency
    val baseLbl = StoreRepository.currencyLabel(base, store.currencies)
    val foreignCurrencies = remember(store.currencies, base) {
        store.currencies.filter { it.name != base }
    }
    var selectedCurName by remember(base, foreignCurrencies) {
        mutableStateOf(foreignCurrencies.firstOrNull()?.name)
    }
    val selectedCurrency = foreignCurrencies.find { it.name == selectedCurName } ?: foreignCurrencies.firstOrNull()

    var dateIso by remember { mutableStateOf(todayIso()) }
    var amount by remember { mutableStateOf("") }
    var rate by remember(selectedCurrency?.name) { mutableStateOf("") }
    var boxMenuOpen by remember { mutableStateOf(false) }
    var curMenuOpen by remember { mutableStateOf(false) }
    var showAddBox by remember { mutableStateOf(false) }
    var showCalc by remember { mutableStateOf(false) }

    val a = amount.toDoubleOrNull() ?: 0.0
    val r = rate.toDoubleOrNull() ?: 0.0
    val curName = selectedCurrency?.name.orEmpty()
    val boxId = selectedBox?.id ?: -1L
    val lot = if (selectedBox != null && curName.isNotBlank()) StoreRepository.currencyLotsFor(store, boxId, curName) else CurrencyLotInfo(0.0, 0.0, 0.0)
    val baseCash = if (selectedBox != null) StoreRepository.baseCashOf(store, boxId) else 0.0

    val doSave: () -> Unit = save@{
        val box = selectedBox ?: run { StoreRepository.showToast("اختر الصندوق"); return@save }
        val cur = selectedCurrency ?: run { StoreRepository.showToast("أضف عملة أجنبية أولاً"); return@save }
        val err = StoreRepository.saveExchange(
            mode = mode,
            boxId = box.id,
            date = dateIso,
            currency = cur.name,
            amount = a,
            rate = r,
            amountIsBaseWhenBuying = true
        )
        if (err != null) StoreRepository.showToast(err)
        else {
            StoreRepository.showToast("تم حفظ سند الصرف")
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemitBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        OpScreenTopBar(
            title = "سند صرف العملة (بيع وشراء)",
            onBack = onBack,
            onOpenSettings = onOpenSettings,
            backTestTag = "exchange_close_button"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OpDateBadge(
                dateIso = dateIso,
                onClick = { openNativeDatePicker(context, dateIso) { dateIso = it } }
            )
            OpScopeTab(
                line1 = "بيع عملة",
                line2 = "سعر البيع",
                active = mode == "sell",
                modifier = Modifier.weight(1f).testTag("exchange_mode_sell"),
                onClick = { mode = "sell" }
            )
            OpScopeTab(
                line1 = "شراء عملة",
                line2 = "سعر الشراء",
                active = mode == "buy",
                modifier = Modifier.weight(1f).testTag("exchange_mode_buy"),
                onClick = { mode = "buy" }
            )
        }

        HorizontalDivider(color = Color(0xFFD8E1EC))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (foreignCurrencies.isEmpty()) {
                OpBalanceBanner(
                    text = "أضف عملة أجنبية من الإعدادات أولاً",
                    background = Color(0xFFFFEFEF),
                    contentColor = RemitRed
                )
            }

            OpSectionLabel("اختيار الصندوق")
            OpDropdownCard(
                text = selectedBox?.name ?: "اختر الصندوق",
                isPlaceholder = selectedBox == null,
                expanded = boxMenuOpen,
                onExpandedChange = { boxMenuOpen = it },
                onAddClick = { showAddBox = true },
                addDescription = "إضافة صندوق",
                dropdownTestTag = "exchange_box_dropdown"
            ) {
                store.cashboxes.forEach { box ->
                    DropdownMenuItem(
                        text = { Text("${box.name} (${if (box.scope == "south") "جنوب" else "شمال"})", fontWeight = FontWeight.Bold) },
                        onClick = { selectedBoxId = box.id; boxMenuOpen = false }
                    )
                }
            }

            OpSectionLabel("العملة الأجنبية")
            OpDropdownCard(
                text = selectedCurrency?.displayLabel() ?: "لا توجد عملات أجنبية",
                isPlaceholder = selectedCurrency == null,
                expanded = curMenuOpen,
                onExpandedChange = { curMenuOpen = it },
                dropdownTestTag = "exchange_currency_dropdown"
            ) {
                foreignCurrencies.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(c.displayLabel(), fontWeight = FontWeight.Bold) },
                        onClick = { selectedCurName = c.name; rate = ""; curMenuOpen = false }
                    )
                }
            }

            OpBalanceBanner(
                text = "رصيد النقد ($baseLbl): ${StoreRepository.fmt(baseCash)}  |  رصيد العملة: ${StoreRepository.fmt(lot.units)}"
            )

            // Amount + Calculator row
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showCalc = true }) {
                        Icon(Icons.Default.Calculate, contentDescription = "آلة حاسبة", tint = RemitHeaderBlue)
                    }
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                        if (amount.isEmpty()) {
                            Text(
                                text = if (mode == "sell") "المبلغ المباع (وحدات العملة)" else "المبلغ المدفوع ($baseLbl)",
                                color = RemitMuted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        BasicTextField(
                            value = amount,
                            onValueChange = { amount = it.toEnglishDigits() },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = RemitTextDark, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth().testTag("exchange_amount_input")
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
            }

            OpIconTextRow(
                value = rate,
                onValueChange = { rate = it.toEnglishDigits() },
                placeholder = if (mode == "sell") "سعر البيع ($baseLbl)" else "سعر الشراء ($baseLbl لكل وحدة)",
                testTag = "exchange_rate_input",
                keyboardType = KeyboardType.Decimal
            )

            // Live 3-color preview banners
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mode == "sell") {
                    val cost = lot.rate * min(a, lot.units)
                    val received = a * r
                    val gain = received - cost
                    OpBalanceBanner(
                        text = "عليكم – صرف (مباع): −${StoreRepository.fmtAmount(a, curName)}   (الرصيد: ${StoreRepository.fmt(lot.units)})",
                        background = VoucherStyle.PreviewOutBg,
                        contentColor = VoucherStyle.PreviewOutText
                    )
                    OpBalanceBanner(
                        text = "لكم – إضافة (مستلم من البيع): +${StoreRepository.fmtAmount(received, base)}",
                        background = VoucherStyle.PreviewInBg,
                        contentColor = VoucherStyle.PreviewInText
                    )
                    OpBalanceBanner(
                        text = "تكلفة الكاشير: ${StoreRepository.fmtAmount(cost, base)} — فارق الصرف: ${if (gain >= 0) "لكم" else "عليكم"} ${StoreRepository.fmtAmount(abs(gain), base)}",
                        background = VoucherStyle.PreviewInfoBg,
                        contentColor = VoucherStyle.PreviewInfoText
                    )
                } else {
                    val units = if (r > 0.0) a / r else 0.0
                    OpBalanceBanner(
                        text = "عليكم – دفع من الصندوق: −${StoreRepository.fmtAmount(a, base)}   (رصيد النقد: ${StoreRepository.fmtAmount(baseCash, base)})",
                        background = VoucherStyle.PreviewOutBg,
                        contentColor = VoucherStyle.PreviewOutText
                    )
                    OpBalanceBanner(
                        text = "لكم – إضافة عملة: +${StoreRepository.fmtAmount(units, curName)}",
                        background = VoucherStyle.PreviewInBg,
                        contentColor = VoucherStyle.PreviewInText
                    )
                }
            }
        }

        OpBottomActions(
            onSave = doSave,
            onCancel = onBack,
            saveText = "حفظ السند",
            saveTestTag = "exchange_save_button"
        )
    }

    if (showCalc) {
        SimpleAmountCalculatorDialog(
            initial = amount,
            onApply = { amount = it; showCalc = false },
            onDismiss = { showCalc = false }
        )
    }

    if (showAddBox) {
        QuickAddCashboxDialog(
            scope = selectedBox?.scope ?: "main",
            onCreated = { id -> selectedBoxId = id; showAddBox = false },
            onDismiss = { showAddBox = false }
        )
    }
}

// ===== 4. Full-screen Transfer Between Accounts & Cashboxes =====
@Composable
fun TransferBetweenScreen(
    initialFromKey: String? = null,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store by StoreRepository.store.collectAsState()
    data class End(val key: String, val label: String, val kind: String, val id: Long, val balance: Double)

    val allEnds = buildList {
        store.customers.forEach { add(End("cus:${it.id}", "عميل: ${it.name}", "customer", it.id, it.balance)) }
        store.suppliers.forEach { add(End("sup:${it.id}", "مورد: ${it.name}", "supplier", it.id, it.balance)) }
        store.expenseOwners.forEach { add(End("eo:${it.id}", "صاحب حساب: ${it.name}", "expenseOwner", it.id, it.balance)) }
        store.rentOwners.forEach { add(End("ro:${it.id}", "حساب إجار: ${it.name}", "rentOwner", it.id, it.balance)) }
        store.profitPartners.forEach { add(End("pp:${it.id}", "حساب أرباح: ${it.name}", "profitPartner", it.id, it.balance)) }
        store.cashboxes.forEach {
            add(End("box:${it.id}", "صندوق: ${it.name}${if (it.scope == "south") " (جنوب)" else " (شمال)"}", "box", it.id, StoreRepository.baseCashOf(store, it.id)))
        }
    }
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(store.settings.currency.ifBlank { "يمني قديم" }, 1.0)) }

    var searchQuery by remember { mutableStateOf("") }
    val filteredEnds = remember(allEnds, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allEnds else allEnds.filter { it.label.contains(q, ignoreCase = true) }
    }

    var fromKey by remember { mutableStateOf(allEnds.find { it.key == initialFromKey }?.key ?: allEnds.firstOrNull()?.key) }
    var toKey by remember { mutableStateOf(allEnds.firstOrNull { it.key != fromKey }?.key ?: allEnds.firstOrNull()?.key) }
    val fromEnd = allEnds.find { it.key == fromKey } ?: allEnds.firstOrNull()
    val toEnd = allEnds.find { it.key == toKey } ?: allEnds.firstOrNull()

    var selectedCurName by remember { mutableStateOf(currencies.firstOrNull()?.name) }
    val selectedCur = currencies.find { it.name == selectedCurName } ?: currencies.first()
    var amount by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(todayIso()) }
    var note by remember { mutableStateOf("") }

    var fromMenuOpen by remember { mutableStateOf(false) }
    var toMenuOpen by remember { mutableStateOf(false) }
    var curMenuOpen by remember { mutableStateOf(false) }
    var showCalc by remember { mutableStateOf(false) }

    val voiceNote = rememberVoiceInputLauncher { spoken ->
        note = if (note.isBlank()) spoken else "$note $spoken"
    }

    val doSave: () -> Unit = save@{
        val f = fromEnd ?: run { StoreRepository.showToast("اختر الطرفين"); return@save }
        val t = toEnd ?: run { StoreRepository.showToast("اختر الطرفين"); return@save }
        val amt = amount.toDoubleOrNull() ?: 0.0
        if (amt <= 0.0 || f.key == t.key) {
            StoreRepository.showToast("اختر طرفين مختلفين وأدخل مبلغاً صحيحاً")
            return@save
        }
        val rate = if (selectedCur.rate > 0.0) selectedCur.rate else 1.0
        val baseAmt = round2(amt * rate)
        val noteText = note.trim().ifBlank { "تحويل" }
        val vid = "TB${System.currentTimeMillis()}"
        StoreRepository.update { st ->
            if (f.kind == "box") {
                st.cash.add(CashTransaction(dateIso, "تحويل إلى ${t.label}", noteText, -baseAmt, f.id, StoreRepository.boxBase(st, f.id), vid = vid))
            } else {
                StoreRepository.accountList(st, f.kind).find { it.id == f.id }?.let { acc ->
                    acc.balance = round2(acc.balance + baseAmt)
                    acc.transactions.add(
                        AccountTxn(
                            id = vid,
                            date = dateIso,
                            type = if (f.kind == "customer" && t.kind == "box") "حوالة من الصندوق" else "تحويل إلى ${t.label}",
                            note = noteText,
                            debit = baseAmt,
                            credit = 0.0,
                            balance = acc.balance,
                            ref = vid,
                            kind = if (f.kind == "customer") "sales" else ""
                        )
                    )
                    if (f.kind == "customer") StoreRepository.recomputeSellerSalesBalance(acc)
                }
            }
            if (t.kind == "box") {
                val boxAmt = if (f.kind == "customer") -baseAmt else baseAmt
                st.cash.add(CashTransaction(dateIso, "تحويل من ${f.label}", noteText, boxAmt, t.id, StoreRepository.boxBase(st, t.id), vid = vid))
            } else {
                StoreRepository.accountList(st, t.kind).find { it.id == t.id }?.let { acc ->
                    if (f.kind == "box" && t.kind == "customer") {
                        acc.transactions.add(AccountTxn(vid, dateIso, "حوالة من الصندوق", noteText, baseAmt, 0.0, 0.0, vid, kind = "sales"))
                        StoreRepository.recomputeSellerSalesBalance(acc)
                    } else {
                        acc.balance = round2(acc.balance - baseAmt)
                        acc.transactions.add(AccountTxn(vid, dateIso, "تحويل من ${f.label}", noteText, 0.0, baseAmt, acc.balance, vid, kind = if (t.kind == "customer") "sales" else ""))
                        if (t.kind == "customer") StoreRepository.recomputeSellerSalesBalance(acc)
                    }
                }
            }
        }
        StoreRepository.showToast("تم تنفيذ التحويل")
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemitBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        OpScreenTopBar(
            title = "تحويل بين الحسابات والصناديق",
            onBack = onBack,
            onOpenSettings = onOpenSettings,
            backTestTag = "transfer_between_close"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpDateBadge(
                dateIso = dateIso,
                onClick = { openNativeDatePicker(context, dateIso) { dateIso = it } }
            )
            Box(modifier = Modifier.weight(1f)) {
                OpSearchBox(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "ابحث عن الحساب أو الصندوق",
                    testTag = "transfer_between_search"
                )
            }
        }

        HorizontalDivider(color = Color(0xFFD8E1EC))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpSectionLabel("من (يُسجَل عليكم)")
            OpDropdownCard(
                text = fromEnd?.label ?: "اختر الحساب أو الصندوق",
                isPlaceholder = fromEnd == null,
                expanded = fromMenuOpen,
                onExpandedChange = { fromMenuOpen = it }
            ) {
                filteredEnds.forEach { end ->
                    DropdownMenuItem(
                        text = { Text(end.label, fontWeight = FontWeight.Bold) },
                        onClick = { fromKey = end.key; fromMenuOpen = false }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(
                    onClick = { val tmp = fromKey; fromKey = toKey; toKey = tmp },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, RemitHeaderBlue),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = "عكس", tint = RemitHeaderBlue)
                    Spacer(Modifier.width(6.dp))
                    Text("عكس الاتجاه", fontWeight = FontWeight.Bold, color = RemitHeaderBlue)
                }
            }

            OpSectionLabel("إلى (يُسجَل لكم)")
            OpDropdownCard(
                text = toEnd?.label ?: "اختر الحساب أو الصندوق",
                isPlaceholder = toEnd == null,
                expanded = toMenuOpen,
                onExpandedChange = { toMenuOpen = it }
            ) {
                filteredEnds.forEach { end ->
                    DropdownMenuItem(
                        text = { Text(end.label, fontWeight = FontWeight.Bold) },
                        onClick = { toKey = end.key; toMenuOpen = false }
                    )
                }
            }

            if (fromEnd != null) {
                OpBalanceBanner(
                    text = "رصيد المصدر: ${StoreRepository.fmt(fromEnd.balance)}  |  رصيد المستلم: ${StoreRepository.fmt(toEnd?.balance ?: 0.0)}"
                )
            }

            // Amount + calculator + currency dropdown
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showCalc = true }) {
                        Icon(Icons.Default.Calculate, contentDescription = "آلة حاسبة", tint = RemitHeaderBlue)
                    }
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        if (amount.isEmpty()) Text("ادخل المبلغ", color = RemitMuted, fontSize = 15.sp)
                        BasicTextField(
                            value = amount,
                            onValueChange = { amount = it.toEnglishDigits() },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = RemitTextDark, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box {
                        Row(
                            modifier = Modifier.heightIn(min = 48.dp).clickable { curMenuOpen = true }.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedCur.displayLabel(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RemitTextDark)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "العملة", tint = RemitMuted)
                        }
                        DropdownMenu(expanded = curMenuOpen, onDismissRequest = { curMenuOpen = false }) {
                            currencies.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.displayLabel(), fontWeight = FontWeight.Bold) },
                                    onClick = { selectedCurName = c.name; curMenuOpen = false }
                                )
                            }
                        }
                    }
                }
            }

            OpIconTextRow(
                value = note,
                onValueChange = { note = it },
                placeholder = "اكتب البيان / ملاحظة",
                testTag = "transfer_between_note",
                onMicClick = voiceNote
            )
        }

        OpBottomActions(
            onSave = doSave,
            onCancel = onBack,
            saveText = "تنفيذ التحويل"
        )
    }

    if (showCalc) {
        SimpleAmountCalculatorDialog(
            initial = amount,
            onApply = { amount = it; showCalc = false },
            onDismiss = { showCalc = false }
        )
    }
}
