package com.example.ui.screens.dailysellers

import com.example.data.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal data class TypeAggregate(
    val type: String,
    val qty: Double,
    val amount: Double
)

internal data class EntryAggregate(
    val byType: List<TypeAggregate>,
    val totalQty: Double,
    val totalAmount: Double,
    val count: Int = 0
)

private val AR_DAYS = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

internal fun newDailySellerId(prefix: String): String =
    "$prefix-${UUID.randomUUID().toString().take(8)}"

internal fun fmtDailyNum(n: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    return nf.format(n)
}

internal fun arabicDayName(dateIso: String): String {
    val parts = dateIso.trim().split("-")
    if (parts.size != 3) return ""
    return runCatching {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso.trim()) ?: return ""
        val cal = java.util.Calendar.getInstance().apply { time = d }
        AR_DAYS.getOrNull(cal.get(java.util.Calendar.DAY_OF_WEEK) - 1).orEmpty()
    }.getOrDefault("")
}

internal fun formatDateWithDay(dateIso: String): String {
    val clean = dateIso.trim()
    if (clean.isBlank()) return ""
    val day = arabicDayName(clean)
    return if (day.isNotBlank()) "$day $clean" else clean
}

internal fun aggregateEntries(entries: List<DailySellerEntry>): EntryAggregate {
    val map = LinkedHashMap<String, TypeAggregate>()
    var totalQty = 0.0
    var totalAmount = 0.0
    entries.forEach { entry ->
        val lines = if (entry.items.isNotEmpty()) entry.items else listOf(DailySellerItemLine("عام", 0.0, 0.0))
        lines.forEach { line ->
            val key = line.type.trim().ifBlank { "عام" }
            val prev = map[key]
            val newQty = (prev?.qty ?: 0.0) + line.qty
            val newAmt = (prev?.amount ?: 0.0) + line.amount
            map[key] = TypeAggregate(key, newQty, newAmt)
            totalQty += line.qty
            totalAmount += line.amount
        }
    }
    return EntryAggregate(
        byType = map.values.toList(),
        totalQty = totalQty,
        totalAmount = totalAmount,
        count = entries.size
    )
}

internal fun sellerEntries(week: DailySellerWeek, accountId: String): List<DailySellerEntry> =
    week.entries[accountId].orEmpty()

internal fun sellerTotals(week: DailySellerWeek, accountId: String): EntryAggregate =
    aggregateEntries(sellerEntries(week, accountId))

internal fun weekTotals(week: DailySellerWeek): EntryAggregate {
    val all = week.accountIds.flatMap { sellerEntries(week, it) }
    return aggregateEntries(all)
}

internal fun accountNameById(store: YafaceStore, accountId: String): String =
    store.dailySellerAccounts.find { it.id == accountId }?.name ?: "حساب محذوف"

internal fun accountGrandTotals(store: YafaceStore, accountId: String): Pair<EntryAggregate, Int> {
    val accWeeks = store.dailySellerWeeks.filter { accountId in it.accountIds }
    val all = accWeeks.flatMap { sellerEntries(it, accountId) }
    return aggregateEntries(all) to accWeeks.size
}

internal fun countTypeUsage(store: YafaceStore, typeName: String): Int {
    val target = typeName.trim()
    if (target.isBlank()) return 0
    var count = 0
    store.dailySellerWeeks.forEach { w ->
        w.entries.values.forEach { list ->
            list.forEach { e ->
                if (e.items.any { it.type.trim() == target }) {
                    count++
                }
            }
        }
    }
    return count
}

private fun escapeHtml(raw: String): String =
    raw.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

private fun buildPrintTableHtml(agg: EntryAggregate): String {
    val rows = if (agg.byType.isEmpty()) {
        """<tr><td colspan="3" style="text-align:center;">لا توجد معاملات بعد</td><td>${fmtDailyNum(0.0)}</td></tr>"""
    } else if (agg.byType.size == 1) {
        val r = agg.byType.first()
        """<tr><td>${escapeHtml(r.type)}</td><td>${fmtDailyNum(r.qty)}</td><td>${fmtDailyNum(r.amount)}</td><td>${fmtDailyNum(r.amount)}</td></tr>"""
    } else {
        agg.byType.mapIndexed { idx, r ->
            val merged = if (idx == 0) {
                """<td rowspan="${agg.byType.size}" style="vertical-align:middle;font-weight:800;">${fmtDailyNum(agg.totalAmount)}</td>"""
            } else ""
            """<tr><td>${escapeHtml(r.type)}</td><td>${fmtDailyNum(r.qty)}</td><td>${fmtDailyNum(r.amount)}</td>$merged</tr>"""
        }.joinToString("")
    }
    return """
        <table>
            <thead><tr><th>النوع</th><th>الكمية</th><th>المبلغ</th><th>الإجمالي</th></tr></thead>
            <tbody>
                $rows
                <tr class="total"><td>الإجمالي المجمع</td><td>${fmtDailyNum(agg.totalQty)}</td><td>${fmtDailyNum(agg.totalAmount)}</td><td>${fmtDailyNum(agg.totalAmount)}</td></tr>
            </tbody>
        </table>
    """.trimIndent()
}

internal fun buildDailySellersPrintHtml(
    store: YafaceStore,
    viewName: String,
    selectedIds: Set<String>,
    weekId: String?,
    accountId: String?
): String {
    val s = store.settings
    val curLabel = StoreRepository.currencyLabel(s.currency, store.currencies)
    val todayLabel = if (s.printDate) formatDateWithDay(todayIso()) else ""
    val timeLabel = if (s.printTime) SimpleDateFormat("hh:mm a", Locale.US).format(Date()) else ""
    val storeBanner = if (s.printStoreHeader && s.store.isNotBlank()) {
        """<div style="font-size:13px;font-weight:700;color:#475569;margin-bottom:4px">${escapeHtml(s.store)}</div>"""
    } else ""
    val dateLine = listOf(todayLabel, timeLabel, curLabel.takeIf { it.isNotBlank() }?.let { "العملة: $it" })
        .filter { !it.isNullOrBlank() }
        .joinToString(" • ")

    val body = StringBuilder()
    when (viewName) {
        "home" -> {
            val weeks = store.dailySellerWeeks.filter { it.id in selectedIds }
            body.append("""<div class="header">$storeBanner<h1>كشف جملة الأسابيع البيعية</h1><p>${escapeHtml(dateLine)}</p></div>""")
            weeks.forEach { w ->
                val wt = weekTotals(w)
                body.append("""<div class="section"><h2>${escapeHtml(w.name)} (${escapeHtml(formatDateWithDay(w.startDate))} - ${escapeHtml(formatDateWithDay(w.endDate))})</h2>""")
                body.append(buildPrintTableHtml(wt))
                body.append("""<table><thead><tr><th>الحساب</th><th>عدد الأيام</th><th>إجمالي الكمية</th><th>إجمالي المبلغ</th></tr></thead><tbody>""")
                w.accountIds.forEach { aid ->
                    val st = sellerTotals(w, aid)
                    body.append("""<tr><td>${escapeHtml(accountNameById(store, aid))}</td><td>${st.count}</td><td>${fmtDailyNum(st.totalQty)}</td><td>${fmtDailyNum(st.totalAmount)}</td></tr>""")
                }
                body.append("""<tr class="total"><td colspan="2">الإجمالي الكلي للأسبوع</td><td>${fmtDailyNum(wt.totalQty)}</td><td>${fmtDailyNum(wt.totalAmount)}</td></tr></tbody></table></div>""")
            }
        }
        "accounts" -> {
            val accs = store.dailySellerAccounts.filter { it.id in selectedIds }
            body.append("""<div class="header">$storeBanner<h1>كشف جملة الأسابيع للحسابات</h1><p>${escapeHtml(dateLine)}</p></div>""")
            accs.forEach { a ->
                val (gt, _) = accountGrandTotals(store, a.id)
                body.append("""<div class="section"><h2>الحساب: ${escapeHtml(a.name)}</h2>${buildPrintTableHtml(gt)}</div>""")
            }
        }
        "accountWeeks" -> {
            val accName = accountId?.let { accountNameById(store, it) }.orEmpty()
            val weeks = store.dailySellerWeeks.filter { it.id in selectedIds }
            body.append("""<div class="header">$storeBanner<h1>كشف أسابيع الحساب: ${escapeHtml(accName)}</h1><p>${escapeHtml(dateLine)}</p></div>""")
            weeks.forEach { w ->
                val st = sellerTotals(w, accountId.orEmpty())
                body.append("""<div class="section"><h2>${escapeHtml(w.name)} (${escapeHtml(formatDateWithDay(w.startDate))} - ${escapeHtml(formatDateWithDay(w.endDate))})</h2>${buildPrintTableHtml(st)}</div>""")
            }
        }
        "week" -> {
            val w = store.dailySellerWeeks.find { it.id == weekId }
            if (w != null) {
                body.append("""<div class="header">$storeBanner<h1>كشف الحسابات في ${escapeHtml(w.name)}</h1><p>${escapeHtml(formatDateWithDay(w.startDate))} - ${escapeHtml(formatDateWithDay(w.endDate))}${if (dateLine.isNotBlank()) " • ${escapeHtml(dateLine)}" else ""}</p></div>""")
                selectedIds.forEach { aid ->
                    val st = sellerTotals(w, aid)
                    body.append("""<div class="section"><h2>الحساب: ${escapeHtml(accountNameById(store, aid))}</h2>${buildPrintTableHtml(st)}</div>""")
                }
            }
        }
        "seller" -> {
            val w = store.dailySellerWeeks.find { it.id == weekId }
            if (w != null && accountId != null) {
                val entries = sellerEntries(w, accountId).filter { it.id in selectedIds }
                body.append("""<div class="header">$storeBanner<h1>سند تفصيل اليوم</h1><p>${escapeHtml(accountNameById(store, accountId))} - ${escapeHtml(w.name)}${if (dateLine.isNotBlank()) " • ${escapeHtml(dateLine)}" else ""}</p></div>""")
                entries.forEach { e ->
                    val agg = aggregateEntries(listOf(e))
                    body.append("""<div class="section"><h2>التاريخ: ${escapeHtml(formatDateWithDay(e.date))}</h2>${buildPrintTableHtml(agg)}</div>""")
                }
            }
        }
    }

    val accentHex = s.themeColor.takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) } ?: "#0f3460"
    return """
        <!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="UTF-8"><title>تفصيل البياعين اليومي</title>
        <style>
          body{font-family:Tahoma,Arial,sans-serif;direction:rtl;padding:18px;color:#111;margin:0;}
          .header{text-align:center;border-bottom:2px solid $accentHex;padding-bottom:10px;margin-bottom:16px;}
          .header h1{color:$accentHex;font-size:20px;margin:0 0 4px;}
          .header p{font-size:12px;color:#475569;margin:0;}
          .section{margin-bottom:18px;page-break-inside:avoid;}
          .section h2{font-size:14px;color:$accentHex;background:#f1f5f9;padding:6px 10px;border-radius:6px;margin:0 0 8px;}
          table{width:100%;border-collapse:collapse;margin-bottom:10px;font-size:12.5px;}
          th,td{border:1px solid #cbd5e1;padding:7px 8px;text-align:center;}
          th{background:$accentHex;color:#fff;}
          td:first-child,th:first-child{text-align:right;}
          .total td{background:#eef2ff;font-weight:800;color:$accentHex;}
        </style></head><body>$body</body></html>
    """.trimIndent()
}
