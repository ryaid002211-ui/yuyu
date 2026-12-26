package com.example

import com.example.data.SellerSaudiPurchaseInvoice
import com.example.data.StoreRepository
import com.example.data.YafaceJsonCodec
import com.example.data.createSeedStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SellerSaudiSplitTest {

    @Test
    fun calcSellerSaudiSplitMatchesUserExampleExactly() {
        val result = StoreRepository.calcSellerSaudiSplit(
            oldTotal = 200_000.0,
            oldRate = 140.0,
            suppliedSar = 1_000.0,
            sellerBuyRate = 410.0,
            exchangeBuyRate = 420.0
        )

        assertEquals(200_000.0, result.oldTotal, 0.0001)
        assertEquals(1428.571428, result.totalSar, 0.001)
        assertEquals(1_000.0, result.suppliedSar, 0.0001)
        assertEquals(428.571428, result.remainingSar, 0.001)
        assertEquals(410_000.0, result.suppliedNewCost, 0.001)
        assertEquals(180_000.0, result.remainingNewCost, 0.001)
        assertEquals(590_000.0, result.totalNewCost, 0.001)
        assertEquals(413.0, result.effectiveNewRate, 0.0001)
    }

    @Test
    fun calcSellerSaudiSplitHandlesEdgeCases() {
        val allFromExchange = StoreRepository.calcSellerSaudiSplit(
            oldTotal = 140_000.0,
            oldRate = 140.0,
            suppliedSar = 0.0,
            sellerBuyRate = 410.0,
            exchangeBuyRate = 420.0
        )
        assertEquals(1000.0, allFromExchange.remainingSar, 0.0001)
        assertEquals(420.0, allFromExchange.effectiveNewRate, 0.0001)

        val suppliedExceedsTotal = StoreRepository.calcSellerSaudiSplit(
            oldTotal = 140_000.0,
            oldRate = 140.0,
            suppliedSar = 1_500.0,
            sellerBuyRate = 410.0,
            exchangeBuyRate = 420.0
        )
        assertEquals(0.0, suppliedExceedsTotal.remainingSar, 0.0001)
        assertEquals(410.0, suppliedExceedsTotal.effectiveNewRate, 0.0001)

        val zeroOldRate = StoreRepository.calcSellerSaudiSplit(
            oldTotal = 140_000.0,
            oldRate = 0.0,
            suppliedSar = 0.0,
            sellerBuyRate = 410.0,
            exchangeBuyRate = 420.0
        )
        assertEquals(0.0, zeroOldRate.totalSar, 0.0001)
        assertEquals(0.0, zeroOldRate.effectiveNewRate, 0.0001)
    }

    @Test
    fun jsonCodecRoundTripsSellerSaudiInvoices() {
        val store = createSeedStore()
        val invoice = SellerSaudiPurchaseInvoice(
            id = "SSI-TEST1",
            date = "2026-12-26",
            groupId = "GRP-1",
            groupName = "أسبوع 1",
            groupStart = "2026-12-20",
            groupEnd = "2026-12-26",
            sellerId = 42L,
            sellerName = "أحمد البياع",
            oldTotal = 200_000.0,
            oldRate = 140.0,
            totalSar = 1428.571,
            suppliedSar = 1_000.0,
            sellerBuyRate = 410.0,
            suppliedBoxId = 1L,
            suppliedBoxName = "صرافة النجم",
            remainingSar = 428.571,
            exchangeBuyRate = 420.0,
            exchangeBoxId = 2L,
            exchangeBoxName = "صرافة الأمل",
            totalNewCost = 590_000.0,
            effectiveNewRate = 413.0
        )
        store.sellerSaudiInvoices.add(invoice)

        val encoded = YafaceJsonCodec.encode(store)
        val decoded = YafaceJsonCodec.decode(encoded)

        assertEquals(1, decoded.sellerSaudiInvoices.size)
        val saved = decoded.sellerSaudiInvoices.first()
        assertEquals("SSI-TEST1", saved.id)
        assertEquals("GRP-1", saved.groupId)
        assertEquals(42L, saved.sellerId)
        assertEquals("أحمد البياع", saved.sellerName)
        assertEquals(200_000.0, saved.oldTotal, 0.001)
        assertEquals(140.0, saved.oldRate, 0.001)
        assertEquals(1_000.0, saved.suppliedSar, 0.001)
        assertEquals(410.0, saved.sellerBuyRate, 0.001)
        assertEquals("صرافة النجم", saved.suppliedBoxName)
        assertEquals(420.0, saved.exchangeBuyRate, 0.001)
        assertEquals("صرافة الأمل", saved.exchangeBoxName)
        assertEquals(413.0, saved.effectiveNewRate, 0.001)
    }
}
