package com.todotecno.commuting.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.todotecno.commuting.data.BondiRepository
import com.todotecno.commuting.data.HomeEnLinea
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
)

class HomeViewModel(
    private val repo: BondiRepository = BondiRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        cargar()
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

    fun cambiarNav(nav: NavHome) = _state.update { it.copy(nav = nav) }

    fun alternarFiltro(modo: ModoTransporte) =
        _state.update { it.copy(filtro = if (it.filtro == modo) null else modo) }

    fun seleccionarLinea(id: String) = _state.update { it.copy(lineaSel = id) }
}
