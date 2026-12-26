package com.example

import com.example.data.*
import com.example.ui.screens.computeChartOfAccountsSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartOfAccountsTest {

    @Test
    fun computesCategoryCardsAndFinalSummariesAccurately() {
        val store = createSeedStore()
        store.currencies.addAll(
            listOf(
                CurrencyItem("سعودي", 400.0, "س"),
                CurrencyItem("عماني", 4000.0, "ع"),
                CurrencyItem("دولار", 1500.0, "د")
            )
        )

        // Old accounts: suppliers, customers (sales ledger only), expenseOwners
        store.suppliers.add(Account(id = 1L, name = "مورد 1", balance = -500.0))
        store.suppliers.add(Account(id = 2L, name = "مورد 2", balance = 200.0))

        val seller = Account(id = 10L, name = "بياع 1", balance = 999.0)
        seller.transactions.add(
            AccountTxn(id = "s1", date = "2026-01-01", type = "حوالات المبيعات", note = "", debit = 300.0, credit = 0.0, balance = 300.0, kind = "sales")
        )
        // Honorary p1 txn must NOT affect seller sales ledger balance
        seller.transactions.add(
            AccountTxn(id = "p1", date = "2026-01-01", type = "أرباح وسحوبات 1", note = "", debit = 999.0, credit = 0.0, balance = 999.0, kind = "p1")
        )
        store.customers.add(seller)

        // New accounts: rentOwners, profitPartners split by supplier/seller
        store.rentOwners.add(Account(id = 20L, name = "إيجار 1", balance = -150.0))
        store.profitPartners.add(Account(id = 30L, name = "أرباح مورد", balance = 400.0, partnerRole = "supplier"))
        store.profitPartners.add(Account(id = 31L, name = "أرباح بياع", balance = -100.0, partnerRole = "seller"))

        // Cashboxes (seed store now starts with no default cashboxes)
        store.cashboxes.add(Cashbox(id = 1L, name = "صندوق شمال اختبار", opening = 0.0, scope = "main"))
        store.cashboxes.add(Cashbox(id = 2L, name = "صندوق جنوب اختبار", opening = 0.0, scope = "south"))

        // FX adjustment (old currency by default)
        store.cash.add(
            CashTransaction(date = "2026-01-01", type = "فارق صرف", ref = "test", amount = -50.0, boxId = 1L, currency = "يمني قديم")
        )

        // Cashbox balances (north id=1, south id=2)
        store.cash.add(
            CashTransaction(date = "2026-01-01", type = "إيداع", ref = "", amount = 1000.0, boxId = 1L, currency = "يمني قديم", units = null)
        )
        store.cash.add(
            CashTransaction(date = "2026-01-01", type = "مصروف", ref = "", amount = -200.0, boxId = 1L, currency = "سعودي", units = -2.0)
        )
        store.cash.add(
            CashTransaction(date = "2026-01-01", type = "إيداع", ref = "", amount = 2500.0, boxId = 2L, currency = "يمني جديد", units = null)
        )
        store.cash.add(
            CashTransaction(date = "2026-01-01", type = "إيداع", ref = "", amount = 1500.0, boxId = 2L, currency = "دولار", units = 1.0)
        )

        val snap = computeChartOfAccountsSnapshot(store)

        // Verify profit partner split cards
        val ppSup = snap.cards.first { it.key == "profitSupplier" }
        val ppSel = snap.cards.first { it.key == "profitSeller" }
        assertEquals(400.0, ppSup.forYou, 0.001)
        assertEquals(100.0, ppSel.onYou, 0.001)

        // Verify الحسابات جديد: forYou=700 (400 profitSupplier + 300 cust), onYou=250 (150 rent + 100 profitSeller), net=+450
        assertEquals(700.0, snap.newAccountsSummary.forYou, 0.001)
        assertEquals(250.0, snap.newAccountsSummary.onYou, 0.001)
        assertEquals(450.0, snap.newAccountsSummary.net, 0.001)

        // Verify الحسابات قديم: forYou=200 (200 sup), onYou=550 (500 sup + 50 fx), net=-350
        assertEquals(200.0, snap.oldAccountsSummary.forYou, 0.001)
        assertEquals(550.0, snap.oldAccountsSummary.onYou, 0.001)
        assertEquals(-350.0, snap.oldAccountsSummary.net, 0.001)

        // Verify الصناديق في الجنوب — جديد
        assertEquals(2500.0, snap.southCashboxesSummary.currencies.first { it.code == "ي.ج" }.amount, 0.001)
        assertEquals(1.0, snap.southCashboxesSummary.currencies.first { it.code == "د" }.amount, 0.001)
        assertEquals(4000.0, snap.southCashboxesSummary.netTotal, 0.001)

        // Verify الصناديق في الشمال — قديم (-50 fx + 1000 - 200 = 750)
        assertEquals(950.0, snap.northCashboxesSummary.currencies.first { it.code == "ي.ق" }.amount, 0.001)
        assertEquals(-2.0, snap.northCashboxesSummary.currencies.first { it.code == "س" }.amount, 0.001)
        assertEquals(750.0, snap.northCashboxesSummary.netTotal, 0.001)
    }
}
