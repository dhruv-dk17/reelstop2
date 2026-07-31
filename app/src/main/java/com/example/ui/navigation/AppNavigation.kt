package com.example.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AccountabilityScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.PrimaryIndigo
import com.example.ui.theme.SlateDarkBackground
import com.example.ui.theme.SlateDarkSurface
import com.example.ui.viewmodel.AccountabilityViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.GoalViewModel
import com.example.ui.viewmodel.ReportViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Home", Icons.Default.Home)
    object Analytics : Screen("analytics", "Analytics", Icons.Default.Analytics)
    object Goals : Screen("goals", "Goals", Icons.Default.Flag)
    object Reports : Screen("reports", "Reports", Icons.Default.Assignment)
    object Accountability : Screen("accountability", "Partner", Icons.Default.Group)
}

@Composable
fun MainAppNavigation(
    dashboardViewModel: DashboardViewModel,
    goalViewModel: GoalViewModel,
    reportViewModel: ReportViewModel,
    accountabilityViewModel: AccountabilityViewModel
) {
    val navController = rememberNavController()

    val screens = listOf(
        Screen.Dashboard,
        Screen.Analytics,
        Screen.Goals,
        Screen.Reports,
        Screen.Accountability
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SlateDarkSurface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                screens.forEach { screen ->
                    val selected = currentRoute == screen.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PrimaryIndigo,
                            selectedTextColor = PrimaryIndigo,
                            indicatorColor = PrimaryIndigo.copy(alpha = 0.2f),
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        },
        containerColor = SlateDarkBackground
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(viewModel = dashboardViewModel)
            }
            composable(Screen.Analytics.route) {
                AnalyticsScreen(viewModel = dashboardViewModel)
            }
            composable(Screen.Goals.route) {
                GoalsScreen(
                    goalViewModel = goalViewModel,
                    dashboardViewModel = dashboardViewModel
                )
            }
            composable(Screen.Reports.route) {
                ReportsScreen(viewModel = reportViewModel)
            }
            composable(Screen.Accountability.route) {
                AccountabilityScreen(viewModel = accountabilityViewModel)
            }
        }
    }
}
