package com.todotecno.commuting.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.todotecno.commuting.ui.home.HomeScreen

/** Raíz de la UI. Acá se va a enganchar la navegación (Modo 1 / Modo 2). */
@Composable
fun CommutingApp() {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        HomeScreen(modifier = Modifier.padding(innerPadding))
    }
}
