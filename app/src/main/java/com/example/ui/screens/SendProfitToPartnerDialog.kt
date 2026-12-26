package com.example.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val ProfitBlue = Color(0xFF0B4F9E)
private val ProfitAmber = Color(0xFFF59E0B)
private val ProfitGreen = Color(0xFF2E7D32)
private val ProfitRed = Color(0xFFC0392B)

@Composable
fun SendProfitToPartnerDialog(
    customer: Account,
    controlKind: String, // "p1" or "p2"
    store: YafaceStore,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val baseCur = StoreRepository.accountKindCurrency(store, "profitPartner")
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(baseCur, 1.0)) }

    val orderedFolders = remember(store.profitPartnerFolders) {
        val nonMain = store.profitPartnerFolders.filterNot { isMainFolderName(it.name) }
        val main = store.profitPartnerFolders.filter { isMainFolderName(it.name) }
        nonMain + main
    }

    var selectedFolderId by remember(store.profitPartnerFolders) { mutableStateOf<String?>(null) }
    var folderMenuOpen by remember { mutableStateOf(false) }

    var selectedPartnerId by remember {
        mutableStateOf<Long?>(null)
    }
    var partnerMenuOpen by remember { mutableStateOf(false) }
    var showQuickAddPartner by remember { mutableStateOf(false) }

    var dateIso by remember { mutableStateOf(todayIso()) }
    var amountStr by remember { mutableStateOf("") }
    var selectedCur by remember { mutableStateOf(currencies.find { it.name == baseCur } ?: currencies.first()) }
    var curMenuOpen by remember { mutableStateOf(false) }
    var rateStr by remember(selectedCur.name) {
        mutableStateOf(if (selectedCur.name == baseCur) "1" else StoreRepository.fmt(selectedCur.rate.takeIf { it > 0 } ?: 1.0))
    }
    var noteStr by remember { mutableStateOf("") }
    var isFor by remember { mutableStateOf(true) } // true = له, false = عليه
    var receiptDataUrl by remember { mutableStateOf<String?>(null) }
    var showCalculator by remember { mutableStateOf(false) }

    val selectedFolder = orderedFolders.find { it.id == selectedFolderId }
    val folderAccounts = remember(store.profitPartners, selectedFolderId) {
        if (selectedFolderId == null) emptyList()
        else store.profitPartners.filter { it.folderId == selectedFolderId }
    }
    val selectedPartner = folderAccounts.find { it.id == selectedPartnerId }
    val amountVal = amountStr.toDoubleOrNull() ?: 0.0
    val rateVal = if (selectedCur.name == baseCur) 1.0 else (rateStr.toDoubleOrNull() ?: 0.0)
    val baseEquivalent = round2(amountVal * rateVal)

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = encodeUriToCompactDataUrl(context, uri)
            if (encoded != null) {
                receiptDataUrl = encoded
                StoreRepository.showToast("تم إرفاق الصورة")
            } else {
                StoreRepository.showToast("تعذر قراءة الصورة")
            }
        }
    }

    val openDatePicker: () -> Unit = {
        val parts = dateIso.split("-")
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, year, month, dayOfMonth ->
            dateIso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
        }, y, m, d).show()
    }

    val badgeLine1 = remember(dateIso) {
        runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso) ?: Date()
            val dayName = SimpleDateFormat("EEEE", Locale("ar", "YE")).format(sdf)
            val timeNow = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
            "$dayName $timeNow"
        }.getOrElse { dateIso }
    }
    val badgeLine2 = remember(dateIso) { dateIso.replace('-', '/') }

    val sectionSubtitle = if (controlKind == "p1") {
        "من الأرباح والسحوبات (قسم المورد) — ${customer.name}"
    } else {
        "من الأرباح والسحوبات (قسم البياع) — ${customer.name}"
    }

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
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header: Title + Blue Date/Time Badge (matching screenshot)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = "ارسال الارباح الى حسابات المورد والبياع",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = sectionSubtitle,
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(bottomStart = 12.dp))
                            .background(ProfitBlue)
                            .clickable(onClick = openDatePicker)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("send_profit_date_badge"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = badgeLine1,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = badgeLine2,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Folder Dropdown (تحديد المجلد)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clickable { folderMenuOpen = true }
                                .testTag("send_profit_folder_picker"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(
                                1.2.dp,
                                if (selectedFolder != null) ProfitBlue else Color(0xFF334155)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = selectedFolder?.name ?: "اختر المجلد",
                                    fontSize = 15.sp,
                                    fontWeight = if (selectedFolder != null) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedFolder != null) Color(0xFF0F172A) else Color(0xFF64748B),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "فتح قائمة المجلدات",
                                    tint = Color(0xFF475569)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = folderMenuOpen,
                            onDismissRequest = { folderMenuOpen = false }
                        ) {
                            if (orderedFolders.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("لا توجد مجلدات") },
                                    onClick = { folderMenuOpen = false }
                                )
                            } else {
                                orderedFolders.forEach { folder ->
                                    val count = store.profitPartners.count { it.folderId == folder.id }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${folder.name} ($count)",
                                                fontWeight = if (folder.id == selectedFolderId) FontWeight.ExtraBold else FontWeight.SemiBold
                                            )
                                        },
                                        onClick = {
                                            selectedFolderId = folder.id
                                            selectedPartnerId = null
                                            folderMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Account Dropdown + Settings (Quick Add Account) icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val accountPickerEnabled = selectedFolderId != null
                        val accountPlaceholder = when {
                            selectedFolderId == null -> "حدد المجلد أولاً"
                            folderAccounts.isEmpty() -> "لا توجد حسابات في هذا المجلد"
                            else -> "اختار الحساب"
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clickable(enabled = accountPickerEnabled) { partnerMenuOpen = true }
                                    .testTag("send_profit_account_picker"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (accountPickerEnabled) Color.White else Color(0xFFF1F5F9),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (accountPickerEnabled) Color(0xFF334155) else Color(0xFFCBD5E1)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = selectedPartner?.name ?: accountPlaceholder,
                                        fontSize = 15.sp,
                                        fontWeight = if (selectedPartner != null) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            selectedPartner != null -> Color(0xFF0F172A)
                                            !accountPickerEnabled -> Color(0xFF94A3B8)
                                            else -> Color(0xFF64748B)
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "فتح قائمة الحسابات",
                                        tint = if (accountPickerEnabled) Color(0xFF475569) else Color(0xFF94A3B8)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = partnerMenuOpen,
                                onDismissRequest = { partnerMenuOpen = false }
                            ) {
                                if (folderAccounts.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("لا توجد حسابات — أضف حساباً جديداً") },
                                        onClick = {
                                            partnerMenuOpen = false
                                            showQuickAddPartner = true
                                        }
                                    )
                                } else {
                                    folderAccounts.forEach { acc ->
                                        DropdownMenuItem(
                                            text = { Text(acc.name, fontWeight = FontWeight.SemiBold) },
                                            onClick = {
                                                selectedPartnerId = acc.id
                                                partnerMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { showQuickAddPartner = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_profit_add_account_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "إضافة حساب جديد",
                                tint = ProfitBlue,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Orange Balance Banner Pill (matching screenshot)
                    val balanceText = when {
                        selectedPartner == null -> "اختر حساباً لعرض الرصيد"
                        selectedPartner.balance > 0.0 -> "الرصيد له : ${StoreRepository.fmtAmount(selectedPartner.balance, baseCur)}"
                        selectedPartner.balance < 0.0 -> "الرصيد عليه : ${StoreRepository.fmtAmount(abs(selectedPartner.balance), baseCur)}"
                        else -> "الرصيد : ${StoreRepository.fmtAmount(0.0, baseCur)}"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(ProfitAmber)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("send_profit_balance_pill"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = balanceText,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Amount + Calculator + Currency Row (matching screenshot)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { showCalculator = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("send_profit_calc_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "آلة حاسبة",
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                if (amountStr.isNotEmpty()) {
                                    Text(
                                        text = "ادخل المبلغ",
                                        fontSize = 11.sp,
                                        color = ProfitAmber,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (amountStr.isEmpty()) {
                                        Text(
                                            text = "ادخل المبلغ",
                                            color = ProfitAmber,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    BasicTextField(
                                        value = amountStr,
                                        onValueChange = { amountStr = it.toEnglishDigits() },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        cursorBrush = SolidColor(ProfitAmber),
                                        textStyle = TextStyle(
                                            color = Color(0xFF0F172A),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .testTag("send_profit_amount_input")
                                    )
                                }
                                HorizontalDivider(thickness = 2.dp, color = ProfitAmber)
                            }

                            Box {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { curMenuOpen = true }
                                        .padding(horizontal = 6.dp)
                                        .testTag("send_profit_currency_picker"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = StoreRepository.currencyLabel(selectedCur.name, currencies),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155),
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "اختر العملة",
                                        tint = Color(0xFF475569)
                                    )
                                }
                                DropdownMenu(
                                    expanded = curMenuOpen,
                                    onDismissRequest = { curMenuOpen = false }
                                ) {
                                    currencies.forEach { c ->
                                        DropdownMenuItem(
                                            text = { Text(c.name) },
                                            onClick = {
                                                selectedCur = c
                                                curMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedCur.name != baseCur) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = rateStr,
                                onValueChange = { rateStr = it.toEnglishDigits() },
                                label = { Text("سعر الصرف (${selectedCur.name} → $baseCur)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (baseEquivalent > 0.0) {
                                "المعادل: ${StoreRepository.fmtAmount(baseEquivalent, baseCur)}"
                            } else {
                                "صفر محلي"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (baseEquivalent > 0.0) ProfitGreen else ProfitRed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            textAlign = TextAlign.Start
                        )
                    }

                    // Note + Photo Picker Row (matching screenshot)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                photoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_profit_photo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "إرفاق صورة",
                                tint = if (receiptDataUrl != null) ProfitGreen else ProfitBlue,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (noteStr.isEmpty()) {
                                    Text(
                                        text = "اكتب البيان",
                                        color = Color(0xFF64748B),
                                        fontSize = 15.sp
                                    )
                                }
                                BasicTextField(
                                    value = noteStr,
                                    onValueChange = { noteStr = it.toEnglishDigits() },
                                    singleLine = true,
                                    cursorBrush = SolidColor(ProfitBlue),
                                    textStyle = TextStyle(
                                        color = Color(0xFF0F172A),
                                        fontSize = 15.sp,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .testTag("send_profit_note_input")
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = Color(0xFF475569))
                        }
                    }

                    if (receiptDataUrl != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFECFDF5))
                                .border(1.dp, ProfitGreen.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "تم إرفاق صورة السند",
                                color = ProfitGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { receiptDataUrl = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إزالة الصورة",
                                    tint = ProfitRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Direction Radio Buttons: له / عليه (centered, matching screenshot)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isFor = true }
                                    .padding(horizontal = 8.dp)
                                    .testTag("send_profit_radio_for"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                RadioButton(
                                    selected = isFor,
                                    onClick = { isFor = true },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = ProfitGreen,
                                        unselectedColor = Color(0xFF475569)
                                    )
                                )
                                Text(
                                    text = "له",
                                    color = ProfitGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isFor = false }
                                    .padding(horizontal = 8.dp)
                                    .testTag("send_profit_radio_against"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                RadioButton(
                                    selected = !isFor,
                                    onClick = { isFor = false },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = ProfitAmber,
                                        unselectedColor = Color(0xFF475569)
                                    )
                                )
                                Text(
                                    text = "عليه",
                                    color = ProfitRed,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isFor) {
                                    "في حساب الربح: له (+)   •   في الحساب المختار: عليه (−)"
                                } else {
                                    "في حساب الربح: عليه (−)   •   في الحساب المختار: له (+)"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF334155),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Bottom Action Buttons: حفظ / إلغاء (matching screenshot)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (selectedFolderId == null) {
                                    StoreRepository.showToast("حدد المجلد أولاً")
                                    return@Button
                                }
                                val targetId = selectedPartnerId
                                if (targetId == null) {
                                    StoreRepository.showToast("اختر حساب الأرباح أولاً")
                                    return@Button
                                }
                                val err = StoreRepository.sendProfitToPartnerAccount(
                                    customerId = customer.id,
                                    controlKind = controlKind,
                                    partnerAccountId = targetId,
                                    amount = amountVal,
                                    currencyName = selectedCur.name,
                                    rate = rateVal,
                                    note = noteStr,
                                    isFor = isFor,
                                    date = dateIso,
                                    receipt = receiptDataUrl
                                )
                                if (err != null) {
                                    StoreRepository.showToast(err)
                                } else {
                                    onSaved()
                                    onDismiss()
                                    StoreRepository.showToast("تم تسجيل تحويل الأرباح بنجاح")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ProfitBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .widthIn(min = 120.dp)
                                .heightIn(min = 50.dp)
                                .testTag("send_profit_save_btn")
                        ) {
                            Text(
                                text = "حفظ",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, ProfitBlue),
                            modifier = Modifier
                                .widthIn(min = 120.dp)
                                .heightIn(min = 50.dp)
                                .testTag("send_profit_cancel_btn")
                        ) {
                            Text(
                                text = "إلغاء",
                                color = ProfitBlue,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickAddPartner) {
        QuickAddProfitPartnerDialog(
            folders = store.profitPartnerFolders,
            folderId = selectedFolderId,
            onCreated = { newId, usedFolderId ->
                selectedFolderId = usedFolderId
                selectedPartnerId = newId
                showQuickAddPartner = false
            },
            onDismiss = { showQuickAddPartner = false }
        )
    }

    if (showCalculator) {
        SimpleAmountCalculatorDialog(
            initial = amountStr,
            onApply = { computed ->
                amountStr = computed
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }
}

@Composable
private fun QuickAddProfitPartnerDialog(
    folders: List<Folder>,
    folderId: String? = null,
    onCreated: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val orderedFolders = remember(folders) {
        folders.filterNot { isMainFolderName(it.name) } + folders.filter { isMainFolderName(it.name) }
    }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var chosenFolderId by remember(folderId) { mutableStateOf(folderId.orEmpty()) }
    var folderError by remember { mutableStateOf(false) }
    var chosenPartnerRole by remember { mutableStateOf("") }
    var partnerRoleError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة حساب أرباح جديد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الحساب *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.toEnglishDigits() },
                    label = { Text("رقم الهاتف (اختياري)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ProfitPartnerRoleSelector(
                    selectedRole = chosenPartnerRole,
                    onRoleSelected = {
                        chosenPartnerRole = it
                        partnerRoleError = false
                    },
                    isError = partnerRoleError,
                    testTag = "quick_add_profit_partner_role"
                )
                FolderSelectorField(
                    folders = orderedFolders,
                    selectedFolderId = chosenFolderId,
                    onFolderSelected = {
                        chosenFolderId = it
                        folderError = false
                    },
                    isError = folderError,
                    testTag = "quick_add_profit_partner_folder_picker"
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
                colors = ButtonDefaults.buttonColors(containerColor = ProfitBlue),
                onClick = {
                    if (name.trim().isBlank()) {
                        StoreRepository.showToast("أدخل اسم الحساب")
                        return@Button
                    }
                    if (chosenPartnerRole != "supplier" && chosenPartnerRole != "seller") {
                        partnerRoleError = true
                        StoreRepository.showToast("يجب تحديد الحساب (مورد أو بياع) أولاً")
                        return@Button
                    }
                    if (chosenFolderId.isBlank() || orderedFolders.none { it.id == chosenFolderId }) {
                        folderError = true
                        StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
                        return@Button
                    }
                    val newId = StoreRepository.quickAddProfitPartner(name, phone, chosenFolderId, chosenPartnerRole)
                    if (newId == null) {
                        folderError = true
                        StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
                    } else {
                        StoreRepository.showToast("تمت إضافة الحساب")
                        onCreated(newId, chosenFolderId)
                    }
                }
            ) { Text("إضافة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
internal fun SimpleAmountCalculatorDialog(
    initial: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var expr by remember { mutableStateOf(initial) }
    val evalExpr: (String) -> Double? = { raw ->
        runCatching {
            val cleaned = raw.replace("×", "*").replace("÷", "/").replace(" ", "")
            if (cleaned.isBlank()) return@runCatching 0.0
            var result = 0.0
            var currentNum = StringBuilder()
            var lastOp = '+'
            val parts = mutableListOf<Pair<Char, Double>>()
            for (ch in cleaned) {
                if (ch.isDigit() || ch == '.') {
                    currentNum.append(ch)
                } else if (ch in "+-*/") {
                    if (currentNum.isEmpty()) return@runCatching null
                    parts.add(lastOp to currentNum.toString().toDouble())
                    currentNum.clear()
                    lastOp = ch
                } else return@runCatching null
            }
            if (currentNum.isEmpty()) return@runCatching null
            parts.add(lastOp to currentNum.toString().toDouble())
            val reduced = mutableListOf<Double>()
            for ((op, value) in parts) {
                when (op) {
                    '+' -> reduced.add(value)
                    '-' -> reduced.add(-value)
                    '*' -> reduced[reduced.lastIndex] = reduced.last() * value
                    '/' -> {
                        if (value == 0.0) return@runCatching null
                        reduced[reduced.lastIndex] = reduced.last() / value
                    }
                }
            }
            result = round2(reduced.sum())
            result
        }.getOrNull()
    }
    val preview = evalExpr(expr)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("آلة حاسبة سريعة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(expr.ifBlank { "0" }, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (preview != null) "= ${StoreRepository.fmt(preview)}" else "—",
                            fontSize = 14.sp,
                            color = ProfitBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                val keys = listOf(
                    listOf("7", "8", "9", "÷"),
                    listOf("4", "5", "6", "×"),
                    listOf("1", "2", "3", "-"),
                    listOf("C", "0", ".", "+")
                )
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { k ->
                            OutlinedButton(
                                onClick = {
                                    expr = when (k) {
                                        "C" -> ""
                                        else -> expr + k
                                    }
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(k, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ProfitBlue),
                onClick = {
                    if (preview != null && preview >= 0.0) {
                        onApply(StoreRepository.fmt(preview))
                    } else {
                        StoreRepository.showToast("تحقق من العملية الحسابية")
                    }
                }
            ) { Text("استخدام") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
