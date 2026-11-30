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
import co.edu.ufps.desafiosports.domain.model.PagoDeInscripcion
import co.edu.ufps.desafiosports.domain.use_case.finanzas.ObtenerPagoDeInscripcionUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.SubirComprobanteUseCase
import co.edu.ufps.desafiosports.presentacion.acceso.mensajeParaMostrar
import co.edu.ufps.desafiosports.presentacion.comun.ErrorDePantalla
import co.edu.ufps.desafiosports.presentacion.comun.aErrorDePantalla
import co.edu.ufps.desafiosports.presentacion.navigation.PagoInscripcion
import kotlinx.coroutines.launch

sealed interface AvisoPago {
    /** La foto llegó: queda en revisión. */
    data object FotoEnviada : AvisoPago

    /** La foto se subió, pero el estado no se pudo volver a pedir. */
    data object SinActualizar : AvisoPago
    data class Fallo(val mensaje: String) : AvisoPago
}

data class PagoInscripcionState(
    val torneo: String,
    val equipo: String,
    val cargando: Boolean = true,
    val refrescando: Boolean = false,
    val pago: PagoDeInscripcion? = null,
    val error: ErrorDePantalla? = null,
    /** Se está leyendo y comprimiendo la foto elegida, antes de subirla. */
    val preparando: Boolean = false,
    val subiendo: Boolean = false,
    val aviso: AvisoPago? = null,
) {
    val ocupado: Boolean get() = preparando || subiendo

    /** Se ofrece el botón de subir: el torneo cobra y la inscripción espera el pago. */
    val puedeSubir: Boolean get() = pago?.puedeSubir == true && pago.datos.cobra
}

/**
 * El delegado paga la inscripción y sube la foto del comprobante (MOV-0017). Lo que se ve es siempre
 * lo que respondió el backend: después de subir, el estado se vuelve a pedir.
 */
class PagoInscripcionViewModel(
    private val torneoId: String,
    torneo: String,
    equipo: String,
    private val obtenerPagoUseCase: ObtenerPagoDeInscripcionUseCase,
    private val subirComprobanteUseCase: SubirComprobanteUseCase,
) : ViewModel() {

    var state by mutableStateOf(PagoInscripcionState(torneo = torneo, equipo = equipo))
        private set

    private var pidiendo = false

    init {
        cargar()
    }

    fun cargar() {
        if (pidiendo) return
        state = state.copy(cargando = true, error = null)
        pedir()
    }

    fun refrescar() {
        if (pidiendo || state.ocupado) return
        if (state.pago == null) {
            cargar()
            return
        }
        state = state.copy(refrescando = true)
        pedir()
    }

    private fun pedir() {
        pidiendo = true
        viewModelScope.launch {
            val resultado = obtenerPagoUseCase(torneoId)
            pidiendo = false
            resultado
                .onSuccess { state = state.copy(cargando = false, refrescando = false, pago = it, error = null) }
                .onFailure { error ->
                    state = if (state.pago == null) {
                        state.copy(cargando = false, refrescando = false, error = error.aErrorDePantalla())
                    } else {
                        state.copy(cargando = false, refrescando = false, aviso = AvisoPago.Fallo(error.mensajeParaMostrar()))
                    }
                }
        }
    }

    /** Eligió una foto: mientras se lee y se comprime, el botón muestra que está trabajando. */
    fun alPreparar(): Boolean {
        if (!state.puedeSubir || state.ocupado) return false
        state = state.copy(preparando = true)
        return true
    }

    /** [foto] en JPEG; null si no se pudo leer la que eligió. */
    fun subir(foto: ByteArray?) {
        val equipoTorneoId = state.pago?.equipoTorneoId
        if (foto == null || equipoTorneoId == null) {
            state = state.copy(preparando = false, aviso = AvisoPago.Fallo(MENSAJE_FOTO_ILEGIBLE))
            return
        }
        if (state.subiendo) return
        state = state.copy(preparando = false, subiendo = true)
        viewModelScope.launch {
            val subida = subirComprobanteUseCase(equipoTorneoId, foto)
            val fallo = subida.exceptionOrNull()
            if (fallo != null) {
                state = state.copy(subiendo = false, aviso = AvisoPago.Fallo(fallo.mensajeParaMostrar()))
                return@launch
            }
            val recarga = obtenerPagoUseCase(torneoId)
            state = state.copy(
                subiendo = false,
                pago = recarga.getOrNull() ?: state.pago,
                aviso = if (recarga.isSuccess) AvisoPago.FotoEnviada else AvisoPago.SinActualizar,
            )
        }
    }

    fun onAvisoMostrado() {
        state = state.copy(aviso = null)
    }

    companion object {
        const val MENSAJE_FOTO_ILEGIBLE = "No pudimos leer esa foto. Prueba con otra."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as DesafioSportsApp
                val ruta = createSavedStateHandle().toRoute<PagoInscripcion>()
                PagoInscripcionViewModel(
                    torneoId = ruta.torneoId,
                    torneo = ruta.torneo,
                    equipo = ruta.equipo,
                    obtenerPagoUseCase = app.container.obtenerPagoDeInscripcion,
                    subirComprobanteUseCase = app.container.subirComprobante,
                )
            }
        }
    }
}
