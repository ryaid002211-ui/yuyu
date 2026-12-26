package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import kotlin.math.abs

@Composable
fun RemitScreen(
    kind: String, // "customer", "supplier", "expense", "rentOwner", "profitPartner"
    initialBoxId: Long? = null,
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val store by StoreRepository.store.collectAsState()

    val accKind = if (kind == "expense") "expenseOwner" else kind
    val allAccounts = StoreRepository.accountList(store, accKind)
    val title = when (kind) {
        "supplier" -> "تسديد لمورد"
        "rentOwner" -> "تسديد اجارات"
        "profitPartner" -> "تسديد أرباح"
        "customer" -> "استلام بيع"
        else -> "تسديد مخروج"
    }

    val initialBox = initialBoxId?.let { id -> store.cashboxes.find { it.id == id } }
    var scope by remember {
        mutableStateOf(
            initialBox?.scope ?: if (kind == "customer" || kind == "rentOwner") "south" else "main"
        )
    }
    val scopeBoxes = store.cashboxes.filter { it.scope == scope }
    val base = StoreRepository.scopeBase(store, scope)
    val baseLbl = StoreRepository.currencyLabel(base, store.currencies)
    val currencies = store.currencies.ifEmpty { listOf(CurrencyItem(base, 1.0)) }

    var accountQuery by remember { mutableStateOf("") }
    val filteredAccounts = remember(allAccounts, accountQuery) {
        val q = accountQuery.trim()
        if (q.isEmpty()) allAccounts
        else allAccounts.filter {
            it.name.contains(q, ignoreCase = true) || it.phone.contains(q, ignoreCase = true)
        }
    }

    var selectedAccountId by remember(accKind) { mutableStateOf(allAccounts.firstOrNull()?.id) }
    var selectedBoxId by remember(scope, initialBoxId) {
        mutableStateOf(
            if (initialBox != null && initialBox.scope == scope) initialBox.id
            else scopeBoxes.firstOrNull()?.id
        )
    }

    val selectedAccount = allAccounts.find { it.id == selectedAccountId }
        ?: filteredAccounts.firstOrNull()
    val selectedBox = scopeBoxes.find { it.id == selectedBoxId }
        ?: scopeBoxes.firstOrNull()

    // Target account currency & cross-currency support
    val accountCur = StoreRepository.accountKindCurrency(store, accKind)
    val accountCurLabel = StoreRepository.currencyLabel(accountCur, store.currencies)
    var pickedCurrency by remember(scope, selectedAccountId) { mutableStateOf(if (scope == "south" && accountCur != base) accountCur else base) }
    var feeCurrency by remember(scope) { mutableStateOf(base) }

    var dateIso by remember { mutableStateOf(todayIso()) }
    var amountStr by remember { mutableStateOf("") }
    var rateStr by remember(pickedCurrency, scope, selectedAccountId) {
        val cur = currencies.find { it.name == pickedCurrency }
        mutableStateOf(
            if (pickedCurrency == base) "1"
            else StoreRepository.fmt(cur?.rate?.takeIf { it > 0 } ?: 1.0)
        )
    }
    var feeStr by remember { mutableStateOf("") }
    var noteStr by remember { mutableStateOf("") }
    var senderStr by remember { mutableStateOf("") }
    var receiverStr by remember { mutableStateOf("") }
    var companyStr by remember { mutableStateOf("") }
    var refStr by remember { mutableStateOf("") }
    var receiptDataUrl by remember { mutableStateOf<String?>(null) }

    var boxMenuOpen by remember { mutableStateOf(false) }
    var accountMenuOpen by remember { mutableStateOf(false) }
    var amountCurMenuOpen by remember { mutableStateOf(false) }
    var feeCurMenuOpen by remember { mutableStateOf(false) }
    var showAddBoxDialog by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    val pickPhoto = rememberReceiptPhotoPicker(context) { receiptDataUrl = it }
    val voiceNote = rememberVoiceInputLauncher { spoken ->
        noteStr = if (noteStr.isBlank()) spoken else "$noteStr $spoken"
    }
    val voiceSender = rememberVoiceInputLauncher { senderStr = it }
    val voiceReceiver = rememberVoiceInputLauncher { receiverStr = it }

    val pickedCurLabel = StoreRepository.currencyLabel(pickedCurrency, store.currencies)
    val feeCurLabel = StoreRepository.currencyLabel(feeCurrency, store.currencies)
    val amountVal = amountStr.toDoubleOrNull() ?: 0.0
    val rateVal = if (pickedCurrency == base) 1.0 else (rateStr.toDoubleOrNull() ?: 0.0)
    val totalInBase = round2(amountVal * rateVal)

    val accountBalance = selectedAccount?.balance ?: 0.0
    val balanceBannerText = when {
        accountBalance > 0.0 -> "الرصيد له : ${StoreRepository.fmt(abs(accountBalance))} $accountCurLabel"
        accountBalance < 0.0 -> "الرصيد عليه : ${StoreRepository.fmt(abs(accountBalance))} $accountCurLabel"
        else -> "الرصيد له : 0 $accountCurLabel"
    }

    val doSave: () -> Unit = save@{
        val acc = selectedAccount
        if (acc == null) {
            StoreRepository.showToast("اختر الحساب")
            return@save
        }
        val box = selectedBox
        if (box == null) {
            StoreRepository.showToast("اختر الصندوق من الموقع المحدد")
            return@save
        }
        if (dateIso.isBlank()) {
            StoreRepository.showToast("اختر التاريخ")
            return@save
        }
        val amt = amountStr.toDoubleOrNull() ?: 0.0
        val rt = if (pickedCurrency == base) 1.0 else (rateStr.toDoubleOrNull() ?: 0.0)
        val feeVal = feeStr.toDoubleOrNull() ?: 0.0
        val err = StoreRepository.saveRemit(
            kind = kind,
            scope = scope,
            accountId = acc.id,
            boxId = box.id,
            date = dateIso,
            sender = senderStr,
            receiver = receiverStr,
            ref = refStr,
            dest = companyStr,
            lines = listOf(RemitLineInput(pickedCurrency, amt, rt)),
            receipt = receiptDataUrl,
            note = noteStr,
            fee = feeVal,
            feeCurrency = feeCurrency
        )
        if (err != null) StoreRepository.showToast(err)
        else {
            StoreRepository.showToast("تم حفظ السند")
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
            title = title,
            onBack = onBack,
            onOpenSettings = onOpenSettings,
            backTestTag = "remit_back_button",
            settingsTestTag = "remit_settings_button"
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
                testTag = "remit_date_button"
            )
            OpScopeTab(
                line1 = "الصرافين جنوب",
                line2 = StoreRepository.scopeBase(store, "south"),
                active = scope == "south",
                modifier = Modifier.weight(1f).testTag("remit_scope_south"),
                onClick = { scope = "south" }
            )
            OpScopeTab(
                line1 = "الصرافين شمال",
                line2 = StoreRepository.scopeBase(store, "main"),
                active = scope == "main",
                modifier = Modifier.weight(1f).testTag("remit_scope_main"),
                onClick = { scope = "main" }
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
                        if (parsed.amount != null) amountStr = parsed.amount
                        if (!parsed.ref.isNullOrBlank()) refStr = parsed.ref
                        if (!parsed.sender.isNullOrBlank()) senderStr = parsed.sender
                        if (!parsed.receiver.isNullOrBlank()) receiverStr = parsed.receiver
                        if (!parsed.company.isNullOrBlank()) companyStr = parsed.company
                        noteStr = text.take(180)
                        StoreRepository.showToast("تم لصق الرسالة وتعبئة البيانات المتاحة")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RemitActionBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("remit_paste_button")
            ) {
                Text(
                    text = "لصق رسالة وتعبئة البيانات",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }

            OpSectionLabel("اختيار الصندوق")
            OpDropdownCard(
                text = selectedBox?.name ?: "لا توجد صناديق",
                isPlaceholder = selectedBox == null,
                expanded = boxMenuOpen,
                onExpandedChange = { boxMenuOpen = it },
                onAddClick = { showAddBoxDialog = true },
                addDescription = "إضافة صندوق",
                dropdownTestTag = "remit_box_dropdown",
                addTestTag = "remit_add_box_button"
            ) {
                if (scopeBoxes.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("لا توجد صناديق — اضغط + للإضافة") },
                        onClick = { boxMenuOpen = false; showAddBoxDialog = true }
                    )
                } else {
                    scopeBoxes.forEach { box ->
                        val bal = StoreRepository.boxCurrencyBalance(store, box.id, pickedCurrency)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(box.name, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(12.dp))
                                    Text(StoreRepository.fmt(bal), fontSize = 11.sp, color = RemitMuted)
                                }
                            },
                            onClick = { selectedBoxId = box.id; boxMenuOpen = false }
                        )
                    }
                }
            }

            OpSearchBox(
                query = accountQuery,
                onQueryChange = { q ->
                    accountQuery = q
                    val firstMatch = allAccounts.firstOrNull {
                        it.name.contains(q.trim(), ignoreCase = true)
                    }
                    if (firstMatch != null) selectedAccountId = firstMatch.id
                },
                placeholder = "ابحث عن الحساب من هنا",
                testTag = "remit_account_search"
            )

            OpSectionLabel("اختيار الحساب (العملة: $accountCurLabel)")
            OpDropdownCard(
                text = selectedAccount?.name ?: "اختر الحساب",
                isPlaceholder = selectedAccount == null,
                expanded = accountMenuOpen,
                onExpandedChange = { accountMenuOpen = it },
                onAddClick = { showAddAccountDialog = true },
                addDescription = "إضافة حساب",
                dropdownTestTag = "remit_account_dropdown",
                addTestTag = "remit_add_account_button"
            ) {
                if (filteredAccounts.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("لا توجد حسابات مطابقة — اضغط + للإضافة") },
                        onClick = { accountMenuOpen = false; showAddAccountDialog = true }
                    )
                } else {
                    filteredAccounts.forEach { acc ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(acc.name, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        StoreRepository.fmt(acc.balance),
                                        fontSize = 11.sp,
                                        color = when {
                                            acc.balance > 0 -> RemitGreen
                                            acc.balance < 0 -> RemitRed
                                            else -> RemitMuted
                                        }
                                    )
                                }
                            },
                            onClick = { selectedAccountId = acc.id; accountMenuOpen = false }
                        )
                    }
                }
            }

            OpBalanceBanner(text = balanceBannerText)

            // Amount row with currency selector (supporting cross-currency remittance like South box paying Old Currency accounts)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showCalculator = true },
                        modifier = Modifier.testTag("remit_calc_button")
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = "آلة حاسبة", tint = RemitHeaderBlue)
                    }
                    Box(
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (amountStr.isEmpty()) {
                            Text("ادخل المبلغ", color = RemitMuted, fontSize = 15.sp, textAlign = TextAlign.Center)
                        }
                        BasicTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it.toEnglishDigits() },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RemitTextDark,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth().testTag("remit_amount_input")
                        )
                    }
                    Box {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { amountCurMenuOpen = true }
                                .padding(horizontal = 10.dp)
                                .testTag("remit_currency_dropdown"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pickedCurLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RemitTextDark)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "اختيار العملة", tint = RemitMuted)
                        }
                        DropdownMenu(expanded = amountCurMenuOpen, onDismissRequest = { amountCurMenuOpen = false }) {
                            currencies.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.displayLabel(), fontWeight = FontWeight.Bold) },
                                    onClick = { pickedCurrency = c.name; amountCurMenuOpen = false }
                                )
                            }
                        }
                    }
                }
            }

            if (pickedCurrency != base) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFF8E1),
                    border = BorderStroke(1.dp, RemitOrange.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (kind != "customer") "سعر الصرف والحساب ($baseLbl):" else "سعر الشراء ($baseLbl):",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RemitTextDark
                        )
                        BasicTextField(
                            value = rateStr,
                            onValueChange = { rateStr = it.toEnglishDigits() },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RemitHeaderBlue,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("remit_rate_input")
                        )
                        Text(
                            text = "= ${StoreRepository.fmtAmount(totalInBase, base)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RemitHeaderBlue
                        )
                    }
                }
            }

            // Commission row
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (feeStr.isEmpty()) {
                            Text("العمولة", color = RemitMuted, fontSize = 15.sp, textAlign = TextAlign.Center)
                        }
                        BasicTextField(
                            value = feeStr,
                            onValueChange = { feeStr = it.toEnglishDigits() },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = RemitTextDark,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth().testTag("remit_fee_input")
                        )
                    }
                    Box {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { feeCurMenuOpen = true }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(feeCurLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RemitTextDark)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "عملة العمولة", tint = RemitMuted)
                        }
                        DropdownMenu(expanded = feeCurMenuOpen, onDismissRequest = { feeCurMenuOpen = false }) {
                            currencies.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.displayLabel(), fontWeight = FontWeight.Bold) },
                                    onClick = { feeCurrency = c.name; feeCurMenuOpen = false }
                                )
                            }
                        }
                    }
                }
            }

            OpIconTextRow(
                value = noteStr,
                onValueChange = { noteStr = it },
                placeholder = "اكتب البيان",
                testTag = "remit_note_input",
                onMicClick = voiceNote,
                onCameraClick = pickPhoto,
                hasPhoto = !receiptDataUrl.isNullOrBlank()
            )
            if (!receiptDataUrl.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("✔ تم إرفاق صورة السند", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RemitGreen)
                    Text(
                        "إزالة",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RemitRed,
                        modifier = Modifier.clickable { receiptDataUrl = null }.padding(4.dp)
                    )
                }
            }

            OpIconTextRow(
                value = senderStr,
                onValueChange = { senderStr = it },
                placeholder = "اسم المرسل",
                testTag = "remit_sender",
                onMicClick = voiceSender
            )
            OpIconTextRow(
                value = receiverStr,
                onValueChange = { receiverStr = it },
                placeholder = "اسم المستلم",
                testTag = "remit_receiver",
                onMicClick = voiceReceiver
            )

            // Combined optional row: شركة التحويل | رقم الحوالة
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, RemitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                        if (companyStr.isEmpty()) Text("شركة التحويل", color = RemitMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = companyStr,
                            onValueChange = { companyStr = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RemitTextDark, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth().testTag("remit_dest")
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(Color(0xFFD0D8E2)))
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                        if (refStr.isEmpty()) Text("رقم الحوالة", color = RemitMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = refStr,
                            onValueChange = { refStr = it.toEnglishDigits() },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RemitTextDark, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(RemitHeaderBlue),
                            modifier = Modifier.fillMaxWidth().testTag("remit_ref")
                        )
                    }
                }
            }
        }

        OpBottomActions(
            onSave = doSave,
            onCancel = onBack,
            saveTestTag = "remit_save_button",
            cancelTestTag = "remit_cancel_button"
        )
    }

    if (showCalculator) {
        SimpleAmountCalculatorDialog(
            initial = amountStr,
            onApply = { amountStr = it; showCalculator = false },
            onDismiss = { showCalculator = false }
        )
    }

    if (showAddBoxDialog) {
        QuickAddCashboxDialog(
            scope = scope,
            onCreated = { id -> selectedBoxId = id; showAddBoxDialog = false },
            onDismiss = { showAddBoxDialog = false }
        )
    }

    if (showAddAccountDialog) {
        val accKind = if (kind == "expense") "expenseOwner" else kind
        val rawFolders = StoreRepository.folderList(store, accKind)
        val orderedFolders = remember(rawFolders) {
            rawFolders.filterNot { isMainFolderName(it.name) } + rawFolders.filter { isMainFolderName(it.name) }
        }
        var newAccName by remember { mutableStateOf("") }
        var newAccPhone by remember { mutableStateOf("") }
        val isProfitPartner = accKind == "profitPartner"
        var chosenFolderId by remember { mutableStateOf("") }
        var folderError by remember { mutableStateOf(false) }
        var chosenPartnerRole by remember { mutableStateOf("") }
        var partnerRoleError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddAccountDialog = false },
            title = { Text("إضافة حساب جديد", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newAccName, onValueChange = { newAccName = it }, label = { Text("اسم الحساب *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newAccPhone, onValueChange = { newAccPhone = it.toEnglishDigits() }, label = { Text("رقم الهاتف (اختياري)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (isProfitPartner) {
                        ProfitPartnerRoleSelector(
                            selectedRole = chosenPartnerRole,
                            onRoleSelected = {
                                chosenPartnerRole = it
                                partnerRoleError = false
                            },
                            isError = partnerRoleError,
                            testTag = "remit_profit_partner_role"
                        )
                    }
                    FolderSelectorField(
                        folders = orderedFolders,
                        selectedFolderId = chosenFolderId,
                        onFolderSelected = {
                            chosenFolderId = it
                            folderError = false
                        },
                        isError = folderError,
                        testTag = "remit_add_account_folder_picker"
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
                    colors = ButtonDefaults.buttonColors(containerColor = RemitHeaderBlue),
                    onClick = {
                        if (newAccName.trim().isBlank()) {
                            StoreRepository.showToast("أدخل اسم الحساب")
                            return@Button
                        }
                        if (isProfitPartner && chosenPartnerRole != "supplier" && chosenPartnerRole != "seller") {
                            partnerRoleError = true
                            StoreRepository.showToast("يجب تحديد الحساب (مورد أو بياع) أولاً")
                            return@Button
                        }
                        if (chosenFolderId.isBlank() || orderedFolders.none { it.id == chosenFolderId }) {
                            folderError = true
                            StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
                            return@Button
                        }
                        val id = StoreRepository.quickAddAccount(
                            kind = kind,
                            name = newAccName,
                            phone = newAccPhone,
                            folderId = chosenFolderId,
                            partnerRole = if (isProfitPartner) chosenPartnerRole else ""
                        )
                        if (id == null) {
                            folderError = true
                            StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
                        } else {
                            selectedAccountId = id
                            accountQuery = ""
                            showAddAccountDialog = false
                            StoreRepository.showToast("تمت إضافة الحساب")
                        }
                    }
                ) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddAccountDialog = false }) { Text("إلغاء") } }
        )
    }
}
