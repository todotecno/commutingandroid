package com.todotecno.commuting.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todotecno.commuting.R
import com.todotecno.commuting.data.ModoTransporte
import com.todotecno.commuting.ui.theme.BondiBrand
import com.todotecno.commuting.ui.theme.BondiColectivo
import com.todotecno.commuting.ui.theme.BondiDanger
import com.todotecno.commuting.ui.theme.BondiDangerBg
import com.todotecno.commuting.ui.theme.BondiInk
import com.todotecno.commuting.ui.theme.BondiInkMuted
import com.todotecno.commuting.ui.theme.BondiInkSoft
import com.todotecno.commuting.ui.theme.BondiOutline
import com.todotecno.commuting.ui.theme.BondiOutlineStrong
import com.todotecno.commuting.ui.theme.BondiPremetro
import com.todotecno.commuting.ui.theme.BondiShadowBottomSheet
import com.todotecno.commuting.ui.theme.BondiShadowCard
import com.todotecno.commuting.ui.theme.BondiShadowFloating
import com.todotecno.commuting.ui.theme.BondiSubte
import com.todotecno.commuting.ui.theme.BondiSurface
import com.todotecno.commuting.ui.theme.BondiSurfaceMuted
import com.todotecno.commuting.ui.theme.BondiSurfacePale
import com.todotecno.commuting.ui.theme.BondiTren

/** Color de cada modo de transporte (pines, chips). */
@Composable
fun colorModo(modo: ModoTransporte): Color = when (modo) {
    ModoTransporte.Colectivo -> BondiColectivo
    ModoTransporte.Subte -> BondiSubte
    ModoTransporte.Tren -> BondiTren
    ModoTransporte.Premetro -> BondiPremetro
}

@Composable
fun iconoModo(modo: ModoTransporte): Int = when (modo) {
    ModoTransporte.Colectivo -> R.drawable.ic_colectivo
    ModoTransporte.Subte -> R.drawable.ic_subte
    ModoTransporte.Tren -> R.drawable.ic_tren
    ModoTransporte.Premetro -> R.drawable.ic_premetro
}

@Composable
fun iconoModoOffline(modo: ModoTransporte): Int = when (modo) {
    ModoTransporte.Colectivo -> R.drawable.ic_colectivo_off
    ModoTransporte.Subte -> R.drawable.ic_subte_off
    ModoTransporte.Tren -> R.drawable.ic_tren_off
    ModoTransporte.Premetro -> R.drawable.ic_premetro_off
}

/** Base para las "pills" flotantes sobre el mapa. */
fun Modifier.pillFlotante(
    radio: Dp = 20.dp,
    sombra: Dp = 2.dp,
) = this
    .shadow(sombra, RoundedCornerShape(radio), spotColor = BondiShadowFloating, ambientColor = BondiShadowFloating)
    .clip(RoundedCornerShape(radio))
    .background(BondiSurface)

/** Bottom Sheet container con sombra y bordes redondeados superiores (estilo Figma). */
@Composable
fun BondiBottomSheet(
    modifier: Modifier = Modifier,
    sheetState: androidx.compose.material3.ModalBottomSheetState,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = BondiSurface,
        modifier = modifier
            .background(BondiSurface)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .border(1.dp, BondiOutlineStrong, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                spotColor = BondiShadowBottomSheet,
                ambientColor = BondiShadowBottomSheet
            ),
        sheetContent = content,
    )
}

/** Contenido del bottom sheet con handle y padding estándar. */
@Composable
fun BottomSheetContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Handle / Grabber
        Grabber()
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** Manija de arrastre del bottom sheet (estilo Figma: 40x4dp, centrado). */
@Composable
fun Grabber() {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BondiOutline),
    )
}

/** Tarjeta de estado vacío offline (estilo Figma: icono + titulo + descripcion + boton). */
@Composable
fun OfflineEmptyCard(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Icono wifi off en círculo
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(BondiDangerBg),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_wifi_off),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(BondiDanger),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Sin conexión a internet",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = BondiInk,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "No podemos ubicar colectivos, subtes ni trenes en vivo. Revisá tu Wi-Fi o datos móviles.",
            fontSize = 14.sp,
            color = BondiInkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        BondiButton(
            text = "Reintentar conexión",
            iconRes = R.drawable.ic_refresh,
            onClick = onRetry,
        )
    }
}

/** Contenido minimizado del bottom sheet (offline): solo handle + primera fila + botón expandir. */
@Composable
fun MinimizedOfflineSheetContent(
    modifier: Modifier = Modifier,
    onExpand: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Grabber()
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Sin conexión",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = BondiInk,
                )
                Text(
                    text = "No hay datos en vivo disponibles",
                    fontSize = 12.sp,
                    color = BondiInkSoft,
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BondiSurfacePale)
                    .clickable(onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = "Expandir panel",
                    modifier = Modifier.size(24.dp),
                    tint = BondiInkMuted,
                )
            }
        }
    }
}

/** Contenido minimizado del bottom sheet (online): handle + línea seguida + botón expandir. */
@Composable
fun MinimizedOnlineSheetContent(
    modifier: Modifier = Modifier,
    linea: String = "Línea 152",
    eta: String = "3 min",
    onExpand: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Grabber()
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Siguiendo $linea",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = BondiInk,
                )
                Text(
                    text = "Próximo en $eta · Parada más cercana",
                    fontSize = 12.sp,
                    color = BondiInkSoft,
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BondiSurfacePale)
                    .clickable(onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = "Expandir panel",
                    modifier = Modifier.size(24.dp),
                    tint = BondiInkMuted,
                )
            }
        }
    }
}

/** Barra "BondiMap BA" del header. */
@Composable
fun BrandPill(offline: Boolean) {
    Row(
        modifier = Modifier
            .pillFlotante()
            .height(36.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(
                if (offline) R.drawable.ic_navigation_off else R.drawable.ic_navigation
            ),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "BondiMap BA",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = BondiInk,
        )
    }
}

/** Badge derecho del header: "CABA" (online) o "Sin conexión" (offline). */
@Composable
fun HeaderBadge(offline: Boolean) {
    if (!offline) {
        Row(
            modifier = Modifier
                .pillFlotante()
                .height(28.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("CABA", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BondiInkMuted)
        }
        return
    }
    Row(
        modifier = Modifier
            .pillFlotante()
            .height(28.dp)
            .background(BondiDanger.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_wifi_off),
            contentDescription = null,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = "Sin conexión",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = BondiDanger,
        )
    }
}

/** Botones de modo del header ("Seguir línea · Track" / "Planea ruta · Route"). */
@Composable
fun RowScope.NavButton(
    label: String,
    iconRes: Int,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .weight(1f)
            .pillFlotante(radio = 18.dp)
            .background(if (active) BondiBrand else BondiSurface)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .height(36.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            colorFilter = if (active) ColorFilter.tint(Color.White) else ColorFilter.tint(BondiInkMuted),
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else BondiInk,
            maxLines = 1,
        )
    }
}

/** Barra de busqueda; en offline queda deshabilitada. */
@Composable
fun SearchField(offline: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pillFlotante(radio = 14.dp)
            .background(if (offline) BondiSurfaceMuted else BondiSurface)
            .height(48.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(
                if (offline) R.drawable.ic_search_off else R.drawable.ic_search
            ),
            contentDescription = null,
            modifier = Modifier
                .size(16.dp)
                .padding(start = 4.dp),
            colorFilter = if (offline) ColorFilter.tint(BondiInkSoft) else null,
        )
        Text(
            text = if (offline) "Sin conexión · Búsqueda desactivada" else "Buscar línea (152, Subte D, Mitre)…",
            fontSize = 14.sp,
            color = BondiInkSoft,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (offline) BondiSurfacePale else BondiBrand),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(
                    if (offline) R.drawable.ic_search_off else R.drawable.ic_search
                ),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                colorFilter = if (offline) ColorFilter.tint(BondiInkSoft) else null,
            )
        }
    }
}

/** Chips de filtro por modo de transporte. */
@Composable
fun FilterChips(
    filtro: ModoTransporte?,
    offline: Boolean,
    onToggle: (ModoTransporte) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModoTransporte.entries.forEach { modo ->
            val activo = filtro == modo
            Row(
                modifier = Modifier
                    .pillFlotante(radio = 17.dp)
                    .background(
                        when {
                            offline -> BondiSurface
                            activo -> colorModo(modo)
                            else -> BondiSurface
                        }
                    )
                    .then(if (offline) Modifier else Modifier.clickable { onToggle(modo) })
                    .height(34.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Image(
                    painter = painterResource(
                        if (offline) iconoModoOffline(modo) else iconoModo(modo)
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    colorFilter = if (activo && !offline) ColorFilter.tint(Color.White) else null,
                )
                Text(
                    text = modo.etiqueta,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        offline -> BondiInkSoft
                        activo -> Color.White
                        else -> BondiInk
                    },
                )
            }
        }
    }
}

/** Pill de atribucion del mapa. */
@Preview
@Composable
fun AttributionPill() {
    Text(
        text = "OpenFreeMap · MapLibre · GCBA",
        fontSize = 11.sp,
        color = BondiInkMuted,
        modifier = Modifier
            .pillFlotante(radio = 11.dp)
            .height(22.dp)
            .padding(horizontal = 10.dp),
    )
}

/** Boton circular para re-centrar la camara. */
@Preview
@Composable
fun RecenterButton(offline: Boolean = false, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .shadow(2.dp, CircleShape)
            .size(44.dp)
            .clip(CircleShape)
            .background(BondiSurface)
            .then(if (offline) Modifier else Modifier.clickable(onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(
                if (offline) R.drawable.ic_my_location_off else R.drawable.ic_my_location
            ),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Boton primario redondo ("Reintentar conexión"). */
@Composable
fun BondiButton(text: String, iconRes: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(BondiBrand)
            .alpha(if (enabled) 1f else 0.5f)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .height(40.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
    }
}
