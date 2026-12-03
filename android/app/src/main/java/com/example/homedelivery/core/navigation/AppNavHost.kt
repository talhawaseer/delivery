package com.example.homedelivery.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.homedelivery.core.config.defaultAppConfig
import com.example.homedelivery.core.network.NetworkModule
import com.example.homedelivery.core.network.EncryptedSessionCookieStorage
import com.example.homedelivery.core.network.SessionCookieJar
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.homedelivery.features.about.AboutScreen
import com.example.homedelivery.features.cart.CartScreen
import com.example.homedelivery.features.cart.CartViewModel
import com.example.homedelivery.features.cart.LocalCartRepository
import com.example.homedelivery.features.cart.SharedPreferencesCartStore
import com.example.homedelivery.features.checkout.CheckoutScreen
import com.example.homedelivery.features.checkout.CheckoutViewModel
import com.example.homedelivery.features.delivery.DeliveryRepositoryImpl
import com.example.homedelivery.features.delivery.DeliveryViewModel
import com.example.homedelivery.features.order.OrderConfirmationScreen
import com.example.homedelivery.features.order.OrderRepositoryImpl
import com.example.homedelivery.features.order.OrderSubmissionState
import com.example.homedelivery.features.order.OrderViewModel
import com.example.homedelivery.features.order.GuestOrderLookupScreen
import com.example.homedelivery.features.order.GuestOrderLookupViewModel
import com.example.homedelivery.features.auth.CustomerAuthRepositoryImpl
import com.example.homedelivery.features.auth.CustomerAuthScreen
import com.example.homedelivery.features.auth.CustomerAuthViewModel
import com.example.homedelivery.features.auth.CustomerSessionState
import com.example.homedelivery.features.catalogue.CatalogueScreen
import com.example.homedelivery.features.catalogue.CatalogueViewModel
import com.example.homedelivery.features.catalogue.ProductDetailsScreen
import com.example.homedelivery.features.catalogue.ProductDetailsViewModel
import com.example.homedelivery.features.catalogue.data.CatalogueRepositoryImpl

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val networkClient = remember(context) {
        NetworkModule.create(
            defaultAppConfig(),
            sessionCookies = SessionCookieJar(EncryptedSessionCookieStorage(context)),
        )
    }
    val authRepository = remember(networkClient) {
        CustomerAuthRepositoryImpl(networkClient.api, networkClient.json, networkClient.sessionCookies)
    }
    val authViewModel: CustomerAuthViewModel = viewModel(factory = CustomerAuthViewModel.Factory(authRepository))
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    DisposableEffect(lifecycleOwner, authViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) authViewModel.onForeground()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val repository = remember {
        CatalogueRepositoryImpl(networkClient.api, networkClient.json)
    }
    val cartRepository = remember(context) {
        LocalCartRepository(SharedPreferencesCartStore(context, NetworkModule.json()))
    }
    val cartViewModel: CartViewModel = viewModel(factory = CartViewModel.factory(cartRepository))
    val cartState by cartViewModel.uiState.collectAsStateWithLifecycle()
    val orderViewModel: OrderViewModel = viewModel(factory = OrderViewModel.factory(OrderRepositoryImpl(networkClient.api, networkClient.json)))
    NavHost(navController = navController, startDestination = AppDestination.Home.route) {
        composable(AppDestination.Home.route) {
            val viewModel: CatalogueViewModel = viewModel(factory = CatalogueViewModel.factory(repository))
            CatalogueScreen(
                viewModel,
                onOpenAbout = { navController.navigate(AppDestination.About.route) },
                onProductSelected = { id -> navController.navigate(AppDestination.ProductDetails.createRoute(id)) },
                cartItemCount = cartState.itemCount,
                onCartClick = { navController.navigate(AppDestination.Cart.route) },
                onAddToCart = cartViewModel::addProduct,
                onLookupOrder = { navController.navigate(AppDestination.GuestOrderLookup.route) },
                onOpenAccount = { navController.navigate(AppDestination.CustomerAuth.route) },
                isCustomerSignedIn = authState.session is CustomerSessionState.SignedIn,
            )
        }
        composable(AppDestination.About.route) { AboutScreen(onBack = { navController.popBackStack() }) }
        composable(AppDestination.Cart.route) {
            CartScreen(
                cartViewModel,
                onBackToCatalogue = { navController.popBackStack() },
                onCheckout = { navController.navigate(AppDestination.Checkout.route) },
            )
        }
        composable(AppDestination.Checkout.route) {
            val checkoutViewModel: CheckoutViewModel = viewModel(factory = CheckoutViewModel.factory())
            val deliveryViewModel: DeliveryViewModel = viewModel(factory = DeliveryViewModel.factory(DeliveryRepositoryImpl(networkClient.api, networkClient.json)))
            CheckoutScreen(
                viewModel = checkoutViewModel,
                cartState = cartState,
                deliveryViewModel = deliveryViewModel,
                orderViewModel = orderViewModel,
                onBackToCart = { navController.popBackStack() },
                onOrderConfirmed = { navController.navigate(AppDestination.OrderConfirmation.route) { popUpTo(AppDestination.Checkout.route) { inclusive = true } } },
                onClearCart = cartViewModel::clear,
            )
        }
        composable(AppDestination.OrderConfirmation.route) {
            val submission = orderViewModel.state.collectAsStateWithLifecycle().value
            val order = (submission as? OrderSubmissionState.Success)?.order
            if (order != null) {
                OrderConfirmationScreen(order, onBackToCatalogue = { navController.navigate(AppDestination.Home.route) { popUpTo(AppDestination.Home.route) { inclusive = true } } })
            }
        }
        composable(AppDestination.GuestOrderLookup.route) {
            val lookupViewModel: GuestOrderLookupViewModel = viewModel(
                factory = GuestOrderLookupViewModel.factory(OrderRepositoryImpl(networkClient.api, networkClient.json)),
            )
            GuestOrderLookupScreen(lookupViewModel, onBack = { navController.popBackStack() })
        }
        composable(AppDestination.CustomerAuth.route) {
            CustomerAuthScreen(authViewModel, onBack = { navController.popBackStack() })
        }
        composable(
            route = AppDestination.ProductDetails.route,
            arguments = listOf(navArgument("productId") { type = NavType.IntType }),
        ) { entry ->
            val productId = requireNotNull(entry.arguments?.getInt("productId"))
            val detailViewModel: ProductDetailsViewModel = viewModel(
                key = "product-$productId",
                factory = ProductDetailsViewModel.factory(productId, repository),
            )
            ProductDetailsScreen(
                detailViewModel,
                onBack = { navController.popBackStack() },
                onAddToCart = cartViewModel::addProduct,
                cartItemCount = cartState.itemCount,
                onCartClick = { navController.navigate(AppDestination.Cart.route) },
            )
        }
    }
}
