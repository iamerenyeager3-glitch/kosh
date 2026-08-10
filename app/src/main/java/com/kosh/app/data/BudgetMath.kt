package com.kosh.app.data

import kotlin.math.abs

/** Progress of a savings pot: manual deposits + amounts committed via linked transactions. */
data class BudgetProgress(
    val savedPaise: Long,
    val linkedPaise: Long
) {
    val total: Long get() = savedPaise + linkedPaise
    fun pct(target: Long): Float = if (target > 0) total.toFloat() / target else 0f
}

fun budgetProgress(budget: Budget, txs: List<Transaction>): BudgetProgress {
    val linked = txs.filter { it.budgetId == budget.id }.sumOf { abs(it.amountPaise) }
    return BudgetProgress(budget.savedPaise, linked)
}
