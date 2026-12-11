package com.todotecno.commuting.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.todotecno.commuting.R
import com.todotecno.commuting.data.LocationProvider
import com.todotecno.commuting.ui.map.MapControllerImpl
import com.todotecno.commuting.ui.map.MapScreen
import com.todotecno.commuting.ui.map.UserLocationDot
import com.todotecno.commuting.ui.theme.*

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val checking = state.chequeando
    val offline = !state.enLinea && !checking
    // Solo bloquear botones de navegación (no el recenter) cuando offline o checking
    val bloqueado = offline || checking
    // Offline arranca expandido; online arranca minimizado.
    var expandido by rememberSaveable(offline) { mutableStateOf(offline) }

    // Controlador del mapa. Vive con la Home: el mapa NO se destruye al abrir la búsqueda.
    val appContext = LocalContext.current.applicationContext
    val mapController = remember(appContext) { MapControllerImpl(appContext) }

    // Permiso de ubicación (acepta precisa o aproximada)
    val locationPermissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    val hasLocationPermission = locationPermissionState.permissions.any { it.status.isGranted }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    // El usuario tocó "centrar" sin permiso: al concederlo, centramos.
    var recenterAfterPermission by remember { mutableStateOf(false) }

    val userLocation = (state.locationState as? LocationProvider.LocationState.Success)?.location

    // Pedir permiso al iniciar si todavía no está concedido
    LaunchedEffect(Unit) {
        if (!hasLocationPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            locationPermissionState.launchMultiplePermissionRequest()
        }
    }

    // Al conceder permiso: arrancar el GPS y, si el usuario lo había pedido, centrar.
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.locationProvider.forceStartLocationUpdates()
            if (recenterAfterPermission) {
                recenterAfterPermission = false
                viewModel.recenterToUserLocation()
            }
        }
    }

    // Dibujar (o ocultar) el punto del usuario cada vez que cambia la ubicación o el permiso.
    LaunchedEffect(mapController, userLocation, hasLocationPermission) {
        mapController.setUserLocation(if (hasLocationPermission) userLocation else null)
    }

    // Pedidos de re-centrado del botón. Si todavía no hay fix, se pide GPS y el controlador
    // queda esperando el primer punto.
    val currentLocation by rememberUpdatedState(userLocation)
    LaunchedEffect(viewModel, mapController) {
        viewModel.locationProvider.recenterRequests.collect {
            if (currentLocation == null) {
                viewModel.locationProvider.forceStartLocationUpdates()
            }
            mapController.centerOnUser()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // El mapa queda montado siempre; la búsqueda se dibuja encima.
        MapScreen(controller = mapController)
        // Punto del usuario dibujado en Compose sobre el mapa (no depende del renderizado GL).
        UserLocationDot(controller = mapController)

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
                    NavButton(
                        "Seguir línea · Track",
                        R.drawable.ic_navigation,
                        (state.nav == NavHome.SeguirLinea) && !bloqueado,
                        !bloqueado,
                    ) { viewModel.cambiarNav(NavHome.SeguirLinea) }
                    NavButton(
                        "Planear ruta · Route",
                        R.drawable.ic_route,
                        (state.nav == NavHome.PlanearRuta) && !bloqueado,
                        !bloqueado,
                    ) { viewModel.cambiarNav(NavHome.PlanearRuta) }
                }
                SearchField(bloqueado) { viewModel.cambiarNav(NavHome.Busqueda) }
                FilterChips(state.filtro, bloqueado) { viewModel.alternarFiltro(it) }
            }

            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                LocationStatusPill(state.locationState, hasLocationPermission)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AttributionPill()
                    RecenterButtonWithPermission(
                        locationPermissionState = locationPermissionState,
                        hasPermission = hasLocationPermission,
                        permissionRequestedOnce = permissionRequestedOnce,
                        onPermissionRequested = {
                            permissionRequestedOnce = true
                            recenterAfterPermission = true
                        },
                        viewModel = viewModel,
                    )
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
            // Pantalla de búsqueda: opaca, tapa el mapa sin destruirlo.
            SearchScreen(
                offline = offline,
            ) { viewModel.cambiarNav(NavHome.SeguirLinea) }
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
            backgroundColor = BondiBrand,
            onClick = onRetry,
        )
    }
}

/** Pantalla de búsqueda; siempre accesible (online y offline). */
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    offline: Boolean = false,
    onBack: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackgroundGradient),
    ) {
        // Header - White background with bottom border only (Figma spec)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color.White),
        ) {
            // Header row: back button + title column + offline pill (if offline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Back button - 40x40 circle, white bg, 1px border, 16px arrow
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, BondiOutlineStrong, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = "Volver",
                        modifier = Modifier.size(16.dp),
                        colorFilter = ColorFilter.tint(if (offline) BondiInkSoft else BondiInk),
                    )
                }

                // Title column - takes the remaining space so the offline pill keeps its width
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buscar línea",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BondiInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (offline) "Sin conexión · Búsqueda desactivada" else "Line search · Colectivo, Subte, Tren y Premetro",
                        fontSize = 12.sp,
                        color = if (offline) BondiDanger else BondiInkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Offline pill (only in offline state) - right side of header
                if (offline) {
                    Row(
                        modifier = Modifier
                            .background(BondiDangerSoft, RoundedCornerShape(9999.dp))
                            .border(1.dp, BondiOutlineStrong, RoundedCornerShape(9999.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_wifi_off),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            colorFilter = ColorFilter.tint(BondiDanger),
                        )
                        Text(
                            text = "Sin conexión",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BondiDanger,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Search bar - always clickable
            SearchField(
                offline = offline,
            ) { /* Search functionality not yet implemented */ }

            // Filter chips row - 8px gap
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // "Todos" - active by default
                FilterChip(
                    label = "Todos",
                    selected = true,
                    offline = offline,
                ) { /* Filter functionality not yet implemented */ }

                // Colectivo
                FilterChip(
                    label = "Colectivo",
                    iconRes = R.drawable.ic_colectivo,
                    iconResOff = R.drawable.ic_colectivo_off,
                    selected = false,
                    offline = offline,
                ) { /* Filter functionality not yet implemented */ }

                // Subte
                FilterChip(
                    label = "Subte",
                    iconRes = R.drawable.ic_subte_station,
                    iconResOff = R.drawable.ic_subte_off,
                    selected = false,
                    offline = offline,
                ) { /* Filter functionality not yet implemented */ }

                // Tren
                FilterChip(
                    label = "Tren",
                    iconRes = R.drawable.ic_tren,
                    iconResOff = R.drawable.ic_tren_off,
                    selected = false,
                    offline = offline,
                ) { /* Filter functionality not yet implemented */ }

                // Premetro
                FilterChip(
                    label = "Premetro",
                    iconRes = R.drawable.ic_premetro,
                    iconResOff = R.drawable.ic_premetro_off,
                    selected = false,
                    offline = offline,
                ) { /* Filter functionality not yet implemented */ }
            }
            HorizontalDivider(thickness = 1.dp, color = BondiOutlineStrong)
        }

        // Main Content
        if (!offline) {
            OnlineSearchContent()
        } else {
            OfflineSearchContent()
        }
    }
}

/** Contenido principal en estado online - matching Figma 2:167 */
@Composable
private fun OnlineSearchContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // "Frecuentes cerca tuyo" section
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section header with location
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Frecuentes cerca tuyo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BondiInk,
                )
                Text(
                    text = "Palermo · GPS",
                    fontSize = 12.sp,
                    color = BondiInkSoft,
                )
            }

            // Chips row - horizontal scroll
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FrequentChip(label = "152", color = Color(0xFFBA0035), iconRes = R.drawable.ic_colectivo)
                FrequentChip(label = "D", color = Color(0xFF00695C), iconRes = R.drawable.ic_subte_station)
                FrequentChip(label = "60", color = Color(0xFFBA0035), iconRes = R.drawable.ic_colectivo)
                FrequentChip(label = "Mitre", color = Color(0xFFB45309), iconRes = R.drawable.ic_tren)
                FrequentChip(label = "39", color = Color(0xFFBA0035), iconRes = R.drawable.ic_colectivo)
                FrequentChip(label = "B", color = Color(0xFF00695C), iconRes = R.drawable.ic_subte_station)
                FrequentChip(label = "Premetro", color = Color(0xFF6B4E37), iconRes = R.drawable.ic_premetro)
            }
        }

        // "Líneas en Ciudad de Buenos Aires" section
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section header with count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Líneas en Ciudad de Buenos Aires",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BondiInk,
                )
                Text(
                    text = "7 líneas",
                    fontSize = 12.sp,
                    color = BondiInkSoft,
                )
            }

            // Line cards - sample data
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LineCard(
                    modeColor = Color(0xFFBA0035),
                    modeIcon = R.drawable.ic_colectivo,
                    modeLabel = "152",
                    title = "La Boca ↔ Olivos",
                    subtitle = "Por Av. Libertador",
                    eta = "3 min",
                    etaType = "En vivo",
                    etaColor = BondiEta,
                )
                LineCard(
                    modeColor = Color(0xFF00695C),
                    modeIcon = R.drawable.ic_subte_station,
                    modeLabel = "D",
                    title = "Catedral ↔ Congreso de Tucumán",
                    subtitle = "Línea D",
                    eta = "2 min",
                    etaType = "Normal",
                    etaColor = BondiBrand,
                )
                LineCard(
                    modeColor = Color(0xFFBA0035),
                    modeIcon = R.drawable.ic_colectivo,
                    modeLabel = "60",
                    title = "Constitución ↔ Tigre/Escobar",
                    subtitle = "Por Panamericana",
                    eta = "5 min",
                    etaType = "En vivo",
                    etaColor = BondiEta,
                )
                LineCard(
                    modeColor = Color(0xFFBA0035),
                    modeIcon = R.drawable.ic_colectivo,
                    modeLabel = "39",
                    title = "Barracas ↔ Chacarita",
                    subtitle = "Por Av. Corrientes",
                    eta = "4 min",
                    etaType = "En vivo",
                    etaColor = BondiEta,
                )
                LineCard(
                    modeColor = Color(0xFFB45309),
                    modeIcon = R.drawable.ic_tren,
                    modeLabel = "Mitre",
                    title = "Tren Mitre Ramal Tigre",
                    subtitle = "Retiro ↔ Tigre",
                    eta = "7 min",
                    etaType = "A horario",
                    etaColor = BondiBrand,
                )
                LineCard(
                    modeColor = Color(0xFF00695C),
                    modeIcon = R.drawable.ic_subte_station,
                    modeLabel = "B",
                    title = "L.N. Alem ↔ J.M. de Rosas",
                    subtitle = "Línea B",
                    eta = "3 min",
                    etaType = "Normal",
                    etaColor = BondiBrand,
                )
                LineCard(
                    modeColor = Color(0xFF6B4E37),
                    modeIcon = R.drawable.ic_premetro,
                    modeLabel = "P",
                    title = "Premetro Centro Cívico",
                    subtitle = "General Savio ↔ Centro Cívico",
                    eta = "9 min",
                    etaType = "Normal",
                    etaColor = BondiBrand,
                )
            }
        }
    }
}

/** Contenido principal en estado offline - matching Figma 22:248 */
@Composable
private fun OfflineSearchContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, BondiOutlineStrong, RoundedCornerShape(16.dp))
                .padding(25.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Icon circle - 56px, #FFDAD6 bg, 24px #93000A wifi_off
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(BondiDangerSoft),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_wifi_off),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(BondiDanger),
                )
            }

            Text(
                text = "Sin conexión a internet",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = BondiInk,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "No podemos buscar líneas ni mostrar llegadas en vivo. Revisá tu Wi‑Fi o datos móviles.",
                fontSize = 14.sp,
                color = BondiInkSoft,
                textAlign = TextAlign.Center,
            )

            // Button - #003C90 rounded-full px24 py8 w/ refresh + "Reintentar conexión"
            BondiButton(
                text = "Reintentar conexión",
                iconRes = R.drawable.ic_refresh,
                backgroundColor = BondiBrand,
            ) { /* Retry functionality not yet implemented */ }
        }
    }
}

/** Chip para "Frecuentes cerca tuyo" - px12 py8, 14px icon, white 12px semibold text */
@Composable
private fun FrequentChip(
    label: String,
    color: Color,
    iconRes: Int,
) {
    Row(
        modifier = Modifier
            .background(color)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            colorFilter = ColorFilter.tint(Color.White),
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
    }
}

/** Card de línea - white, 1px border, rounded-16, p13, 44px rounded-12 mode badge */
@Composable
private fun LineCard(
    modeColor: Color,
    modeIcon: Int,
    modeLabel: String,
    title: String,
    subtitle: String,
    eta: String,
    etaType: String,
    etaColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(1.dp, BondiOutlineStrong, RoundedCornerShape(16.dp))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Mode badge - 44x44, rounded-12
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(modeColor)
                .clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(modeIcon),
                contentDescription = modeLabel,
                modifier = Modifier.size(20.dp),
                colorFilter = ColorFilter.tint(Color.White),
            )
        }

        Spacer(Modifier.width(12.dp))

        // Content column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = BondiInk,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = BondiInkSoft,
            )
        }

        // ETA + status column
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = eta,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = etaColor,
            )
            Text(
                text = etaType,
                fontSize = 12.sp,
                color = BondiInkSoft,
            )
        }
    }
}

/** Filter chip - rounded-full, px13 py6, 16dp icon + 4dp gap (Figma Search spec). */
@Composable
private fun FilterChip(
    label: String,
    iconRes: Int = 0,
    iconResOff: Int = 0,
    selected: Boolean = false,
    offline: Boolean = false,
    onClick: () -> Unit,
) {
    // Colors per state (Figma: online unselected = white bg / gray border / mode-color icon / ink text;
    // active "Todos" = brand bg+border / white text; offline = white bg / gray border / gray icon+text)
    val bgColor = when {
        offline -> Color.White
        selected -> BondiBrand
        else -> Color.White
    }
    val borderColor = when {
        selected && !offline -> BondiBrand
        else -> BondiOutlineStrong
    }
    val textColor = when {
        offline -> BondiInkSoft
        selected -> Color.White
        else -> BondiInk
    }
    val icon = when {
        offline -> iconResOff
        selected -> 0
        else -> iconRes
    }
    val iconColor = when {
        offline -> BondiInkSoft
        selected -> Color.White
        else -> modeColorForLabel(label)
    }

    Row(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(9999.dp))
            .border(1.dp, borderColor, RoundedCornerShape(9999.dp))
            .padding(horizontal = 13.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != 0) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                colorFilter = ColorFilter.tint(iconColor),
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
        )
    }
}

/** Helper to get mode color for filter chip label */
private fun modeColorForLabel(label: String): Color = when (label) {
    "Colectivo" -> BondiColectivo
    "Subte" -> BondiSubte
    "Tren" -> BondiTren
    "Premetro" -> BondiPremetro
    else -> BondiInk
}

/** Botón de re-centrar con manejo de permisos de ubicación. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RecenterButtonWithPermission(
    locationPermissionState: MultiplePermissionsState,
    hasPermission: Boolean,
    permissionRequestedOnce: Boolean,
    onPermissionRequested: () -> Unit,
    viewModel: HomeViewModel,
    disabled: Boolean = false,
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .shadow(2.dp, CircleShape)
            .size(44.dp)
            .clip(CircleShape)
            .background(BondiSurface)
            .then(
                if (disabled) Modifier
                else Modifier
                    .clickable {
                        if (hasPermission) {
                            viewModel.recenterToUserLocation()
                        } else if (!locationPermissionState.shouldShowRationale && permissionRequestedOnce) {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                            context.startActivity(intent)
                        } else {
                            onPermissionRequested()
                            locationPermissionState.launchMultiplePermissionRequest()
                        }
                    }
                    .semantics { contentDescription = "Centrar en mi ubicación" }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(
                if (!hasPermission) R.drawable.ic_my_location_off else R.drawable.ic_my_location
            ),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(
                if (disabled || !hasPermission) BondiInkSoft else BondiInk
            ),
        )
    }
}

/** Gradiente de fondo para páginas (page bg gradient de Figma - horizontal 0deg). */
val PageBackgroundGradient: Brush = Brush.horizontalGradient(
    colors = listOf(
        BondiBgGradientStart,
        BondiBgGradientMid,
        BondiBgGradientEnd,
    ),
)
/** Muestra por qué no aparece el punto de ubicación (permiso, GPS, error o buscando). */
@Composable
private fun LocationStatusPill(
    locationState: LocationProvider.LocationState,
    hasPermission: Boolean,
) {
    val texto = when {
        !hasPermission -> "Permiso de ubicación desactivado"
        locationState is LocationProvider.LocationState.Success -> null
        locationState is LocationProvider.LocationState.Error -> locationState.message
        locationState == LocationProvider.LocationState.PermissionDenied -> "Permiso de ubicación desactivado"
        else -> "Buscando tu ubicación…"
    } ?: return

    Text(
        text = texto,
        fontSize = 12.sp,
        color = BondiInkMuted,
        modifier = Modifier
            .padding(start = 16.dp, bottom = 6.dp)
            .pillFlotante(radio = 11.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
