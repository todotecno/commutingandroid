package com.todotecno.commuting.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.todotecno.commuting.R
import com.todotecno.commuting.ui.map.MapScreen
import com.todotecno.commuting.ui.theme.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val offline = !state.enLinea && !state.chequeando
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    Box(modifier = modifier.fillMaxSize()) {
        // Fondo: Mapa
        MapScreen()

        // Overlay Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrandPill(offline)
                Spacer(Modifier.weight(1f))
                HeaderBadge(offline)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavButton("Seguir línea · Track", R.drawable.ic_navigation, true) { viewModel.cambiarNav(NavHome.SeguirLinea) }
                NavButton("Planear ruta · Route", R.drawable.ic_route, false) { viewModel.cambiarNav(NavHome.PlanearRuta) }
            }
            SearchField(offline)
            FilterChips(state.filtro, offline) { viewModel.alternarFiltro(it) }
        }

        // Overlay Bottom (solo para offline/esperando)
        if (offline) {
            ModalBottomSheet(
                onDismissRequest = {},
                sheetState = sheetState,
                containerColor = BondiSurface,
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(androidx.compose.ui.res.painterResource(R.drawable.ic_wifi_off), null, Modifier.size(48.dp))
                    Text("Sin conexión a internet", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("No podemos ubicar colectivos, subtes ni trenes en vivo. Revisá tu Wi-Fi o datos móviles.", color = BondiInkSoft)
                    Spacer(Modifier.height(24.dp))
                    BondiButton("Reintentar conexión", R.drawable.ic_refresh) { viewModel.cargar() }
                }
            }
        }
    }
}
