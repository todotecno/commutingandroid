package com.todotecno.commuting.ui.map

import android.content.Context
import android.location.Location
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

/** Centro de la Home: Plaza Italia, donde se ven los pines del diseño. */
val PLAZA_ITALIA = LatLng(-34.5987, -58.3838)
const val HOME_ZOOM = 14.5

/** Zoom cuando se centra en la ubicación del usuario. */
const val USER_LOCATION_ZOOM = 17.0

private const val USER_SOURCE_ID = "user-location-source"
private const val USER_LAYER_ID = "user-location-layer"

/**
 * Controla el mapa desde Compose.
 *
 * El punto azul del usuario se dibuja con una capa GeoJSON propia en lugar del
 * LocationComponent de MapLibre: no depende de la activación de la capa de
 * ubicación ni de permisos internos, y se actualiza con cada fix del GPS.
 *
 * El controlador vive mientras vive la Home (no se destruye al abrir la búsqueda)
 * y guarda la última ubicación para dibujarla apenas el estilo del mapa esté listo.
 */
class MapControllerImpl(
    private val context: Context,
) {
    private var map: MapLibreMap? = null
    private var style: Style? = null
    private var lastLocation: Location? = null
    private var centerWhenReady = false

    /** Se llama cuando el estilo del mapa terminó de cargar. */
    internal fun attach(mapLibreMap: MapLibreMap, loadedStyle: Style) {
        map = mapLibreMap
        style = loadedStyle
        ensureUserLayer(loadedStyle)
        lastLocation?.let { drawUser(it) }
        if (centerWhenReady) {
            lastLocation?.let { animateTo(it) }
            if (lastLocation != null) centerWhenReady = false
        }
    }

    /** Se llama si el mapa se destruye, para no tocarlo nunca más. */
    internal fun detach() {
        map = null
        style = null
    }

    /** Actualiza el punto del usuario. Con null, lo oculta. */
    fun setUserLocation(location: Location?) {
        if (location == null) {
            clearUser()
            return
        }
        lastLocation = location
        drawUser(location)
        if (centerWhenReady && map != null) {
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

    private fun ensureUserLayer(s: Style) {
        if (s.getSource(USER_SOURCE_ID) == null) {
            s.addSource(GeoJsonSource(USER_SOURCE_ID))
            s.addLayer(
                CircleLayer(USER_LAYER_ID, USER_SOURCE_ID).withProperties(
                    PropertyFactory.circleRadius(8f),
                    PropertyFactory.circleColor("#0EA5E9"),
                    PropertyFactory.circleStrokeWidth(3f),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                ),
            )
        }
    }

    private fun drawUser(location: Location) {
        val s = style ?: return
        val source = s.getSource(USER_SOURCE_ID) as? GeoJsonSource ?: return
        source.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(location.longitude, location.latitude)),
        )
    }

    private fun clearUser() {
        val s = style ?: return
        (s.getSource(USER_SOURCE_ID) as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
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
                    map.setStyle(STYLE_URL) { style ->
                        controller.attach(map, style)
                    }
                }
            }
        },
    )

    DisposableEffect(controller) {
        onDispose { controller.detach() }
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
