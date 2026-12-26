package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RentDistributionTest {

    private fun setupStore() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.dayGroups.clear()
            st.dayGroups.add(
                DayGroup(
                    id = "dg-1",
                    name = "مجموعة ديسمبر",
                    start = "2026-12-01",
                    end = "2026-12-07",
                    accountIds = mutableListOf("101", "102", "103")
                )
            )
            st.warehouses.clear()
            st.warehouses.add(
                WarehouseDay(
                    id = 500L,
                    name = "يوم الثلاثاء",
                    date = "2026-12-02",
                    location = "",
                    groupId = "dg-1"
                )
            )
            st.customers.clear()
            // Included with manual invoice (1) + sales invoice (2) = 3 qty
            st.customers.add(
                Account(
                    id = 101L,
                    name = "محمد",
                    phone = "",
                    balance = 0.0,
                    folderId = "f1",
                    dayInvoices = mutableListOf(DayInvoice("BI-1", "2026-12-03", 1.0, 100.0, 0.0))
                )
            )
            // Included with sales invoice (3) = 3 qty
            st.customers.add(Account(id = 102L, name = "علي", phone = "", balance = 0.0, folderId = "f1"))
            // Included with manual invoice (3) = 3 qty (total across 3 equal sellers = 9 -> 100 / 9 splits with rounding diff!)
            st.customers.add(
                Account(
                    id = 103L,
                    name = "سالم",
                    phone = "",
                    balance = 0.0,
                    folderId = "f1",
                    dayInvoices = mutableListOf(DayInvoice("BI-2", "2026-12-04", 3.0, 100.0, 0.0))
                )
            )
            // NOT copied to dg-1 (must be excluded even with sales!)
            st.customers.add(Account(id = 104L, name = "غير منسوخ", phone = "", balance = 0.0, folderId = "f1"))

            st.sales.clear()
            st.sales.add(
                SaleInvoice(
                    id = "INV-1",
                    date = "2026-12-02",
                    key = "2026-12-02",
                    customerId = 101L,
                    customer = "محمد",
                    warehouse = 500L,
                    subtotal = 200.0,
                    discount = 0.0,
                    total = 200.0,
                    paid = 0.0,
                    due = 200.0,
                    cost = 200.0,
                    profit = 0.0,
                    paidCurrency = "ريال يمني",
                    paidUnits = 0.0,
                    paidRate = 1.0,
                    status = "مكتملة",
                    items = mutableListOf(SaleLine(1L, "شروة", 2.0, 100.0, 100.0, 200.0))
                )
            )
            st.sales.add(
                SaleInvoice(
                    id = "INV-2",
                    date = "2026-12-02",
                    key = "2026-12-02",
                    customerId = 102L,
                    customer = "علي",
                    warehouse = 500L,
                    subtotal = 300.0,
                    discount = 0.0,
                    total = 300.0,
                    paid = 0.0,
                    due = 300.0,
                    cost = 300.0,
                    profit = 0.0,
                    paidCurrency = "ريال يمني",
                    paidUnits = 0.0,
                    paidRate = 1.0,
                    status = "مكتملة",
                    items = mutableListOf(SaleLine(1L, "شروة", 3.0, 100.0, 100.0, 300.0))
                )
            )
            st.sales.add(
                SaleInvoice(
                    id = "INV-3",
                    date = "2026-12-02",
                    key = "2026-12-02",
                    customerId = 104L,
                    customer = "غير منسوخ",
                    warehouse = 500L,
                    subtotal = 500.0,
                    discount = 0.0,
                    total = 500.0,
                    paid = 0.0,
                    due = 500.0,
                    cost = 500.0,
                    profit = 0.0,
                    paidCurrency = "ريال يمني",
                    paidUnits = 0.0,
                    paidRate = 1.0,
                    status = "مكتملة",
                    items = mutableListOf(SaleLine(1L, "شروة", 5.0, 100.0, 100.0, 500.0))
                )
            )

            st.rentOwners.clear()
            st.rentOwners.add(Account(id = 700L, name = "صاحب شحن", phone = "", balance = 50.0, folderId = "ro-1"))
        }
    }

    @Test
    fun rentCustomersFor_filtersToCopiedGroupAndSumsManualPlusSales() {
        setupStore()
        val st = StoreRepository.store.value
        val g = st.dayGroups.first { it.id == "dg-1" }

        val candidates = StoreRepository.rentCustomersFor(st, g)
        assertEquals(listOf(101L, 102L, 103L), candidates.map { it.customer.id })
        assertEquals(3.0, candidates[0].qty, 0.001) // 1 manual + 2 sales
        assertEquals(3.0, candidates[1].qty, 0.001) // 3 sales
        assertEquals(3.0, candidates[2].qty, 0.001) // 3 manual
    }

    @Test
    fun saveRentDistribution_reconcilesRoundingSavesAllocationsAndUsesGroupEndDate() {
        setupStore()
        // Reject when no accounts selected
        val emptyErr = StoreRepository.saveRentDistribution(700L, "dg-1", "ship", 100.0, emptySet())
        assertNotNull(emptyErr)

        // Distribute 100 across 3 equal sellers (33.33, 33.33, 33.33 -> diff 0.01 added to largest = 33.34)
        val err = StoreRepository.saveRentDistribution(700L, "dg-1", "ship", 100.0, setOf(101L, 102L, 103L))
        assertNull(err)

        val st = StoreRepository.store.value
        val c1 = st.customers.first { it.id == 101L }
        val c2 = st.customers.first { it.id == 102L }
        val c3 = st.customers.first { it.id == 103L }
        val c4 = st.customers.first { it.id == 104L }

        val totalDistributed = (c1.transfers["dg-1"]?.rentShip ?: 0.0) +
            (c2.transfers["dg-1"]?.rentShip ?: 0.0) +
            (c3.transfers["dg-1"]?.rentShip ?: 0.0)
        assertEquals(100.0, totalDistributed, 0.0001)
        assertNull(c4.transfers["dg-1"])

        val ro = st.rentOwners.first { it.id == 700L }
        assertEquals(150.0, ro.balance, 0.001)
        val txn = ro.transactions.last()
        assertEquals("2026-12-07", txn.date)
        assertEquals("خرج القهوه جديد", txn.type)
        assertEquals("dg-1", txn.groupId)
        assertEquals("ship", txn.field)
        assertEquals(3, txn.allocations.size)
        assertEquals(100.0, txn.allocations.sumOf { it.amount }, 0.0001)
        assertTrue(txn.note.contains("مجموعة ديسمبر"))
        assertTrue(txn.note.contains("من 01/12/2026 إلى 07/12/2026"))
        assertTrue(txn.note.contains("عند محمد"))

        // Verify JSON codec round-trip preserves allocations
        val decoded = YafaceJsonCodec.decode(YafaceJsonCodec.encode(st))
        val decodedTxn = decoded.rentOwners.first { it.id == 700L }.transactions.last()
        assertEquals(3, decodedTxn.allocations.size)
        assertEquals(100.0, decodedTxn.allocations.sumOf { it.amount }, 0.0001)
    }

    @Test
    fun calcRentAllocations_respectsUncheckedCustomersAndAddsToExistingRentRada() {
        setupStore()
        // Pre-populate rentRada for customer 101
        StoreRepository.update { st ->
            st.customers.first { it.id == 101L }.transfers["dg-1"] = BranchTransfer(rentRada = 25.0)
        }
        // Only select 101 and 102 (exclude 103)
        val err = StoreRepository.saveRentDistribution(700L, "dg-1", "rada", 60.0, setOf(101L, 102L))
        assertNull(err)

        val st = StoreRepository.store.value
        assertEquals(55.0, st.customers.first { it.id == 101L }.transfers["dg-1"]?.rentRada ?: 0.0, 0.001)
        assertEquals(30.0, st.customers.first { it.id == 102L }.transfers["dg-1"]?.rentRada ?: 0.0, 0.001)
        assertEquals(0.0, st.customers.first { it.id == 103L }.transfers["dg-1"]?.rentRada ?: 0.0, 0.001)
    }
}
