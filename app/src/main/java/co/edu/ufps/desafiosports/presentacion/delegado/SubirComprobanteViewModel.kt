package co.edu.ufps.desafiosports.presentacion.delegado

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import co.edu.ufps.desafiosports.DesafioSportsApp
import co.edu.ufps.desafiosports.domain.use_case.finanzas.SubirComprobanteUseCase
import co.edu.ufps.desafiosports.presentacion.acceso.mensajeParaMostrar
import co.edu.ufps.desafiosports.presentacion.navigation.SubirComprobante
import kotlinx.coroutines.launch

data class SubirComprobanteState(
    val equipo: String = "",
    val torneo: String = "",
    val cuota: Long = 0,
    /** URI del archivo elegido por el usuario (como String para no depender de Android en el ViewModel). */
    val archivoUri: String? = null,
    val nombreArchivo: String? = null,
    val subiendo: Boolean = false,
    val hecho: Boolean = false,
    val error: String? = null,
) {
    val sePuedeSubir: Boolean get() = archivoUri != null && !subiendo && !hecho
}

/** Subir comprobante de pago de una inscripción (MOV-0016). */
class SubirComprobanteViewModel(
    private val equipoTorneoId: String,
    equipo: String,
    torneo: String,
    cuota: Long,
    private val subirComprobanteUseCase: SubirComprobanteUseCase,
) : ViewModel() {

    var state by mutableStateOf(SubirComprobanteState(equipo = equipo, torneo = torneo, cuota = cuota))
        private set

    fun onArchivoElegido(uri: String, nombre: String) {
        if (state.subiendo) return
        state = state.copy(archivoUri = uri, nombreArchivo = nombre, error = null)
    }

    fun onArchivoQuitado() {
        if (state.subiendo) return
        state = state.copy(archivoUri = null, nombreArchivo = null, error = null)
    }

    /** [bytes] y [mimeType] los lee la pantalla con ContentResolver para no depender de Android aquí. */
    fun subirArchivo(bytes: ByteArray, mimeType: String) {
        if (!state.sePuedeSubir) return
        state = state.copy(subiendo = true, error = null)
        viewModelScope.launch {
            subirComprobanteUseCase(equipoTorneoId, bytes, mimeType)
                .onSuccess { state = state.copy(subiendo = false, hecho = true) }
                .onFailure { state = state.copy(subiendo = false, error = it.mensajeParaMostrar()) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as DesafioSportsApp
                val ruta = createSavedStateHandle().toRoute<SubirComprobante>()
                val c = app.container
                SubirComprobanteViewModel(
                    equipoTorneoId = ruta.equipoTorneoId,
                    equipo = ruta.equipo,
                    torneo = ruta.torneo,
                    cuota = ruta.cuota,
                    subirComprobanteUseCase = c.subirComprobante,
                )
            }
        }
    }
}
