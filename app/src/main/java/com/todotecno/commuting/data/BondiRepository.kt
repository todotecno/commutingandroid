package com.todotecno.commuting.data

/**
 * Fuente de datos de la Home.
 * Si el API de GCBA no responde o no trae datos, [cargarHome] devuelve null y
 * la UI muestra la Home offline.
 */
class BondiRepository(
    private val fetch: suspend () -> String? = { GcbaApi.fetch(GcbaApi.DATASET_ARRIBOS) },
) {

    /** @return datos para la Home online, o null si el API no devolvio nada util. */
    suspend fun cargarHome(): HomeEnLinea? {
        val payload = fetch() ?: return null
        val arribos = GcbaApi.parseLista<ArriboGcba>(payload)?.filterNotNull() ?: return null
        if (arribos.isEmpty()) return null
        return mapear(arribos)
    }

    private fun mapear(arribos: List<ArriboGcba>): HomeEnLinea {
        // Un pin por linea, con el arribo mas cercano de cada una.
        val porLinea = arribos
            .filter { !it.linea.isNullOrBlank() }
            .groupBy { it.linea!! }
            .mapValues { (_, filas) -> filas.minByOrNull { minutos(it.tiempo) } }

        val pines = porLinea.values.filterNotNull().mapIndexed { i, a ->
            val (lat, lng) = if (a.lat != null && a.lng != null) {
                a.lat to a.lng
            } else {
                DatosDemo.posicion(i)
            }
            PinVivo(
                id = a.linea!!,
                modo = modoDe(a.tipo),
                etiqueta = "${a.linea} · ${minutos(a.tiempo)}m",
                lat = lat,
                lng = lng,
            )
        }

        val lineas = porLinea.values.filterNotNull().mapIndexed { i, a ->
            val segundos = arribos
                .filter { it.linea == a.linea && it !== a }
                .minOfOrNull { minutos(it.tiempo) } ?: (minutos(a.tiempo) * 2)
            LineaSeguida(
                id = a.linea!!,
                titulo = buildString {
                    append(modoDe(a.tipo)?.etiqueta ?: "Línea")
                    append(' ')
                    append(a.linea)
                    a.ramal?.let { append(" · ").append(it) }
                },
                etaMin = minutos(a.tiempo),
                parada = a.nombreParada ?: a.parada ?: "Parada más cercana",
                paradaMetros = metros(a.distancia),
                detalle = a.distancia?.let { "Colectivo más cercano a $it" }
                    ?: DatosDemo.LINEAS[i % DatosDemo.LINEAS.size].detalle,
                siguienteMin = segundos,
                modo = modoDe(a.tipo) ?: ModoTransporte.Colectivo,
            )
        }

        val estacion = DatosDemo.ESTACION

        return HomeEnLinea(
            pines = pines.ifEmpty { DatosDemo.PINES },
            lineas = lineas.ifEmpty { DatosDemo.LINEAS },
            estacion = estacion,
        )
    }

    private fun modoDe(tipo: String?): ModoTransporte? = when (tipo?.lowercase()) {
        null, "colectivo", "micro", "bondi" -> ModoTransporte.Colectivo
        "subte", "metro", "subterraneo" -> ModoTransporte.Subte
        "tren", "ferrocarril" -> ModoTransporte.Tren
        "premetro", "tranvia" -> ModoTransporte.Premetro
        else -> null
    }

    /** "3 min", "3m", "180 s" -> minutos enteros. */
    private fun minutos(t: String?): Int {
        if (t.isNullOrBlank()) return 0
        val n = t.filter { it.isDigit() }.toIntOrNull() ?: return 0
        return if (t.contains("s")) (n / 60) + 1 else n
    }

    private fun metros(d: String?): Int =
        d?.filter { it.isDigit() }?.toIntOrNull() ?: 0
}
