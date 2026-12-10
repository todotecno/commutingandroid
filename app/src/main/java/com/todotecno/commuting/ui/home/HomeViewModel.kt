package com.todotecno.commuting.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.todotecno.commuting.data.BondiRepository
import com.todotecno.commuting.data.HomeEnLinea
import com.todotecno.commuting.data.LocationProvider
import com.todotecno.commuting.data.ModoTransporte
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pestañas de navegacion del header. */
enum class NavHome { SeguirLinea, PlanearRuta, Busqueda }

data class HomeUiState(
    /** true mientras se espera la respuesta del API GCBA. */
    val chequeando: Boolean = true,
    /** false => Home offline. */
    val enLinea: Boolean = false,
    val feed: HomeEnLinea? = null,
    val nav: NavHome = NavHome.SeguirLinea,
    /** null = mostrar todos los modos. */
    val filtro: ModoTransporte? = null,
    val lineaSel: String = "152",
    /** Estado de la ubicación del usuario. */
    val locationState: LocationProvider.LocationState = LocationProvider.LocationState.Unavailable,
)

class HomeViewModel(
    private val repo: BondiRepository = BondiRepository(),
    val locationProvider: LocationProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        cargar()
        observeLocation()
    }

    /** Chequea el API de GCBA; si no devuelve datos, deja la UI en offline. */
    fun cargar() {
        viewModelScope.launch {
            _state.update { it.copy(chequeando = true) }
            val feed = runCatching { repo.cargarHome() }.getOrNull()
            _state.update {
                it.copy(
                    chequeando = false,
                    enLinea = feed != null,
                    feed = feed ?: it.feed,
                )
            }
        }
    }

    /** Observa el estado de la ubicación y actualiza el estado de la UI. */
    private fun observeLocation() {
        viewModelScope.launch {
            locationProvider.locationState.collect { locationState ->
                _state.update { it.copy(locationState = locationState) }
            }
        }
    }

    fun cambiarNav(nav: NavHome) {
        _state.update { it.copy(nav = nav) }
    }

    fun alternarFiltro(modo: ModoTransporte) {
        _state.update { it.copy(filtro = if (it.filtro == modo) null else modo) }
    }

    fun seleccionarLinea(id: String) {
        _state.update { it.copy(lineaSel = id) }
    }

    /** Solicita centrar el mapa en la ubicación del usuario. */
    fun recenterToUserLocation() {
        locationProvider.requestRecenter()
    }

    override fun onCleared() {
        super.onCleared()
        locationProvider.cleanup()
    }

    /** Factory para crear HomeViewModel con LocationProvider ligado al applicationContext. */
    class Factory(
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(BondiRepository(), LocationProvider(appContext)) as T
        }
    }
}
