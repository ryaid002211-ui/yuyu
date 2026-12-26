package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.RedDanger
import com.example.ui.theme.darken
import com.example.ui.theme.themeHeaderBrush
import kotlin.math.abs

@Composable
fun GeneralAccountVoucherDialog(
    account: Account,
    store: YafaceStore,
    initialCurrencyIndex: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val baseCur = StoreRepository.accountKindCurrency(store, "generalAccount")
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(baseCur, 1.0)) }
    val safeInitialIdx = initialCurrencyIndex.coerceIn(0, currencies.lastIndex)

    var selectedCurIdx by remember(safeInitialIdx, currencies.size) { mutableIntStateOf(safeInitialIdx) }
    var curMenuOpen by remember { mutableStateOf(false) }

    var dateIso by remember { mutableStateOf(todayIso()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountStr by remember { mutableStateOf("") }
    var noteStr by remember { mutableStateOf("") }
    var isFor by remember { mutableStateOf(false) } // true = له (لكم +), false = عليه (عليكم −)
    var receiptDataUrl by remember { mutableStateOf<String?>(null) }
    var showCalculator by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val selectedCur = currencies.getOrElse(selectedCurIdx) { currencies.first() }
    val curRate = if (selectedCur.rate > 0.0) selectedCur.rate else 1.0
    val amountVal = amountStr.toDoubleOrNull() ?: 0.0
    val localEquivalent = round2(amountVal * curRate)
    val baseLabel = StoreRepository.currencyLabel(baseCur, currencies)
    val curLabel = selectedCur.symbol.ifBlank { selectedCur.name }

    val balanceInCur = round2(account.balance / curRate)
    val balanceBannerText = when {
        abs(balanceInCur) < 0.005 -> "الرصيد متعادل $curLabel"
        balanceInCur > 0 -> "الرصيد لكم ${StoreRepository.fmt(balanceInCur)} $curLabel"
        else -> "الرصيد عليكم ${StoreRepository.fmt(abs(balanceInCur))} $curLabel"
    }

    val displayDate = remember(dateIso) {
        val parts = dateIso.split("-")
        if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else dateIso
    }

    val launchAmountVoice = rememberVoiceInputLauncher { spoken ->
        val numeric = spoken.toEnglishDigits().filter { it.isDigit() || it == '.' }
        if (numeric.isNotBlank()) amountStr = numeric
    }

    val launchNoteVoice = rememberVoiceInputLauncher { spoken ->
        noteStr = if (noteStr.isBlank()) spoken else "$noteStr $spoken"
    }

    val launchPhotoPicker = rememberReceiptPhotoPicker(context) { encoded ->
        receiptDataUrl = encoded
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
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header unified with active app theme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "سند جديد",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showDatePicker = true }
                            .testTag("general_voucher_date_badge"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayDate,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Balance Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(themeHeaderBrush())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = balanceBannerText,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Centered label
                    Text(
                        text = "أدخل المبلغ",
                        color = MaterialTheme.colorScheme.primary.darken(0.8f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Amount Row: Currency Dropdown + Amount Field + Mic + Calculator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Currency Picker
                        Box {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .clickable { curMenuOpen = true }
                                    .testTag("general_voucher_currency_picker"),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = selectedCur.displayLabel(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = "اختيار العملة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = curMenuOpen,
                                onDismissRequest = { curMenuOpen = false }
                            ) {
                                currencies.forEachIndexed { idx, c ->
                                    DropdownMenuItem(
                                        text = { Text(c.displayLabel()) },
                                        onClick = {
                                            selectedCurIdx = idx
                                            curMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        // Amount Input
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { raw ->
                                val cleaned = raw.toEnglishDigits()
                                if (cleaned.isEmpty() || cleaned.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    amountStr = cleaned
                                }
                            },
                            singleLine = true,
                            placeholder = { Text("0", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("general_voucher_amount")
                        )

                        // Voice input for amount
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { launchAmountVoice() }
                                .testTag("general_voucher_amount_voice"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = "إدخال المبلغ بالصوت",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Calculator button
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCalculator = true }
                                .testTag("general_voucher_calculator"),
                            shape = RoundedCornerShape(12.dp),
                            color = RedDanger.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.35f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Calculate,
                                    contentDescription = "آلة حاسبة",
                                    tint = RedDanger,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Live local equivalent text
                    Text(
                        text = if (amountVal <= 0.0) {
                            "صفر محلي"
                        } else {
                            "${StoreRepository.fmt(localEquivalent)} $baseLabel محلي"
                        },
                        color = if (amountVal <= 0.0) RedDanger else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Note Row: Voice + Multiline TextField + Camera
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { launchNoteVoice() }
                                .testTag("general_voucher_note_voice"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = "إملاء البيان بالصوت",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = noteStr,
                            onValueChange = { noteStr = it.toEnglishDigits() },
                            placeholder = {
                                Text(
                                    "اكتب البيان ويمكنك إضافة عدة سطور",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("general_voucher_note")
                        )

                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { launchPhotoPicker() }
                                .testTag("general_voucher_photo"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (receiptDataUrl != null) GreenSuccess.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (receiptDataUrl != null) GreenSuccess else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (receiptDataUrl != null) Icons.Default.CheckCircle else Icons.Default.PhotoCamera,
                                    contentDescription = if (receiptDataUrl != null) "تم إرفاق صورة" else "إرفاق صورة",
                                    tint = if (receiptDataUrl != null) GreenSuccess else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Attached image indicator + Add Line button row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (receiptDataUrl != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GreenSuccess.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, GreenSuccess.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("تم إرفاق صورة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GreenSuccess)
                                    IconButton(
                                        onClick = { receiptDataUrl = null },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "إزالة الصورة", tint = RedDanger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "يمكنك كتابة أكثر من سطر في البيان",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = { noteStr += "\n" },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("general_voucher_add_line")
                        ) {
                            Text("+ إضافة سطر", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Radio Row: له (لكم +) | عليه (عليكم −) | شرح
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isFor = true }
                                .padding(horizontal = 8.dp)
                                .testTag("general_voucher_for_radio"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isFor,
                                onClick = { isFor = true },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = GreenSuccess,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Column {
                                Text(
                                    text = "له",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = GreenSuccess
                                )
                                Text(
                                    text = "لكم (+)",
                                    fontSize = 10.sp,
                                    color = GreenSuccess.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isFor = false }
                                .padding(horizontal = 8.dp)
                                .testTag("general_voucher_on_radio"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !isFor,
                                onClick = { isFor = false },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = RedDanger,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Column {
                                Text(
                                    text = "عليه",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = RedDanger
                                )
                                Text(
                                    text = "عليكم (−)",
                                    fontSize = 10.sp,
                                    color = RedDanger.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showHelpDialog = true }
                                .testTag("general_voucher_help_button"),
                            shape = RoundedCornerShape(10.dp),
                            color = RedDanger
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Text(
                                    text = "شرح",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Bottom Action Buttons: حفظ (themed gradient pill) + إلغاء (outlined pill)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(themeHeaderBrush())
                                .clickable {
                                    if (amountVal <= 0.0) {
                                        StoreRepository.showToast("أدخل مبلغاً صحيحاً")
                                        return@clickable
                                    }
                                    val finalNote = if (selectedCur.name != baseCur && abs(curRate - 1.0) > 0.0001) {
                                        val curLine = "${StoreRepository.fmt(amountVal)} ${selectedCur.displayLabel()} × ${StoreRepository.fmt(curRate)}"
                                        if (noteStr.isBlank()) curLine else "${noteStr.trim()}\n$curLine"
                                    } else {
                                        noteStr.trim()
                                    }
                                    val postedAmt = round2(localEquivalent)
                                    StoreRepository.update { st ->
                                        val acc = StoreRepository.accountList(st, "generalAccount")
                                            .find { it.id == account.id } ?: return@update
                                        acc.balance = round2(acc.balance + if (isFor) postedAmt else -postedAmt)
                                        val tid = "GA-${System.currentTimeMillis().toString().takeLast(6)}"
                                        acc.transactions.add(
                                            AccountTxn(
                                                id = tid,
                                                date = dateIso,
                                                type = if (isFor) "لكم" else "عليكم",
                                                note = finalNote,
                                                debit = if (isFor) postedAmt else 0.0,
                                                credit = if (isFor) 0.0 else postedAmt,
                                                balance = acc.balance,
                                                ref = tid,
                                                receipt = receiptDataUrl
                                            )
                                        )
                                    }
                                    StoreRepository.showToast("تم حفظ السند")
                                    onDismiss()
                                }
                                .testTag("general_voucher_save_button"),
                            color = Color.Transparent,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Text(
                                    text = "حفظ",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("general_voucher_cancel_button")
                        ) {
                            Text(
                                text = "إلغاء",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary.darken(0.8f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        EnglishDatePickerDialog(
            initialDateIso = dateIso,
            onDateSelected = {
                dateIso = it.toEnglishDigits()
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
            onClear = {
                dateIso = todayIso()
                showDatePicker = false
            }
        )
    }

    if (showCalculator) {
        SimpleAmountCalculatorDialog(
            initial = amountStr,
            onApply = { result ->
                amountStr = result.toEnglishDigits()
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("شرح نوع المعاملة", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• له (لكم +): يُضاف المبلغ إلى رصيد الحساب لصالحكم.", color = GreenSuccess, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("• عليه (عليكم −): يُخصم المبلغ من رصيد الحساب (تسديد أو التزام عليكم).", color = RedDanger, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("ملاحظة: هذه السندات خاصة بالحسابات الخصوصية فقط ولا تؤثر على حسابات الموردين أو الصناديق.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = { showHelpDialog = false }) {
                    Text("فهمت")
                }
            }
        )
    }
}
