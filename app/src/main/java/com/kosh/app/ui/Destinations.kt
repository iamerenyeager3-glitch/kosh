package com.kosh.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubble
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.ui.graphics.vector.ImageVector

/** All app destinations. */
sealed class Dest(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    data object Home : Dest("home", "Home", Icons.Outlined.Home, Icons.Filled.Home)
    data object Transactions : Dest("transactions", "Activity", Icons.Outlined.ReceiptLong, Icons.Filled.ReceiptLong)
    data object Budgets : Dest("budgets", "Pots", Icons.Outlined.Savings, Icons.Filled.Savings)
    data object Accounts : Dest("accounts", "Net Worth", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet)
    data object More : Dest("more", "More", Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz)
    data object Ask : Dest("ask", "Ask Kosh", Icons.Outlined.ChatBubble, Icons.Filled.ChatBubble)

    companion object {
        val tabs = listOf(Home, Transactions, Budgets, Accounts, More)
    }
}

/** Full-screen route for the analytics dashboard. */
const val ANALYTICS_ROUTE = "analytics"
