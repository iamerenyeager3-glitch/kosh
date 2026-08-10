package com.kosh.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kosh.app.ui.accounts.AccountsScreen
import com.kosh.app.ui.assistant.AskScreen
import com.kosh.app.ui.budgets.BudgetsScreen
import com.kosh.app.ui.charts.AnalyticsScreen
import com.kosh.app.ui.home.HomeScreen
import com.kosh.app.ui.more.MoreScreen
import com.kosh.app.ui.onboarding.OnboardingScreen
import com.kosh.app.ui.theme.Accent
import com.kosh.app.ui.theme.KoshTheme
import com.kosh.app.ui.transactions.TransactionsScreen

@Composable
fun KoshRoot() {
    val repo = koshRepository()
    val themeMode by repo.themeMode.collectAsStateWithLifecycle()
    val accentKey by repo.accent.collectAsStateWithLifecycle()
    val onboarded by repo.onboarded.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> null
    }
    val dark = darkTheme ?: isSystemInDarkTheme()

    // Keep the status/navigation bar icons legible in the chosen theme.
    val context = LocalContext.current
    LaunchedEffect(dark) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    KoshTheme(darkTheme = darkTheme, accent = Accent.fromKey(accentKey)) {
        if (!onboarded) {
            OnboardingScreen()
            return@KoshTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = currentRoute != Dest.Ask.route && currentRoute != ANALYTICS_ROUTE

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        Dest.tabs.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Dest.Home.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(Dest.Home.route) { HomeScreen(navController) }
                composable(Dest.Transactions.route) { TransactionsScreen() }
                composable(Dest.Budgets.route) { BudgetsScreen() }
                composable(Dest.Accounts.route) { AccountsScreen() }
                composable(Dest.More.route) { MoreScreen(navController) }
                composable(Dest.Ask.route) { AskScreen(navController) }
                composable(ANALYTICS_ROUTE) { AnalyticsScreen(navController) }
            }
        }
    }
}
