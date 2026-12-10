package com.todotecno.commuting.data

/**
 * Catalogo estatico de lineas de CABA (fallback del diseno offline y demo online).
 * Datos aproximados alrededor de Plaza Italia / Palermo.
 */
object DatosDemo {

    /** Centro del mapa en la Home: Plaza Italia. */
    val CENTRO = Pair(-34.5987, -58.3838)
    const val ZOOM = 14.5

    /** Posiciones demo para cuando el API no trae lat/lng del vehiculo. */
    private val POSICIONES = listOf(
        Pair(-34.5996, -58.3858),
        Pair(-34.5970, -58.3856),
        Pair(-34.6006, -58.3872),
        Pair(-34.5985, -58.3845),
        Pair(-34.6012, -58.3830),
        Pair(-34.5965, -58.3820),
    )

    fun posicion(i: Int) = POSICIONES[i % POSICIONES.size]

    val LINEAS = listOf(
        LineaSeguida(
            id = "152",
            titulo = "Colectivo 152 · Olivos",
            etaMin = 3,
            parada = "Av. Santa Fe 3240",
            paradaMetros = 140,
            detalle = "Colectivo más cercano a 420 m · 2 paradas",
            siguienteMin = 6,
        ),
        LineaSeguida(
            id = "60",
            titulo = "Colectivo 60 · Constitución",
            etaMin = 5,
            parada = "Av. Santa Fe 3100",
            paradaMetros = 220,
            detalle = "Colectivo más cercano a 610 m · 3 paradas",
            siguienteMin = 11,
        ),
        LineaSeguida(
            id = "39",
            titulo = "Colectivo 39 · Chacarita",
            etaMin = 8,
            parada = "Av. Las Heras 2500",
            paradaMetros = 350,
            detalle = "Colectivo más cercano a 900 m · 4 paradas",
            siguienteMin = 14,
        ),
        LineaSeguida(
            id = "Subte D",
            modo = ModoTransporte.Subte,
            titulo = "Subte D · Congreso de Tucumán",
            etaMin = 2,
            parada = "Estación Plaza Italia",
            paradaMetros = 180,
            detalle = "Formación más cercana a 2 paradas",
            siguienteMin = 5,
        ),
        LineaSeguida(
            id = "Mitre",
            modo = ModoTransporte.Tren,
            titulo = "Tren Mitre · José León Suárez",
            etaMin = 7,
            parada = "Estación Palermo",
            paradaMetros = 640,
            detalle = "Formación más cercana a 3 paradas",
            siguienteMin = 15,
        ),
    )

    val PINES = listOf(
        PinVivo("152", ModoTransporte.Colectivo, "152 · 3m", -34.5996, -58.3858),
        PinVivo("60", ModoTransporte.Colectivo, "60 · 5m", -34.5970, -58.3856),
        PinVivo("D", ModoTransporte.Subte, "D · 2m", -34.5985, -58.3845),
        PinVivo("Mitre", ModoTransporte.Tren, "Mitre · 7m", -34.6006, -58.3872),
        PinVivo("plaza-italia", ModoTransporte.Subte, "Plaza Italia", -34.5987, -58.3838, esEstacion = true),
    )

    val ESTACION = EstacionCercana(
        nombre = "Estación Plaza Italia",
        detalle = "Subte Línea D · A 180 m",
        etaMin = 2,
        modo = ModoTransporte.Subte,
    )
}
