package com.todotecno.commuting.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Proveedor de ubicación usando FusedLocationProviderClient de Google Play Services.
 * Maneja permisos, actualizaciones de ubicación y ciclo de vida.
 *
 * Para depurar, filtrar Logcat por la etiqueta "CommutingLocation".
 */
class LocationProvider(
    context: Context,
) : DefaultLifecycleObserver {

    /** Estado de la ubicación del usuario. */
    sealed interface LocationState {
        /** Ubicación disponible. */
        data class Success(val location: Location) : LocationState

        /** Error al obtener la ubicación (con texto para mostrar al usuario). */
        data class Error(val message: String) : LocationState

        /** Permisos no concedidos. */
        object PermissionDenied : LocationState

        /** Ubicación no disponible aún. */
        object Unavailable : LocationState
    }

    private val appContext = context.applicationContext

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)

    private var currentLocationCancellation: CancellationTokenSource? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val location = locationResult.lastLocation
            Log.d(TAG, "onLocationResult: ${location?.latitude},${location?.longitude}")
            location?.let { _locationState.value = LocationState.Success(it) }
        }
    }

    private val _locationState = MutableStateFlow<LocationState>(LocationState.Unavailable)
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    /** Canal para solicitar centrar el mapa en la ubicación actual. */
    private val recenterChannel = Channel<Unit>(Channel.CONFLATED)

    /** Expone el canal para que la UI pueda solicitar re-centrado. */
    val recenterRequests: Flow<Unit> = recenterChannel.receiveAsFlow()

    override fun onStart(owner: LifecycleOwner) {
        startLocationUpdates()
    }

    override fun onStop(owner: LifecycleOwner) {
        stopLocationUpdates()
    }

    /** Inicia las actualizaciones de ubicación si los permisos están concedidos. */
    private fun startLocationUpdates() {
        if (hasLocationPermission()) {
            requestLocationUpdates()
        } else {
            Log.d(TAG, "startLocationUpdates: sin permiso")
            _locationState.value = LocationState.PermissionDenied
        }
    }

    /** Detiene las actualizaciones de ubicación. */
    private fun stopLocationUpdates() {
        currentLocationCancellation?.cancel()
        currentLocationCancellation = null
        fusedLocationClient.removeLocationUpdates(locationCallback)
        stopPlatformFallback()
    }

    /**
     * Fallback: si Google Play Services no devuelve ubicación (pasa en emuladores sin
     * Google APIs y en algunos celulares), se usa el LocationManager del sistema.
     */
    private val platformListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            Log.d(TAG, "platform fix: ${location.provider} ${location.latitude},${location.longitude}")
            _locationState.value = LocationState.Success(location)
        }
    }
    private var platformActive = false

    private fun startPlatformFallback() {
        if (platformActive) return
        val lm = appContext.getSystemService(LocationManager::class.java) ?: return
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { lm.isProviderEnabled(it) }
        Log.d(TAG, "platform fallback providers activos: $providers")
        try {
            providers.forEach { provider ->
                lm.getLastKnownLocation(provider)?.let {
                    _locationState.value = LocationState.Success(it)
                }
                lm.requestLocationUpdates(provider, 5_000L, 0f, platformListener, Looper.getMainLooper())
            }
            platformActive = providers.isNotEmpty()
        } catch (e: SecurityException) {
            Log.e(TAG, "platform fallback sin permiso", e)
        }
    }

    private fun stopPlatformFallback() {
        if (!platformActive) return
        appContext.getSystemService(LocationManager::class.java)?.removeUpdates(platformListener)
        platformActive = false
    }

    /** Verifica si la app tiene permisos de ubicación (precisa o aproximada). */
    fun hasLocationPermission(): Boolean {
        return hasFineLocationPermission() || hasCoarseLocationPermission()
    }

    private fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    /** true si el GPS o la ubicación por red están activados en el celular. */
    private fun isLocationServiceEnabled(): Boolean {
        val lm = appContext.getSystemService(LocationManager::class.java) ?: return false
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    /** Solicita actualizaciones de ubicación y un fix inmediato. */
    private fun requestLocationUpdates() {
        if (!isLocationServiceEnabled()) {
            Log.w(TAG, "requestLocationUpdates: GPS/ubicación desactivados en el sistema")
            _locationState.value = LocationState.Error(
                "La ubicación del celular está desactivada. Activala en Ajustes.",
            )
            return
        }

        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        Log.d(TAG, "requestLocationUpdates: priority=$priority")

        val locationRequest = LocationRequest.Builder(priority, 5_000L)
            .setWaitForAccurateLocation(false)
            .setMinUpdateIntervalMillis(2_000L)
            .setMaxUpdateDelayMillis(5_000L)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper(),
            ).addOnFailureListener { e ->
                Log.e(TAG, "requestLocationUpdates falló", e)
                _locationState.value = LocationState.Error(e.message ?: "Error desconocido")
            }

            // Última ubicación conocida: respuesta inmediata si existe.
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                Log.d(TAG, "lastLocation: ${location?.latitude},${location?.longitude}")
                if (location != null) _locationState.value = LocationState.Success(location)
            }

            // Pedido de un fix actual.
            currentLocationCancellation?.cancel()
            val cancellation = CancellationTokenSource()
            currentLocationCancellation = cancellation
            fusedLocationClient.getCurrentLocation(priority, cancellation.token)
                .addOnSuccessListener { location ->
                    Log.d(TAG, "getCurrentLocation: ${location?.latitude},${location?.longitude}")
                    if (location != null) {
                        _locationState.value = LocationState.Success(location)
                    } else {
                        Log.w(TAG, "Google Play Services no devolvió ubicación; uso LocationManager")
                        startPlatformFallback()
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "getCurrentLocation falló; uso LocationManager", e)
                    startPlatformFallback()
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException al pedir ubicación", e)
            _locationState.value = LocationState.PermissionDenied
        }
    }

    /** Solicita centrar el mapa en la ubicación actual del usuario. */
    fun requestRecenter() {
        recenterChannel.trySend(Unit)
    }

    /** Limpia recursos. */
    fun cleanup() {
        stopLocationUpdates()
        recenterChannel.close()
    }

    /** Fuerza el reinicio de actualizaciones de ubicación (útil al conceder permisos en runtime). */
    fun forceStartLocationUpdates() {
        Log.d(TAG, "forceStartLocationUpdates")
        if (hasLocationPermission()) {
            stopLocationUpdates()
            startLocationUpdates()
        } else {
            _locationState.value = LocationState.PermissionDenied
        }
    }

    private companion object {
        const val TAG = "CommutingLocation"
    }
}
