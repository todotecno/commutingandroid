package com.todotecno.commuting.ui.map

import android.content.Context
import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import kotlin.math.roundToInt

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

/** Centro de la Home: Plaza Italia, donde se ven los pines del diseño. */
val PLAZA_ITALIA = LatLng(-34.5987, -58.3838)
const val HOME_ZOOM = 14.5

/** Zoom cuando se centra en la ubicación del usuario. */
const val USER_LOCATION_ZOOM = 17.0

/**
 * Controla el mapa desde Compose.
 *
 * El punto del usuario NO se dibuja dentro del mapa (capas GL), porque en algunos
 * celulares no se renderiza. En su lugar, se calcula la posición en pantalla de la
 * ubicación y [userScreenPosition] la expone para que Compose dibuje un punto normal
 * encima del mapa. Se actualiza en cada movimiento de cámara y con cada fix del GPS.
 *
 * El controlador vive mientras vive la Home y guarda la última ubicación para
 * centrar apenas el mapa esté listo.
 */
class MapControllerImpl(
    private val context: Context,
) {
    private var map: MapLibreMap? = null
    private var lastLocation: Location? = null
    private var centerWhenReady = false

    /** Posición en píxeles del usuario dentro del mapa, o null si no se conoce. */
    var userScreenPosition: Offset? by mutableStateOf(null)
        private set

    /** Se llama cuando el mapa y su estilo están listos. */
    internal fun attach(mapLibreMap: MapLibreMap) {
        map = mapLibreMap
        mapLibreMap.addOnCameraMoveListener { updateUserScreenPosition() }
        mapLibreMap.addOnCameraIdleListener { updateUserScreenPosition() }
        updateUserScreenPosition()
        if (centerWhenReady) {
            lastLocation?.let {
                animateTo(it)
                centerWhenReady = false
            }
        }
    }

    /** Se llama si el mapa se destruye, para no tocarlo nunca más. */
    internal fun detach() {
        map = null
        userScreenPosition = null
    }

    /** Actualiza la ubicación del usuario. Con null, oculta el punto. */
    fun setUserLocation(location: Location?) {
        lastLocation = location
        updateUserScreenPosition()
        if (location != null && centerWhenReady && map != null) {
            animateTo(location)
            centerWhenReady = false
        }
    }

    /**
     * Centra el mapa en el usuario. Si todavía no hay ubicación (o el mapa no está listo),
     * queda pendiente y se aplica cuando llegue el primer fix.
     */
    fun centerOnUser() {
        val loc = lastLocation
        if (loc != null && map != null) {
            animateTo(loc)
            centerWhenReady = false
        } else {
            centerWhenReady = true
        }
    }

    private fun updateUserScreenPosition() {
        val currentMap = map
        val loc = lastLocation
        userScreenPosition = if (currentMap == null || loc == null) {
            null
        } else {
            val p = currentMap.projection.toScreenLocation(LatLng(loc.latitude, loc.longitude))
            Offset(p.x, p.y)
        }
    }

    private fun animateTo(location: Location) {
        val currentMap = map ?: return
        currentMap.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(location.latitude, location.longitude))
                    .zoom(USER_LOCATION_ZOOM)
                    .build(),
            ),
            1000,
        )
    }
}

/**
 * Mapa base con MapLibre + tiles de OpenFreeMap, centrado en CABA.
 * Se mantiene montado durante toda la Home: la pantalla de búsqueda se dibuja encima.
 */
@Composable
fun MapScreen(
    controller: MapControllerImpl,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle(context)

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    map.cameraPosition = CameraPosition.Builder()
                        .target(PLAZA_ITALIA)
                        .zoom(HOME_ZOOM)
                        .build()
                    map.setStyle(STYLE_URL) {
                        controller.attach(map)
                    }
                }
            }
        },
    )

    DisposableEffect(controller) {
        onDispose { controller.detach() }
    }
}

/**
 * Punto azul de la ubicación del usuario, dibujado con Compose encima del mapa.
 * Se oculta mientras no haya ubicación.
 */
@Composable
fun UserLocationDot(controller: MapControllerImpl, modifier: Modifier = Modifier) {
    val position = controller.userScreenPosition ?: return
    Box(
        modifier = modifier
            .fillMaxSize(),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(position.x.roundToInt() - 9.dp.roundToPx(), position.y.roundToInt() - 9.dp.roundToPx()) }
                .size(18.dp)
                .background(Color(0xFF0EA5E9), CircleShape)
                .border(3.dp, Color.White, CircleShape),
        )
    }
}

@Composable
private fun rememberMapViewWithLifecycle(context: Context): MapView {
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).also { it.onCreate(null) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }
    return mapView
}
