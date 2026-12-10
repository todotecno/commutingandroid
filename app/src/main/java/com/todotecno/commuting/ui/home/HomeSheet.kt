package com.todotecno.commuting.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todotecno.commuting.data.EstacionCercana
import com.todotecno.commuting.data.LineaSeguida
import com.todotecno.commuting.ui.theme.*

/** Panel anclado abajo. No es modal: el mapa y el header siguen siendo usables. */
@Composable
fun AnchoredSheet(expandido: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        color = BondiSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column(Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            // Área táctil de la manija: expande o minimiza.
            Box(
                Modifier.fillMaxWidth().clickable(onClickLabel = if (expandido) "Minimizar panel" else "Expandir panel", onClick = onToggle)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Grabber() }
            content()
        }
    }
}

@Composable
private fun Grabber() {
    Box(
        Modifier
            .size(width = 36.dp, height = 4.dp)
            .clip(CircleShape)
            .background(BondiOutlineStrong),
    )
}

@Composable
fun SheetTitle(titulo: String, detalle: String) {
    Column {
        Text(titulo, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BondiInk)
        Text(detalle, fontSize = 12.sp, color = BondiInkSoft)
    }
}

/** Panel "Transporte cercano" (Figma: Home). */
@Composable
fun TransporteCercano(state: HomeUiState, expandido: Boolean, onSelect: (String) -> Unit) {
    val lineas = state.feed?.lineas.orEmpty().filter { state.filtro == null || it.modo == state.filtro }
    val linea = lineas.firstOrNull { it.id == state.lineaSel } ?: lineas.firstOrNull()

    SheetTitle("Transporte cercano", "Live ETA · Parada estimada por GPS")
    if (!expandido) return

    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        lineas.forEach { l ->
            val activa = l.id == linea?.id
            Text(
                text = l.id,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (activa) Color.White else BondiInk,
                modifier = Modifier.clip(CircleShape)
                    .background(if (activa) colorModo(l.modo) else BondiSurfacePale)
                    .clickable { onSelect(l.id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    if (linea != null) LineaCard(linea) else Text("No hay líneas cercanas para este filtro.", color = BondiInkSoft)

    val estacion = state.feed?.estacion
    if (estacion != null && (state.filtro == null || estacion.modo == state.filtro)) {
        Spacer(Modifier.height(12.dp))
        EstacionRow(estacion)
    }
}

private fun Modifier.tarjeta() = fillMaxWidth()
    .border(1.dp, BondiOutline, RoundedCornerShape(16.dp))
    .padding(16.dp)

@Composable
private fun LineaCard(linea: LineaSeguida) {
    Column(Modifier.tarjeta()) {
        Row {
            Column(Modifier.weight(1f)) {
                Text(linea.titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BondiInk)
                Text("Parada más cercana: ${linea.parada} (${linea.paradaMetros} m)", fontSize = 12.sp, color = BondiInkSoft)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${linea.etaMin} min", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BondiLive)
                Text("En vivo", fontSize = 12.sp, color = BondiInkSoft)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row {
            Text(linea.detalle, fontSize = 13.sp, color = BondiInkMuted, modifier = Modifier.weight(1f))
            Text("Sig: ${linea.siguienteMin} min", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BondiInk)
        }
    }
}

@Composable
private fun EstacionRow(estacion: EstacionCercana) {
    Row(Modifier.tarjeta(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(colorModo(estacion.modo)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(iconoModo(estacion.modo)), null, Modifier.size(16.dp), colorFilter = ColorFilter.tint(Color.White))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(estacion.nombre, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BondiInk)
            Text(estacion.detalle, fontSize = 12.sp, color = BondiInkSoft)
        }
        Text("${estacion.etaMin} min", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BondiLive)
    }
}
