package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.MainAppNavigation
import com.example.ui.theme.ReelStopTheme
import com.example.ui.viewmodel.AccountabilityViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.GoalViewModel
import com.example.ui.viewmodel.ReportViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReelStopTheme {
                val dashboardViewModel: DashboardViewModel = viewModel()
                val goalViewModel: GoalViewModel = viewModel()
                val reportViewModel: ReportViewModel = viewModel()
                val accountabilityViewModel: AccountabilityViewModel = viewModel()

                MainAppNavigation(
                    dashboardViewModel = dashboardViewModel,
                    goalViewModel = goalViewModel,
                    reportViewModel = reportViewModel,
                    accountabilityViewModel = accountabilityViewModel
                )
            }
        }
    }
}
