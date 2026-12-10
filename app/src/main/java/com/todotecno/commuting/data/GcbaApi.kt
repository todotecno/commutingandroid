package com.todotecno.commuting.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Cliente del API de Datos de la Ciudad de Buenos Aires (GCBA).
 * Docs: https://data.buenosaires.gob.ar/datos-api
 *
 * IMPORTANTE: el API Key todavia no fue provisto. Mientras sea el placeholder,
 * cualquier consulta real falla (403) y la app cae en la Home offline.
 */
object GcbaApi {
    const val BASE_URL = "https://api.buenosaires.gob.ar"

    /** TODO: reemplazar por el API Key GCBA cuando este disponible. */
    const val API_KEY = "API_KEY_GCBA_PENDIENTE"

    /** Dataset de proximos arribos por parada ("BA Como Viajo"). */
    const val DATASET_ARRIBOS = "arribos-de-colectivos-por-parada"

    /** Tiempo maximo de espera antes de asumir que no hay datos. */
    const val TIMEOUT_MS = 6_000L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    /** Devuelve el payload del dataset o null si no hay respuesta util. */
    suspend fun fetch(dataset: String, query: String = ""): String? =
        withContext(Dispatchers.IO) {
            val url = buildString {
                append(BASE_URL)
                append("/dataset/")
                append(dataset)
                append("/list?apikey=")
                append(API_KEY)
                append("&maxrows=60")
                if (query.isNotBlank()) append("&").append(query)
            }
            runCatching {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) null else response.body?.string()
                }
            }.getOrNull()
        }

    /** Desenrolla el envoltorio {"data": [...]} de las respuestas GCBA. */
    inline fun <reified T> parseLista(payload: String): List<T>? =
        runCatching { Json.decodeFromString<GcbaResponse<T>>(payload).data }.getOrNull()
}

/** Envolvente estandar de las respuestas del API de Datos GCBA. */
@Serializable
data class GcbaResponse<T>(
    val data: List<T> = emptyList(),
)

/**
 * Fila de arribos del dataset GCBA. Los campos son tolerantes: si el API Key
 * real cambia el esquema, lo desconocido se ignora y lo ausente usa defaults.
 */
@Serializable
data class ArriboGcba(
    @SerialName("linea") val linea: String? = null,
    @SerialName("nombre_linea") val nombreLinea: String? = null,
    @SerialName("ramal") val ramal: String? = null,
    @SerialName("tipo") val tipo: String? = null,
    @SerialName("parada") val parada: String? = null,
    @SerialName("nombre_parada") val nombreParada: String? = null,
    @SerialName("tiempo") val tiempo: String? = null,
    @SerialName("distancia") val distancia: String? = null,
    @SerialName("lat") val lat: Double? = null,
    @SerialName("lng") val lng: Double? = null,
)
