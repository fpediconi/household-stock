package com.example.householdstock

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.camera.core.ExperimentalGetImage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.householdstock.data.remote.FirestoreRepository
import com.example.householdstock.ui.auth.AuthViewModel
import com.example.householdstock.ui.auth.LoginScreen
import com.example.householdstock.ui.product.ProductFormScreen
import com.example.householdstock.ui.scanner.ScannerScreen
import com.example.householdstock.ui.scanner.ScannerViewModel
import com.example.householdstock.ui.scanner.ScannerViewModelFactory
import com.example.householdstock.ui.stock.ProductsViewModel
import com.example.householdstock.ui.stock.StockScreen

// ▼ IMPORTS del resumen
import com.example.householdstock.ui.summary.SummaryScreen
import com.example.householdstock.ui.summary.SummaryViewModel

import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

// Rutas simples
// Rutas simples
object Route {
    object Login        { const val r = "login" }
    object Stock        { const val r = "stock" }
    object Scanner      { const val r = "scanner?mode={mode}" } // <-- con query param
    object ProductEdit  { const val r = "product/edit/{id}" }
    object Summary      { const val r = "summary" }
}


@OptIn(ExperimentalGetImage::class)
class MainActivity : ComponentActivity() {

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // Repo + VMs
            val authVM = remember { AuthViewModel() }
            val householdId = "hogar-fran-belu" // TODO: obtener dinámico si aplica
            val repo = remember { FirestoreRepository(Firebase.firestore, Firebase.auth, householdId) }
            val productsVM = remember { ProductsViewModel(repo) }

            // Scanner VM con factory
            val scannerVm: ScannerViewModel = viewModel(factory = ScannerViewModelFactory(repo))

            // ▼ Summary VM (sin DI)
            val summaryViewModel = remember { SummaryViewModel(repo) }

            val nav = rememberNavController()

            MaterialTheme {
                Surface {
                    NavHost(
                        navController = nav,
                        startDestination = if (authVM.user == null) Route.Login.r else Route.Stock.r
                    ) {
                        composable(Route.Login.r) {
                            LoginScreen(
                                vm = authVM,
                                onLogged = {
                                    nav.navigate(Route.Stock.r) {
                                        popUpTo(Route.Login.r) { inclusive = true }
                                    }
                                },
                                onError = { msg ->
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        composable(Route.Stock.r) {
                            StockScreen(
                                vm = productsVM,
                                onScan = { mode ->                        // <-- AHORA recibe ScanMode
                                    nav.navigate("scanner?mode=${mode.name}")
                                },
                                onOpenProductEdit = { id -> nav.navigate("product/edit/$id") },
                                onOpenSummary = { nav.navigate(Route.Summary.r) },
                                onSignOut = {
                                    Firebase.auth.signOut()
                                    nav.navigate(Route.Login.r) {
                                        popUpTo(Route.Stock.r) { inclusive = true }
                                    }
                                }
                            )
                        }


                        composable(
                            route = Route.Scanner.r,
                            arguments = listOf(navArgument("mode") {
                                type = NavType.StringType
                                defaultValue = "ADD"
                            })
                        ) { backStackEntry ->
                            val modeStr = backStackEntry.arguments?.getString("mode") ?: "ADD"
                            val mode = com.example.householdstock.ui.scanner.ScanMode.valueOf(modeStr)
                            ScannerScreen(
                                vm = scannerVm,
                                mode = mode,                              // <-- pasar el modo
                                onNavigateEdit = { id -> nav.navigate("product/edit/$id") },
                                onClose = { nav.popBackStack() }
                            )
                        }


                        composable(
                            route = Route.ProductEdit.r,
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val id = backStackEntry.arguments?.getString("id") ?: return@composable
                            ProductFormScreen(
                                productId = id,
                                repo = repo,
                                onSaved = {
                                    nav.popBackStack()
                                    Toast.makeText(this@MainActivity, "Producto guardado", Toast.LENGTH_SHORT).show()
                                },
                                onCancel = { nav.popBackStack() }
                            )
                        }

                        // ▼ NUEVO COMPOSABLE: Summary
                        composable(Route.Summary.r) {
                            SummaryScreen(
                                vm = summaryViewModel,
                                onBack = { nav.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
