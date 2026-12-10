package com.todotecno.commuting.ui.map

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

/** Centro de la Home: Plaza Italia, donde se ven los pines del diseno. */
val PLAZA_ITALIA = LatLng(-34.5987, -58.3838)
const val HOME_ZOOM = 14.5

/**
 * Mapa base con MapLibre + tiles de OpenFreeMap, centrado en CABA.
 *
 * [onMapReady] expone la instancia para agregar pines/proyecciones.
 * [onCameraChanged] se dispara con cada movimiento de camara (para
 * reposicionar overlays Compose anclados al mapa).
 */
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    onMapReady: (MapLibreMap) -> Unit = {},
    onCameraChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle(context)
    val onMapReadyParam = rememberUpdatedState(onMapReady)
    val onCameraChangedParam = rememberUpdatedState(onCameraChanged)

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    map.setStyle(STYLE_URL)
                    map.cameraPosition = CameraPosition.Builder()
                        .target(PLAZA_ITALIA)
                        .zoom(HOME_ZOOM)
                        .build()
                    map.addOnCameraMoveListener { onCameraChangedParam.value() }
                    map.addOnCameraIdleListener { onCameraChangedParam.value() }
                    onMapReadyParam.value(map)
                }
            }
        }
    )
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