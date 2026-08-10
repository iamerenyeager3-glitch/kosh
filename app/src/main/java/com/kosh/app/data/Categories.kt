package com.kosh.app.data

/** Fixed category taxonomy. Ids are stored on transactions. */
data class Category(
    val id: String,
    val label: String,
    val emoji: String,
    val hexColor: String
)

object Categories {
    const val GROCERIES = "groceries"
    const val FOOD = "food"
    const val TRANSPORT = "transport"
    const val SHOPPING = "shopping"
    const val BILLS = "bills"
    const val SUBSCRIPTIONS = "subscriptions"
    const val ENTERTAINMENT = "entertainment"
    const val HEALTH = "health"
    const val TRAVEL = "travel"
    const val EDUCATION = "education"
    const val INCOME = "income"
    const val OTHER = "other"

    val ALL: List<Category> = listOf(
        Category(GROCERIES, "Groceries", "🛒", "#2E9E6B"),
        Category(FOOD, "Food & Dining", "🍜", "#E86F3C"),
        Category(TRANSPORT, "Transport", "🚕", "#3D7FD4"),
        Category(SHOPPING, "Shopping", "🛍️", "#B05BC3"),
        Category(BILLS, "Bills & Utilities", "🧾", "#9AA53A"),
        Category(SUBSCRIPTIONS, "Subscriptions", "🔁", "#5B7C99"),
        Category(ENTERTAINMENT, "Entertainment", "🎬", "#D4579B"),
        Category(HEALTH, "Health", "💊", "#2FA8A0"),
        Category(TRAVEL, "Travel", "✈️", "#4A90D9"),
        Category(EDUCATION, "Education", "📚", "#8A6FE8"),
        Category(INCOME, "Income", "💰", "#1E9E5A"),
        Category(OTHER, "Other", "📦", "#7A8699")
    )

    private val byId: Map<String, Category> = ALL.associateBy { it.id }

    fun label(id: String): String = byId[id]?.label ?: "Other"
    fun emoji(id: String): String = byId[id]?.emoji ?: "📦"
    fun colorHex(id: String): String = byId[id]?.hexColor ?: "#7A8699"
    fun isIncome(id: String): Boolean = id == INCOME
}
