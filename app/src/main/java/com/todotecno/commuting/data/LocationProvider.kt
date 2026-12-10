package com.todotecno.commuting.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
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
 */
class LocationProvider(
    context: Context,
) : DefaultLifecycleObserver {

    /**
     * Estado de la ubicación del usuario.
     */
    sealed interface LocationState {
        /** Ubicación disponible. */
        data class Success(val location: Location) : LocationState

        /** Error al obtener la ubicación. */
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
            locationResult.lastLocation?.let { location ->
                _locationState.value = LocationState.Success(location)
            }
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
            _locationState.value = LocationState.PermissionDenied
        }
    }

    /** Detiene las actualizaciones de ubicación. */
    private fun stopLocationUpdates() {
        currentLocationCancellation?.cancel()
        currentLocationCancellation = null
        fusedLocationClient.removeLocationUpdates(locationCallback)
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

    /** Solicita actualizaciones de ubicación y un fix inmediato. */
    private fun requestLocationUpdates() {
        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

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
                _locationState.value = LocationState.Error(e.message ?: "Error desconocido")
            }

            // Obtener última ubicación conocida inmediatamente
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    _locationState.value = LocationState.Success(location)
                }
            }

            // Solicitar también una ubicación actual inmediata por si lastLocation es null o viejo
            currentLocationCancellation?.cancel()
            val cancellation = CancellationTokenSource()
            currentLocationCancellation = cancellation
            fusedLocationClient.getCurrentLocation(priority, cancellation.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        _locationState.value = LocationState.Success(location)
                    }
                }
        } catch (_: SecurityException) {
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
        if (hasLocationPermission()) {
            stopLocationUpdates()
            startLocationUpdates()
        }
    }
}
