package com.daunpos.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.ui.MainScreen
import com.daunpos.app.ui.screens.BusinessCategoryScreen
import com.daunpos.app.ui.screens.LoginScreen
import com.daunpos.app.ui.screens.OnboardingSplashScreen
import com.daunpos.app.ui.screens.PaymentScreen
import com.daunpos.app.ui.screens.PricingScreen
import com.daunpos.app.ui.screens.PricingViewModel
import com.daunpos.app.ui.screens.ReceiptCustomizationScreen
import com.daunpos.app.ui.screens.StoreSetupScreen
import com.daunpos.app.ui.screens.SuccessScreen
import com.daunpos.app.ui.screens.ServiceInvoiceScreen
import com.daunpos.app.ui.screens.TransactionDetailScreen

@Composable
fun DaunPOSApp(vm: DaunPOSViewModel) {
    val navController = rememberNavController()
    val isOnboarded by vm.isOnboardingCompleted.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    val startDest = if (isOnboarded) "login" else "onboarding_splash"

    NavHost(navController = navController, startDestination = startDest) {
        composable("onboarding_splash") {
            OnboardingSplashScreen(
                onStartSetup = {
                    navController.navigate("onboarding_category")
                },
                onLoginClick = {
                    navController.navigate("login")
                }
            )
        }

        composable("onboarding_category") {
            BusinessCategoryScreen(
                initialCategory = storeProfile.businessCategory,
                onBack = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    } else {
                        navController.navigate("login")
                    }
                },
                onCategorySelected = { category ->
                    navController.navigate("onboarding_setup/${category.id}")
                }
            )
        }

        composable(
            route = "onboarding_setup/{categoryId}",
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { entry ->
            val catId = entry.arguments?.getString("categoryId") ?: "FNB"
            val category = BusinessCategory.fromId(catId)

            StoreSetupScreen(
                vm = vm,
                category = category,
                onBack = { navController.popBackStack() },
                onSetupCompleted = {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("business_category") {
            BusinessCategoryScreen(
                initialCategory = storeProfile.businessCategory,
                onBack = { navController.popBackStack() },
                onCategorySelected = { category ->
                    navController.navigate("business_setup/${category.id}")
                }
            )
        }

        composable(
            route = "business_setup/{categoryId}",
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { entry ->
            val category = BusinessCategory.fromId(entry.arguments?.getString("categoryId") ?: "FNB")
            StoreSetupScreen(
                vm = vm,
                category = category,
                isAdditionalBusiness = true,
                onBack = { navController.popBackStack() },
                onSetupCompleted = {
                    navController.navigate("main") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }

        composable("edit_business_category") {
            BusinessCategoryScreen(
                initialCategory = storeProfile.businessCategory,
                onBack = { navController.popBackStack() },
                onCategorySelected = { category ->
                    navController.navigate("edit_business_setup/${category.id}")
                }
            )
        }

        composable(
            route = "edit_business_setup/{categoryId}",
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { entry ->
            val category = BusinessCategory.fromId(entry.arguments?.getString("categoryId") ?: "FNB")
            StoreSetupScreen(
                vm = vm,
                category = category,
                isEditingBusiness = true,
                onBack = { navController.popBackStack() },
                onChangeCategory = { navController.navigate("edit_business_category") },
                onSetupCompleted = {
                    navController.navigate("main") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }

        composable("login") {
            LoginScreen(
                vm = vm,
                onLogin = {
                    navController.navigate("main") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onSetupNewStore = {
                    navController.navigate("business_category")
                }
            )
        }

        composable("main") {
            MainScreen(
                vm = vm,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable("payment") {
            PaymentScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onSuccess = { id ->
                    val destination = if (storeProfile.businessCategory == BusinessCategory.SERVICE) {
                        AppRoutes.serviceInvoice(id)
                    } else {
                        AppRoutes.success(id)
                    }
                    navController.navigate(destination) {
                        popUpTo("main") { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = "service_invoice/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            ServiceInvoiceScreen(
                vm = vm,
                invoiceId = id,
                onBack = { navController.popBackStack() },
                onNewInvoice = {
                    navController.navigate("main") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "success/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            SuccessScreen(
                vm = vm,
                transactionId = id,
                onNewTransaction = {
                    navController.navigate("main") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            TransactionDetailScreen(
                vm = vm,
                transactionId = id,
                onBack = { navController.popBackStack() }
            )
        }

        composable("receipt") {
            ReceiptCustomizationScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenPricing = { navController.navigate(AppRoutes.PRICING) }
            )
        }

        composable("wa_template") {
            com.daunpos.app.ui.screens.WhatsAppTemplateScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable("tables_tiers") {
            com.daunpos.app.ui.screens.TablesAndTiersScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable("promo_rules") {
            com.daunpos.app.ui.screens.PromoManagementScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable("notif_audio") {
            com.daunpos.app.ui.screens.NotifAudioSettingsScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.PRICING) {
            val pricingVm = remember { PricingViewModel() }
            PricingScreen(
                viewModel = pricingVm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.BARCODE_LABELS) {
            com.daunpos.app.ui.screens.BarcodeLabelPrintScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.OWNER_SECURITY) {
            com.daunpos.app.ui.screens.OwnerSecuritySettingsScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.AUDIT_LOG) {
            com.daunpos.app.ui.screens.ActivityAuditLogScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
