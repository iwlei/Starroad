package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.AccountEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CreditRecommendationEngineTest {
    private fun creditAccount(
        id: Long,
        name: String,
        billingDate: Int,
        repayDate: Int,
        repayDayType: Int = 0,
    ) = AccountEntity(
        id = id,
        name = name,
        type = 2,
        billingDate = billingDate,
        repayDate = repayDate,
        repayDayType = repayDayType,
    )

    @Test
    fun fixedRepayDayBeforeBillingUsesCurrentCycle() {
        val acc = creditAccount(1, "A", billingDate = 5, repayDate = 25)
        // 2026-12-03 -> bill 12-05, due 12-25 => 22 days
        assertEquals(22, CreditRecommendationEngine.interestFreeDays(acc, LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun fixedRepayDayAfterBillingRollsToNextMonth() {
        val acc = creditAccount(1, "A", billingDate = 5, repayDate = 25)
        // 2026-12-27 -> next bill 2027-01-05, due 2027-01-25 => 29 days
        assertEquals(29, CreditRecommendationEngine.interestFreeDays(acc, LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun repayDaysAfterBillingAddsOffsetDays() {
        val acc = creditAccount(1, "A", billingDate = 5, repayDate = 20, repayDayType = 1)
        // 2026-12-27 -> bill 2027-01-05 + 20d = 2027-01-25 => 29 days
        assertEquals(29, CreditRecommendationEngine.interestFreeDays(acc, LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun recommendPicksLongestInterestFreeCreditAccount() {
        val a = creditAccount(1, "A", billingDate = 5, repayDate = 25)
        val b = creditAccount(2, "B", billingDate = 1, repayDate = 20)
        val today = LocalDate.of(2026, 12, 3)
        val rec = CreditRecommendationEngine.recommend(listOf(a, b), today)
        assertEquals(2L, rec?.account?.id)
        assertEquals(48, rec?.interestFreeDays)
    }

    @Test
    fun ignoresNonCreditAndInvalidAccounts() {
        val debit = AccountEntity(id = 1, name = "Debit", type = 1)
        val noRepay = creditAccount(2, "NoRepay", billingDate = 5, repayDate = 0)
        assertNull(CreditRecommendationEngine.recommend(listOf(debit, noRepay), LocalDate.of(2026, 12, 27)))
    }
}