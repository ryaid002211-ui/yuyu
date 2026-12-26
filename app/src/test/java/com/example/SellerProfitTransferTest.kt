package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SellerProfitTransferTest {

    @Test
    fun paySellerProfitToSales_recordsSalesCreditAndP2DebitWithZeroNet() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.customers.clear()
            st.customers.add(Account(id = 9001L, name = "بياع تجريبي", phone = "", balance = 5000.0, folderId = "f1"))
        }

        val err = StoreRepository.paySellerProfitToSales(
            customerId = 9001L,
            amount = 1500.0,
            note = "دفعة أرباح",
            date = "2026-12-22"
        )
        assertNull(err)

        val updated = StoreRepository.store.value.customers.first { it.id == 9001L }
        // Main balance reflects حوالات المبيعات only (+1500.0); p2 (-1500.0) stays honorary.
        assertEquals(1500.0, updated.balance, 0.001)
        assertEquals(1500.0, StoreRepository.sellerControlBalance(updated, "sales"), 0.001)
        assertEquals(-1500.0, StoreRepository.sellerControlBalance(updated, "p2"), 0.001)

        val salesTxn = updated.transactions.first { it.kind == "sales" }
        assertEquals(1500.0, salesTxn.debit, 0.001)
        assertEquals(0.0, salesTxn.credit, 0.001)

        val p2Txn = updated.transactions.first { it.kind == "p2" }
        assertEquals(0.0, p2Txn.debit, 0.001)
        assertEquals(1500.0, p2Txn.credit, 0.001)
    }

    @Test
    fun paySellerFromProfitPartnerAccount_chargesPartnerAndCreditsSales() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.profitPartnerFolders.clear()
            st.profitPartnerFolders.add(Folder(id = "pf-rada", name = "رداع"))
            st.profitPartners.clear()
            st.profitPartners.add(
                Account(id = 8001L, name = "حساب أرباح البياع", phone = "", balance = 0.0, folderId = "pf-rada")
            )
            st.customers.clear()
            st.customers.add(
                Account(
                    id = 9002L,
                    name = "بياع المبيعات",
                    phone = "",
                    balance = -10000.0,
                    folderId = "f1",
                    transactions = mutableListOf(
                        AccountTxn(
                            id = "INIT-S",
                            date = "2026-12-20",
                            type = "مبيعات",
                            note = "مبلغ البيع",
                            debit = 0.0,
                            credit = 10000.0,
                            balance = -10000.0,
                            kind = "sales"
                        )
                    )
                )
            )
        }

        val err = StoreRepository.paySellerFromProfitPartnerAccount(
            customerId = 9002L,
            partnerAccountId = 8001L,
            amount = 3000.0,
            note = "سداد من حسابات الأرباح",
            date = "2026-12-23"
        )
        assertNull(err)

        val updatedPartner = StoreRepository.store.value.profitPartners.first { it.id == 8001L }
        assertEquals(-3000.0, updatedPartner.balance, 0.001)
        val partnerTxn = updatedPartner.transactions.last()
        assertEquals(0.0, partnerTxn.debit, 0.001)
        assertEquals(3000.0, partnerTxn.credit, 0.001)
        assertEquals("سداد من حسابات الأرباح", partnerTxn.note)

        val updatedSeller = StoreRepository.store.value.customers.first { it.id == 9002L }
        assertEquals(-7000.0, updatedSeller.balance, 0.001)
        assertEquals(-7000.0, StoreRepository.sellerControlBalance(updatedSeller, "sales"), 0.001)
        val salesTxn = updatedSeller.transactions.last { it.kind == "sales" }
        assertEquals(3000.0, salesTxn.debit, 0.001)
        assertEquals(0.0, salesTxn.credit, 0.001)
        assertEquals("sales", salesTxn.kind)
    }

    @Test
    fun paySellerFromProfitPartnerAccount_rejectsInvalidInputs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.profitPartners.clear()
            st.customers.clear()
            st.customers.add(Account(id = 9003L, name = "بياع", phone = "", balance = 0.0, folderId = "f1"))
        }

        val zeroErr = StoreRepository.paySellerFromProfitPartnerAccount(
            customerId = 9003L,
            partnerAccountId = 9999L,
            amount = 0.0,
            note = "مبلغ صفر"
        )
        org.junit.Assert.assertNotNull(zeroErr)

        val missingPartnerErr = StoreRepository.paySellerFromProfitPartnerAccount(
            customerId = 9003L,
            partnerAccountId = 9999L,
            amount = 500.0,
            note = "حساب غير موجود"
        )
        org.junit.Assert.assertNotNull(missingPartnerErr)
    }
}

