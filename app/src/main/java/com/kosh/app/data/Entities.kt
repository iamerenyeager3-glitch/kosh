package com.kosh.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single account the user tracks (bank, card, cash, loan...).
 * Balances are stored in paise (1/100 of the display unit) as Long.
 */
@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = AccountType.CHECKING,
    val balancePaise: Long = 0,
    val includeInNetWorth: Boolean = true,
    val iconEmoji: String = "🏦",
    val colorHex: String = "#0E7C66",
    val sortOrder: Int = 0
)

object AccountType {
    const val CHECKING = "CHECKING"
    const val SAVINGS = "SAVINGS"
    const val CREDIT_CARD = "CREDIT_CARD"
    const val INVESTMENT = "INVESTMENT"
    const val CASH = "CASH"
    const val LOAN = "LOAN"

    val ALL = listOf(CHECKING, SAVINGS, CREDIT_CARD, INVESTMENT, CASH, LOAN)

    /** Types that add to your net worth (assets). */
    val ASSETS = setOf(CHECKING, SAVINGS, INVESTMENT, CASH)

    fun label(type: String): String = when (type) {
        CHECKING -> "Checking"
        SAVINGS -> "Savings"
        CREDIT_CARD -> "Credit Card"
        INVESTMENT -> "Investment"
        CASH -> "Cash"
        LOAN -> "Loan"
        else -> "Account"
    }

    fun emoji(type: String): String = when (type) {
        CHECKING -> "🏦"
        SAVINGS -> "🐷"
        CREDIT_CARD -> "💳"
        INVESTMENT -> "📈"
        CASH -> "💵"
        LOAN -> "🏛️"
        else -> "🏦"
    }
}

/** A single money movement. Negative amount = money out, positive = money in. */
@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long? = null,
    val title: String,
    val amountPaise: Long,
    val categoryId: String = Categories.OTHER,
    val epochDay: Long,
    val note: String? = null,
    val budgetId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** A subscription / recurring charge. */
@Entity(tableName = "recurring_charges")
data class RecurringCharge(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountPaise: Long,
    val frequency: String = Frequency.MONTHLY,
    val categoryId: String = Categories.SUBSCRIPTIONS,
    val iconEmoji: String = "🔁",
    val active: Boolean = true,
    val nextDueEpochDay: Long? = null,
    val autoAdd: Boolean = false,
    val accountId: Long? = null
)

object Frequency {
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
    val ALL = listOf(WEEKLY, MONTHLY, YEARLY)

    fun label(f: String): String = when (f) {
        WEEKLY -> "Weekly"
        MONTHLY -> "Monthly"
        YEARLY -> "Yearly"
        else -> "Monthly"
    }

    /** Approximate monthly-equivalent multiplier. */
    fun monthlyMultiplier(f: String): Double = when (f) {
        WEEKLY -> 52.0 / 12.0
        YEARLY -> 1.0 / 12.0
        else -> 1.0
    }
}

/** A savings pot / goal budget (e.g. "Trip to Italy"). */
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconEmoji: String = "🎯",
    val targetPaise: Long = 0,
    val savedPaise: Long = 0,
    val sortOrder: Int = 0
)

/** A learned rule: a keyword in a transaction title maps to a category. */
@Entity(tableName = "category_rules")
data class CategoryRule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val categoryId: String,
    val uses: Int = 1
)

/** Monthly snapshot of net worth, used for trend + delta. */
@Entity(tableName = "net_worth_snapshots")
data class NetWorthSnapshot(
    @PrimaryKey val monthKey: String,
    val valuePaise: Long,
    val takenAt: Long = System.currentTimeMillis()
)

/** A single key/value preference. */
@Entity(tableName = "settings")
data class Setting(
    @PrimaryKey val settingKey: String,
    val value: String
)

object SettingKeys {
    const val CURRENCY = "currency"
    const val USER_NAME = "name"
    const val THEME_MODE = "theme_mode"
    const val ACCENT = "accent"
    const val ONBOARDED = "onboarded"
}

/** Monthly income / expense / savings targets. */
@Entity(tableName = "monthly_plan")
data class MonthlyPlan(
    @PrimaryKey val id: Int = 1,
    val incomeTargetPaise: Long = 0,
    val expenseTargetPaise: Long = 0,
    val savingsTargetPaise: Long = 0
)
