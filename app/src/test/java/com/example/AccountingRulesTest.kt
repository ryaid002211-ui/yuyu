package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountingRulesTest {

    @Test
    fun `verify all lakum and alaykum accounting rules`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)

        val northBase = "يمني قديم"
        val southBase = "يمني جديد"
        val fx = "ريال سعودي"

        StoreRepository.update { st ->
            st.settings.currency = northBase
            st.currencies.clear()
            st.currencies.add(CurrencyItem(northBase, 1.0))
            st.currencies.add(CurrencyItem(fx, 140.0))

            st.cashboxes.clear()
            st.cashboxes.add(Cashbox(1L, "صندوق شمال 1", 0.0, "main"))
            st.cashboxes.add(Cashbox(2L, "صندوق شمال 2", 0.0, "main"))
            st.cashboxes.add(Cashbox(3L, "صندوق جنوب 1", 0.0, "south"))
            st.cash.clear()

            st.customers.clear()
            st.customers.add(Account(10L, "بياع تجربة", "", 0.0, folderId = "1"))
            st.suppliers.clear()
            st.suppliers.add(Account(20L, "مورد تجربة", "", 5000.0, folderId = "1"))
            st.expenseOwners.clear()
            st.expenseOwners.add(Account(30L, "مصروف تجربة", "", 3000.0, folderId = "1"))
            st.rentOwners.clear()
            st.rentOwners.add(Account(40L, "إجار تجربة", "", 2000.0, folderId = "1"))

            st.dayGroups.clear()
            st.dayGroups.add(DayGroup("G1", "مجموعة 1", "2026-01-01", "2026-01-07", mutableListOf("10")))
        }

        // 1a. Seller branch transfer ("تحويل الشراء") -> immediately posts open عليكم (sales) & honorary p1/p2
        StoreRepository.saveSellerTransferInputs(10L, "G1", 0.0, 0.0, 0.0, 0.0, 1500.0)
        val amtCheck = StoreRepository.sellerControlAmount(
            "sales",
            StoreRepository.calcSellerTransfer(StoreRepository.store.value, StoreRepository.store.value.customers.first(), StoreRepository.store.value.dayGroups.first())
        )
        assertEquals(false, amtCheck.isDebit)
        assertEquals("عليكم", amtCheck.note)
        val sellerAfterBranch = StoreRepository.store.value.customers.first { it.id == 10L }
        assertEquals(-1500.0, sellerAfterBranch.balance, 0.001)
        assertEquals(-1500.0, StoreRepository.sellerControlBalance(sellerAfterBranch, "sales"), 0.001)
        val salesEntry = sellerAfterBranch.transactions.first { it.kind == "sales" }
        assertEquals(0.0, salesEntry.debit, 0.001)
        assertEquals(1500.0, salesEntry.credit, 0.001)
        // Profit diff = +1500 -> +750 لكم in p1 and +750 لكم in p2, both honorary (do NOT alter main balance)
        assertEquals(750.0, StoreRepository.sellerControlBalance(sellerAfterBranch, "p1"), 0.001)
        assertEquals(750.0, StoreRepository.sellerControlBalance(sellerAfterBranch, "p2"), 0.001)

        // 1b. Seller <-> Cashbox remittance (base currency) -> seller لكم (+), cashbox عليكم (-)
        assertNull(
            StoreRepository.saveRemit(
                kind = "customer",
                scope = "main",
                accountId = 10L,
                boxId = 1L,
                date = "2026-01-08",
                sender = "صندوق",
                receiver = "بياع",
                ref = "R1",
                dest = "صنعاء",
                lines = listOf(RemitLineInput(northBase, 1000.0, 1.0))
            )
        )
        val sellerAfterRemit = StoreRepository.store.value.customers.first { it.id == 10L }
        assertEquals(-500.0, sellerAfterRemit.balance, 0.001)
        assertEquals(1000.0, sellerAfterRemit.transactions.last().debit, 0.001)
        assertEquals(0.0, sellerAfterRemit.transactions.last().credit, 0.001)
        assertEquals("sales", sellerAfterRemit.transactions.last().kind)
        assertEquals(-1000.0, StoreRepository.store.value.cash.last().amount, 0.001)

        // 1c. Seller <-> Cashbox remittance (FX overdraft on empty box) -> seller لكم (+), cashbox عليكم (-)
        assertNull(
            StoreRepository.saveRemit(
                kind = "customer",
                scope = "main",
                accountId = 10L,
                boxId = 1L,
                date = "2026-01-09",
                sender = "صندوق",
                receiver = "بياع",
                ref = "R2",
                dest = "صنعاء",
                lines = listOf(RemitLineInput(fx, 10.0, 150.0))
            )
        )
        val sellerAfterFx = StoreRepository.store.value.customers.first { it.id == 10L }
        assertEquals(1000.0, sellerAfterFx.balance, 0.001)
        val lastFxCash = StoreRepository.store.value.cash.last()
        assertEquals(-1500.0, lastFxCash.amount, 0.001)
        assertEquals(-10.0, lastFxCash.units ?: 0.0, 0.001)

        // 2. Supplier remit from cashbox -> supplier عليكم (-), cashbox عليكم (-)
        val cashBeforeSup = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveRemit("supplier", "main", 20L, 1L, "2026-01-10", "أ", "ب", "R3", "ص", listOf(RemitLineInput(northBase, 1200.0, 1.0)))
        )
        assertEquals(3800.0, StoreRepository.store.value.suppliers.first { it.id == 20L }.balance, 0.001)
        assertEquals(-1200.0, StoreRepository.store.value.cash[cashBeforeSup].amount, 0.001)

        // 3. Expense owner remit from cashbox -> expenseOwner عليكم (-), cashbox عليكم (-)
        val cashBeforeExp = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveRemit("expense", "main", 30L, 1L, "2026-01-10", "أ", "ب", "R4", "ص", listOf(RemitLineInput(northBase, 700.0, 1.0)))
        )
        assertEquals(2300.0, StoreRepository.store.value.expenseOwners.first { it.id == 30L }.balance, 0.001)
        assertEquals(-700.0, StoreRepository.store.value.cash[cashBeforeExp].amount, 0.001)

        // 4. Rent owner remit from cashbox -> rentOwner عليكم (-), cashbox عليكم (-)
        val cashBeforeRent = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveRemit("rentOwner", "main", 40L, 1L, "2026-01-10", "أ", "ب", "R5", "ص", listOf(RemitLineInput(northBase, 500.0, 1.0)))
        )
        assertEquals(1500.0, StoreRepository.store.value.rentOwners.first { it.id == 40L }.balance, 0.001)
        assertEquals(-500.0, StoreRepository.store.value.cash[cashBeforeRent].amount, 0.001)

        // 5a. Internal cashbox transfer -> source عليكم (-), destination لكم (+)
        val cashBeforeInternal = StoreRepository.store.value.cash.size
        assertNull(StoreRepository.saveBoxTransfer(1L, 2L, "2026-01-11", listOf(northBase to 400.0)))
        val internalRows = StoreRepository.store.value.cash.drop(cashBeforeInternal)
        assertEquals(-400.0, internalRows.first { it.boxId == 1L }.amount, 0.001)
        assertEquals(400.0, internalRows.first { it.boxId == 2L }.amount, 0.001)

        // 5b. North -> South transfer -> source عليكم (-), destination لكم (+), fee on source عليكم (-)
        val cashBeforeXfer = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveXfer("ns", 1L, 3L, "2026-01-12", "أ", "ب", "X1", "عدن", 50.0, listOf(RemitLineInput(northBase, 800.0, 2.0)))
        )
        val xferRows = StoreRepository.store.value.cash.drop(cashBeforeXfer)
        assertTrue(xferRows.filter { it.boxId == 1L }.all { it.amount < 0.0 })
        assertEquals(-850.0, xferRows.filter { it.boxId == 1L }.sumOf { it.amount }, 0.001)
        assertEquals(1600.0, xferRows.first { it.boxId == 3L }.amount, 0.001)
    }

    @Test
    fun `full seller flow - daily invoice ends at transfer, sales sets main balance, profit diff stays honorary`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)

        StoreRepository.update { st ->
            st.settings.currency = "يمني قديم"
            st.cashboxes.clear()
            st.cashboxes.add(Cashbox(1L, "صندوق شمال", 0.0, "main"))
            st.cash.clear()
            st.customers.clear()
            st.customers.add(Account(100L, "بياع شامل", "", 0.0, folderId = "c1"))
            st.dayGroups.clear()
            st.dayGroups.add(DayGroup("W1", "الأسبوع الأول", "2026-02-01", "2026-02-07", mutableListOf("100")))
        }

        // 1. Add daily purchase invoice + expense (oldTotal = 100,000) -> main seller balance MUST remain 0.0
        assertNull(StoreRepository.addManualSellerDayInvoice(100L, "W1", "2026-02-02", 10.0, 80_000.0, 20_000.0))
        val afterInv = StoreRepository.store.value.customers.first { it.id == 100L }
        assertEquals(0.0, afterInv.balance, 0.001)
        assertEquals(0.0, StoreRepository.sellerControlBalance(afterInv, "sales"), 0.001)

        // 2. Save transfer conversion: 100,000 / 100 * 140 = 140,000 + 5,000 + 5,000 = 150,000; sale = 170,000 -> diff = +20,000
        StoreRepository.saveSellerTransferInputs(100L, "W1", 100.0, 140.0, 5_000.0, 5_000.0, 170_000.0)
        val afterProfitSave = StoreRepository.store.value.customers.first { it.id == 100L }
        assertEquals(-170_000.0, afterProfitSave.balance, 0.001)
        assertEquals(-170_000.0, StoreRepository.sellerControlBalance(afterProfitSave, "sales"), 0.001)
        assertEquals(10_000.0, StoreRepository.sellerControlBalance(afterProfitSave, "p1"), 0.001)
        assertEquals(10_000.0, StoreRepository.sellerControlBalance(afterProfitSave, "p2"), 0.001)

        // 3. Remit 50,000 from cashbox (لكم) -> main balance and sales cumulative become -120,000
        assertNull(
            StoreRepository.saveRemit(
                kind = "customer",
                scope = "main",
                accountId = 100L,
                boxId = 1L,
                date = "2026-02-08",
                sender = "صندوق",
                receiver = "بياع",
                ref = "RM1",
                dest = "شحن",
                lines = listOf(RemitLineInput("يمني قديم", 50_000.0, 1.0))
            )
        )
        val afterRemit = StoreRepository.store.value.customers.first { it.id == 100L }
        assertEquals(-120_000.0, afterRemit.balance, 0.001)
        assertEquals(-120_000.0, StoreRepository.sellerControlBalance(afterRemit, "sales"), 0.001)

        // 4. Edit transfer to a loss: sale = 130,000 -> diff = -20,000 (no duplicate entries)
        StoreRepository.saveSellerTransferInputs(100L, "W1", 100.0, 140.0, 5_000.0, 5_000.0, 130_000.0)
        val afterLossSave = StoreRepository.store.value.customers.first { it.id == 100L }
        assertEquals(-80_000.0, afterLossSave.balance, 0.001)
        assertEquals(-80_000.0, StoreRepository.sellerControlBalance(afterLossSave, "sales"), 0.001)
        assertEquals(-10_000.0, StoreRepository.sellerControlBalance(afterLossSave, "p1"), 0.001)
        assertEquals(-10_000.0, StoreRepository.sellerControlBalance(afterLossSave, "p2"), 0.001)
        assertEquals(2, afterLossSave.transactions.count { StoreRepository.isSellerControlTxn(it, "sales") })
        assertEquals(1, afterLossSave.transactions.count { StoreRepository.isSellerControlTxn(it, "p1") })
        assertEquals(1, afterLossSave.transactions.count { StoreRepository.isSellerControlTxn(it, "p2") })

        // 5. Clear transfer inputs -> only cashbox remittance (+50,000) remains
        StoreRepository.clearSellerTransferInputs(100L, "W1")
        val afterClear = StoreRepository.store.value.customers.first { it.id == 100L }
        assertEquals(50_000.0, afterClear.balance, 0.001)
        assertEquals(50_000.0, StoreRepository.sellerControlBalance(afterClear, "sales"), 0.001)
        assertEquals(0.0, StoreRepository.sellerControlBalance(afterClear, "p1"), 0.001)
        assertEquals(0.0, StoreRepository.sellerControlBalance(afterClear, "p2"), 0.001)
    }

    @Test
    fun `item expenseUnitsPerPiece divides expense and rent shares accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.items.clear()
            st.items.add(StoreItem(1L, "عادي", "", "عام", "حبة", 100.0, 0.0, 120.0, 0.0, mutableMapOf(), expenseUnitsPerPiece = 1.0))
            st.items.add(StoreItem(2L, "صغير", "", "عام", "حبة", 50.0, 0.0, 60.0, 0.0, mutableMapOf(), expenseUnitsPerPiece = 4.0))

            st.dayGroups.clear()
            st.dayGroups.add(DayGroup("G1", "أسبوع", "2026-03-01", "2026-03-07", mutableListOf("10", "20")))
            st.warehouses.clear()
            st.warehouses.add(WarehouseDay(10L, "اليوم 1", "2026-03-01", "", "G1"))

            st.purchases.clear()
            // 10 pcs of item 1 (10 effective) + 8 pcs of item 2 (8 / 4 = 2 effective) => 12 effective total
            st.purchases.add(PurchaseItem(id = 1L, date = "2026-03-01", ref = "P1", itemId = 1L, wh = 10L, qty = 10.0, cost = 100.0, total = 1000.0, invoiceTotal = 1000.0, remainingQty = 10.0))
            st.purchases.add(PurchaseItem(id = 2L, date = "2026-03-01", ref = "P2", itemId = 2L, wh = 10L, qty = 8.0, cost = 50.0, total = 400.0, invoiceTotal = 400.0, remainingQty = 8.0))

            st.expenseInvoices.clear()
            // 12,000 expense / 12 effective = 1,000 per effective unit
            st.expenseInvoices.add(ExpenseInvoice("E1", "E1", "2026-03-01", 10L, 12_000.0, mutableListOf()))

            st.customers.clear()
            val c1 = Account(10L, "بياع 1", "", 0.0, folderId = "1")
            val c2 = Account(20L, "بياع 2", "", 0.0, folderId = "1")
            st.customers.add(c1)
            st.customers.add(c2)

            st.sales.clear()
            // Seller 1 gets 4 pcs of item 2 (= 1 effective unit -> 1,000 expense)
            st.sales.add(
                SaleInvoice(
                    id = "S1", date = "2026-03-01", key = "K1", customerId = 10L, customer = "بياع 1", warehouse = 10L,
                    subtotal = 240.0, discount = 0.0, total = 240.0, paid = 0.0, due = 240.0, cost = 200.0, profit = 40.0,
                    paidCurrency = "يمني قديم", paidUnits = 0.0, paidRate = 1.0, status = "مفتوح",
                    items = mutableListOf(SaleLine(2L, "صغير", 4.0, 60.0, 50.0, 240.0))
                )
            )
            // Seller 2 gets 10 pcs of item 1 + 4 pcs of item 2 (= 10 + 1 = 11 effective units -> 11,000 expense)
            st.sales.add(
                SaleInvoice(
                    id = "S2", date = "2026-03-01", key = "K2", customerId = 20L, customer = "بياع 2", warehouse = 10L,
                    subtotal = 1440.0, discount = 0.0, total = 1440.0, paid = 0.0, due = 1440.0, cost = 1200.0, profit = 240.0,
                    paidCurrency = "يمني قديم", paidUnits = 0.0, paidRate = 1.0, status = "مفتوح",
                    items = mutableListOf(
                        SaleLine(1L, "عادي", 10.0, 120.0, 100.0, 1200.0),
                        SaleLine(2L, "صغير", 4.0, 60.0, 50.0, 240.0)
                    )
                )
            )
        }

        val st = StoreRepository.store.value
        val g = st.dayGroups.first()
        val s1Rows = StoreRepository.sellerDayInvoicesIn(st, st.customers.first { it.id == 10L }, g)
        val s2Rows = StoreRepository.sellerDayInvoicesIn(st, st.customers.first { it.id == 20L }, g)

        assertEquals(4.0, s1Rows.first().qty, 0.001)
        assertEquals(1_000.0, s1Rows.first().exp, 0.001)
        assertEquals(14.0, s2Rows.first().qty, 0.001)
        assertEquals(11_000.0, s2Rows.first().exp, 0.001)

        val rentCands = StoreRepository.rentCustomersFor(st, g)
        assertEquals(1.0, rentCands.first { it.customer.id == 10L }.qty, 0.001)
        assertEquals(11.0, rentCands.first { it.customer.id == 20L }.qty, 0.001)

        // JSON round-trip preserves expenseUnitsPerPiece
        val encoded = YafaceJsonCodec.encode(st)
        val decoded = YafaceJsonCodec.decode(encoded)
        assertEquals(4.0, decoded.items.first { it.id == 2L }.expenseUnitsPerPiece, 0.001)
    }

    @Test
    fun `dayExpenseBreakdown counts every 3 pieces as 1 effective piece`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.items.clear()
            st.items.add(StoreItem(1L, "نوع عادي", "", "عام", "حبة", 100.0, 0.0, 120.0, 0.0, mutableMapOf(), expenseUnitsPerPiece = 1.0))
            st.items.add(StoreItem(2L, "نوع ثلاثي", "", "عام", "حبة", 50.0, 0.0, 60.0, 0.0, mutableMapOf(), expenseUnitsPerPiece = 3.0))

            st.dayGroups.clear()
            st.dayGroups.add(DayGroup("G1", "أسبوع", "2026-04-01", "2026-04-07", mutableListOf()))
            st.warehouses.clear()
            st.warehouses.add(WarehouseDay(50L, "اليوم 1", "2026-04-01", "", "G1"))

            st.purchases.clear()
            // 10 pcs of 1:1 (= 10) + 9 pcs of 3:1 (= 3) => 19 physical, 13 effective
            st.purchases.add(PurchaseItem(id = 1L, date = "2026-04-01", ref = "P1", itemId = 1L, wh = 50L, qty = 10.0, cost = 100.0, total = 1000.0, invoiceTotal = 1000.0, remainingQty = 10.0))
            st.purchases.add(PurchaseItem(id = 2L, date = "2026-04-01", ref = "P2", itemId = 2L, wh = 50L, qty = 9.0, cost = 50.0, total = 450.0, invoiceTotal = 450.0, remainingQty = 9.0))

            st.expenseInvoices.clear()
            st.expenseInvoices.add(ExpenseInvoice("E1", "E1", "2026-04-01", 50L, 10_000.0, mutableListOf()))
        }

        val bd = StoreRepository.dayExpenseBreakdown(StoreRepository.store.value, 50L, extraExpense = 3_000.0)
        assertEquals(19.0, bd.physicalQty, 0.001)
        assertEquals(13.0, bd.effectiveQty, 0.001)
        assertEquals(13_000.0, bd.totalExpense, 0.001)
        assertEquals(1_000.0, bd.expensePerEffectiveUnit, 0.001)

        val normalRow = bd.items.first { it.itemId == 1L }
        assertEquals(10.0, normalRow.effectiveQty, 0.001)
        assertEquals(1_000.0, normalRow.expensePerPhysicalUnit, 0.001)
        assertEquals(10_000.0, normalRow.totalExpenseShare, 0.001)

        val tripleRow = bd.items.first { it.itemId == 2L }
        assertEquals(3.0, tripleRow.effectiveQty, 0.001)
        assertEquals(1_000.0 / 3.0, tripleRow.expensePerPhysicalUnit, 0.001)
        assertEquals(3_000.0, tripleRow.totalExpenseShare, 0.001)
    }
}


