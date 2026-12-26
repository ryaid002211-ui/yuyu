package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.data.StoreRepository
import com.example.data.YafaceStore
import com.example.data.toEnglishDigits
import com.example.ui.YafaceDropdown
import com.example.ui.theme.themeHeaderBrush

private val RENT_TYPE_OPTIONS = listOf("ship", "rada")

@Composable
fun RentDistributeScreen(
    store: YafaceStore,
    rentOwnerId: Long? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isGeneralMode = rentOwnerId == null
    var selectedGroup by remember(store.dayGroups) {
        mutableStateOf(store.dayGroups.firstOrNull())
    }
    var rentType by remember { mutableStateOf("ship") }
    var totalStr by remember { mutableStateOf("") }
    var selectedRentOwner by remember(store.rentOwners, rentOwnerId) {
        mutableStateOf(
            if (rentOwnerId != null) {
                store.rentOwners.find { it.id == rentOwnerId }
            } else {
                null
            }
        )
    }

    val candidates = remember(store, selectedGroup?.id) {
        selectedGroup?.let { StoreRepository.rentCustomersFor(store, it) } ?: emptyList()
    }

    var selectedIds by remember(selectedGroup?.id) {
        mutableStateOf(candidates.map { it.customer.id }.toSet())
    }

    val totalValue = totalStr.toDoubleOrNull() ?: 0.0
    val previewRows = remember(store, selectedGroup?.id, totalValue, selectedIds) {
        val g = selectedGroup ?: return@remember emptyList()
        StoreRepository.calcRentAllocations(store, g, totalValue, selectedIds)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Full-screen Top Header matching app theme
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeHeaderBrush())
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .testTag("rent_page_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تقسيم خرج الاجارات",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isGeneralMode) {
                        "معاملة خرج للحسابات"
                    } else {
                        "حساب: ${selectedRentOwner?.name ?: "—"}"
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Scrollable full-page content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Transaction Inputs
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "بيانات المعاملة",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        YafaceDropdown(
                            label = "المجموعة (الأسابيع) *",
                            items = store.dayGroups,
                            selected = selectedGroup,
                            itemLabel = { "${it.name} — ${StoreRepository.dayGroupRangeLabel(it)}" },
                            onSelect = { selectedGroup = it },
                            placeholder = "اختر المجموعة",
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("rent_group_dropdown")
                        )
                        YafaceDropdown(
                            label = "نوع الخرج *",
                            items = RENT_TYPE_OPTIONS,
                            selected = rentType,
                            itemLabel = { if (it == "rada") "خرج رداع" else "خرج القهوه جديد" },
                            onSelect = { rentType = it },
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("rent_type_dropdown")
                        )
                    }

                    val existingTotalForGroup = remember(store, selectedGroup?.id, rentType) {
                        val g = selectedGroup ?: return@remember 0.0
                        store.customers.sumOf { cu ->
                            val tr = cu.transfers[g.id] ?: return@sumOf 0.0
                            if (rentType == "rada") tr.rentRada else tr.rentShip
                        }
                    }

                    if (existingTotalForGroup > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "إجمالي التقسيم السابق لهذه المجموعة:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = StoreRepository.purchaseMoney(store, existingTotalForGroup),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (isGeneralMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = totalStr,
                                onValueChange = { totalStr = it.toEnglishDigits() },
                                label = {
                                    Text(
                                        text = "المبلغ الكلي للخرج *",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.05f)
                                    .testTag("rent_total_input")
                            )
                            YafaceDropdown(
                                label = "اختار الحساب *",
                                items = store.rentOwners,
                                selected = selectedRentOwner,
                                itemLabel = { it.name },
                                onSelect = { selectedRentOwner = it },
                                placeholder = "اختر الحساب",
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("rent_account_dropdown")
                            )
                        }
                        if (store.rentOwners.isEmpty()) {
                            Text(
                                text = "لا توجد حسابات إيجارات حالياً. أضف حساباً من قسم «حسابات الاجارات جديد» أولاً.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = totalStr,
                            onValueChange = { totalStr = it.toEnglishDigits() },
                            label = { Text("المبلغ الكلي للخرج *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rent_total_input")
                        )
                    }
                }
            }

            // Card 2: Included Customer Accounts with Folder Filter
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val folders = store.customerFolders
                    val activeFolderIds = remember(store.customers) { store.customers.map { it.folderId }.toSet() }
                    val orderedFolders = remember(folders, activeFolderIds) {
                        val list = folders.filter { it.id in activeFolderIds || com.example.data.isMainFolderName(it.name) }
                        list.filterNot { com.example.data.isMainFolderName(it.name) } + list.filter { com.example.data.isMainFolderName(it.name) }
                    }
                    var selectedFolderId by remember(selectedGroup?.id) { mutableStateOf("") }

                    Text(
                        text = "الحسابات المشمولة",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (orderedFolders.isNotEmpty()) {
                        FolderSelectorField(
                            folders = orderedFolders,
                            selectedFolderId = selectedFolderId,
                            onFolderSelected = { selectedFolderId = it },
                            testTag = "rent_folder_filter_picker"
                        )
                    }

                    val filteredCandidates = remember(candidates, selectedFolderId) {
                        if (selectedFolderId.isBlank()) candidates
                        else candidates.filter { it.customer.folderId == selectedFolderId }
                    }

                    when {
                        selectedGroup == null -> {
                            Text(
                                text = "لا توجد أسابيع. أضف أسبوعاً من قسم الأسابيع أولاً.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        candidates.isEmpty() -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "لا توجد حسابات عملاء منسوخة لهذه المجموعة",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        filteredCandidates.isEmpty() -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "لا توجد حسابات في هذا المجلد ضمن هذه المجموعة",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        else -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    filteredCandidates.forEachIndexed { index, cand ->
                                        val checked = cand.customer.id in selectedIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    selectedIds = if (checked) {
                                                        selectedIds - cand.customer.id
                                                    } else {
                                                        selectedIds + cand.customer.id
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("rent_customer_row_${cand.customer.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { isChecked ->
                                                    selectedIds = if (isChecked) {
                                                        selectedIds + cand.customer.id
                                                    } else {
                                                        selectedIds - cand.customer.id
                                                    }
                                                }
                                            )
                                            Text(
                                                text = cand.customer.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "(${StoreRepository.fmt(cand.qty)} حبة)",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (index < filteredCandidates.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Distribution Live Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "التوزيع",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (previewRows.isEmpty()) {
                        Text(
                            text = when {
                                totalValue <= 0.0 -> "أدخل المبلغ الكلي لعرض جدول التوزيع المتناسب."
                                else -> "حدد حساباً واحداً على الأقل بكمية حبات أكبر من صفر."
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val sumQty = previewRows.sumOf { it.qty }
                        val sumAmount = previewRows.sumOf { it.amount }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rent_preview_table"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الحساب",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    Text(
                                        text = "عدد الحبة",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    Text(
                                        text = "المبلغ",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.End,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                previewRows.forEach { row ->
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = row.name,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1.4f)
                                        )
                                        Text(
                                            text = StoreRepository.fmt(row.qty),
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                        Text(
                                            text = StoreRepository.purchaseMoney(store, row.amount),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الجملة",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    Text(
                                        text = StoreRepository.fmt(sumQty),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    Text(
                                        text = StoreRepository.purchaseMoney(store, sumAmount),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.End,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Sticky Bottom Action Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("rent_cancel_button")
                ) {
                    Text("إلغاء", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Button(
                    onClick = {
                        val targetOwnerId = rentOwnerId ?: selectedRentOwner?.id
                        if (targetOwnerId == null) {
                            StoreRepository.showToast("اختر حساب الإيجار أولاً")
                            return@Button
                        }
                        val g = selectedGroup ?: run {
                            StoreRepository.showToast("اختر المجموعة")
                            return@Button
                        }
                        val err = StoreRepository.saveRentDistribution(
                            rentOwnerId = targetOwnerId,
                            groupId = g.id,
                            rentType = rentType,
                            total = totalValue,
                            selectedCustomerIds = selectedIds
                        )
                        if (err != null) {
                            StoreRepository.showToast(err)
                        } else {
                            totalStr = ""
                            StoreRepository.showToast("تمت إضافة التقسيم وإضافته على التقسيم السابق بنجاح")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp)
                        .testTag("rent_save_button")
                ) {
                    Text("حفظ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
