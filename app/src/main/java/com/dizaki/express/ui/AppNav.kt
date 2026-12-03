package com.dizaki.express.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private data class Tab(val route: String, val en: String, val sw: String, val icon: ImageVector)

@Composable
fun DizakiApp(vm: AppViewModel) {
    DizakiTheme(vm.dark) {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        val tabs = listOf(
            Tab("home", "Home", "Nyumbani", Icons.Rounded.Home),
            Tab("trips", "My Trips", "Safari Zangu", Icons.Rounded.DirectionsBus),
            Tab("tickets", "Tickets", "Tiketi", Icons.Rounded.ConfirmationNumber),
            Tab("notifs", "Alerts", "Taarifa", Icons.Rounded.Notifications),
            Tab("profile", "Profile", "Wasifu", Icons.Rounded.Person)
        )
        val showBar = tabs.any { it.route == route }
        fun go(r: String) = nav.navigate(r)
        fun back() { nav.popBackStack() }
        fun backTo(r: String) { nav.popBackStack(r, false) }
        fun toHome() = nav.navigate("home") { popUpTo("home") { inclusive = false }; launchSingleTop = true }
        fun tab(r: String) = nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true }

        CompositionLocalProvider(LocalBar provides showBar) {
            Box(Modifier.fillMaxSize()) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        AnimatedVisibility(showBar, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                tabs.forEach { t ->
                                    NavigationBarItem(
                                        selected = route == t.route, onClick = { if (route != t.route) tab(t.route) },
                                        icon = { Icon(t.icon, null) },
                                        label = { Text(if (vm.sw) t.sw else t.en, fontSize = 10.sp) },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = Gold.copy(0.3f))
                                    )
                                }
                            }
                        }
                    }
                ) { pad ->
                    NavHost(
                        nav, "splash", Modifier.padding(pad),
                        enterTransition = { slideInHorizontally(tween(380)) { it / 3 } + fadeIn(tween(380)) },
                        exitTransition = { slideOutHorizontally(tween(380)) { -it / 6 } + fadeOut(tween(250)) },
                        popEnterTransition = { slideInHorizontally(tween(380)) { -it / 6 } + fadeIn(tween(380)) },
                        popExitTransition = { slideOutHorizontally(tween(380)) { it / 3 } + fadeOut(tween(250)) }
                    ) {
                        composable("splash") { SplashScreen(vm) { r -> nav.navigate(r) { popUpTo("splash") { inclusive = true } } } }
                        composable("onboarding") { OnboardingScreen(vm) { nav.navigate("auth") { popUpTo("onboarding") { inclusive = true } } } }
                        composable("auth") { AuthScreen(vm, { nav.navigate("home") { popUpTo("auth") { inclusive = true } } }, { go("otp") }) }
                        composable("otp") { OtpScreen(vm, ::back) { nav.navigate("home") { popUpTo("auth") { inclusive = true } } } }
                        composable("home") { HomeScreen(vm, ::go) }
                        composable("results") { ResultsScreen(vm, ::back) { go("details") } }
                        composable("details") { DetailsScreen(vm, ::back) { go("seats") } }
                        composable("seats") { SeatsScreen(vm, ::back) { go("pax") } }
                        composable("pax") { PaxScreen(vm, ::back) { go("points") } }
                        composable("points") { PointsScreen(vm, ::back) { go("summary") } }
                        composable("summary") { SummaryScreen(vm, ::back, ::backTo) { go("pay") } }
                        composable("pay") { PayScreen(vm, ::back) { nav.navigate("success") { popUpTo("home") } } }
                        composable("success") { SuccessScreen(vm, { go("ticket") }, ::toHome) }
                        composable("ticket") { TicketScreen(vm, ::back, ::toHome) }
                        composable("trips") { TripsScreen(vm) { go("trip") } }
                        composable("tickets") { TicketsScreen(vm) { go("ticket") } }
                        composable("trip") { TripScreen(vm, ::back, { go("ticket") }, { go("track") }, { go("support") }) }
                        composable("track") { TrackScreen(vm, ::back) }
                        composable("notifs") { NotifScreen(vm) }
                        composable("profile") { ProfileScreen(vm, { nav.navigate("auth") { popUpTo("home") { inclusive = true } } }, { go("support") }) }
                        composable("support") { SupportScreen(vm, ::back) }
                    }
                }
                ToastHost(vm)
            }
        }
    }
}
