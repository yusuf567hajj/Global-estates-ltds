package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.configureAppCheck
import com.example.data.model.UiState
import com.example.data.repository.AiListingRepository
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.PaymentRepository
import com.example.data.repository.authStateFlow
import com.example.data.repository.signOutUser
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingFlowScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeMarketplaceScreen
import com.example.ui.screens.ListPropertyWizardScreen
import com.example.ui.screens.MyTripsScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.PaymentCancelledScreen
import com.example.ui.screens.PaymentSuccessScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PropertyDetailScreen
import com.example.ui.screens.SavedPropertiesScreen
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlobalEstatesTheme
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.GlobalEstatesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private object Routes {
    const val HOME = "home"
    const val SAVED = "saved"
    const val TRIPS = "trips"
    const val OWNER = "owner"
    const val PROFILE = "profile"
    const val DETAIL = "detail/{propertyId}"
    const val WIZARD = "wizard?editId={editId}"
    const val BOOKING = "booking/{propertyId}"
    const val CHECKOUT = "checkout"
    const val PAYMENT_SUCCESS = "payment_success"
    const val PAYMENT_CANCELLED = "payment_cancelled"
    const val ADMIN = "admin"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            GlobalEstatesTheme {
                val firebaseUser by Firebase.auth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                val currentUser = firebaseUser
                if (currentUser == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    val appContext = applicationContext
                    key(currentUser.uid) {
                        val vm: GlobalEstatesViewModel = viewModel(
                            key = currentUser.uid,
                            factory = viewModelFactory {
                                initializer {
                                    val auth = Firebase.auth
                                    GlobalEstatesViewModel(
                                        marketplaceRepo = MarketplaceRepository(appContext, auth),
                                        paymentRepo = PaymentRepository(appContext, auth),
                                        aiRepo = AiListingRepository(),
                                        currentUserId = currentUser.uid,
                                        currentUserEmail = currentUser.email.orEmpty()
                                    )
                                }
                            }
                        )
                        GlobalEstatesAppShell(vm = vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalEstatesAppShell(vm: GlobalEstatesViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val monetizationSettings by vm.monetizationSettings.collectAsStateWithLifecycle()
    val publishedState by vm.publishedPropertiesState.collectAsStateWithLifecycle()
    val filteredProperties by vm.filteredProperties.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val guestBookings by vm.guestBookings.collectAsStateWithLifecycle()
    val ownerProperties by vm.ownerProperties.collectAsStateWithLifecycle()
    val ownerBookings by vm.ownerBookings.collectAsStateWithLifecycle()
    val ownerInquiries by vm.ownerInquiries.collectAsStateWithLifecycle()
    val senderInquiries by vm.senderInquiries.collectAsStateWithLifecycle()
    val userPayments by vm.userPayments.collectAsStateWithLifecycle()
    val ownerPayouts by vm.ownerPayouts.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val availabilityBlocks by vm.selectedPropertyAvailability.collectAsStateWithLifecycle()
    val propertyReviews by vm.selectedPropertyReviews.collectAsStateWithLifecycle()
    val activeCheckout by vm.activeCheckout.collectAsStateWithLifecycle()
    val lastPaymentResult by vm.lastPaymentResult.collectAsStateWithLifecycle()
    val lastPaymentFailure by vm.lastPaymentFailureReason.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()

    val adminProperties by vm.adminAllProperties.collectAsStateWithLifecycle()
    val adminUsers by vm.adminAllUsers.collectAsStateWithLifecycle()
    val adminPayments by vm.adminAllPayments.collectAsStateWithLifecycle()
    val adminBookings by vm.adminAllBookings.collectAsStateWithLifecycle()
    val referralFees by vm.referralFees.collectAsStateWithLifecycle()

    var ownerInitialTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    val allKnownProperties = remember(publishedState, ownerProperties, adminProperties) {
        val published = (publishedState as? UiState.Success)?.data ?: emptyList()
        (published + ownerProperties + adminProperties).associateBy { it.id }.values.toList()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomTabs = remember {
        listOf(
            BottomNavTab(Routes.HOME, "Explore", Icons.Default.Explore, "nav_home"),
            BottomNavTab(Routes.SAVED, "Saved", Icons.Default.Favorite, "nav_saved"),
            BottomNavTab(Routes.TRIPS, "Trips", Icons.Default.FlightTakeoff, "nav_trips"),
            BottomNavTab(Routes.OWNER, "Owner", Icons.Default.BusinessCenter, "nav_owner"),
            BottomNavTab(Routes.PROFILE, "Profile", Icons.Default.Person, "nav_profile")
        )
    }
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = SurfaceDark,
                    contentColor = TextPrimary
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.route == Routes.OWNER) ownerInitialTab = 0
                                navigateTopTab(tab.route)
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianBg,
                                selectedTextColor = GoldAccent,
                                indicatorColor = EmeraldPrimary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeMarketplaceScreen(
                    propertiesState = publishedState,
                    filteredProperties = filteredProperties,
                    filters = filters,
                    favorites = favorites,
                    notifications = notifications,
                    userProfile = userProfile,
                    onUpdateFilters = vm::updateFilters,
                    onPropertyClick = { prop ->
                        vm.selectPropertyForDetail(prop.id)
                        navController.navigate("detail/${prop.id}")
                    },
                    onToggleFavorite = vm::toggleFavorite,
                    onListPropertyClick = {
                        vm.resetAiState()
                        navController.navigate("wizard")
                    },
                    onNotificationRead = vm::markNotificationRead,
                    onLanguageSelected = { lang ->
                        userProfile?.let { p ->
                            vm.updateProfilePreferences(p.displayName, p.phone, p.role, p.country, lang, p.preferredCurrency)
                        }
                    },
                    onCountryPreferred = { ctry ->
                        userProfile?.let { p ->
                            vm.updateProfilePreferences(p.displayName, p.phone, p.role, ctry, p.preferredLanguage, p.preferredCurrency)
                        }
                    }
                )
            }

            composable(Routes.SAVED) {
                SavedPropertiesScreen(
                    favorites = favorites,
                    allProperties = allKnownProperties,
                    onOpenProperty = { propId ->
                        vm.selectPropertyForDetail(propId)
                        navController.navigate("detail/$propId")
                    },
                    onRemoveFavorite = vm::toggleFavorite
                )
            }

            composable(Routes.TRIPS) {
                MyTripsScreen(
                    bookings = guestBookings,
                    payments = userPayments,
                    sentInquiries = senderInquiries,
                    allProperties = allKnownProperties,
                    onOpenProperty = { propId ->
                        vm.selectPropertyForDetail(propId)
                        navController.navigate("detail/$propId")
                    },
                    onPayBooking = { booking ->
                        vm.startBookingCheckoutForExisting(booking) {
                            navController.navigate(Routes.CHECKOUT)
                        }
                    },
                    onCancelBooking = { booking ->
                        vm.updateBookingStatus(booking, "cancelled")
                    },
                    onSubmitReview = vm::submitReview
                )
            }

            composable(Routes.OWNER) {
                OwnerDashboardScreen(
                    userProfile = userProfile,
                    ownerProperties = ownerProperties,
                    ownerBookings = ownerBookings,
                    ownerInquiries = ownerInquiries,
                    ownerPayouts = ownerPayouts,
                    ownerPayments = userPayments,
                    referralFees = referralFees,
                    selectedPropertyAvailability = availabilityBlocks,
                    selectedPropertyReviews = propertyReviews,
                    monetizationSettings = monetizationSettings,
                    promotionPlans = vm.promotionPlansFromSettings(monetizationSettings),
                    initialTabIndex = ownerInitialTab,
                    onSelectProperty = vm::selectPropertyForDetail,
                    onViewProperty = { propId ->
                        vm.selectPropertyForDetail(propId)
                        navController.navigate("detail/$propId")
                    },
                    onAddProperty = {
                        vm.resetAiState()
                        navController.navigate("wizard")
                    },
                    onEditProperty = { prop ->
                        vm.resetAiState()
                        navController.navigate("wizard?editId=${prop.id}")
                    },
                    onDeleteProperty = vm::softDeleteProperty,
                    onPromoteProperty = { prop, plan ->
                        vm.startPromotionCheckout(prop, plan) {
                            navController.navigate(Routes.CHECKOUT)
                        }
                    },
                    onSubscribePlan = { plan ->
                        vm.startSubscriptionCheckout(plan.id, plan.price, plan.currency) {
                            navController.navigate(Routes.CHECKOUT)
                        }
                    },
                    onUpdateBookingStatus = vm::updateBookingStatus,
                    onUpdateInquiry = vm::updateInquiry,
                    onBlockDates = vm::blockDates,
                    onUnblockDates = vm::unblockDates,
                    onSaveSettings = vm::updateProfilePreferences,
                    onMessage = vm::showMessage
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    userProfile = userProfile,
                    isAdminUser = vm.isAdminUser,
                    isBusy = isBusy,
                    onSavePreferences = vm::updateProfilePreferences,
                    onOpenAdminDashboard = { navController.navigate(Routes.ADMIN) },
                    onOpenOwnerDashboard = {
                        ownerInitialTab = 0
                        navigateTopTab(Routes.OWNER)
                    },
                    onSignOut = {
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    }
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("propertyId") { type = NavType.StringType })
            ) { entry ->
                val propId = entry.arguments?.getString("propertyId").orEmpty()
                LaunchedEffect(propId) {
                    if (propId.isNotBlank()) vm.selectPropertyForDetail(propId)
                }
                val property = allKnownProperties.firstOrNull { it.id == propId }
                if (property == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Listing unavailable or removed.", color = TextMuted)
                    }
                } else {
                    PropertyDetailScreen(
                        property = property,
                        userProfile = userProfile,
                        isFavorited = favorites.any { it.propertyId == propId },
                        availabilityBlocks = availabilityBlocks,
                        reviews = propertyReviews,
                        guestBookingsForProperty = guestBookings.filter { it.propertyId == propId },
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = { vm.toggleFavorite(property) },
                        onBookNowClick = { navController.navigate("booking/${property.id}") },
                        onSubmitInquiry = { name, email, phone, msg, done ->
                            vm.submitInquiry(property, name, email, phone, msg, done)
                        },
                        onSubmitReview = { booking, rating, comment, done ->
                            vm.submitReview(property, booking, rating, comment, done)
                        },
                        onMessage = vm::showMessage
                    )
                }
            }

            composable(
                route = Routes.WIZARD,
                arguments = listOf(
                    navArgument("editId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val editId = entry.arguments?.getString("editId")
                val propToEdit = if (!editId.isNullOrBlank()) {
                    allKnownProperties.firstOrNull { it.id == editId }
                } else null

                ListPropertyWizardScreen(
                    propertyToEdit = propToEdit,
                    userProfile = userProfile,
                    aiState = aiState,
                    isBusy = isBusy,
                    onBack = { navController.popBackStack() },
                    onGenerateAi = vm::generateAiDescription,
                    onImproveAi = vm::improveAiDescription,
                    onTranslateAi = vm::translateAiDescription,
                    onResetAi = vm::resetAiState,
                    onPublish = { candidate, isEdit, onUpgradeRequired ->
                        vm.publishOrUpdateProperty(
                            property = candidate,
                            isEdit = isEdit,
                            onSuccess = {
                                ownerInitialTab = 0
                                navController.navigate(Routes.OWNER) {
                                    popUpTo(Routes.HOME)
                                    launchSingleTop = true
                                }
                            },
                            onUpgradeRequired = onUpgradeRequired
                        )
                    },
                    onOpenSubscriptionPlans = {
                        ownerInitialTab = 10
                        navController.navigate(Routes.OWNER) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = Routes.BOOKING,
                arguments = listOf(navArgument("propertyId") { type = NavType.StringType })
            ) { entry ->
                val propId = entry.arguments?.getString("propertyId").orEmpty()
                val property = allKnownProperties.firstOrNull { it.id == propId }
                if (property == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Property not found.", color = TextMuted)
                    }
                } else {
                    BookingFlowScreen(
                        property = property,
                        availabilityBlocks = availabilityBlocks,
                        settings = monetizationSettings,
                        isBusy = isBusy,
                        onBack = { navController.popBackStack() },
                        onConfirmBooking = { checkIn, checkOut, guests ->
                            vm.createBookingAndStartCheckout(property, checkIn, checkOut, guests) {
                                navController.navigate(Routes.CHECKOUT)
                            }
                        }
                    )
                }
            }

            composable(Routes.CHECKOUT) {
                val checkout = activeCheckout
                if (checkout == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No active checkout session.", color = TextMuted)
                    }
                } else {
                    CheckoutScreen(
                        checkout = checkout,
                        isBusy = isBusy,
                        onCompleteSandboxPayment = {
                            vm.completeSandboxPayment(
                                onSuccess = {
                                    navController.navigate(Routes.PAYMENT_SUCCESS) {
                                        popUpTo(Routes.CHECKOUT) { inclusive = true }
                                    }
                                },
                                onFailure = {
                                    navController.navigate(Routes.PAYMENT_CANCELLED) {
                                        popUpTo(Routes.CHECKOUT) { inclusive = true }
                                    }
                                }
                            )
                        },
                        onSimulateFailure = {
                            vm.cancelActivePayment(failed = true, reason = "Card declined in Sandbox test simulation.") {
                                navController.navigate(Routes.PAYMENT_CANCELLED) {
                                    popUpTo(Routes.CHECKOUT) { inclusive = true }
                                }
                            }
                        },
                        onCancelPayment = {
                            vm.cancelActivePayment(failed = false, reason = "Payment was cancelled before confirmation.") {
                                navController.navigate(Routes.PAYMENT_CANCELLED) {
                                    popUpTo(Routes.CHECKOUT) { inclusive = true }
                                }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Routes.PAYMENT_SUCCESS) {
                PaymentSuccessScreen(
                    payment = lastPaymentResult,
                    onGoToDashboard = {
                        ownerInitialTab = 0
                        navController.navigate(Routes.OWNER) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    },
                    onViewProperty = { propId ->
                        vm.selectPropertyForDetail(propId)
                        navController.navigate("detail/$propId") {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onViewTrips = {
                        navController.navigate(Routes.TRIPS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.PAYMENT_CANCELLED) {
                PaymentCancelledScreen(
                    reason = lastPaymentFailure,
                    onRetry = {
                        if (activeCheckout != null) {
                            navController.navigate(Routes.CHECKOUT) {
                                popUpTo(Routes.PAYMENT_CANCELLED) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack(Routes.HOME, false)
                        }
                    },
                    onReturnHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.ADMIN) {
                AdminDashboardScreen(
                    isAdminUser = vm.isAdminUser,
                    allProperties = adminProperties,
                    allUsers = adminUsers,
                    allPayments = adminPayments,
                    allBookings = adminBookings,
                    referralFees = referralFees,
                    selectedPropertyReviews = propertyReviews,
                    settings = monetizationSettings,
                    isBusy = isBusy,
                    onBack = { navController.popBackStack() },
                    onSelectPropertyForReviews = vm::selectPropertyForDetail,
                    onUpdatePropertyAdmin = vm::adminUpdateProperty,
                    onSoftDeleteProperty = vm::softDeleteProperty,
                    onChangeUserRole = vm::adminChangeUserRole,
                    onRefundPayment = vm::adminRefundPayment,
                    onSaveSettings = vm::adminSaveMonetizationSettings,
                    onSaveReferralFee = vm::adminSaveReferralFee,
                    onModerateReview = vm::adminModerateReview
                )
            }
        }
    }
}
