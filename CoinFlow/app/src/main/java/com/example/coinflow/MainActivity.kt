package com.example.coinflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = Store(applicationContext)
        Reminder.createChannel(this)
        setContent {
            CoinFlowTheme(dark = store.darkMode) {
                CoinFlowApp(store)
            }
        }
    }
}

// One button of the bottom bar
class NavTab(val route: String, val label: String, val icon: ImageVector)

val NavTabs = listOf(
    NavTab("home", "Home", Icons.Default.Home),
    NavTab("activity", "Activity", Icons.Default.Menu),
    NavTab("plan", "Plan", Icons.Default.Star),
    NavTab("reports", "Reports", Icons.Default.DateRange),
    NavTab("settings", "Settings", Icons.Default.Settings)
)

@Composable
fun CoinFlowApp(store: Store) {
    val nav = rememberNavController()
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route

    // the bottom bar is hidden on "Add transaction" and "Edit profile"
    val showBar = route == "home" || route == "activity" || route == "plan" ||
            route == "reports" || route == "settings" || route == "wallets"
    // the Wallets screen belongs to the Home tab
    val selectedRoute = if (route == "wallets") "home" else route

    AppBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (showBar) Modifier else Modifier.navigationBarsPadding())
            ) {
                NavHost(navController = nav, startDestination = "home") {

                    composable("home") {
                        HomeScreen(
                            store = store,
                            onWallets = { nav.navigate("wallets") },
                            onAdd = { type -> nav.navigate("add/$type") },
                            onPlan = { openTab(nav, "plan") }
                        )
                    }
                    composable("activity") {
                        ActivityScreen(store = store)
                    }
                    composable("plan") { PlanScreen(store = store) }
                    composable("reports") { ReportsScreen(store = store) }
                    composable("settings") {
                        SettingsScreen(store = store, onEditProfile = { nav.navigate("profile") })
                    }
                    composable("wallets") {
                        WalletsScreen(
                            store = store,
                            onBack = { nav.popBackStack() },
                            onTransfer = { nav.navigate("add/TRANSFER") }
                        )
                    }
                    composable("add/{type}") { entry ->
                        val type = entry.arguments?.getString("type") ?: "EXPENSE"
                        AddTransactionScreen(
                            store = store,
                            initialType = type,
                            onClose = { nav.popBackStack() }
                        )
                    }
                    composable("profile") {
                        EditProfileScreen(store = store, onBack = { nav.popBackStack() })
                    }
                }
            }

            if (showBar) {
                BottomBar(selectedRoute = selectedRoute, onSelect = { openTab(nav, it) })
            }
        }
    }
}

// Go to a tab without piling up screens in the back stack
fun openTab(nav: androidx.navigation.NavController, route: String) {
    nav.navigate(route) {
        popUpTo("home") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun BottomBar(selectedRoute: String?, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.card)
            .navigationBarsPadding()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        for (tab in NavTabs) {
            val selected = tab.route == selectedRoute
            val color = if (selected) p.accent else p.subText
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onSelect(tab.route) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(tab.icon, contentDescription = tab.label, tint = color, modifier = Modifier.size(24.dp))
                Text(tab.label, color = color, fontSize = 12.sp)
            }
        }
    }
}