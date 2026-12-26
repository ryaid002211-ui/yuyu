package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import kotlin.math.abs

data class ChartCategoryTotals(
    val key: String,
    val title: String,
    val currency: String,
    val forYou: Double,
    val onYou: Double,
    val net: Double,
    val count: Int,
    val route: String,
    val includeInAccountsSummary: Boolean = true
)

data class CashboxCurrencySlotTotal(
    val code: String,
    val fullName: String,
    val amount: Double
)

data class CashboxScopeSummary(
    val scope: String,
    val title: String,
    val baseCurrency: String,
    val currencies: List<CashboxCurrencySlotTotal>,
    val netTotal: Double
)

data class AccountBucketSummary(
    val title: String,
    val currency: String,
    val forYou: Double,
    val onYou: Double,
    val net: Double
)

data class ChartOfAccountsSnapshot(
    val cards: List<ChartCategoryTotals>,
    val newAccountsSummary: AccountBucketSummary,
    val oldAccountsSummary: AccountBucketSummary,
    val southCashboxesSummary: CashboxScopeSummary,
    val northCashboxesSummary: CashboxScopeSummary
)

internal fun isNewYemeniCurrency(currency: String): Boolean {
    val clean = currency.trim()
    return clean == "يمني جديد" || clean == "ي.ج" || clean.contains("جديد")
}

private fun summarizeAccounts(
    key: String,
    title: String,
    currency: String,
    balances: List<Double>,
    route: String,
    includeInAccountsSummary: Boolean = true
): ChartCategoryTotals {
    val forYou = round2(balances.sumOf { if (it > 0.0) it else 0.0 })
    val onYou = round2(balances.sumOf { if (it < 0.0) -it else 0.0 })
    return ChartCategoryTotals(
        key = key,
        title = title,
        currency = currency,
        forYou = forYou,
        onYou = onYou,
        net = round2(forYou - onYou),
        count = balances.size,
        route = route,
        includeInAccountsSummary = includeInAccountsSummary
    )
}

private fun matchesCurrencySlot(slotCode: String, currencyName: String, symbol: String): Boolean {
    val n = currencyName.trim()
    val s = symbol.trim()
    return when (slotCode) {
        "ي.ج" -> n == "يمني جديد" || s == "ي.ج" || n.contains("جديد")
        "ي.ق" -> n == "يمني قديم" || s == "ي.ق" || n.contains("قديم")
        "س" -> s == "س" || s == "ر.س" || s.equals("SAR", ignoreCase = true) || n.contains("سعود")
        "ع" -> s == "ع" || s == "ر.ع" || s.equals("OMR", ignoreCase = true) || n.contains("عمان")
        "د" -> s == "د" || s == "$" || s.equals("USD", ignoreCase = true) || n.contains("دولار")
        else -> false
    }
}

internal fun computeCashboxScopeSummary(
    store: YafaceStore,
    scope: String
): CashboxScopeSummary {
    val isSouth = scope == "south"
    val baseCur = StoreRepository.scopeBase(store, scope)
    val boxes = store.cashboxes.filter { it.scope == scope }
    val netTotal = round2(boxes.sumOf { StoreRepository.cashboxBalance(store, it.id) })

    val allCurEntries = linkedMapOf<String, String>()
    store.currencies.forEach { c ->
        if (c.name.isNotBlank()) allCurEntries[c.name] = c.symbol
    }
    store.cash
        .filter { t -> boxes.any { it.id == t.boxId } && t.currency.isNotBlank() }
        .forEach { t -> allCurEntries.putIfAbsent(t.currency, "") }
    allCurEntries.putIfAbsent(baseCur, if (isSouth) "ي.ج" else "ي.ق")

    val fixedSlots = if (isSouth) {
        listOf("ي.ج" to "يمني جديد", "س" to "سعودي", "ع" to "عماني", "د" to "دولار")
    } else {
        listOf("ي.ق" to "يمني قديم", "ي.ج" to "يمني جديد", "س" to "سعودي", "ع" to "عماني", "د" to "دولار")
    }

    val matchedNames = mutableSetOf<String>()
    val resultSlots = mutableListOf<CashboxCurrencySlotTotal>()

    fixedSlots.forEach { (slotCode, slotLabel) ->
        val matchingCurrencies = allCurEntries.filter { (name, sym) ->
            name !in matchedNames && matchesCurrencySlot(slotCode, name, sym)
        }.keys
        matchedNames.addAll(matchingCurrencies)
        val total = round2(
            matchingCurrencies.sumOf { curName ->
                boxes.sumOf { box -> StoreRepository.boxCurrencyBalance(store, box.id, curName) }
            }
        )
        resultSlots.add(CashboxCurrencySlotTotal(code = slotCode, fullName = slotLabel, amount = total))
    }

    // Include any extra custom currencies if present with non-zero balances
    allCurEntries.forEach { (curName, sym) ->
        if (curName in matchedNames) return@forEach
        val total = round2(boxes.sumOf { box -> StoreRepository.boxCurrencyBalance(store, box.id, curName) })
        if (abs(total) > 0.001) {
            val label = sym.trim().ifBlank { StoreRepository.currencyLabel(curName, store.currencies) }
            resultSlots.add(CashboxCurrencySlotTotal(code = label, fullName = curName, amount = total))
        }
    }

    return CashboxScopeSummary(
        scope = scope,
        title = if (isSouth) "الصناديق في الجنوب — جديد" else "الصناديق في الشمال — قديم",
        baseCurrency = baseCur,
        currencies = resultSlots,
        netTotal = netTotal
    )
}

internal fun computeChartOfAccountsSnapshot(store: YafaceStore): ChartOfAccountsSnapshot {
    val supCur = StoreRepository.accountKindCurrency(store, "supplier")
    val custCur = StoreRepository.accountKindCurrency(store, "customer")
    val rentCur = StoreRepository.accountKindCurrency(store, "rentOwner")
    val expCur = StoreRepository.accountKindCurrency(store, "expenseOwner")
    val profitCur = StoreRepository.accountKindCurrency(store, "profitPartner")
    val fxCur = StoreRepository.purchaseCurrency(store)

    val supplierProfits = store.profitPartners.filter { it.partnerRole == "supplier" }
    val sellerProfits = store.profitPartners.filter { it.partnerRole == "seller" }
    val unassignedProfits = store.profitPartners.filter {
        it.partnerRole != "supplier" && it.partnerRole != "seller"
    }

    val fxAmounts = store.cash.filter { it.type.startsWith("فارق صرف") }.map { it.amount }

    val southBoxes = store.cashboxes.filter { it.scope == "south" }
    val northBoxes = store.cashboxes.filter { it.scope == "main" }

    val cards = buildList {
        add(
            summarizeAccounts(
                key = "suppliers",
                title = "حسابات الموردين",
                currency = supCur,
                balances = store.suppliers.map { it.balance },
                route = "suppliers"
            )
        )
        add(
            summarizeAccounts(
                key = "customers",
                title = "حسابات البياعين",
                currency = custCur,
                balances = store.customers.map { StoreRepository.sellerControlBalance(it, "sales") },
                route = "customers"
            )
        )
        add(
            summarizeAccounts(
                key = "rentOwners",
                title = "حسابات الاجارات جديد",
                currency = rentCur,
                balances = store.rentOwners.map { it.balance },
                route = "rentAccounts"
            )
        )
        add(
            summarizeAccounts(
                key = "expenseOwners",
                title = "حسابات المصروفات للعمال والمواد",
                currency = expCur,
                balances = store.expenseOwners.map { it.balance },
                route = "expenseOwners"
            )
        )
        add(
            summarizeAccounts(
                key = "profitSupplier",
                title = "حسابات الارباح قسم المورد",
                currency = profitCur,
                balances = supplierProfits.map { it.balance },
                route = "profitAccounts"
            )
        )
        add(
            summarizeAccounts(
                key = "profitSeller",
                title = "حسابات الارباح قسم البياع",
                currency = profitCur,
                balances = sellerProfits.map { it.balance },
                route = "profitAccounts"
            )
        )
        if (unassignedProfits.isNotEmpty()) {
            add(
                summarizeAccounts(
                    key = "profitUnassigned",
                    title = "حسابات الارباح (غير محدد)",
                    currency = profitCur,
                    balances = unassignedProfits.map { it.balance },
                    route = "profitAccounts"
                )
            )
        }
        add(
            summarizeAccounts(
                key = "fxAccounts",
                title = "حساب التنقيص من حسابات الرعيه",
                currency = fxCur,
                balances = fxAmounts,
                route = "fxAccounts"
            )
        )
        add(
            summarizeAccounts(
                key = "cashboxesSouth",
                title = "صندوق الصرافين جنوب جديد",
                currency = StoreRepository.scopeBase(store, "south"),
                balances = southBoxes.map { StoreRepository.cashboxBalance(store, it.id) },
                route = "cashboxesSouth",
                includeInAccountsSummary = false
            )
        )
        add(
            summarizeAccounts(
                key = "cashboxesNorth",
                title = "صندوق الصرافين شمال قديم",
                currency = StoreRepository.scopeBase(store, "main"),
                balances = northBoxes.map { StoreRepository.cashboxBalance(store, it.id) },
                route = "cashboxes",
                includeInAccountsSummary = false
            )
        )
    }

    val accountCards = cards.filter { it.includeInAccountsSummary }
    val newCards = accountCards.filter { isNewYemeniCurrency(it.currency) }
    val oldCards = accountCards.filterNot { isNewYemeniCurrency(it.currency) }

    val newForYou = round2(newCards.sumOf { it.forYou })
    val newOnYou = round2(newCards.sumOf { it.onYou })
    val oldForYou = round2(oldCards.sumOf { it.forYou })
    val oldOnYou = round2(oldCards.sumOf { it.onYou })

    return ChartOfAccountsSnapshot(
        cards = cards,
        newAccountsSummary = AccountBucketSummary(
            title = "الحسابات جديد",
            currency = "يمني جديد",
            forYou = newForYou,
            onYou = newOnYou,
            net = round2(newForYou - newOnYou)
        ),
        oldAccountsSummary = AccountBucketSummary(
            title = "الحسابات قديم",
            currency = "يمني قديم",
            forYou = oldForYou,
            onYou = oldOnYou,
            net = round2(oldForYou - oldOnYou)
        ),
        southCashboxesSummary = computeCashboxScopeSummary(store, "south"),
        northCashboxesSummary = computeCashboxScopeSummary(store, "main")
    )
}

@Composable
fun ChartOfAccountsScreen(
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val snapshot = remember(store) { computeChartOfAccountsSnapshot(store) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Themed top header matching AccountsScreen & CashboxesScreen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeHeaderBrush())
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .testTag("chart_of_accounts_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
            Text(
                text = "دليل الحسابات",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 56.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            snapshot.cards.forEach { card ->
                ChartAccountSummaryCard(
                    item = card,
                    onOpen = { onNavigate(card.route) }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ===== Final Summary Section (التلخيص النهائي لكم أو عليكم) =====
            FinalChartSummarySection(snapshot = snapshot)

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChartAccountSummaryCard(
    item: ChartCategoryTotals,
    onOpen: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val netColor = if (item.net >= 0.0) CashboxGreenText else CashboxRedText

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("coa_card_${item.key}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Thick accent strip on the start edge (right side in RTL) matching reference screenshots
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(primary)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpen,
                        modifier = Modifier.testTag("coa_open_${item.key}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "فتح ${item.title}",
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Inner bordered summary box matching reference screenshots
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChartSummaryAmountPill(
                            amount = StoreRepository.fmtAmount(item.forYou, item.currency),
                            amountColor = CashboxGreenText,
                            modifier = Modifier.weight(1f)
                        )
                        ChartSummaryAmountPill(
                            amount = StoreRepository.fmtAmount(item.onYou, item.currency),
                            amountColor = CashboxRedText,
                            modifier = Modifier.weight(1f)
                        )
                        ChartSummaryAmountPill(
                            amount = StoreRepository.fmtAmount(abs(item.net), item.currency),
                            amountColor = netColor,
                            bold = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartSummaryAmountPill(
    amount: String,
    amountColor: Color,
    modifier: Modifier = Modifier,
    bold: Boolean = false
) {
    Text(
        text = amount,
        fontSize = if (bold) 13.sp else 12.5.sp,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold,
        color = amountColor,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun FinalChartSummarySection(snapshot: ChartOfAccountsSnapshot) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coa_final_summary_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = primary,
            shadowElevation = 2.dp
        ) {
            Text(
                text = "التلخيص النهائي (لكم أو عليكم)",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        // الحسابات جديد (لكم | عليكم | الرصيد)
        AccountBucketSummaryCard(
            summary = snapshot.newAccountsSummary,
            testTag = "coa_summary_accounts_new"
        )

        // الحسابات قديم (لكم | عليكم | الرصيد)
        AccountBucketSummaryCard(
            summary = snapshot.oldAccountsSummary,
            testTag = "coa_summary_accounts_old"
        )

        // الصناديق في الجنوب — جديد (ي.ج | س | ع | د | الناتج جديد)
        CashboxScopeSummaryCard(
            summary = snapshot.southCashboxesSummary,
            resultLabel = "الناتج جديد",
            testTag = "coa_summary_cashboxes_south"
        )

        // الصناديق في الشمال — قديم (ي.ق | ي.ج | س | ع | د | الناتج قديم)
        CashboxScopeSummaryCard(
            summary = snapshot.northCashboxesSummary,
            resultLabel = "الناتج قديم",
            testTag = "coa_summary_cashboxes_north"
        )
    }
}

@Composable
private fun AccountBucketSummaryCard(
    summary: AccountBucketSummary,
    testTag: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val netColor = if (summary.net >= 0.0) CashboxGreenText else CashboxRedText

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.5f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = summary.title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FinalSummaryStatCell(
                    label = null,
                    value = StoreRepository.fmtAmount(summary.forYou, summary.currency),
                    status = null,
                    valueColor = CashboxGreenText,
                    modifier = Modifier.weight(1f)
                )
                FinalSummaryStatCell(
                    label = null,
                    value = StoreRepository.fmtAmount(summary.onYou, summary.currency),
                    status = null,
                    valueColor = CashboxRedText,
                    modifier = Modifier.weight(1f)
                )
                FinalSummaryStatCell(
                    label = null,
                    value = StoreRepository.fmtAmount(abs(summary.net), summary.currency),
                    status = null,
                    valueColor = netColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CashboxScopeSummaryCard(
    summary: CashboxScopeSummary,
    resultLabel: String,
    testTag: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val netColor = if (summary.netTotal >= 0.0) CashboxGreenText else CashboxRedText

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.5f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = summary.title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = primary
            )

            // Display currency cells in clean rows of 2 (easy to read on any screen width)
            summary.currencies.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { slot ->
                        val isNeg = slot.amount < 0.0
                        val color = if (isNeg) CashboxRedText else CashboxGreenText
                        FinalSummaryStatCell(
                            label = slot.code,
                            value = StoreRepository.fmt(abs(slot.amount)),
                            status = null,
                            valueColor = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Prominent result row: الناتج جديد / الناتج قديم
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = netColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, netColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = resultLabel,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = netColor
                    )
                    Text(
                        text = StoreRepository.fmtAmount(abs(summary.netTotal), summary.baseCurrency),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = netColor
                    )
                }
            }
        }
    }
}

@Composable
private fun FinalSummaryStatCell(
    label: String?,
    value: String,
    status: String?,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!status.isNullOrBlank()) {
                Text(
                    text = status,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
            }
        }
    }
}
