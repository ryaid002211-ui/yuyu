package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfitPartnerTransferTest {

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(ctx)
        StoreRepository.update { st ->
            st.settings.currency = "يمني قديم"
            st.currencies = mutableListOf(
                CurrencyItem("يمني قديم", 1.0),
                CurrencyItem("سعودي", 140.0)
            )
            st.suppliers.clear()
            st.customers.clear()
            st.profitPartners.clear()
            st.profitPartnerFolders.clear()
            st.profitPartnerFolders.add(Folder(id = "pp-1", name = "مجلد الأرباح"))
            st.customers.add(Account(id = 101L, name = "بياع تجريبي", phone = "", balance = 0.0, folderId = "c-1"))
            st.suppliers.add(Account(id = 201L, name = "مورد أصلي", phone = "", balance = 500.0, folderId = "s-1"))
        }
    }

    @Test
    fun quickAddProfitPartnerIsIsolatedFromSuppliers() {
        assertNull(StoreRepository.quickAddProfitPartner("بدون مجلد"))
        assertNull(StoreRepository.quickAddAccount("customer", "بدون مجلد"))
        val newId = StoreRepository.quickAddProfitPartner("شريك أرباح 1", "770000111", "pp-1")
        assertNotNull(newId)
        val st = StoreRepository.store.value
        assertEquals(1, st.profitPartners.size)
        assertEquals(1, st.profitPartnerFolders.size)
        assertEquals(1, st.suppliers.size)
        assertEquals("مورد أصلي", st.suppliers.first().name)
        assertEquals(500.0, st.suppliers.first().balance, 0.001)
    }

    @Test
    fun sendProfitForModeCreditsPartnerAndDebitsProfitSection() {
        val partnerId = StoreRepository.quickAddProfitPartner("حساب أرباح المورد", folderId = "pp-1")!!
        val err = StoreRepository.sendProfitToPartnerAccount(
            customerId = 101L,
            controlKind = "p1",
            partnerAccountId = partnerId,
            amount = 1000.0,
            currencyName = "يمني قديم",
            rate = 1.0,
            note = "دفعة ربح",
            isFor = true,
            date = "2026-12-23"
        )
        assertNull(err)

        val st = StoreRepository.store.value
        val customer = st.customers.first()
        val partner = st.profitPartners.first()

        // له: profit section (p1) gets debit (+1000) honorary, main seller balance stays 0.0, partner gets credit (-1000)
        assertEquals(0.0, customer.balance, 0.001)
        assertEquals(1000.0, StoreRepository.sellerControlBalance(customer, "p1"), 0.001)
        val cTxn = customer.transactions.last()
        assertEquals("p1", cTxn.kind)
        assertEquals(1000.0, cTxn.debit, 0.001)
        assertEquals(0.0, cTxn.credit, 0.001)

        assertEquals(-1000.0, partner.balance, 0.001)
        val pTxn = partner.transactions.last()
        assertEquals(0.0, pTxn.debit, 0.001)
        assertEquals(1000.0, pTxn.credit, 0.001)
        assertEquals("2026-12-23", pTxn.date)
    }

    @Test
    fun sendProfitAgainstModeDebitsPartnerAndCreditsProfitSectionWithFxConversion() {
        val partnerId = StoreRepository.quickAddProfitPartner("حساب أرباح البياع", folderId = "pp-1")!!
        val err = StoreRepository.sendProfitToPartnerAccount(
            customerId = 101L,
            controlKind = "p2",
            partnerAccountId = partnerId,
            amount = 10.0,
            currencyName = "سعودي",
            rate = 140.0,
            note = "سحب ربح",
            isFor = false,
            date = "2026-12-23"
        )
        assertNull(err)

        val st = StoreRepository.store.value
        val customer = st.customers.first()
        val partner = st.profitPartners.first()

        // عليه: profit section (p2) gets credit (-1400) honorary, main seller balance stays 0.0, partner gets debit (+1400)
        assertEquals(0.0, customer.balance, 0.001)
        assertEquals(-1400.0, StoreRepository.sellerControlBalance(customer, "p2"), 0.001)
        val cTxn = customer.transactions.last()
        assertEquals("p2", cTxn.kind)
        assertEquals(0.0, cTxn.debit, 0.001)
        assertEquals(1400.0, cTxn.credit, 0.001)
        assertTrue(cTxn.note.contains("سعودي"))

        assertEquals(1400.0, partner.balance, 0.001)
        val pTxn = partner.transactions.last()
        assertEquals(1400.0, pTxn.debit, 0.001)
        assertEquals(0.0, pTxn.credit, 0.001)

        // Ensure JSON codec round-trips isolated profitPartners cleanly
        val encoded = YafaceJsonCodec.encode(st)
        val decoded = YafaceJsonCodec.decode(encoded)
        assertEquals(1, decoded.profitPartners.size)
        assertEquals(1400.0, decoded.profitPartners.first().balance, 0.001)
        assertEquals(1, decoded.profitPartners.first().transactions.size)
        assertEquals(1, decoded.suppliers.size)
    }

    @Test
    fun rejectsMissingPartnerOrNonPositiveAmount() {
        assertNotNull(
            StoreRepository.sendProfitToPartnerAccount(
                customerId = 101L,
                controlKind = "p1",
                partnerAccountId = 99999L,
                amount = 100.0,
                currencyName = "يمني قديم",
                rate = 1.0,
                note = "",
                isFor = true
            )
        )
        val partnerId = StoreRepository.quickAddProfitPartner("شريك", folderId = "pp-1")!!
        assertNotNull(
            StoreRepository.sendProfitToPartnerAccount(
                customerId = 101L,
                controlKind = "p2",
                partnerAccountId = partnerId,
                amount = 0.0,
                currencyName = "يمني قديم",
                rate = 1.0,
                note = "",
                isFor = true
            )
        )
    }
}
