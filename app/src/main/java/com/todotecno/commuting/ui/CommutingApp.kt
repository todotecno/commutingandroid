package com.todotecno.commuting.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.todotecno.commuting.ui.home.HomeScreen
import com.todotecno.commuting.ui.home.HomeViewModel

/** Raíz de la UI. Acá se va a enganchar la navegación (Modo 1 / Modo 2). */
@Composable
fun CommutingApp() {
    val lifecycleOwner = LocalLifecycleOwner.current
    val appContext = LocalContext.current.applicationContext

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(appContext),
    )

    // Vincular el LocationProvider del ViewModel al lifecycle actual para iniciar/detener GPS
    DisposableEffect(lifecycleOwner, homeViewModel) {
        val locationProvider = homeViewModel.locationProvider
        lifecycleOwner.lifecycle.addObserver(locationProvider)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(locationProvider)
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        HomeScreen(
            modifier = Modifier.padding(innerPadding),
            viewModel = homeViewModel,
        )
    }
}
