package com.tarotapp.reading

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tarotapp.reading.components.*
import com.tarotapp.reading.data.TarotDeck
import com.tarotapp.reading.ui.theme.TarotAppTheme
import com.tarotapp.reading.utils.LanguageManager
import com.tarotapp.reading.utils.showYandexAppOpenAd
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.RuStoreBillingClientFactory
import ru.rustore.sdk.billingclient.model.product.ProductSubscription
import ru.rustore.sdk.billingclient.model.purchase.PaymentResult

class MainActivity : ComponentActivity() {
    private lateinit var billingClient: RuStoreBillingClient

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageManager.applyLanguage(newBase, LanguageManager.getCurrentLanguage(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        billingClient = RuStoreBillingClientFactory.create(
            context = this,
            consoleApplicationId = "2063587401",
            deeplinkScheme = BuildConfig.APPLICATION_ID
        )
        setContent { TarotAppTheme { MainApp(billingClient) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        billingClient.onNewIntent(intent)
    }
}

private enum class Tab(val route: String, val label: Int, val icon: ImageVector) {
    HOME("tarot", R.string.nav_home, Icons.Outlined.Today),
    DECKS("decks", R.string.nav_decks, Icons.Outlined.Style),
    HISTORY("history", R.string.nav_history, Icons.Outlined.History)
}

@Composable
fun MainApp(billingClient: RuStoreBillingClient) {
    val context = LocalContext.current
    val isSdkInitialized by TarotApplication.isSdkInitialized.collectAsState()
    var adShownOnLaunch by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isSdkInitialized) {
        if (isSdkInitialized && !adShownOnLaunch) {
            adShownOnLaunch = true
            showYandexAppOpenAd(context)
        }
    }

    var selectedDeck by remember { mutableStateOf(TarotDeck.selected(context)) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    fun openTab(tab: Tab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // The existing release makes all spreads available until a purchase changes the active plan.
    var currentSubscription by remember {
        mutableStateOf<ProductSubscription?>(unrestrictedSubscription())
    }
    var isLoading by remember { mutableStateOf(false) }
    val isSubscribed = currentSubscription != null

    Scaffold(
        bottomBar = {
            if (Tab.entries.any { it.route == currentRoute }) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        Tab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { openTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(stringResource(tab.label)) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.HOME.route,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 18 } },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(140)) }
        ) {
            composable(Tab.HOME.route) {
                TarotScreens(
                    deck = selectedDeck,
                    isSubscribed = isSubscribed,
                    onOpenReading = { count -> navController.navigate("reading/${selectedDeck.id}/$count") },
                    onOpenDecks = { openTab(Tab.DECKS) },
                    onOpenLanguage = { navController.navigate("language_settings") }
                )
            }
            composable(Tab.DECKS.route) {
                DeckLibraryScreen(
                    selectedDeck,
                    onSelect = { deck ->
                        deck.select(context)
                        selectedDeck = deck
                    },
                    onGuide = { deck -> navController.navigate("guide/${deck.id}") }
                )
            }
            composable(
                "reading/{deck}/{count}",
                arguments = listOf(navArgument("deck") { type = NavType.StringType },
                    navArgument("count") { type = NavType.IntType })
            ) { entry ->
                ReadingScreen(
                    deck = TarotDeck.fromId(entry.arguments?.getString("deck")),
                    count = entry.arguments?.getInt("count") ?: 1,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("guide/{deck}") { entry ->
                DeckGuideScreen(TarotDeck.fromId(entry.arguments?.getString("deck"))) {
                    navController.popBackStack()
                }
            }
            composable(Tab.HISTORY.route) { HistoryScreen(isSubscribed) }
            composable("subscription") {
                SubscriptionScreen(
                    currentSubscription = currentSubscription,
                    onNavigateToTarotScreens = { openTab(Tab.HOME) },
                    onSubscribe = { productId ->
                        isLoading = true
                        handleSubscriptionPurchase(
                            billingClient,
                            context.getSharedPreferences("subscriptions", Context.MODE_PRIVATE),
                            productId
                        ) { subscription ->
                            currentSubscription = subscription
                            isLoading = false
                        }
                    },
                    isLoading = isLoading,
                    errorMessage = null
                )
            }
            composable("language_settings") {
                LanguageSettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onLanguageChanged = {
                        context.startActivity(Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        })
                    }
                )
            }
        }
    }
}

private fun unrestrictedSubscription() = ProductSubscription(
    subscriptionPeriod = null,
    freeTrialPeriod = null,
    gracePeriod = null,
    introductoryPrice = null,
    introductoryPriceAmount = null,
    introductoryPricePeriod = null
)

fun handleSubscriptionPurchase(
    billingClient: RuStoreBillingClient,
    sharedPreferences: SharedPreferences,
    productId: String,
    onUpdate: (ProductSubscription?) -> Unit
) {
    billingClient.purchases.purchaseProduct(
        productId = productId,
        orderId = "order_${System.currentTimeMillis()}",
        quantity = 1
    ).addOnSuccessListener { result ->
        if (result is PaymentResult.Success) {
            billingClient.purchases.confirmPurchase(result.purchaseId)
                .addOnSuccessListener {
                    updateSubscriptionsStatus(billingClient, sharedPreferences, onUpdate)
                }
                .addOnFailureListener { error ->
                    println("Ошибка подтверждения подписки: ${error.message}")
                    onUpdate(null)
                }
        } else {
            println("Ошибка покупки: $result")
            onUpdate(null)
        }
    }.addOnFailureListener { error ->
        println("Ошибка вызова RuStore: ${error.message}")
        onUpdate(null)
    }
}

fun updateSubscriptionsStatus(
    billingClient: RuStoreBillingClient,
    sharedPreferences: SharedPreferences,
    onUpdate: (ProductSubscription?) -> Unit
) {
    billingClient.purchases.getPurchases()
        .addOnSuccessListener { purchases ->
            val threeCard = purchases.find { it.productId == "three_card_subscription" }
            val premium = purchases.find { it.productId == "premium_monthly_subscription" }

            val subscription = ProductSubscription(
                subscriptionPeriod = null, // Replace with actual subscription period if available
                freeTrialPeriod = null, // Replace with actual free trial period if available
                gracePeriod = null, // Replace with actual grace period if available
                introductoryPrice = null, // Replace with actual price info if available
                introductoryPriceAmount = null, // Replace with actual price amount if available
                introductoryPricePeriod = null // Replace with actual period if available
            )

            sharedPreferences.edit().apply {
                putString("currentSubscription", subscription.toString())
                apply()
            }

            onUpdate(subscription)
        }
        .addOnFailureListener { error ->
            println("Ошибка получения подписок: ${error.message}")
            onUpdate(null)
        }
}
