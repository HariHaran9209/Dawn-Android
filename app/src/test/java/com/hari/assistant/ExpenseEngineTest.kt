package com.hari.assistant

import com.hari.assistant.domain.ExpenseEngine
import com.hari.assistant.domain.SeedDataFactory
import com.hari.assistant.model.ExpenseCategory
import com.hari.assistant.model.ExpenseEntry
import com.hari.assistant.model.ExpenseEntryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpenseEngineTest {

    @Test
    fun constantMonthlyDadAllowanceCreditsOncePerMonthAndComputesBalances() {
        val decDate = LocalDate.of(2026, 12, 15)
        val dec = SeedDataFactory.createDefaultData(decDate)
        assertEquals(1000.0, dec.expenseConfig.monthlyDadAllowance, 0.01)
        assertEquals(1, dec.expenseEntries.size)
        assertEquals("exp_dad_2026-12", dec.expenseEntries.first().id)

        // Calling again in Dec does not duplicate
        val decAgain = ExpenseEngine.ensureMonthlyDadAllowance(dec, LocalDate.of(2026, 12, 22))
        assertEquals(1, decAgain.expenseEntries.size)

        // Next month credits another 1000
        val jan = ExpenseEngine.ensureMonthlyDadAllowance(decAgain, LocalDate.of(2027, 1, 1))
        assertEquals(2, jan.expenseEntries.size)
        assertTrue(jan.expenseEntries.any { it.id == "exp_dad_2027-01" && it.amount == 1000.0 })

        val updated = jan.copy(
            expenseEntries = listOf(
                ExpenseEntry(
                    id = "inc_1",
                    type = ExpenseEntryType.INCOME,
                    amount = 200.0,
                    title = "Cashback",
                    moneySource = "Cashback / Refund",
                    dateIso = "2027-01-03",
                    monthKey = "2027-01",
                ),
                ExpenseEntry(
                    id = "exp_movie",
                    type = ExpenseEntryType.EXPENSE,
                    amount = 250.0,
                    title = "Movies",
                    moneySource = "Dad (Constant Monthly)",
                    category = ExpenseCategory.MOVIES_FUN,
                    dateIso = "2027-01-03",
                    monthKey = "2027-01",
                ),
            ) + jan.expenseEntries,
        )

        val summary = ExpenseEngine.computeExpenseSummary(updated.expenseEntries, "2027-01", "2027-01-03")
        assertEquals(2200.0, summary.totalReceivedAllTime, 0.01)
        assertEquals(250.0, summary.totalSpentAllTime, 0.01)
        assertEquals(1950.0, summary.availableBalance, 0.01)
        assertEquals(1200.0, summary.monthReceived, 0.01)
        assertEquals(250.0, summary.monthSpent, 0.01)
        assertEquals("₹1,950", ExpenseEngine.formatRupees(summary.availableBalance))
    }
}
