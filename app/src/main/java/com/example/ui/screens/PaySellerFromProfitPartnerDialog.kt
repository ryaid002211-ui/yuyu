package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import kotlin.math.abs

private val SalesPartnerBlue = Color(0xFF0B3B73)
private val SalesPartnerAmber = Color(0xFFF59E0B)
private val SalesPartnerGreen = Color(0xFF2E7D32)
private val SalesPartnerRed = Color(0xFFC0392B)

/**
 * Dialog opened from "حوالات المبيعات" to pay from an account inside
 * "حسابات الأرباح والسحوبات للمورد والبياع" (`profitPartners`).
 *
 * Flow:
 * 1. Select folder (`profitPartnerFolders`).
 * 2. Select account within the chosen folder (`profitPartners`).
 * 3. Enter amount, note, and date.
 * 4. Save -> records عليكم (−) on the partner account and لكم (+) in seller's `sales` ledger.
 */
@Composable
fun PaySellerFromProfitPartnerDialog(
    customer: Account? = null,
    store: YafaceStore,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val baseCur = StoreRepository.accountKindCurrency(store, "profitPartner")
    val sellerBaseCur = StoreRepository.accountKindCurrency(store, "customer")
    val orderedFolders = remember(store.profitPartnerFolders) {
        val nonMain = store.profitPartnerFolders.filterNot { isMainFolderName(it.name) }
        val main = store.profitPartnerFolders.filter { isMainFolderName(it.name) }
        nonMain + main
    }

    var selectedSellerId by remember(customer?.id, store.customers) {
        mutableStateOf(customer?.id)
    }
    var sellerMenuOpen by remember { mutableStateOf(false) }

    var selectedFolderId by remember(store.profitPartnerFolders) { mutableStateOf<String?>(null) }
    var folderMenuOpen by remember { mutableStateOf(false) }

    var selectedPartnerId by remember(selectedFolderId, store.profitPartners) { mutableStateOf<Long?>(null) }
    var partnerMenuOpen by remember { mutableStateOf(false) }

    var amountStr by remember { mutableStateOf("") }
    var noteStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(todayIso()) }
    var showCalculator by remember { mutableStateOf(false) }

    val effectiveCustomer = customer ?: store.customers.find { it.id == selectedSellerId }
    val selectedFolder = orderedFolders.find { it.id == selectedFolderId }
    val folderAccounts = remember(store.profitPartners, selectedFolderId) {
        if (selectedFolderId == null) emptyList()
        else store.profitPartners.filter { it.folderId == selectedFolderId }
    }
    val selectedPartner = folderAccounts.find { it.id == selectedPartnerId }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 500.dp)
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
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SalesPartnerBlue)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "تسديد من حسابات الأرباح والسحوبات للمورد والبياع",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = effectiveCustomer?.let { "حوالات المبيعات — ${it.name}" } ?: "حوالات المبيعات",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Accounting effect hint
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "• يسجّل على الحساب المختار (عليكم −) في حسابات الأرباح والسحوبات للمورد والبياع",
                                fontSize = 11.5.sp,
                                color = SalesPartnerRed,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = "• يسجّل لكم (+) في حوالات المبيعات",
                                fontSize = 11.5.sp,
                                color = SalesPartnerGreen,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // 0. Seller selector when opened from HomeScreen
                    if (customer == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "تحديد البياع (حوالات المبيعات) *",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { sellerMenuOpen = true }
                                        .testTag("sales_partner_seller_picker"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (effectiveCustomer != null) SalesPartnerBlue else Color(0xFF64748B)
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
                                            text = effectiveCustomer?.name ?: "اختر البياع",
                                            fontSize = 14.5.sp,
                                            fontWeight = if (effectiveCustomer != null) FontWeight.Bold else FontWeight.Medium,
                                            color = if (effectiveCustomer != null) Color(0xFF0F172A) else Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "فتح قائمة البياعين",
                                            tint = Color(0xFF475569)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = sellerMenuOpen,
                                    onDismissRequest = { sellerMenuOpen = false }
                                ) {
                                    if (store.customers.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("لا توجد حسابات بياعين") },
                                            onClick = { sellerMenuOpen = false }
                                        )
                                    } else {
                                        store.customers.forEach { seller ->
                                            val salesBal = StoreRepository.sellerControlBalance(seller, "sales")
                                            val balLabel = when {
                                                salesBal > 0.0 -> "لكم: ${StoreRepository.fmtAmount(salesBal, sellerBaseCur)}"
                                                salesBal < 0.0 -> "عليكم: ${StoreRepository.fmtAmount(abs(salesBal), sellerBaseCur)}"
                                                else -> "متزن"
                                            }
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(seller.name, fontWeight = FontWeight.SemiBold)
                                                        Text(
                                                            text = balLabel,
                                                            fontSize = 11.sp,
                                                            color = Color(0xFF64748B)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedSellerId = seller.id
                                                    sellerMenuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Folder selector (تحديد المجلد)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "تحديد المجلد *",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { folderMenuOpen = true }
                                    .testTag("sales_partner_folder_picker"),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (selectedFolder != null) SalesPartnerBlue else Color(0xFF64748B)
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
                                        fontSize = 14.5.sp,
                                        fontWeight = if (selectedFolder != null) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedFolder != null) Color(0xFF0F172A) else Color(0xFF64748B),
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
                    }

                    // 2. Account selector (تحديد الحساب المطلوب)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "تحديد الحساب المطلوب *",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val enabled = selectedFolderId != null
                            val placeholderText = when {
                                selectedFolderId == null -> "حدد المجلد أولاً"
                                folderAccounts.isEmpty() -> "لا توجد حسابات في هذا المجلد"
                                else -> "اختر الحساب"
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = enabled) { partnerMenuOpen = true }
                                    .testTag("sales_partner_account_picker"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (enabled) Color.White else Color(0xFFF1F5F9),
                                border = BorderStroke(
                                    1.2.dp,
                                    when {
                                        !enabled -> Color(0xFFCBD5E1)
                                        selectedPartner != null -> SalesPartnerBlue
                                        else -> Color(0xFF64748B)
                                    }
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
                                        text = selectedPartner?.name ?: placeholderText,
                                        fontSize = 14.5.sp,
                                        fontWeight = if (selectedPartner != null) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            selectedPartner != null -> Color(0xFF0F172A)
                                            !enabled -> Color(0xFF94A3B8)
                                            else -> Color(0xFF64748B)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "فتح قائمة الحسابات",
                                        tint = if (enabled) Color(0xFF475569) else Color(0xFF94A3B8)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = partnerMenuOpen,
                                onDismissRequest = { partnerMenuOpen = false }
                            ) {
                                if (folderAccounts.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("لا توجد حسابات في هذا المجلد") },
                                        onClick = { partnerMenuOpen = false }
                                    )
                                } else {
                                    folderAccounts.forEach { acc ->
                                        val balLabel = when {
                                            acc.balance > 0.0 -> "لكم: ${StoreRepository.fmtAmount(acc.balance, baseCur)}"
                                            acc.balance < 0.0 -> "عليكم: ${StoreRepository.fmtAmount(abs(acc.balance), baseCur)}"
                                            else -> "متزن"
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(acc.name, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        text = balLabel,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                selectedPartnerId = acc.id
                                                partnerMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selected account balance banner
                    if (selectedPartner != null) {
                        val balText = when {
                            selectedPartner.balance > 0.0 -> "الرصيد الحالي لكم: ${StoreRepository.fmtAmount(selectedPartner.balance, baseCur)}"
                            selectedPartner.balance < 0.0 -> "الرصيد الحالي عليكم: ${StoreRepository.fmtAmount(abs(selectedPartner.balance), baseCur)}"
                            else -> "الرصيد الحالي: ${StoreRepository.fmtAmount(0.0, baseCur)}"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SalesPartnerAmber)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = balText,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3. Amount + Calculator button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it.toEnglishDigits() },
                            label = { Text("المبلغ *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sales_partner_amount_input")
                        )
                        IconButton(
                            onClick = { showCalculator = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sales_partner_calc_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = "آلة حاسبة",
                                tint = SalesPartnerBlue,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // 4. Note
                    OutlinedTextField(
                        value = noteStr,
                        onValueChange = { noteStr = it.toEnglishDigits() },
                        label = { Text("البيان") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sales_partner_note_input")
                    )

                    // 5. Date
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = dateStr,
                        onDateSelected = { dateStr = it },
                        useCreamStyle = false,
                        testTag = "sales_partner_date"
                    )

                    Spacer(Modifier.height(4.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val targetCustomer = effectiveCustomer
                                if (targetCustomer == null) {
                                    StoreRepository.showToast("حدد البياع أولاً")
                                    return@Button
                                }
                                if (selectedFolderId == null) {
                                    StoreRepository.showToast("حدد المجلد أولاً")
                                    return@Button
                                }
                                val targetId = selectedPartnerId
                                if (targetId == null) {
                                    StoreRepository.showToast("حدد الحساب المطلوب أولاً")
                                    return@Button
                                }
                                val amt = amountStr.toDoubleOrNull() ?: 0.0
                                val err = StoreRepository.paySellerFromProfitPartnerAccount(
                                    customerId = targetCustomer.id,
                                    partnerAccountId = targetId,
                                    amount = amt,
                                    note = noteStr,
                                    date = dateStr
                                )
                                if (err != null) {
                                    StoreRepository.showToast(err)
                                } else {
                                    onSaved()
                                    onDismiss()
                                    StoreRepository.showToast("تم التسديد: عليكم على حساب الأرباح ولكم في حوالات المبيعات")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SalesPartnerBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("sales_partner_save_btn")
                        ) {
                            Text(
                                text = "حفظ",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, SalesPartnerBlue),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("sales_partner_cancel_btn")
                        ) {
                            Text(
                                text = "إلغاء",
                                color = SalesPartnerBlue,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                        }
                    }
                }
            }
        }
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
