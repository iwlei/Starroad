package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AssetPieSlice(
    val label: String,
    val amountCents: Long,
    val share: Float,
)

data class AssetBreakdown(
    val totalCents: Long,
    val slices: List<AssetPieSlice>,
)

data class NetAssetHistoryPoint(
    val dateLabel: String,
    val chartAxisLabel: String,
    val tooltipPeriodLabel: String,
    val changeCents: Long,
    val netAssetsCents: Long,
)

/**
 * Pure domain calculators for the Xiaoxing-aligned Asset Report (`AssetReportPage`):
 * - Asset composition pie breakdown (by account or by account type, optional pending reimbursement).
 * - Debt composition pie breakdown (by account or by account type).
 * - Monthly / yearly net-assets trend & historical period delta table anchored to current net assets.
 */
object AssetReportEngine {
    private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    fun computeAssetBreakdown(
        accounts: List<AccountEntity>,
        balances: Map<Long, Long>,
        currencies: Map<Int, CurrencyEntity>,
        baseCurrencyId: Int,
        pendingReimburseAssetsCents: Long,
        byType: Boolean,
        maxSlices: Int,
        otherLabel: String,
        pendingReimburseLabel: String,
        typeLabelProvider: (Int) -> String,
    ): AssetBreakdown {
        val baseRate = currencies[baseCurrencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
        var totalAssets = 0L
        val rawSlices = mutableListOf<Pair<String, Long>>()
        val byTypeMap = LinkedHashMap<Int, Long>()

        for (a in accounts) {
            if (a.isDeleted != 0 || a.isRecordNetAssets == 0) continue
            val raw = balances[a.id] ?: 0L
            val baseBal = if (a.currencyId == baseCurrencyId || currencies.isEmpty()) {
                raw
            } else {
                val accRate = currencies[a.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
                Money.convert(raw, accRate, baseRate)
            }
            if (baseBal >= 0L || (a.type != 2 && a.type != 7)) {
                totalAssets += baseBal
                if (byType) {
                    byTypeMap[a.type] = (byTypeMap[a.type] ?: 0L) + baseBal
                } else if (baseBal > 0L) {
                    rawSlices += a.name to baseBal
                }
            }
        }
        if (byType) {
            for ((type, sum) in byTypeMap) {
                if (sum > 0L) rawSlices += typeLabelProvider(type) to sum
            }
        }
        if (pendingReimburseAssetsCents > 0L) {
            totalAssets += pendingReimburseAssetsCents
            rawSlices += pendingReimburseLabel to pendingReimburseAssetsCents
        }
        return AssetBreakdown(
            totalCents = totalAssets,
            slices = foldTopSlices(rawSlices, maxSlices.coerceIn(5, 10), otherLabel),
        )
    }

    fun computeDebtBreakdown(
        accounts: List<AccountEntity>,
        balances: Map<Long, Long>,
        currencies: Map<Int, CurrencyEntity>,
        baseCurrencyId: Int,
        byType: Boolean,
        maxSlices: Int,
        otherLabel: String,
        typeLabelProvider: (Int) -> String,
    ): AssetBreakdown {
        val baseRate = currencies[baseCurrencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
        var totalDebt = 0L
        val rawSlices = mutableListOf<Pair<String, Long>>()
        val byTypeMap = LinkedHashMap<Int, Long>()

        for (a in accounts) {
            if (a.isDeleted != 0 || a.isRecordNetAssets == 0) continue
            val raw = balances[a.id] ?: 0L
            val baseBal = if (a.currencyId == baseCurrencyId || currencies.isEmpty()) {
                raw
            } else {
                val accRate = currencies[a.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
                Money.convert(raw, accRate, baseRate)
            }
            if (baseBal < 0L && (a.type == 2 || a.type == 7)) {
                val debt = -baseBal
                totalDebt += debt
                if (byType) {
                    byTypeMap[a.type] = (byTypeMap[a.type] ?: 0L) + debt
                } else {
                    rawSlices += a.name to debt
                }
            }
        }
        if (byType) {
            for ((type, sum) in byTypeMap) {
                if (sum > 0L) rawSlices += typeLabelProvider(type) to sum
            }
        }
        return AssetBreakdown(
            totalCents = totalDebt,
            slices = foldTopSlices(rawSlices, maxSlices.coerceIn(5, 10), otherLabel),
        )
    }

    /**
     * Computes chronological monthly or yearly net-assets history from the earliest active detail
     * affecting net-asset accounts up to [nowMs], anchored to [currentNetAssetsCents].
     */
    fun computeNetAssetsHistory(
        accounts: List<AccountEntity>,
        currentNetAssetsCents: Long,
        allDetails: List<DetailEntity>,
        currencies: Map<Int, CurrencyEntity>,
        baseCurrencyId: Int,
        byYear: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<NetAssetHistoryPoint> {
        val included = accounts
            .filter { it.isDeleted == 0 && it.isRecordNetAssets != 0 }
            .associateBy { it.id }
        val baseRate = currencies[baseCurrencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()

        var minDate: LocalDate? = null
        val monthDeltas = HashMap<YearMonth, Long>()
        val yearDeltas = HashMap<Int, Long>()

        for (d in allDetails) {
            if (d.isDeleted != 0 || d.isPre != 0) continue
            val acc1 = included[d.accountId]
            val acc2 = if (d.detailType in 2..3) included[d.account2Id] else null
            if (acc1 == null && acc2 == null) continue

            val dDate = Instant.ofEpochMilli(d.timeMs).atZone(zoneId).toLocalDate()
            if (dDate.isAfter(today)) continue
            if (minDate == null || dDate.isBefore(minDate)) minDate = dDate

            var deltaBase = 0L
            if (acc1 != null) {
                val acc1Rate = currencies[acc1.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
                val amtBase = if (acc1.currencyId == baseCurrencyId || currencies.isEmpty()) {
                    d.accountAmountCents
                } else {
                    Money.convert(d.accountAmountCents, acc1Rate, baseRate)
                }
                deltaBase += when (d.detailType) {
                    1, 4 -> amtBase
                    0, 2, 3 -> -amtBase
                    else -> 0L
                }
            }
            if (acc2 != null) {
                val acc2Rate = currencies[acc2.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
                val amt2Base = if (acc2.currencyId == baseCurrencyId || currencies.isEmpty()) {
                    d.accountAmount2Cents
                } else {
                    Money.convert(d.accountAmount2Cents, acc2Rate, baseRate)
                }
                deltaBase += amt2Base
            }

            val ym = YearMonth.from(dDate)
            monthDeltas[ym] = (monthDeltas[ym] ?: 0L) + deltaBase
            yearDeltas[dDate.year] = (yearDeltas[dDate.year] ?: 0L) + deltaBase
        }

        val earliest = minDate ?: return emptyList()

        if (byYear) {
            val startYear = earliest.year
            val endYear = today.year
            val years = (startYear..endYear).toList()
            val netByIdx = LongArray(years.size)
            val changeByIdx = LongArray(years.size)
            var running = currentNetAssetsCents
            for (i in years.lastIndex downTo 0) {
                val y = years[i]
                val change = yearDeltas[y] ?: 0L
                netByIdx[i] = running
                changeByIdx[i] = change
                running -= change
            }
            return years.mapIndexed { idx, y ->
                val endDate = if (y == today.year) today else LocalDate.of(y, 12, 31)
                NetAssetHistoryPoint(
                    dateLabel = endDate.format(DATE_FMT),
                    chartAxisLabel = "${y}年",
                    tooltipPeriodLabel = "${y}年",
                    changeCents = changeByIdx[idx],
                    netAssetsCents = netByIdx[idx],
                )
            }
        } else {
            val startYm = YearMonth.from(earliest)
            val endYm = YearMonth.from(today)
            val months = mutableListOf<YearMonth>()
            var cursor = startYm
            while (!cursor.isAfter(endYm)) {
                months += cursor
                cursor = cursor.plusMonths(1)
            }
            val netByIdx = LongArray(months.size)
            val changeByIdx = LongArray(months.size)
            var running = currentNetAssetsCents
            for (i in months.lastIndex downTo 0) {
                val ym = months[i]
                val change = monthDeltas[ym] ?: 0L
                netByIdx[i] = running
                changeByIdx[i] = change
                running -= change
            }
            return months.mapIndexed { idx, ym ->
                val endDate = if (ym == endYm) today else ym.atEndOfMonth()
                NetAssetHistoryPoint(
                    dateLabel = endDate.format(DATE_FMT),
                    chartAxisLabel = "${ym.monthValue}月",
                    tooltipPeriodLabel = "${ym.year}年${ym.monthValue}月",
                    changeCents = changeByIdx[idx],
                    netAssetsCents = netByIdx[idx],
                )
            }
        }
    }

    private fun foldTopSlices(
        raw: List<Pair<String, Long>>,
        maxSlices: Int,
        otherLabel: String,
    ): List<AssetPieSlice> {
        val sorted = raw.filter { it.second > 0L }.sortedByDescending { it.second }
        if (sorted.isEmpty()) return emptyList()
        val total = sorted.sumOf { it.second }.coerceAtLeast(1L)
        val collapsed = if (sorted.size <= maxSlices) {
            sorted
        } else {
            val keep = (maxSlices - 1).coerceAtLeast(1)
            val head = sorted.take(keep)
            val tailSum = sorted.drop(keep).sumOf { it.second }
            if (tailSum > 0L) head + (otherLabel to tailSum) else head
        }
        return collapsed.map { (label, amount) ->
            AssetPieSlice(
                label = label,
                amountCents = amount,
                share = (amount.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f),
            )
        }
    }
}
