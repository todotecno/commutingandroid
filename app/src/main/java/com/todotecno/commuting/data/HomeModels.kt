package com.todotecno.commuting.data

/** Modos de transporte cubiertos por el API de GCBA. */
enum class ModoTransporte(val etiqueta: String) {
    Colectivo("Colectivo"),
    Subte("Subte"),
    Tren("Tren"),
    Premetro("Premetro"),
}

/** Pin vivo sobre el mapa (vehiculo o estacion). */
data class PinVivo(
    val id: String,
    val modo: ModoTransporte?,
    val etiqueta: String,
    val lat: Double,
    val lng: Double,
    val esEstacion: Boolean = false,
)

/** Linea que el usuario esta siguiendo (panel Live Tracker). */
data class LineaSeguida(
    val id: String,
    val titulo: String,
    val etaMin: Int,
    val parada: String,
    val paradaMetros: Int,
    val detalle: String,
    val siguienteMin: Int,
    val modo: ModoTransporte = ModoTransporte.Colectivo,
)

/** Estacion cercana para el acceso rapido del panel. */
data class EstacionCercana(
    val nombre: String,
    val detalle: String,
    val etaMin: Int,
    val modo: ModoTransporte,
)

/** Todo lo que la Home online necesita del API GCBA. */
data class HomeEnLinea(
    val pines: List<PinVivo>,
    val lineas: List<LineaSeguida>,
    val estacion: EstacionCercana,
)
