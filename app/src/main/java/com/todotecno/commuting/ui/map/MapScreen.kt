package com.todotecno.commuting.ui.map

import android.content.Context
import android.location.Location
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

/** Centro de la Home: Plaza Italia, donde se ven los pines del diseno. */
val PLAZA_ITALIA = LatLng(-34.5987, -58.3838)
const val HOME_ZOOM = 14.5

/** Zoom cuando se centra en la ubicación del usuario. */
const val USER_LOCATION_ZOOM = 17.0

/**
 * Interfaz para controlar el mapa desde la UI (Compose).
 */
interface MapController {
    /** Centra la cámara en la ubicación del usuario con animación. */
    fun animateToUserLocation()

    /** Centra la cámara en la ubicación del usuario con animación, usando una ubicación de respaldo. */
    fun animateToUserLocation(fallbackLatLng: LatLng?)

    /** Centra la cámara en una coordenada específica con animación. */
    fun animateToLocation(latLng: LatLng, zoom: Double = USER_LOCATION_ZOOM)

    /** Actualiza la posición del punto de ubicación del usuario en el mapa. */
    fun updateUserLocation(location: Location)

    /** Habilita/deshabilita la capa de ubicación del usuario (punto azul). */
    fun setUserLocationEnabled(enabled: Boolean)

    /** Verifica si la capa de ubicación está habilitada. */
    fun isUserLocationEnabled(): Boolean
}

/**
 * Mapa base con MapLibre + tiles de OpenFreeMap, centrado en CABA.
 *
 * [onMapReady] expone el [MapController] para controlar el mapa desde Compose.
 * [onCameraChanged] se dispara con cada movimiento de camara (para
 * reposicionar overlays Compose anclados al mapa).
 */
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    onMapReady: (MapController) -> Unit = {},
    onCameraChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle(context)
    val onMapReadyParam = rememberUpdatedState(onMapReady)
    val onCameraChangedParam = rememberUpdatedState(onCameraChanged)

    // Controlador del mapa que se expone a la UI
    val mapController = remember(context) { MapControllerImpl(context.applicationContext) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    map.cameraPosition = CameraPosition.Builder()
                        .target(PLAZA_ITALIA)
                        .zoom(HOME_ZOOM)
                        .build()
                    map.addOnCameraMoveListener { onCameraChangedParam.value() }
                    map.addOnCameraIdleListener { onCameraChangedParam.value() }
                    map.setStyle(STYLE_URL) {
                        // Inicializar el controlador una vez cargado el estilo
                        mapController.initialize(map)
                        onMapReadyParam.value(mapController)
                    }
                }
            }
        },
    )
}

/** Implementación del controlador del mapa. */
private class MapControllerImpl(
    private val context: Context,
) : MapController {
    private var map: MapLibreMap? = null
    private var userLocationEnabled = false
    private var pendingLocation: Location? = null

    fun initialize(mapLibreMap: MapLibreMap) {
        map = mapLibreMap
        // Si ya estaba habilitado antes de inicializar, activar ahora
        if (userLocationEnabled) {
            enableUserLocationLayer(mapLibreMap)
        }
    }

    override fun animateToUserLocation() {
        animateToUserLocation(null)
    }

    override fun animateToUserLocation(fallbackLatLng: LatLng?) {
        val currentMap = map ?: return
        val locationComponent = currentMap.locationComponent
        val lastKnown = if (
            locationComponent.isLocationComponentActivated &&
            locationComponent.isLocationComponentEnabled
        ) {
            locationComponent.lastKnownLocation ?: pendingLocation
        } else {
            pendingLocation
        }
        val targetLatLng = lastKnown?.let { LatLng(it.latitude, it.longitude) } ?: fallbackLatLng
        targetLatLng?.let { animateCamera(it, USER_LOCATION_ZOOM) }
    }

    override fun animateToLocation(latLng: LatLng, zoom: Double) {
        map?.let { animateCamera(latLng, zoom) }
    }

    override fun updateUserLocation(location: Location) {
        pendingLocation = location
        val currentMap = map ?: return
        val locationComponent = currentMap.locationComponent
        if (
            userLocationEnabled &&
            locationComponent.isLocationComponentActivated &&
            locationComponent.isLocationComponentEnabled
        ) {
            locationComponent.forceLocationUpdate(location)
        }
    }

    override fun setUserLocationEnabled(enabled: Boolean) {
        userLocationEnabled = enabled
        map?.let { map ->
            if (enabled) {
                enableUserLocationLayer(map)
            } else {
                disableUserLocationLayer(map)
            }
        }
    }

    override fun isUserLocationEnabled(): Boolean {
        return userLocationEnabled
    }

    /** Habilita la capa de ubicación del usuario (punto azul) alimentada por LocationProvider. */
    private fun enableUserLocationLayer(mapLibreMap: MapLibreMap) {
        val style = mapLibreMap.style ?: return
        val locationComponent = mapLibreMap.locationComponent

        try {
            if (!locationComponent.isLocationComponentActivated) {
                val componentOptions = LocationComponentOptions.builder(context)
                    .enableStaleState(false)
                    .pulseEnabled(true)
                    .build()
                val activationOptions = LocationComponentActivationOptions.builder(context, style)
                    .useDefaultLocationEngine(false)
                    .locationComponentOptions(componentOptions)
                    .build()
                locationComponent.activateLocationComponent(activationOptions)
            }
            locationComponent.isLocationComponentEnabled = true
            locationComponent.cameraMode = CameraMode.NONE
            locationComponent.renderMode = RenderMode.NORMAL
            pendingLocation?.let { locationComponent.forceLocationUpdate(it) }
        } catch (_: SecurityException) {
            userLocationEnabled = false
        }
    }

    /** Deshabilita la capa de ubicación del usuario. */
    private fun disableUserLocationLayer(mapLibreMap: MapLibreMap) {
        val locationComponent = mapLibreMap.locationComponent
        if (locationComponent.isLocationComponentActivated) {
            try {
                locationComponent.isLocationComponentEnabled = false
            } catch (_: SecurityException) {
                // Ignorar si los permisos fueron revocados
            }
        }
    }

    /** Anima la cámara a una posición específica. */
    private fun animateCamera(target: LatLng, zoom: Double) {
        map?.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(target)
                    .zoom(zoom)
                    .build(),
            ),
            1000, // Duración en ms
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
