package com.kosh.app.ui

import android.app.Activity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
        val showNav = currentRoute != Dest.Ask.route && currentRoute != ANALYTICS_ROUTE

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showNav) {
                    GlassPillNav(
                        selected = currentRoute,
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Dest.Home.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(240)) + slideInHorizontally(animationSpec = tween(240)) { it / 12 } },
                exitTransition = { fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { -it / 12 } },
                popEnterTransition = { fadeIn(animationSpec = tween(240)) },
                popExitTransition = { fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { it / 12 } }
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

/** Floating "glass" pill navigation bar — the Liquid Glass look. */
@Composable
private fun GlassPillNav(selected: String?, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .height(66.dp),
        shape = RoundedCornerShape(33.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        shadowElevation = 12.dp
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            Dest.tabs.forEach { dest ->
                val isSelected = selected == dest.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .clickable { onSelect(dest.route) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.icon,
                            contentDescription = dest.label,
                            tint = if (isSelected) Color.White
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(22.dp)
                        )
                        if (isSelected) {
                            Text(
                                text = dest.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
