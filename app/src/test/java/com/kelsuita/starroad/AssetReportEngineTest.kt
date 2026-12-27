package com.kelsuita.starroad

import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.domain.AssetReportEngine
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetReportEngineTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    private fun ms(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun assetAndDebtBreakdownsSupportByAccountByTypeAndSliceFolding() {
        val accounts = listOf(
            AccountEntity(id = 1, name = "现金", type = 0, isRecordNetAssets = 1),
            AccountEntity(id = 2, name = "招行卡", type = 1, isRecordNetAssets = 1),
            AccountEntity(id = 3, name = "工行卡", type = 1, isRecordNetAssets = 1),
            AccountEntity(id = 4, name = "招行信用卡", type = 2, isRecordNetAssets = 1),
            AccountEntity(id = 5, name = "花呗", type = 2, isRecordNetAssets = 1),
            AccountEntity(id = 6, name = "不计入账户", type = 0, isRecordNetAssets = 0),
        )
        val balances = mapOf(
            1L to 10_000L,
            2L to 50_000L,
            3L to 30_000L,
            4L to -20_000L,
            5L to -5_000L,
            6L to 999_900L,
        )
        val currencies = mapOf(0 to CurrencyEntity(id = 0, code = "CNY", name = "人民币", rate = 1.0))

        val byAccount = AssetReportEngine.computeAssetBreakdown(
            accounts = accounts,
            balances = balances,
            currencies = currencies,
            baseCurrencyId = 0,
            pendingReimburseAssetsCents = 15_000L,
            byType = false,
            maxSlices = 6,
            otherLabel = "其他",
            pendingReimburseLabel = "待报销",
            typeLabelProvider = { "type_$it" },
        )
        assertEquals(105_000L, byAccount.totalCents)
        assertEquals(4, byAccount.slices.size)
        assertEquals("招行卡", byAccount.slices[0].label)
        assertEquals(50_000L, byAccount.slices[0].amountCents)
        assertTrue(byAccount.slices.any { it.label == "待报销" && it.amountCents == 15_000L })

        val byType = AssetReportEngine.computeAssetBreakdown(
            accounts = accounts,
            balances = balances,
            currencies = currencies,
            baseCurrencyId = 0,
            pendingReimburseAssetsCents = 0L,
            byType = true,
            maxSlices = 6,
            otherLabel = "其他",
            pendingReimburseLabel = "待报销",
            typeLabelProvider = { "type_$it" },
        )
        assertEquals(90_000L, byType.totalCents)
        assertEquals(2, byType.slices.size)
        assertEquals("type_1", byType.slices[0].label)
        assertEquals(80_000L, byType.slices[0].amountCents)

        val debtByAccount = AssetReportEngine.computeDebtBreakdown(
            accounts = accounts,
            balances = balances,
            currencies = currencies,
            baseCurrencyId = 0,
            byType = false,
            maxSlices = 6,
            otherLabel = "其他",
            typeLabelProvider = { "type_$it" },
        )
        assertEquals(25_000L, debtByAccount.totalCents)
        assertEquals(2, debtByAccount.slices.size)
        assertEquals("招行信用卡", debtByAccount.slices[0].label)
        assertEquals(20_000L, debtByAccount.slices[0].amountCents)
    }

    @Test
    fun netAssetsHistoryAnchorsToCurrentNetAssetsMonthlyAndYearly() {
        val accounts = listOf(
            AccountEntity(id = 1, name = "储蓄卡", type = 1, isRecordNetAssets = 1),
        )
        val details = listOf(
            DetailEntity(id = 1, bookId = 1, detailType = 1, amountCents = 100_000L, accountAmountCents = 100_000L, accountId = 1, timeMs = ms(2025, 11, 5)),
            DetailEntity(id = 2, bookId = 1, detailType = 0, amountCents = 20_000L, accountAmountCents = 20_000L, accountId = 1, timeMs = ms(2025, 12, 10)),
            DetailEntity(id = 3, bookId = 1, detailType = 1, amountCents = 50_000L, accountAmountCents = 50_000L, accountId = 1, timeMs = ms(2026, 1, 15)),
        )
        val currencies = mapOf(0 to CurrencyEntity(id = 0, code = "CNY", name = "人民币", rate = 1.0))

        val monthly = AssetReportEngine.computeNetAssetsHistory(
            accounts = accounts,
            currentNetAssetsCents = 130_000L,
            allDetails = details,
            currencies = currencies,
            baseCurrencyId = 0,
            byYear = false,
            nowMs = ms(2026, 1, 20),
            zoneId = zone,
        )
        assertEquals(3, monthly.size)
        assertEquals("2025.11.30", monthly[0].dateLabel)
        assertEquals(100_000L, monthly[0].netAssetsCents)
        assertEquals(100_000L, monthly[0].changeCents)
        assertEquals("2025.12.31", monthly[1].dateLabel)
        assertEquals(80_000L, monthly[1].netAssetsCents)
        assertEquals(-20_000L, monthly[1].changeCents)
        assertEquals("2026.01.20", monthly[2].dateLabel)
        assertEquals(130_000L, monthly[2].netAssetsCents)
        assertEquals(50_000L, monthly[2].changeCents)

        val yearly = AssetReportEngine.computeNetAssetsHistory(
            accounts = accounts,
            currentNetAssetsCents = 130_000L,
            allDetails = details,
            currencies = currencies,
            baseCurrencyId = 0,
            byYear = true,
            nowMs = ms(2026, 1, 20),
            zoneId = zone,
        )
        assertEquals(2, yearly.size)
        assertEquals("2025.12.31", yearly[0].dateLabel)
        assertEquals(80_000L, yearly[0].netAssetsCents)
        assertEquals("2026.01.20", yearly[1].dateLabel)
        assertEquals(130_000L, yearly[1].netAssetsCents)
    }

    @Test
    fun negativeNonCreditAccountRoutesToDebtBreakdown() {
        val accounts = listOf(
            AccountEntity(id = 1, name = "现金", type = 0, isRecordNetAssets = 1),
            AccountEntity(id = 2, name = "储蓄卡", type = 1, isRecordNetAssets = 1),
        )
        val balances = mapOf(1L to -5_000L, 2L to 20_000L)
        val currencies = mapOf(0 to CurrencyEntity(id = 0, code = "CNY", name = "人民币", rate = 1.0))

        val assets = AssetReportEngine.computeAssetBreakdown(
            accounts = accounts,
            balances = balances,
            currencies = currencies,
            baseCurrencyId = 0,
            pendingReimburseAssetsCents = 0L,
            byType = false,
            maxSlices = 6,
            otherLabel = "其他",
            pendingReimburseLabel = "待报销",
            typeLabelProvider = { "type_$it" },
        )
        assertEquals(20_000L, assets.totalCents)
        assertEquals(assets.totalCents, assets.slices.sumOf { it.amountCents })

        val debts = AssetReportEngine.computeDebtBreakdown(
            accounts = accounts,
            balances = balances,
            currencies = currencies,
            baseCurrencyId = 0,
            byType = false,
            maxSlices = 6,
            otherLabel = "其他",
            typeLabelProvider = { "type_$it" },
        )
        assertEquals(5_000L, debts.totalCents)
        assertEquals(debts.totalCents, debts.slices.sumOf { it.amountCents })
        assertEquals("现金", debts.slices[0].label)
    }

    @Test
    fun netAssetsHistoryModelsPendingAndSettledReimbursementByDate() {
        val accounts = listOf(
            AccountEntity(id = 1, name = "储蓄卡", type = 1, isRecordNetAssets = 1),
        )
        // Nov: +1000 income (balance 1000, net 1000)
        // Dec: -100 pending expense bx=1 (balance 900 + pending 100 = net 1000, Nov stays 1000!)
        // Jan: -200 reimbursable expense bx=2 settled in Feb (+200 receipt bx=2) -> net stays 1000 across Dec/Jan/Feb
        val details = listOf(
            DetailEntity(id = 1, bookId = 1, detailType = 1, amountCents = 100_000L, accountAmountCents = 100_000L, accountId = 1, timeMs = ms(2025, 11, 5)),
            DetailEntity(id = 2, bookId = 1, detailType = 0, bx = 1, amountCents = 10_000L, accountAmountCents = 10_000L, accountId = 1, timeMs = ms(2025, 12, 10)),
            DetailEntity(id = 3, bookId = 1, detailType = 0, bx = 2, linkId = 99L, amountCents = 20_000L, accountAmountCents = 20_000L, accountId = 1, timeMs = ms(2026, 1, 10)),
            DetailEntity(id = 4, bookId = 1, detailType = 1, bx = 2, linkId = 99L, amountCents = 20_000L, accountAmountCents = 20_000L, accountId = 1, timeMs = ms(2026, 2, 5)),
        )
        val currencies = mapOf(0 to CurrencyEntity(id = 0, code = "CNY", name = "人民币", rate = 1.0))

        // Account balance = 1000 - 100 - 200 + 200 = 900; pending = 100; currentNetAssets = 1000
        val monthly = AssetReportEngine.computeNetAssetsHistory(
            accounts = accounts,
            currentNetAssetsCents = 100_000L,
            allDetails = details,
            currencies = currencies,
            baseCurrencyId = 0,
            byYear = false,
            includePendingReimbursement = true,
            nowMs = ms(2026, 2, 20),
            zoneId = zone,
        )
        assertEquals(4, monthly.size)
        assertEquals(100_000L, monthly[0].netAssetsCents) // Nov
        assertEquals(100_000L, monthly[1].netAssetsCents) // Dec (no phantom jump)
        assertEquals(0L, monthly[1].changeCents)
        assertEquals(100_000L, monthly[2].netAssetsCents) // Jan (pending covered)
        assertEquals(0L, monthly[2].changeCents)
        assertEquals(100_000L, monthly[3].netAssetsCents) // Feb (settled cleanly)
        assertEquals(0L, monthly[3].changeCents)
    }
}
