package com.todotecno.commuting.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.todotecno.commuting.R
import com.todotecno.commuting.ui.map.MapScreen
import com.todotecno.commuting.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val offline = !state.enLinea && !state.chequeando
    val checking = state.chequeando
    
    // Sheet state: expanded for offline/online full, minimized for online when not actively tracking
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipPartiallyExpanded = false,
    )
    
    // Track if sheet should be expanded (offline always expanded, online expanded when tracking)
    val sheetExpanded = remember { mutableStateOf(offline) }
    // Auto-expand when offline
    LaunchedEffect(offline) {
        if (offline && sheetState.isHidden) {
            sheetState.show()
            sheetExpanded.value = true
        } else if (!offline && sheetState.isHidden) {
            // Online: start minimized (we'll animate to minimized state)
            sheetExpanded.value = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Fondo: Gradiente de página (Figma: linear-gradient 90deg #EEF2F7, #FAF8FF, #FFFFFF)
        PageBackground()
        
        // Mapa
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
                NavButton(
                    "Seguir línea · Track", 
                    R.drawable.ic_navigation, 
                    state.nav == NavHome.SeguirLinea && !offline && !checking
                ) { if (!offline && !checking) viewModel.cambiarNav(NavHome.SeguirLinea) }
                NavButton(
                    "Planear ruta · Route", 
                    R.drawable.ic_route, 
                    state.nav == NavHome.PlanearRuta && !offline && !checking
                ) { if (!offline && !checking) viewModel.cambiarNav(NavHome.PlanearRuta) }
            }
            SearchField(offline || checking)
            FilterChips(state.filtro, offline || checking) { viewModel.alternarFiltro(it) }
        }

        // Overlay Bottom - Bottom Sheet
        BondiBottomSheet(
            sheetState = sheetState,
            onDismissRequest = {},
        ) {
            // Determinar contenido según estado
            if (offline || checking) {
                // Offline/Checking: Expanded full sheet
                BottomSheetContent {
                    if (checking) {
                        CheckingSheetContent(onRetry = { viewModel.cargar() })
                    } else {
                        OfflineEmptyCard(onRetry = { viewModel.cargar() })
                    }
                }
            } else {
                // Online: Minimized or Expanded based on tracking state
                val linea = state.feed?.lineas?.firstOrNull()
                if (sheetExpanded.value) {
                    // Expanded online content (Live Tracker)
                    BottomSheetContent {
                        OnlineExpandedSheetContent(
                            linea = linea,
                            estacion = state.feed?.estacion,
                            pines = state.feed?.pines ?: emptyList(),
                        )
                    }
                } else {
                    // Minimized online content
                    MinimizedOnlineSheetContent(
                        linea = linea?.titulo?.takeIf { it.isNotBlank() } ?: "Línea 152",
                        eta = linea?.etaMin?.let { "$it min" } ?: "3 min",
                        onExpand = { 
                            sheetState.show() 
                            sheetExpanded.value = true 
                        },
                    )
                }
            }
        }
    }
}

/** Fondo de página con gradiente (Figma: 3 capas linear-gradient 90deg). */
@Composable
fun PageBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        BondiBgGradientStart,  // #EEF2F7
                        BondiBgGradientMid,    // #FAF8FF
                        BondiBgGradientEnd,    // #FFFFFF
                    ),
                    startX = 0f,
                    endX = 1f,
                )
            ),
    )
}

/** Contenido del sheet mientras se verifica conexión. */
@Composable
fun CheckingSheetContent(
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
        androidx.compose.material3.CircularProgressIndicator(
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
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        BondiButton(
            text = "Reintentar ahora",
            iconRes = R.drawable.ic_refresh,
            onClick = onRetry,
        )
    }
}

/** Contenido expandido del bottom sheet online (Live Tracker). */
@Composable
fun OnlineExpandedSheetContent(
    modifier: Modifier = Modifier,
    linea: com.todotecno.commuting.data.LineaSeguida? = null,
    estacion: com.todotecno.commuting.data.EstacionCercana? = null,
    pines: List<com.todotecno.commuting.data.PinVivo> = emptyList(),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        // Panel 1: Live Tracker
        if (linea != null) {
            LiveTrackerCard(linea = linea)
            Spacer(Modifier.height(16.dp))
        }
        
        // Panel 2: Estación cercana
        if (estacion != null) {
            NearbyStationCard(estacion = estacion)
            Spacer(Modifier.height(16.dp))
        }
        
        // Panel 3: Líneas cercanas (pines)
        if (pines.isNotEmpty()) {
            NearbyLinesCard(pines = pines)
        }
    }
}

/** Tarjeta Live Tracker (línea seguida). */
@Composable
fun LiveTrackerCard(
    modifier: Modifier = Modifier,
    linea: com.todotecno.commuting.data.LineaSeguida,
) {
    val modoColor = colorModo(linea.titulo.takeIf { it.contains("Colectivo") }?.let { com.todotecno.commuting.data.ModoTransporte.Colectivo }
        ?: linea.titulo.takeIf { it.contains("Subte") }?.let { com.todotecno.commuting.data.ModoTransporte.Subte }
        ?: linea.titulo.takeIf { it.contains("Tren") }?.let { com.todotecno.commuting.data.ModoTransporte.Tren }
        ?: com.todotecno.commuting.data.ModoTransporte.Colectivo)
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BondiSurface)
            .clip(RoundedCornerShape(16.dp))
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = BondiShadowCard, ambientColor = BondiShadowCard)
            .padding(16.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(modoColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(iconoModo(
                                linea.titulo.takeIf { it.contains("Colectivo") }?.let { com.todotecno.commuting.data.ModoTransporte.Colectivo }
                                    ?: linea.titulo.takeIf { it.contains("Subte") }?.let { com.todotecno.commuting.data.ModoTransporte.Subte }
                                    ?: linea.titulo.takeIf { it.contains("Tren") }?.let { com.todotecno.commuting.data.ModoTransporte.Tren }
                                    ?: com.todotecno.commuting.data.ModoTransporte.Colectivo
                            )),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(modoColor),
                        )
                    }
                    Column {
                        Text(
                            text = linea.titulo,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BondiInk,
                        )
                        Text(
                            text = linea.detalle,
                            fontSize = 12.sp,
                            color = BondiInkSoft,
                        )
                    }
                }
                Column(horizontalArrangement = Arrangement.End) {
                    Text(
                        text = "${linea.etaMin} min",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = BondiInk,
                    )
                    Text(
                        text = "Próximo: ${linea.siguienteMin} min",
                        fontSize = 12.sp,
                        color = BondiInkSoft,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Parada: ${linea.parada} (${linea.paradaMetros}m)",
                    fontSize = 13.sp,
                    color = BondiInkMuted,
                )
                Text(
                    text = "Ver en mapa",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BondiBrand,
                )
            }
        }
    }
}

/** Tarjeta estación cercana. */
@Composable
fun NearbyStationCard(
    modifier: Modifier = Modifier,
    estacion: com.todotecno.commuting.data.EstacionCercana,
) {
    val modoColor = colorModo(estacion.modo)
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BondiSurface)
            .clip(RoundedCornerShape(16.dp))
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = BondiShadowCard, ambientColor = BondiShadowCard)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(modoColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(iconoModo(estacion.modo)),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(modoColor),
                    )
                }
                Column {
                    Text(
                        text = estacion.nombre,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = BondiInk,
                    )
                    Text(
                        text = estacion.detalle,
                        fontSize = 12.sp,
                        color = BondiInkSoft,
                    )
                }
            }
            Text(
                text = "${estacion.etaMin} min",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BondiInk,
            )
        }
    }
}

/** Tarjeta líneas cercanas. */
@Composable
fun NearbyLinesCard(
    modifier: Modifier = Modifier,
    pines: List<com.todotecno.commuting.data.PinVivo>,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BondiSurface)
            .clip(RoundedCornerShape(16.dp))
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = BondiShadowCard, ambientColor = BondiShadowCard)
            .padding(16.dp),
    ) {
        Column {
            Text(
                text = "Líneas cercanas",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = BondiInk,
            )
            Spacer(Modifier.height(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pines.take(5).forEach { pin ->
                    val modoColor = colorModo(pin.modo ?: com.todotecno.commuting.data.ModoTransporte.Colectivo)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BondiSurfacePale),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(modoColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(iconoModo(pin.modo ?: com.todotecno.commuting.data.ModoTransporte.Colectivo)),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(modoColor),
                                )
                            }
                            Text(
                                text = pin.etiqueta,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = BondiInk,
                            )
                        }
                        // Botón seguir
                        Text(
                            text = "Seguir",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BondiBrand,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
