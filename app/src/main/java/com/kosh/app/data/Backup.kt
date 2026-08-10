package com.kosh.app.data

import org.json.JSONArray
import org.json.JSONObject

/** JSON converters for Kosh backups. Uses only org.json, which ships with Android. */

internal suspend fun JSONArray.forEachItem(block: suspend (JSONObject) -> Unit) {
    for (i in 0 until length()) block(getJSONObject(i))
}

fun Account.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("type", type)
    put("balancePaise", balancePaise)
    put("includeInNetWorth", includeInNetWorth)
    put("iconEmoji", iconEmoji)
    put("colorHex", colorHex)
    put("sortOrder", sortOrder)
}

fun JSONObject.toAccount() = Account(
    id = optLong("id"),
    name = optString("name"),
    type = optString("type", AccountType.CHECKING),
    balancePaise = optLong("balancePaise"),
    includeInNetWorth = optBoolean("includeInNetWorth", true),
    iconEmoji = optString("iconEmoji", "🏦"),
    colorHex = optString("colorHex", "#0E7C66"),
    sortOrder = optInt("sortOrder")
)

fun Transaction.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("accountId", accountId ?: JSONObject.NULL)
    put("title", title)
    put("amountPaise", amountPaise)
    put("categoryId", categoryId)
    put("epochDay", epochDay)
    put("note", note ?: JSONObject.NULL)
    put("budgetId", budgetId ?: JSONObject.NULL)
    put("createdAt", createdAt)
}

fun JSONObject.toTransaction() = Transaction(
    id = optLong("id"),
    accountId = if (isNull("accountId")) null else optLong("accountId"),
    title = optString("title"),
    amountPaise = optLong("amountPaise"),
    categoryId = optString("categoryId", Categories.OTHER),
    epochDay = optLong("epochDay"),
    note = optString("note").takeIf { !isNull("note") && it.isNotBlank() },
    budgetId = if (isNull("budgetId")) null else optLong("budgetId"),
    createdAt = optLong("createdAt", System.currentTimeMillis())
)

fun RecurringCharge.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("amountPaise", amountPaise)
    put("frequency", frequency)
    put("categoryId", categoryId)
    put("iconEmoji", iconEmoji)
    put("active", active)
    put("nextDueEpochDay", nextDueEpochDay ?: JSONObject.NULL)
    put("autoAdd", autoAdd)
    put("accountId", accountId ?: JSONObject.NULL)
}

fun JSONObject.toRecurringCharge() = RecurringCharge(
    id = optLong("id"),
    title = optString("title"),
    amountPaise = optLong("amountPaise"),
    frequency = optString("frequency", Frequency.MONTHLY),
    categoryId = optString("categoryId", Categories.SUBSCRIPTIONS),
    iconEmoji = optString("iconEmoji", "🔁"),
    active = optBoolean("active", true),
    nextDueEpochDay = optLong("nextDueEpochDay").let { if (isNull("nextDueEpochDay")) null else it },
    autoAdd = optBoolean("autoAdd", false),
    accountId = optLong("accountId").let { if (isNull("accountId")) null else it }
)

fun Budget.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("iconEmoji", iconEmoji)
    put("targetPaise", targetPaise)
    put("savedPaise", savedPaise)
    put("sortOrder", sortOrder)
}

fun JSONObject.toBudget() = Budget(
    id = optLong("id"),
    name = optString("name"),
    iconEmoji = optString("iconEmoji", "🎯"),
    targetPaise = optLong("targetPaise"),
    savedPaise = optLong("savedPaise"),
    sortOrder = optInt("sortOrder")
)

fun CategoryRule.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("keyword", keyword)
    put("categoryId", categoryId)
    put("uses", uses)
}

fun JSONObject.toCategoryRule() = CategoryRule(
    id = optLong("id"),
    keyword = optString("keyword"),
    categoryId = optString("categoryId"),
    uses = optInt("uses", 1)
)

fun NetWorthSnapshot.toJson(): JSONObject = JSONObject().apply {
    put("monthKey", monthKey)
    put("valuePaise", valuePaise)
    put("takenAt", takenAt)
}

fun JSONObject.toSnapshot() = NetWorthSnapshot(
    monthKey = optString("monthKey"),
    valuePaise = optLong("valuePaise"),
    takenAt = optLong("takenAt", System.currentTimeMillis())
)

fun Setting.toJson(): JSONObject = JSONObject().apply {
    put("settingKey", settingKey)
    put("value", value)
}

fun JSONObject.toSetting() = Setting(
    settingKey = optString("settingKey"),
    value = optString("value")
)

fun MonthlyPlan.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("incomeTargetPaise", incomeTargetPaise)
    put("expenseTargetPaise", expenseTargetPaise)
    put("savingsTargetPaise", savingsTargetPaise)
}

fun JSONObject.toPlan() = MonthlyPlan(
    id = optInt("id", 1),
    incomeTargetPaise = optLong("incomeTargetPaise"),
    expenseTargetPaise = optLong("expenseTargetPaise"),
    savingsTargetPaise = optLong("savingsTargetPaise")
)
