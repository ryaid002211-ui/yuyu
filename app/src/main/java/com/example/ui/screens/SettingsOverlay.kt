package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.YafaceDropdown
import com.example.ui.theme.*
import com.example.ui.screens.docdesigner.DocumentDesignerScreen

data class SettingsMenuItem(
    val key: String,
    val icon: String,
    val label: String,
    val subtitle: String = ""
)

val ALL_SETTINGS_ITEMS = listOf(
    SettingsMenuItem("activation", "🔑", "تفعيل التطبيق والترخيص"),
    SettingsMenuItem("developerPortal", "🛠️", "لوحة تحكم المطور", "إدارة التراخيص والأجهزة والعملاء"),
    SettingsMenuItem("profile", "👤", "الملف الشخصي"),
    SettingsMenuItem("baseCurrency", "💱", "عملة التطبيق"),
    SettingsMenuItem("messages", "💬", "الرسائل والواتس"),
    SettingsMenuItem("printing", "🖨️", "إعدادات الطباعة"),
    SettingsMenuItem("privateAccounts", "👥", "الحسابات الخصوصية", "إعدادات الصفحة والإرسال والطباعة"),
    SettingsMenuItem("accountFolders", "📁", "فلترة الحسابات في مجلدات", "تفعيل أو إلغاء عرض المجلدات"),
    SettingsMenuItem("appLock", "🔒", "قفل التطبيق", "رمز سري / بصمة الإصبع"),
    SettingsMenuItem("gdriveBackup", "☁️", "إعدادات النسخ الاحتياطي", "جوجل درايف والمزامنة والاستعادة"),
    SettingsMenuItem("permissions", "🛡️", "الأذونات", "إدارة صلاحيات التطبيق"),
    SettingsMenuItem("ai", "🔔", "الذكاء الاصطناعي والتنبيهات"),
    SettingsMenuItem("askAi", "🤖", "اسأل الذكاء الاصطناعي"),
    SettingsMenuItem("support", "🎧", "واتساب الدعم")
)

@Composable
fun SettingsDrawerSheet(
    onSelectPage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x6B0A0F1E))
            .clickable(onClick = onClose)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 400.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header unified with active app theme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeHeaderBrush())
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("الإعدادات", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                        Text("تخصيص التطبيق", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ALL_SETTINGS_ITEMS) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPage(item.key) },
                            shape = RoundedCornerShape(30.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item.icon, fontSize = 19.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            item.subtitle,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSubPageScreen(
    pageKey: String,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val store by StoreRepository.store.collectAsState()
    val s = store.settings
    val title = ALL_SETTINGS_ITEMS.find { it.key == pageKey }?.label ?: "الإعدادات"

    // Backup / Restore file launchers
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = StoreRepository.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                StoreRepository.update { st ->
                    st.backupHistory.add(0, BackupEntry(nowLabel(), json.length.toLong(), "نسخة احتياطية JSON"))
                }
                StoreRepository.showToast("تم حفظ النسخة الاحتياطية بنجاح")
            }.onFailure {
                StoreRepository.showToast("تعذر حفظ النسخة: ${it.message}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("ملف فارغ")
                StoreRepository.importJson(raw).getOrThrow()
                StoreRepository.showToast("تمت استعادة النسخة الاحتياطية بنجاح")
            }.onFailure {
                StoreRepository.showToast("تعذر الاستعادة: ${it.message}")
            }
        }
    }

    var confirmWipe by remember { mutableStateOf(false) }
    var showDocDesigner by remember { mutableStateOf(false) }

    if (showDocDesigner) {
        DocumentDesignerScreen(onClose = { showDocDesigner = false })
        return
    }

    if (pageKey == "activation") {
        ActivationSettingsScreen(onClose = onClose)
        return
    }

    if (pageKey == "developerPortal") {
        DeveloperPortalScreen(onClose = onClose)
        return
    }

    if (pageKey == "gdriveBackup") {
        GoogleDriveBackupScreen(
            onExportLocal = { exportLauncher.launch("yaface_backup_${todayIso()}.json") },
            onImportLocal = { importLauncher.launch(arrayOf("application/json", "*/*")) },
            onClose = onClose
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Page header unified with active app theme
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeHeaderBrush())
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text("تخصيص التطبيق", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsCard {
                when (pageKey) {
                    "profile" -> {
                        var storeName by remember { mutableStateOf(s.store) }
                        var owner by remember { mutableStateOf(s.owner) }
                        var phone by remember { mutableStateOf(s.phone) }
                        var address by remember { mutableStateOf(s.address) }
                        var email by remember { mutableStateOf(s.email) }
                        var note by remember { mutableStateOf(s.profileNote) }
                        Text("👤 الملف الشخصي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = storeName, onValueChange = { storeName = it.toEnglishDigits() }, label = { Text("اسم المنشأة") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = owner, onValueChange = { owner = it.toEnglishDigits() }, label = { Text("اسم صاحب المنشأة") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = address, onValueChange = { address = it.toEnglishDigits() }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it.toEnglishDigits() }, label = { Text("البريد الإلكتروني") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note, onValueChange = { note = it.toEnglishDigits() }, label = { Text("ملاحظات الملف الشخصي") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.store = storeName.trim().ifBlank { st.settings.store }
                                st.settings.owner = owner.trim()
                                st.settings.phone = phone.trim()
                                st.settings.address = address.trim()
                                st.settings.email = email.trim()
                                st.settings.profileNote = note.trim()
                            }
                            StoreRepository.showToast("تم حفظ بيانات الملف الشخصي")
                        }, modifier = Modifier.fillMaxWidth()) { Text("💾 حفظ بيانات الملف الشخصي") }
                    }

                    "baseCurrency" -> {
                        val currencyList = store.currencies.ifEmpty {
                            listOf(CurrencyItem("يمني قديم", 1.0), CurrencyItem("يمني جديد", 1.0))
                        }
                        var baseCur by remember(s.currency) { mutableStateOf(s.currency.ifBlank { "يمني قديم" }) }
                        var rentCur by remember(s.rentCurrency) { mutableStateOf(s.rentCurrency.ifBlank { "يمني جديد" }) }
                        var supplierCur by remember(s.supplierCurrency) { mutableStateOf(s.supplierCurrency.ifBlank { "يمني قديم" }) }
                        var expenseOwnerCur by remember(s.expenseOwnerCurrency) { mutableStateOf(s.expenseOwnerCurrency.ifBlank { "يمني قديم" }) }
                        var profitCur by remember(s.profitCurrency) { mutableStateOf(s.profitCurrency.ifBlank { "يمني جديد" }) }
                        var customerCur by remember(s.customerCurrency) { mutableStateOf(s.customerCurrency.ifBlank { "يمني جديد" }) }
                        var purchaseCur by remember(s.purchaseCurrency) { mutableStateOf(s.purchaseCurrency) }
                        var showPurchaseMenu by remember { mutableStateOf(false) }

                        val effectiveLabel: (String) -> String = { raw ->
                            val target = raw.ifBlank { baseCur }
                            currencyList.find { it.name == target }?.displayLabel() ?: target
                        }

                        Text("💱 عملة التطبيق الأساسية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        YafaceDropdown(
                            label = "العملة الأساسية للتطبيق",
                            items = currencyList,
                            selected = currencyList.find { it.name == baseCur },
                            itemLabel = { it.displayLabel() },
                            onSelect = { baseCur = it.name }
                        )

                        Spacer(Modifier.height(4.dp))
                        Text("🏦 تحديد عملة الحسابات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                YafaceDropdown(
                                    label = "حسابات الاجارات جديد",
                                    items = currencyList,
                                    selected = currencyList.find { it.name == rentCur.ifBlank { "يمني جديد" } },
                                    itemLabel = { it.displayLabel() },
                                    onSelect = { rentCur = it.name },
                                    modifier = Modifier.testTag("cur_pick_rent")
                                )
                                YafaceDropdown(
                                    label = "حسابات الموردين",
                                    items = currencyList,
                                    selected = currencyList.find { it.name == supplierCur.ifBlank { "يمني قديم" } },
                                    itemLabel = { it.displayLabel() },
                                    onSelect = { supplierCur = it.name },
                                    modifier = Modifier.testTag("cur_pick_supplier")
                                )
                                YafaceDropdown(
                                    label = "حسابات المصروفات للعمال والمواد",
                                    items = currencyList,
                                    selected = currencyList.find { it.name == expenseOwnerCur.ifBlank { "يمني قديم" } },
                                    itemLabel = { it.displayLabel() },
                                    onSelect = { expenseOwnerCur = it.name },
                                    modifier = Modifier.testTag("cur_pick_expense_owner")
                                )
                                YafaceDropdown(
                                    label = "حسابات الأرباح للبياع والمورد",
                                    items = currencyList,
                                    selected = currencyList.find { it.name == profitCur.ifBlank { "يمني جديد" } },
                                    itemLabel = { it.displayLabel() },
                                    onSelect = { profitCur = it.name },
                                    modifier = Modifier.testTag("cur_pick_profit")
                                )
                                YafaceDropdown(
                                    label = "حسابات البياعين",
                                    items = currencyList,
                                    selected = currencyList.find { it.name == customerCur.ifBlank { "يمني قديم" } },
                                    itemLabel = { it.displayLabel() },
                                    onSelect = { customerCur = it.name },
                                    modifier = Modifier.testTag("cur_pick_customer")
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🛒 عملة الشراء والعمليات المرتبطة",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 14.sp
                                )
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { showPurchaseMenu = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("purchase_currency_choice_btn"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "الشراء اختيار: ${effectiveLabel(purchaseCur)}",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showPurchaseMenu,
                                        onDismissRequest = { showPurchaseMenu = false }
                                    ) {
                                        currencyList.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text(c.displayLabel()) },
                                                onClick = {
                                                    purchaseCur = c.name
                                                    showPurchaseMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "تُفعَّل تلقائياً لكل من:\n• الشرائ من الرعيه\n• تقسيم الخرج قديم\n• موزع القات\n• تقسيم خرج الاجارات جديد\n• الاسابيع\n• فواتير المصروفات\n• حسابات تنقيص من حسابات الرعيه",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🔒 حسابات تلقائية",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("الصرافين جنوب", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        text = "يمني جديد (تلقائي)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("الصرافين شمال", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        text = "يمني قديم (تلقائي)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        SettingsNote("أضف أي عملة أخرى من قسم «العملات» لتظهر في قوائم الاختيار أعلاه.")
                        Button(
                            onClick = {
                                StoreRepository.update { st ->
                                    val factor = st.currencies.find { it.name == baseCur }?.rate ?: 1.0
                                    if (factor > 0) {
                                        st.currencies.forEach { it.rate = round2(it.rate / factor).coerceAtLeast(0.0001) }
                                    }
                                    st.currencies.find { it.name == baseCur }?.rate = 1.0
                                    st.settings.currency = baseCur
                                    st.settings.southCurrency = "يمني جديد"
                                    st.settings.rentCurrency = rentCur
                                    st.settings.supplierCurrency = supplierCur
                                    st.settings.expenseOwnerCurrency = expenseOwnerCur
                                    st.settings.profitCurrency = profitCur
                                    st.settings.customerCurrency = customerCur
                                    st.settings.purchaseCurrency = purchaseCur
                                }
                                StoreRepository.showToast("تم حفظ إعدادات عملات التطبيق والحسابات")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_account_currencies_btn")
                        ) { Text("حفظ العملات", fontWeight = FontWeight.Bold) }
                    }

                    "currencies" -> {
                        var showAdd by remember { mutableStateOf(false) }
                        var editTarget by remember { mutableStateOf<CurrencyItem?>(null) }
                        var deleteTarget by remember { mutableStateOf<CurrencyItem?>(null) }
                        Text("🪙 العملات وأسعار الصرف", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        store.currencies.forEachIndexed { idx, cur ->
                            val isDefault = cur.name == s.currency
                            val symText = cur.symbol.trim()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = symText.ifBlank { "$" }.take(3),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = if (symText.length > 1) 13.sp else 17.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. ${cur.displayLabel()}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isDefault) {
                                                Text(
                                                    text = "(الافتراضية)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (symText.isNotEmpty() && symText != cur.name) {
                                            Text(
                                                text = "الاسم: ${cur.name}",
                                                fontSize = 11.sp,
                                                color = TextMutedLight
                                            )
                                        }
                                        Text(
                                            text = "سعر الصرف: ${cur.rate}",
                                            fontSize = 12.sp,
                                            color = TextMutedLight
                                        )
                                        Text(
                                            text = "رمز اختصار العملة: ${symText.ifBlank { "غير محدد" }}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { editTarget = cur },
                                            modifier = Modifier.testTag("edit_currency_${idx}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "تعديل العملة ${cur.displayLabel()}",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (store.currencies.size <= 1) {
                                                    StoreRepository.showToast("يجب الإبقاء على عملة واحدة على الأقل")
                                                } else {
                                                    deleteTarget = cur
                                                }
                                            },
                                            modifier = Modifier.testTag("delete_currency_${idx}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "حذف العملة ${cur.displayLabel()}",
                                                tint = RedDanger
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showAdd = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("add_currency_button")
                        ) {
                            Text("＋ إضافة عملة")
                        }
                        if (showAdd || editTarget != null) {
                            var name by remember(editTarget) { mutableStateOf(editTarget?.name ?: "") }
                            var symbol by remember(editTarget) { mutableStateOf(editTarget?.symbol ?: "") }
                            var rate by remember(editTarget) { mutableStateOf(editTarget?.rate?.toString() ?: "1") }
                            AlertDialog(
                                onDismissRequest = { showAdd = false; editTarget = null },
                                title = { Text(if (editTarget == null) "إضافة عملة" else "تعديل بيانات العملة") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = name,
                                            onValueChange = { name = it.toEnglishDigits() },
                                            label = { Text("اسم العملة") },
                                            enabled = true,
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("currency_name_input")
                                        )
                                        OutlinedTextField(
                                            value = symbol,
                                            onValueChange = { symbol = it.toEnglishDigits() },
                                            label = { Text("رمز اختصار العملة") },
                                            placeholder = { Text("مثال: ي.ج، ي.ق، س، ع، د") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("currency_symbol_input")
                                        )
                                        OutlinedTextField(
                                            value = rate,
                                            onValueChange = { rate = it.toEnglishDigits() },
                                            label = { Text("كم تساوي بالعملة الأساسية؟") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("currency_rate_input")
                                        )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            val r = rate.toDoubleOrNull() ?: 0.0
                                            if (name.isBlank() || r <= 0.0) {
                                                StoreRepository.showToast("أدخل اسماً وسعراً صحيحاً")
                                                return@Button
                                            }
                                            val cleanName = name.trim()
                                            val cleanSymbol = symbol.trim()
                                            val currentEdit = editTarget
                                            if (currentEdit != null && cleanName != currentEdit.name && store.currencies.any { it.name.trim() == cleanName }) {
                                                StoreRepository.showToast("يوجد عملة بهذا الاسم مسبقاً")
                                                return@Button
                                            }
                                            StoreRepository.update { st ->
                                                if (currentEdit == null) {
                                                    val existing = st.currencies.find { it.name == cleanName }
                                                    if (existing == null) {
                                                        st.currencies.add(CurrencyItem(cleanName, r, cleanSymbol))
                                                    } else {
                                                        existing.rate = r
                                                        existing.symbol = cleanSymbol
                                                    }
                                                } else {
                                                    StoreRepository.renameCurrencyInStore(
                                                        st = st,
                                                        oldName = currentEdit.name,
                                                        newName = cleanName,
                                                        newSymbol = cleanSymbol,
                                                        newRate = r
                                                    )
                                                }
                                            }
                                            showAdd = false; editTarget = null
                                            StoreRepository.showToast("تم الحفظ")
                                        },
                                        modifier = Modifier.testTag("save_currency_button")
                                    ) { Text("حفظ") }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { showAdd = false; editTarget = null },
                                        modifier = Modifier.testTag("cancel_currency_button")
                                    ) { Text("إلغاء") }
                                }
                            )
                        }
                        deleteTarget?.let { target ->
                            AlertDialog(
                                onDismissRequest = { deleteTarget = null },
                                title = { Text("حذف العملة") },
                                text = {
                                    Text("هل تريد حذف العملة \"${target.displayLabel()}\" (${target.name})؟")
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            StoreRepository.update { st ->
                                                StoreRepository.deleteCurrencyFromStore(st, target.name)
                                            }
                                            deleteTarget = null
                                            StoreRepository.showToast("تم حذف العملة")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                                        modifier = Modifier.testTag("confirm_delete_currency_button")
                                    ) { Text("حذف") }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { deleteTarget = null },
                                        modifier = Modifier.testTag("cancel_delete_currency_button")
                                    ) { Text("إلغاء") }
                                }
                            )
                        }
                    }

                    "appearance" -> {
                        val themeHex = s.themeColor
                        val bgHex = s.backgroundColor
                        val designStyle = s.designStyle
                        val lang = s.language
                        val shape = s.frameShape
                        val fontFam = s.fontFamily
                        val fontWt = s.fontWeight
                        val darkMode = s.darkMode
                        val compact = s.compactUi
                        val shadows = s.shadows

                        val activePrimaryName = remember(themeHex) {
                            APP_PRIMARY_SWATCHES.find { it.hex.equals(themeHex, ignoreCase = true) }?.name ?: themeHex
                        }
                        val activeBgName = remember(bgHex) {
                            APP_BACKGROUND_SWATCHES.find { it.hex.equals(bgHex, ignoreCase = true) }?.name ?: bgHex
                        }
                        val activeStyleSpec = remember(designStyle) { designStyleByKey(designStyle) }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("🌐 اللغة ومظهر التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                            Text("يُطبَّق أي تغيير مباشرة ويُحفظ تلقائياً", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ar" to "العربية", "en" to "English").forEach { (code, lbl) ->
                                FilterChip(
                                    selected = lang == code,
                                    onClick = { StoreRepository.update { st -> st.settings.language = code } },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        // Design Style Picker (15 styles — matching user screenshot)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "نوع التصميم (${APP_DESIGN_STYLES.size} نمط)",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = activeStyleSpec.arabicHint,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    APP_DESIGN_STYLES.forEach { stOption ->
                                        val isSel = designStyle.equals(stOption.key, ignoreCase = true)
                                        val pillColor = if (isSel) parseHexColor(themeHex) else MaterialTheme.colorScheme.surface
                                        val pillTextColor = if (isSel) {
                                            if (pillColor.luminance() > 0.65f) TextPrimaryLight else Color.White
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    StoreRepository.update { st -> st.settings.designStyle = stOption.key }
                                                }
                                                .testTag("design_style_${stOption.key}"),
                                            shape = RoundedCornerShape(999.dp),
                                            color = pillColor,
                                            border = BorderStroke(
                                                if (isSel) 1.8.dp else 1.2.dp,
                                                if (isSel) parseHexColor(themeHex) else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            shadowElevation = if (isSel) 3.dp else 0.dp
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = stOption.label,
                                                    color = pillTextColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Official App Primary Color (24 rich swatches)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "لون التطبيق الرسمي (${APP_PRIMARY_SWATCHES.size} لون):",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activePrimaryName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                APP_PRIMARY_SWATCHES.chunked(6).forEach { rowSwatches ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowSwatches.forEach { sw ->
                                            val c = parseHexColor(sw.hex)
                                            val selected = themeHex.equals(sw.hex, ignoreCase = true)
                                            val checkTint = if (c.luminance() > 0.6f) TextPrimaryLight else Color.White
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(
                                                        width = if (selected) 3.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Black.copy(alpha = 0.14f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        StoreRepository.update { st -> st.settings.themeColor = sw.hex }
                                                    }
                                                    .testTag("primary_swatch_${sw.hex.removePrefix("#")}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Text("✓", color = checkTint, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                                }
                                            }
                                        }
                                        repeat(6 - rowSwatches.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Main App Background Color (25 swatches incl. Pure Bright White)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "خلفية التطبيق الأم (${APP_BACKGROUND_SWATCHES.size} لون):",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activeBgName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                APP_BACKGROUND_SWATCHES.chunked(5).forEach { rowBgs ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowBgs.forEach { sw ->
                                            val isAuto = sw.hex.isEmpty()
                                            val bgCol = if (isAuto) {
                                                Color(0xFFEEF3F8)
                                            } else {
                                                parseHexColor(sw.hex)
                                            }
                                            val selected = bgHex.equals(sw.hex, ignoreCase = true)
                                            val isDarkSwatch = !isAuto && bgCol.luminance() < 0.35f
                                            val textTint = if (isDarkSwatch) Color.White else TextPrimaryLight
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 50.dp)
                                                    .clickable {
                                                        StoreRepository.update { st -> st.settings.backgroundColor = sw.hex }
                                                    }
                                                    .testTag(if (isAuto) "bg_swatch_auto" else "bg_swatch_${sw.hex.removePrefix("#")}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = bgCol,
                                                border = BorderStroke(
                                                    width = if (selected) 2.5.dp else 1.2.dp,
                                                    color = if (selected) parseHexColor(themeHex) else if (isDarkSwatch) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.18f)
                                                ),
                                                shadowElevation = if (selected) 3.dp else 0.dp
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 3.dp, vertical = 5.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    if (selected) {
                                                        Text("✓", color = if (isDarkSwatch) Color.White else parseHexColor(themeHex), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, lineHeight = 11.sp)
                                                    }
                                                    Text(
                                                        text = sw.name,
                                                        color = textTint,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = if (selected || sw.hex.equals("#FFFFFF", true)) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        lineHeight = 11.sp
                                                    )
                                                }
                                            }
                                        }
                                        repeat(5 - rowBgs.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Live visual preview of Primary + Background + Design Style
                        run {
                            val pCol = parseHexColor(themeHex)
                            val bCol = if (bgHex.isBlank()) {
                                if (darkMode) AppBgDark else Color(0xFFEEF3F8)
                            } else {
                                parseHexColor(bgHex)
                            }
                            val bDark = bCol.luminance() < 0.35f
                            val cardBg = if (bDark) SurfaceDark else SurfaceLight
                            val cardBorder = when (activeStyleSpec.key) {
                                "luxury", "royal" -> contrastingBorderColor(bCol, Color(0xFFD6A844), alpha = 0.88f)
                                "brutal" -> contrastingBorderColor(bCol, alpha = 0.96f)
                                else -> contrastingBorderColor(bCol, pCol, alpha = (activeStyleSpec.borderAlpha + 0.35f).coerceIn(0.55f, 0.94f))
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = bCol,
                                border = BorderStroke(1.4.dp, contrastingBorderColor(bCol, alpha = 0.72f))
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Brush.verticalGradient(listOf(pCol, pCol.darken(0.70f))))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "معاينة: ${activeStyleSpec.label} — $activeBgName",
                                            color = if (pCol.luminance() > 0.65f) TextPrimaryLight else Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(activeStyleSpec.cornerRadius),
                                            color = cardBg,
                                            border = BorderStroke(activeStyleSpec.borderWidth, cardBorder),
                                            shadowElevation = activeStyleSpec.elevation
                                        ) {
                                            Text(
                                                text = "بطاقة تجريبية",
                                                color = if (bDark) Color.White else TextPrimaryLight,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(activeStyleSpec.cornerRadius.coerceAtMost(18.dp)),
                                            color = pCol,
                                            shadowElevation = activeStyleSpec.elevation
                                        ) {
                                            Text(
                                                text = "زر رسمي",
                                                color = if (pCol.luminance() > 0.65f) TextPrimaryLight else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text("شكل الإطارات:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("square" to "مربع", "soft" to "ناعم", "rounded" to "مستدير", "round" to "دائري").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = shape == k,
                                    onClick = { StoreRepository.update { st -> st.settings.frameShape = k } },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Text("نوع الخط:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            APP_FONT_OPTIONS.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { option ->
                                        val selected = fontFam == option.key
                                        val previewFamily = remember(option.key) {
                                            buildSingleWeightPreviewFont(option.key, 500)
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 56.dp)
                                                .clickable {
                                                    StoreRepository.update { st -> st.settings.fontFamily = option.key }
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (selected) 1.8.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = option.label,
                                                        fontFamily = previewFamily,
                                                        fontSize = 13.sp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = option.sample,
                                                        fontFamily = previewFamily,
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                                if (selected) {
                                                    Text(
                                                        "✓",
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Text("وزن الخط:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            APP_FONT_WEIGHT_OPTIONS.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { wOpt ->
                                        val selected = fontWt == wOpt.key
                                        val chipFont = remember(fontFam, wOpt.numeric) {
                                            buildSingleWeightPreviewFont(fontFam, wOpt.numeric)
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    StoreRepository.update { st -> st.settings.fontWeight = wOpt.key }
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = wOpt.label,
                                                    fontFamily = chipFont,
                                                    fontSize = 13.sp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "${wOpt.numeric}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        val livePreviewFamily = remember(fontFam, fontWt) {
                            buildFontFamily(fontFam, fontWt)
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "معاينة مباشرة للخط:",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = livePreviewFamily,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "الإداري الشامل — إدارة التحويلات للقات",
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = livePreviewFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "الرصيد الحالي: 125,400.50 | 2026-12-21",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = livePreviewFamily,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsSwitchRow("إظهار الظلال", shadows) { v ->
                            StoreRepository.update { st -> st.settings.shadows = v }
                        }
                        SettingsSwitchRow("الوضع الداكن", darkMode) { v ->
                            StoreRepository.update { st -> st.settings.darkMode = v }
                        }
                        SettingsSwitchRow("تقليل المسافات", compact) { v ->
                            StoreRepository.update { st -> st.settings.compactUi = v }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                StoreRepository.update { st ->
                                    st.settings.themeColor = themeHex
                                    st.settings.backgroundColor = bgHex
                                    st.settings.designStyle = designStyle
                                    st.settings.language = lang
                                    st.settings.frameShape = shape
                                    st.settings.fontFamily = fontFam
                                    st.settings.fontWeight = fontWt
                                    st.settings.darkMode = darkMode
                                    st.settings.compactUi = compact
                                    st.settings.shadows = shadows
                                }
                                StoreRepository.showToast("تم تأكيد وحفظ المظهر والتصميم والخلفية")
                            }, modifier = Modifier.weight(1f)) { Text("حفظ وتطبيق") }
                            OutlinedButton(onClick = {
                                StoreRepository.update { st ->
                                    st.settings.themeColor = "#07549B"
                                    st.settings.backgroundColor = ""
                                    st.settings.designStyle = "material"
                                    st.settings.language = "ar"
                                    st.settings.frameShape = "rounded"
                                    st.settings.fontFamily = "cairo"
                                    st.settings.fontWeight = "normal"
                                    st.settings.darkMode = false
                                    st.settings.compactUi = false
                                    st.settings.shadows = true
                                }
                                StoreRepository.showToast("تمت استعادة المظهر الافتراضي")
                            }, modifier = Modifier.weight(1f)) { Text("الافتراضي") }
                        }
                    }

                    "trash" -> {
                        Text("♻️ سلة المحذوفات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        if (store.trashItems.isEmpty()) {
                            SettingsNote("لا توجد عناصر محذوفة محفوظة في سلة Yaface الحالية.")
                        } else {
                            store.trashItems.forEach { t ->
                                SettingsRowText(t.title, "${t.kind} — ${t.date}")
                            }
                        }
                    }

                    "messages" -> {
                        var wa by remember { mutableStateOf(s.waPhone) }
                        var sendInv by remember { mutableStateOf(s.sendInvoiceWhatsApp) }
                        var sendPay by remember { mutableStateOf(s.sendPaymentWhatsApp) }
                        Text("💬 إعدادات الرسائل والواتساب", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = wa, onValueChange = { wa = it.toEnglishDigits() }, label = { Text("رقم واتساب الإرسال مع رمز الدولة") }, placeholder = { Text("967xxxxxxxxx") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        SettingsSwitchRow("إتاحة إرسال الفواتير عبر واتساب", sendInv) { sendInv = it }
                        SettingsSwitchRow("إتاحة إشعارات السداد عبر واتساب", sendPay) { sendPay = it }
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.waPhone = wa.trim()
                                st.settings.sendInvoiceWhatsApp = sendInv
                                st.settings.sendPaymentWhatsApp = sendPay
                            }
                            StoreRepository.showToast("تم حفظ إعدادات الرسائل")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ الإعدادات") }
                    }

                    "printing" -> {
                        var paper by remember { mutableStateOf(s.printPaper) }
                        var orient by remember { mutableStateOf(s.printOrientation) }
                        var pHeader by remember { mutableStateOf(s.printStoreHeader) }
                        var pDate by remember { mutableStateOf(s.printDate) }
                        var pTime by remember { mutableStateOf(s.printTime) }
                        var pNote by remember { mutableStateOf(s.printAccountNote) }
                        Text("🖨️ إعدادات الطباعة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        YafaceDropdown("حجم الورق", listOf("A4", "A5", "80mm", "58mm"), paper, { it }, { paper = it })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("portrait" to "عمودي", "landscape" to "أفقي").forEach { (k, lbl) ->
                                FilterChip(selected = orient == k, onClick = { orient = k }, label = { Text(lbl) })
                            }
                        }
                        SettingsSwitchRow("طباعة اسم المنشأة في الترويسة", pHeader) { pHeader = it }
                        SettingsSwitchRow("طباعة التاريخ", pDate) { pDate = it }
                        SettingsSwitchRow("طباعة الوقت", pTime) { pTime = it }
                        SettingsSwitchRow("طباعة ملاحظة الحساب", pNote) { pNote = it }
                        Button(
                            onClick = { showDocDesigner = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("open_doc_designer_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D47A1)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("📐 إعداد المستندات (تصميم المستندات والمعاينة)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        SettingsNote("تحكم كامل في القوالب، الترويسة والشعار، الخطوط والألوان، التواقيع والختم، التذييل، الإطار والعلامة المائية.")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.printPaper = paper
                                st.settings.printOrientation = orient
                                st.settings.printStoreHeader = pHeader
                                st.settings.printDate = pDate
                                st.settings.printTime = pTime
                                st.settings.printAccountNote = pNote
                                st.settings.docDesign.showPrintDate = pDate
                                st.settings.docDesign.showPrintTime = pTime
                            }
                            StoreRepository.showToast("تم حفظ إعدادات الطباعة")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ وتطبيق إعدادات الطباعة") }
                    }

                    "privateAccounts" -> {
                        Text("👥 إعدادات الحسابات الخصوصية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("تفعيل الحسابات الخصوصية", s.privateAccountsEnabled) { v ->
                            StoreRepository.update { it.settings.privateAccountsEnabled = v }
                        }
                        SettingsSwitchRow("إتاحة طباعة كشوف الحسابات الخصوصية", s.privateAccountsPrint) { v ->
                            StoreRepository.update { it.settings.privateAccountsPrint = v }
                        }
                        SettingsSwitchRow("إتاحة إرسال كشوف الحسابات عبر واتساب", s.privateAccountsWhatsApp) { v ->
                            StoreRepository.update { it.settings.privateAccountsWhatsApp = v }
                        }
                        SettingsNote("تتحكم هذه الخيارات في ظهور الصفحة ووسائل الإرسال والطباعة فقط.")
                    }

                    "accountFolders" -> {
                        val enabled = s.accountFoldersEnabled
                        Text("📁 فلترة الحسابات في مجلدات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(60.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (enabled) GreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (enabled) GreenSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("📁", fontSize = 30.sp)
                                    }
                                }
                                Text(
                                    text = if (enabled) "ميزة المجلدات مفعّلة" else "ميزة المجلدات غير مفعّلة",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = if (enabled) GreenSuccess else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (enabled) {
                                        "تبدأ صفحات الحسابات الآن بصفحة المجلدات مع إمكانية إنشاء مجلدات وتوزيع الحسابات بينها."
                                    } else {
                                        "تبدأ صفحات الحسابات مباشرة بقائمة جميع الحسابات دون المرور بصفحة المجلدات. قم بتفعيل الميزة للعودة إلى عرض المجلدات."
                                    },
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                                Button(
                                    onClick = {
                                        val next = !enabled
                                        StoreRepository.update { it.settings.accountFoldersEnabled = next }
                                        StoreRepository.showToast(
                                            if (next) "تم تفعيل فلترة الحسابات في مجلدات"
                                            else "تم إلغاء فلترة الحسابات في مجلدات"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (enabled) RedDanger else MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("toggle_account_folders_button")
                                ) {
                                    Text(
                                        text = if (enabled) "إلغاء التفعيل" else "تفعيل فلترة الحسابات في مجلدات",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        SettingsSwitchRow("تفعيل فلترة الحسابات في مجلدات", enabled) { v ->
                            StoreRepository.update { it.settings.accountFoldersEnabled = v }
                            StoreRepository.showToast(
                                if (v) "تم تفعيل فلترة الحسابات في مجلدات"
                                else "تم إلغاء فلترة الحسابات في مجلدات"
                            )
                        }
                        SettingsNote("عند التفعيل تظهر صفحة المجلدات أولاً داخل الحسابات، وعند الإلغاء تُعرض جميع الحسابات مباشرة دون فقدان أي بيانات أو مجلدات محفوظة.")
                    }

                    "appLock" -> {
                        var lockOn by remember { mutableStateOf(s.appLockEnabled) }
                        var bioOn by remember { mutableStateOf(s.fingerprintEnabled) }
                        var pin by remember { mutableStateOf("") }
                        var pinConfirm by remember { mutableStateOf("") }
                        Text("🔒 قفل التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("تفعيل قفل التطبيق", lockOn) { lockOn = it }
                        SettingsSwitchRow("السماح بفتح القفل بالبصمة", bioOn) { bioOn = it }
                        OutlinedTextField(value = pin, onValueChange = { pin = it.toEnglishDigits() }, label = { Text("رمز القفل (4 أرقام أو أكثر)") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pinConfirm, onValueChange = { pinConfirm = it.toEnglishDigits() }, label = { Text("تأكيد الرمز") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            if (lockOn && (pin.length < 4 || pin != pinConfirm)) {
                                StoreRepository.showToast("تحقق من الرمز وتأكيده (4 أرقام على الأقل)")
                                return@Button
                            }
                            StoreRepository.update { st ->
                                st.settings.appLockEnabled = lockOn
                                st.settings.fingerprintEnabled = bioOn
                                if (pin.isNotBlank()) st.settings.appPin = pin
                            }
                            StoreRepository.showToast("تم حفظ إعدادات القفل")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ رمز القفل") }
                    }

                    "permissions" -> {
                        Text("🛡️ أذونات التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("السماح بالكاميرا (لإرفاق صور الفواتير)", s.cameraPermission) { v ->
                            StoreRepository.update { it.settings.cameraPermission = v }
                        }
                        SettingsSwitchRow("السماح بالإشعارات", s.notificationsPermission) { v ->
                            StoreRepository.update { it.settings.notificationsPermission = v }
                        }
                        SettingsSwitchRow("السماح بالملفات (للنسخ الاحتياطي)", s.storagePermission) { v ->
                            StoreRepository.update { it.settings.storagePermission = v }
                        }
                        SettingsNote("تُحفظ تفضيلات الأذونات داخل هذا الجهاز. قد يطلب نظام الهاتف الإذن الفعلي عند الاستخدام.")
                    }

                    "ai" -> {
                        Text("🔔 الذكاء الاصطناعي والتنبيهات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsSwitchRow("تفعيل ميزات الذكاء الاصطناعي", s.aiEnabled) { v ->
                            StoreRepository.update { it.settings.aiEnabled = v }
                        }
                        SettingsSwitchRow("تنبيهات انخفاض المخزون", s.lowStockAlerts) { v ->
                            StoreRepository.update { it.settings.lowStockAlerts = v }
                        }
                        SettingsSwitchRow("تنبيهات تواريخ الانتهاء", s.expiryAlerts) { v ->
                            StoreRepository.update { it.settings.expiryAlerts = v }
                        }
                        SettingsSwitchRow("تنبيهات الأرباح والمصروفات", s.profitAlerts) { v ->
                            StoreRepository.update { it.settings.profitAlerts = v }
                        }
                        SettingsNote("تفعيل خدمة الذكاء الاصطناعي يحتاج ربط API صالحاً.")
                    }

                    "askAi" -> {
                        var question by remember { mutableStateOf("") }
                        var reply by remember { mutableStateOf("لم يتم ربط مزود ذكاء اصطناعي بهذه النسخة بعد.") }
                        Text("💡 اسأل الذكاء الاصطناعي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(
                            value = question, onValueChange = { question = it.toEnglishDigits() },
                            label = { Text("اكتب سؤالك عن المبيعات أو المخزون أو الأرباح") },
                            minLines = 3, modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            if (question.isBlank()) {
                                StoreRepository.showToast("اكتب سؤالك أولاً")
                            } else {
                                reply = "ميزة الذكاء الاصطناعي غير مرتبطة بخادم حالياً في هذه النسخة المحلية."
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("إرسال السؤال") }
                        SettingsNote(reply)
                    }

                    "gdriveBackup" -> Unit

                    "backup" -> {
                        Text("🗃️ النسخ الاحتياطي والاستعادة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Text("احفظ نسخة من بيانات المتجر أو استعد نسخة سابقة.", fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { exportLauncher.launch("yaface_backup_${todayIso()}.json") }, modifier = Modifier.weight(1f)) {
                                Text("⬇️ تنزيل نسخة")
                            }
                            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                                Text("♻️ استعادة نسخة")
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text("⚠️ حذف جميع البيانات", fontWeight = FontWeight.Bold, color = RedDanger)
                        SettingsNote("تحذير: سيؤدي هذا الإجراء إلى حذف بيانات المتجر المحلية، ولا يمكن التراجع عنه.")
                        Button(
                            onClick = { confirmWipe = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🗑️ حذف جميع البيانات نهائياً") }
                    }

                    "tutorial" -> {
                        var url by remember { mutableStateOf(s.youtubeUrl) }
                        Text("▶️ شرح التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = url, onValueChange = { url = it.toEnglishDigits() }, label = { Text("رابط شرح التطبيق على YouTube") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                StoreRepository.update { it.settings.youtubeUrl = url.trim() }
                                StoreRepository.showToast("تم حفظ الرابط")
                            }, modifier = Modifier.weight(1f)) { Text("حفظ الرابط") }
                            OutlinedButton(onClick = {
                                if (url.isNotBlank()) AndroidActions.openUrl(context, url.trim())
                                else StoreRepository.showToast("أدخل رابطاً أولاً")
                            }, modifier = Modifier.weight(1f)) { Text("فتح الشرح") }
                        }
                    }

                    "terms" -> {
                        var text by remember { mutableStateOf(s.termsText) }
                        Text("📄 شروط الخدمة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = text, onValueChange = { text = it.toEnglishDigits() }, minLines = 6, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { it.settings.termsText = text }
                            StoreRepository.showToast("تم حفظ النص")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ النص") }
                    }

                    "privacy" -> {
                        var text by remember { mutableStateOf(s.privacyText) }
                        Text("🔐 سياسة الخصوصية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = text, onValueChange = { text = it.toEnglishDigits() }, minLines = 6, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { it.settings.privacyText = text }
                            StoreRepository.showToast("تم حفظ النص")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ النص") }
                    }

                    "contact" -> {
                        var phone by remember { mutableStateOf(s.contactPhone) }
                        var email by remember { mutableStateOf(s.contactEmail) }
                        Text("📞 تواصل معنا", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم التواصل") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it.toEnglishDigits() }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            StoreRepository.update { st ->
                                st.settings.contactPhone = phone.trim()
                                st.settings.contactEmail = email.trim()
                            }
                            StoreRepository.showToast("تم حفظ بيانات التواصل")
                        }, modifier = Modifier.fillMaxWidth()) { Text("حفظ بيانات التواصل") }
                    }

                    "support" -> {
                        var phone by remember { mutableStateOf(s.supportPhone) }
                        Text("🟢 واتساب الدعم", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        OutlinedTextField(value = phone, onValueChange = { phone = it.toEnglishDigits() }, label = { Text("رقم واتساب الدعم مع رمز الدولة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                StoreRepository.update { it.settings.supportPhone = phone.trim() }
                                StoreRepository.showToast("تم حفظ الرقم")
                            }, modifier = Modifier.weight(1f)) { Text("حفظ الرقم") }
                            OutlinedButton(onClick = {
                                AndroidActions.openWhatsApp(context, phone, "مرحباً، أحتاج دعماً لتطبيق الإداري الشامل برو")
                            }, modifier = Modifier.weight(1f)) { Text("فتح واتساب الدعم") }
                        }
                    }

                    "share" -> {
                        Text("↗️ مشاركة التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        Text("شارك بيانات التطبيق أو ملخصه مع الآخرين.", fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                AndroidActions.shareText(context, "الإداري الشامل برو", "الإداري الشامل برو — إدارة التحويلات للقات شمال وجنوب")
                            }, modifier = Modifier.weight(1f)) { Text("مشاركة التطبيق") }
                            OutlinedButton(onClick = {
                                AndroidActions.copyText(context, "app", "الإداري الشامل برو — ${s.store}")
                            }, modifier = Modifier.weight(1f)) { Text("نسخ الوصف") }
                        }
                    }

                    "about" -> {
                        Text("ℹ️ عن التطبيق", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                        SettingsRowText("الاسم", "الإداري الشامل برو")
                        SettingsRowText("الوصف", "إدارة التحويلات للقات شمال وجنوب")
                        SettingsRowText("نوع التطبيق", "تطبيق أندرويد أصلي (Jetpack Compose)")
                        SettingsNote("تُحفظ جميع البيانات محلياً على الجهاز.")
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("تأكيد حذف جميع البيانات") },
            text = { Text("لا يمكن التراجع عن هذه العملية. هل أنت متأكد من حذف جميع البيانات وإعادة التهيئة؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                    onClick = {
                        StoreRepository.resetAll()
                        confirmWipe = false
                        StoreRepository.showToast("تم حذف جميع البيانات وإعادة التهيئة")
                        onClose()
                    }
                ) { Text("نعم، احذف") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsNote(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
    }
}

@Composable
private fun SettingsRowText(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
