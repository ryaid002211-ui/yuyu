package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.formatDmySlash
import com.example.ui.theme.CashboxGreenText
import com.example.ui.theme.CashboxRedText
import com.example.ui.theme.RedDanger
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

internal fun fmtSar3(v: Double): String {
    if (v == 0.0) return "0"
    val df = DecimalFormat("#,##0.###", DecimalFormatSymbols(Locale.US))
    return df.format(v)
}

internal fun fmtRate3(v: Double): String {
    if (v == 0.0) return ""
    val df = DecimalFormat("0.###", DecimalFormatSymbols(Locale.US))
    return df.format(v)
}

@Stable
internal class SellerSaudiDraft(
    oldRateStr: String = "",
    suppliedSarStr: String = "",
    sellerBuyRateStr: String = "",
    suppliedBoxId: Long = 0L,
    exchangeBuyRateStr: String = "",
    exchangeBoxId: Long = 0L
) {
    var oldRateStr by mutableStateOf(oldRateStr)
    var suppliedSarStr by mutableStateOf(suppliedSarStr)
    var sellerBuyRateStr by mutableStateOf(sellerBuyRateStr)
    var suppliedBoxId by mutableLongStateOf(suppliedBoxId)
    var exchangeBuyRateStr by mutableStateOf(exchangeBuyRateStr)
    var exchangeBoxId by mutableLongStateOf(exchangeBoxId)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CashboxPickerField(
    label: String,
    cashboxes: List<Cashbox>,
    selectedBoxId: Long,
    onSelect: (Long) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = cashboxes.find { it.id == selectedBoxId }?.name.orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("حدد اسم الصرافة") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (cashboxes.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("لا توجد صرافات مضافة") },
                    onClick = { expanded = false }
                )
            } else {
                DropdownMenuItem(
                    text = { Text("بدون تحديد") },
                    onClick = {
                        onSelect(0L)
                        expanded = false
                    }
                )
                cashboxes.forEach { box ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = box.name,
                                fontWeight = if (box.id == selectedBoxId) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        onClick = {
                            onSelect(box.id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SellerSaudiWindowCard(
    windowNumber: Int,
    seller: Account,
    week: DayGroup,
    oldTotal: Double,
    draft: SellerSaudiDraft,
    cashboxes: List<Cashbox>,
    hasSavedInvoice: Boolean
) {
    val oldRate = draft.oldRateStr.toDoubleOrNull() ?: 0.0
    val suppliedSar = draft.suppliedSarStr.toDoubleOrNull() ?: 0.0
    val sellerBuyRate = draft.sellerBuyRateStr.toDoubleOrNull() ?: 0.0
    val exchangeBuyRate = draft.exchangeBuyRateStr.toDoubleOrNull() ?: 0.0
    val calc = remember(oldTotal, oldRate, suppliedSar, sellerBuyRate, exchangeBuyRate) {
        StoreRepository.calcSellerSaudiSplit(
            oldTotal = oldTotal,
            oldRate = oldRate,
            suppliedSar = suppliedSar,
            sellerBuyRate = sellerBuyRate,
            exchangeBuyRate = exchangeBuyRate
        )
    }

    val primary = MaterialTheme.colorScheme.primary
    val weekRangeText = "${formatDmySlash(week.start)} - ${formatDmySlash(week.end)}"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("seller_saudi_window_${seller.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header: نافذة البياع N | اسم البياع | تاريخ الأسبوع
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primary.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نافذة البياع $windowNumber — ${seller.name}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasSavedInvoice) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CashboxGreenText.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "محفوظة",
                                color = CashboxGreenText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "تاريخ الأسبوع: ${week.name} ($weekRangeText)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // إجمالي فواتير البياع للأسبوع يمني قديم
                ReadOnlyHighlightRow(
                    label = "إجمالي فواتير البياع للأسبوع يمني قديم",
                    value = fmtSar3(oldTotal),
                    valueColor = MaterialTheme.colorScheme.onSurface
                )

                // سعر تقسيم القديم إلى سعودي
                OutlinedTextField(
                    value = draft.oldRateStr,
                    onValueChange = { draft.oldRateStr = it.toEnglishDigits() },
                    label = { Text("سعر تقسيم القديم إلى سعودي *") },
                    placeholder = { Text("مثال: 140") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_saudi_old_rate_${seller.id}")
                )

                // إجمالي السعودي على البياع
                ReadOnlyHighlightRow(
                    label = "إجمالي السعودي على البياع",
                    value = "${fmtSar3(calc.totalSar)} س",
                    valueColor = primary
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // مبلغ سعودي مورد من البياع + سعر الشراء منه جديد
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft.suppliedSarStr,
                        onValueChange = { draft.suppliedSarStr = it.toEnglishDigits() },
                        label = { Text("مبلغ سعودي مورد من البياع") },
                        placeholder = { Text("1000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("seller_saudi_supplied_${seller.id}")
                    )
                    OutlinedTextField(
                        value = draft.sellerBuyRateStr,
                        onValueChange = { draft.sellerBuyRateStr = it.toEnglishDigits() },
                        label = { Text("سعر الشراء من البياع جديد") },
                        placeholder = { Text("410") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("seller_saudi_seller_rate_${seller.id}")
                    )
                }

                CashboxPickerField(
                    label = "اسم الصرافة (سعودي البياع)",
                    cashboxes = cashboxes,
                    selectedBoxId = draft.suppliedBoxId,
                    onSelect = { draft.suppliedBoxId = it },
                    testTag = "seller_saudi_supplied_box_${seller.id}"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // المبلغ الباقي سعودي على البياع
                val rawRem = calc.totalSar - calc.suppliedSar
                ReadOnlyHighlightRow(
                    label = "المبلغ الباقي سعودي على البياع",
                    value = "${fmtSar3(rawRem)} س",
                    valueColor = if (rawRem > 0.0) CashboxRedText else CashboxGreenText
                )

                // أدخل سعر الشراء سعودي جديد من الصرافة
                OutlinedTextField(
                    value = draft.exchangeBuyRateStr,
                    onValueChange = { draft.exchangeBuyRateStr = it.toEnglishDigits() },
                    label = { Text("أدخل سعر الشراء سعودي جديد من الصرافة") },
                    placeholder = { Text("420") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_saudi_exchange_rate_${seller.id}")
                )

                CashboxPickerField(
                    label = "اسم الصرافة (للمبلغ الباقي)",
                    cashboxes = cashboxes,
                    selectedBoxId = draft.exchangeBoxId,
                    onSelect = { draft.exchangeBoxId = it },
                    testTag = "seller_saudi_exchange_box_${seller.id}"
                )

                // Final calculated box matching user spec
                val resultColor = if (calc.effectiveNewRate > 0.0) CashboxGreenText else MaterialTheme.colorScheme.onSurfaceVariant
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = resultColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.2.dp, resultColor.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("سعر السعودي قديم:", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(fmtSar3(oldRate), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = primary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سعر شراء السعودي جديد على البياع هو:",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = resultColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = fmtSar3(calc.effectiveNewRate),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = resultColor
                            )
                        }
                        if (calc.totalNewCost > 0.0) {
                            Text(
                                text = "إجمالي التكلفة جديد: ${fmtSar3(calc.totalNewCost)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyHighlightRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
internal fun SavedSellerSaudiInvoiceCard(
    invoice: SellerSaudiPurchaseInvoice,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_saudi_inv_${invoice.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = invoice.sellerName,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = primary
                    )
                    Text(
                        text = "${invoice.groupName} (${formatDmySlash(invoice.groupStart)} - ${formatDmySlash(invoice.groupEnd)}) • ${formatDmySlash(invoice.date)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_saudi_inv_${invoice.id}")) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل الفاتورة", tint = primary)
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("share_saudi_inv_${invoice.id}")) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة الفاتورة", tint = primary)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_saudi_inv_${invoice.id}")) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف الفاتورة", tint = RedDanger)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            InvoiceKeyValRow("إجمالي الفواتير قديم", fmtSar3(invoice.oldTotal))
            InvoiceKeyValRow("سعر تقسيم القديم إلى سعودي", fmtSar3(invoice.oldRate))
            InvoiceKeyValRow("إجمالي السعودي على البياع", "${fmtSar3(invoice.totalSar)} س", primary)
            if (invoice.suppliedSar > 0.0) {
                val boxTxt = invoice.suppliedBoxName.ifBlank { "—" }
                InvoiceKeyValRow(
                    "مورد من البياع ($boxTxt)",
                    "${fmtSar3(invoice.suppliedSar)} س × ${fmtSar3(invoice.sellerBuyRate)}"
                )
            }
            if (invoice.remainingSar > 0.0) {
                val boxTxt = invoice.exchangeBoxName.ifBlank { "—" }
                InvoiceKeyValRow(
                    "الباقي من الصرافة ($boxTxt)",
                    "${fmtSar3(invoice.remainingSar)} س × ${fmtSar3(invoice.exchangeBuyRate)}"
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CashboxGreenText.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سعر شراء السعودي جديد على البياع",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = CashboxGreenText
                    )
                    Text(
                        text = fmtSar3(invoice.effectiveNewRate),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = CashboxGreenText
                    )
                }
            }
        }
    }
}

@Composable
private fun InvoiceKeyValRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = valueColor, textAlign = TextAlign.End)
    }
}
