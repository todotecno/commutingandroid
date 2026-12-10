package com.todotecno.commuting.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.todotecno.commuting.R
import com.todotecno.commuting.ui.map.MapScreen
import com.todotecno.commuting.ui.theme.*

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val checking = state.chequeando
    val offline = !state.enLinea && !checking
    val bloqueado = offline || checking
    // Offline arranca expandido; online arranca minimizado.
    var expandido by rememberSaveable(offline) { mutableStateOf(offline) }

    Box(modifier = modifier.fillMaxSize()) {
        MapScreen()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandPill(offline)
                Spacer(Modifier.weight(1f))
                HeaderBadge(offline)
            }
            Row(
                modifier = Modifier.pillFlotante(radio = 22.dp).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NavButton("Seguir línea · Track", R.drawable.ic_navigation,
                    state.nav == NavHome.SeguirLinea && !bloqueado, !bloqueado,
                ) { viewModel.cambiarNav(NavHome.SeguirLinea) }
                NavButton("Planear ruta · Route", R.drawable.ic_route,
                    state.nav == NavHome.PlanearRuta && !bloqueado, !bloqueado,
                ) { viewModel.cambiarNav(NavHome.PlanearRuta) }
            }
            SearchField(bloqueado)
            FilterChips(state.filtro, bloqueado) { viewModel.alternarFiltro(it) }
        }

        Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            // TODO: conectar el botón con la cámara y la ubicación del usuario.
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AttributionPill()
                RecenterButton(bloqueado)
            }
            AnchoredSheet(expandido, onToggle = { expandido = !expandido }) {
                when {
                    checking -> CheckingSheetContent(onRetry = viewModel::cargar)
                    offline && expandido -> OfflineEmptyCard(onRetry = viewModel::cargar)
                    offline -> SheetTitle("Sin conexión", "No hay datos en vivo disponibles")
                    else -> TransporteCercano(state, expandido, viewModel::seleccionarLinea)
                }
            }
        }
    }
}

/** Contenido del sheet mientras se verifica conexión. */
@Composable
private fun CheckingSheetContent(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Spinner animado
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = BondiBrand,
            strokeWidth = 4.dp,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Verificando conexión…",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = BondiInk,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Comprobando disponibilidad de datos en vivo del GCBA.",
            fontSize = 14.sp,
            color = BondiInkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        BondiButton(
            text = "Reintentar ahora",
            iconRes = R.drawable.ic_refresh,
            onClick = onRetry,
        )
    }
}
