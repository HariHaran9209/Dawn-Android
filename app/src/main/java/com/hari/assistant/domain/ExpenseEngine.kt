package com.hari.assistant.domain

import com.hari.assistant.model.ExpenseCategory
import com.hari.assistant.model.ExpenseConfig
import com.hari.assistant.model.ExpenseEntry
import com.hari.assistant.model.ExpenseEntryType
import com.hari.assistant.model.FollowUpAppData
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class CategorySpendSummary(
    val category: ExpenseCategory,
    val amount: Double,
)

data class SourceIncomeSummary(
    val source: String,
    val amount: Double,
)

data class ExpenseSummary(
    val monthKey: String,
    val availableBalance: Double,
    val totalReceivedAllTime: Double,
    val totalSpentAllTime: Double,
    val monthReceived: Double,
    val monthSpent: Double,
    val monthNet: Double,
    val todaySpent: Double,
    val dadAllowanceThisMonth: Double,
    val categorySpend: List<CategorySpendSummary>,
    val sourceIncome: List<SourceIncomeSummary>,
    val availableMoneySources: List<String>,
)

object ExpenseEngine {

    private val indiaLocale = Locale("en", "IN")

    fun formatRupees(amount: Double): String {
        val rounded = (abs(amount) * 100.0).roundToLong() / 100.0
        val fmt = NumberFormat.getNumberInstance(indiaLocale)
        if (rounded % 1.0 == 0.0) {
            fmt.minimumFractionDigits = 0
            fmt.maximumFractionDigits = 0
        } else {
            fmt.minimumFractionDigits = 2
            fmt.maximumFractionDigits = 2
        }
        val sign = if (amount < 0.0) "-" else ""
        return "${sign}₹${fmt.format(rounded)}"
    }

    fun getDadAllowanceIdForMonth(monthKey: String): String = "exp_dad_$monthKey"

    fun createDefaultExpenseConfig(monthKey: String): ExpenseConfig = ExpenseConfig(
        monthlyDadAllowance = 1000.0,
        dadAllowanceEnabled = true,
        creditedMonths = listOf(monthKey),
    )

    fun createMonthlyDadEntry(monthKey: String, amount: Double): ExpenseEntry {
        val millis = runCatching {
            LocalDate.parse("$monthKey-01")
                .atTime(8, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrElse { System.currentTimeMillis() }

        return ExpenseEntry(
            id = getDadAllowanceIdForMonth(monthKey),
            type = ExpenseEntryType.INCOME,
            amount = amount,
            title = "Monthly Allowance from Dad",
            moneySource = "Dad (Constant Monthly)",
            category = ExpenseCategory.OTHER,
            dateIso = "$monthKey-01",
            monthKey = monthKey,
            note = "Constant monthly allowance from Dad",
            isConstantMonthly = true,
            createdAtEpochMillis = millis,
        )
    }

    fun ensureMonthlyDadAllowance(
        data: FollowUpAppData,
        today: LocalDate = LocalDate.now(),
    ): FollowUpAppData {
        val monthKey = today.toString().take(7)
        val cfg = data.expenseConfig
        if (!cfg.dadAllowanceEnabled || cfg.monthlyDadAllowance <= 0.0) return data

        val dadId = getDadAllowanceIdForMonth(monthKey)
        val alreadyCredited = cfg.creditedMonths.contains(monthKey) ||
            data.expenseEntries.any { it.id == dadId }
        if (alreadyCredited) {
            return if (!cfg.creditedMonths.contains(monthKey)) {
                data.copy(
                    expenseConfig = cfg.copy(
                        creditedMonths = (cfg.creditedMonths + monthKey).distinct().sorted(),
                    ),
                )
            } else {
                data
            }
        }

        val entry = createMonthlyDadEntry(monthKey, cfg.monthlyDadAllowance)
        return data.copy(
            expenseConfig = cfg.copy(
                creditedMonths = (cfg.creditedMonths + monthKey).distinct().sorted(),
            ),
            expenseEntries = listOf(entry) + data.expenseEntries,
        )
    }

    fun computeExpenseSummary(
        entries: List<ExpenseEntry>,
        monthKey: String,
        todayIso: String = LocalDate.now().toString(),
    ): ExpenseSummary {
        val totalReceived = entries.filter { it.type == ExpenseEntryType.INCOME }.sumOf { it.amount }
        val totalSpent = entries.filter { it.type == ExpenseEntryType.EXPENSE }.sumOf { it.amount }
        val availableBalance = ((totalReceived - totalSpent) * 100.0).roundToLong() / 100.0

        val monthEntries = entries.filter { it.monthKey.ifBlank { it.dateIso.take(7) } == monthKey }
        val monthReceived = monthEntries.filter { it.type == ExpenseEntryType.INCOME }.sumOf { it.amount }
        val monthSpent = monthEntries.filter { it.type == ExpenseEntryType.EXPENSE }.sumOf { it.amount }
        val todaySpent = entries.filter { it.type == ExpenseEntryType.EXPENSE && it.dateIso == todayIso }.sumOf { it.amount }

        val dadAllowance = monthEntries
            .firstOrNull {
                it.type == ExpenseEntryType.INCOME &&
                    (it.id == getDadAllowanceIdForMonth(monthKey) ||
                        it.moneySource.contains("dad", ignoreCase = true))
            }
            ?.amount ?: 0.0

        val catTotals = mutableMapOf<ExpenseCategory, Double>()
        for (e in monthEntries) {
            if (e.type != ExpenseEntryType.EXPENSE) continue
            catTotals[e.category] = (catTotals[e.category] ?: 0.0) + e.amount
        }
        val categorySpend = ExpenseCategory.entries
            .map { cat ->
                CategorySpendSummary(
                    category = cat,
                    amount = ((catTotals[cat] ?: 0.0) * 100.0).roundToLong() / 100.0,
                )
            }
            .filter { it.amount > 0.0 }
            .sortedByDescending { it.amount }

        val srcTotals = mutableMapOf<String, Double>()
        val sourcePool = linkedSetOf("Dad (Monthly ₹1,000)", "Cash in Hand")
        for (e in entries) {
            if (e.type == ExpenseEntryType.INCOME && e.moneySource.isNotBlank()) {
                sourcePool.add(e.moneySource.trim())
            }
        }
        for (e in monthEntries) {
            if (e.type == ExpenseEntryType.INCOME) {
                val key = e.moneySource.trim().ifBlank { "Unspecified Source" }
                srcTotals[key] = (srcTotals[key] ?: 0.0) + e.amount
            }
        }
        val sourceIncome = srcTotals.entries
            .map { SourceIncomeSummary(it.key, (it.value * 100.0).roundToLong() / 100.0) }
            .sortedByDescending { it.amount }

        return ExpenseSummary(
            monthKey = monthKey,
            availableBalance = availableBalance,
            totalReceivedAllTime = totalReceived,
            totalSpentAllTime = totalSpent,
            monthReceived = monthReceived,
            monthSpent = monthSpent,
            monthNet = ((monthReceived - monthSpent) * 100.0).roundToLong() / 100.0,
            todaySpent = todaySpent,
            dadAllowanceThisMonth = dadAllowance,
            categorySpend = categorySpend,
            sourceIncome = sourceIncome,
            availableMoneySources = sourcePool.toList(),
        )
    }
}
