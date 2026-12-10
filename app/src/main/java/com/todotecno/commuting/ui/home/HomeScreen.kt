package com.todotecno.commuting.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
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
        // Solo mostrar el mapa si no estamos en la pantalla de búsqueda
        if (state.nav != NavHome.Busqueda) {
            MapScreen()
        }

        // Solo mostrar el header y bottom sheet si no estamos en la pantalla de búsqueda
        if (state.nav != NavHome.Busqueda) {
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
                SearchField(bloqueado) { viewModel.cambiarNav(NavHome.Busqueda) }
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
        } else {
            // Renderizar pantalla de búsqueda cuando nav == Busqueda
            SearchScreen(
                offline = offline,
                onBack = { viewModel.cambiarNav(NavHome.SeguirLinea) }
            )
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
            fontWeight = FontWeight.SemiBold,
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

/** Pantalla de búsqueda; siempre accesible (online y offline). */
@Composable
fun SearchScreen(
    offline: Boolean = false,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackgroundGradient),
    ) {
        // Header con botón retroceso
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BondiBackButton(offline, onBack)
            Spacer(Modifier.weight(1f))
            Text(
                text = "Buscar",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = BondiInk,
            )
        }

        // Contenido de búsqueda
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            // Campo de búsqueda
            SearchField(offline, onClick = {})
            Spacer(Modifier.height(16.dp))

            // Estado vacío de búsqueda
            SearchEmptyState(offline)
        }
    }
}

/** Botón de retroceso para pantalla de búsqueda; siempre clickable (online y offline). */
@Composable
private fun BondiBackButton(offline: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(BondiSurface)
            .border(1.dp, BondiOutlineStrong, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = "Volver",
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(if (offline) BondiInkSoft else BondiInk),
        )
    }
}

/** Estado vacío para pantalla de búsqueda. */
@Composable
private fun SearchEmptyState(offline: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(if (offline) BondiSurfaceMuted else BondiBrand.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(
                    if (offline) R.drawable.ic_search_off else R.drawable.ic_search
                ),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                colorFilter = if (offline) ColorFilter.tint(BondiInkSoft) else ColorFilter.tint(BondiBrand),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = if (offline) "Sin conexión a internet" else "¿Qué línea buscás?",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = BondiInk,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (offline) {
                "No podemos realizar búsquedas sin conexión. Revá tu Wi-Fi o datos móviles."
            } else {
                "Ingresá el nombre de una línea, parada o estación para comenzar."
            },
            fontSize = 14.sp,
            color = BondiInkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

/** Gradiente de fondo para páginas (page bg gradient de Figma). */
val PageBackgroundGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFFEEF2F7),
        Color(0xFFFAF8FF),
        Color(0xFFFFFFFF),
    ),
    angle = 90f,
)
