package co.edu.ufps.desafiosports.presentacion.creador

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
import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.use_case.finanzas.GuardarDatosDePagoUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.ObtenerDatosDePagoUseCase
import co.edu.ufps.desafiosports.presentacion.acceso.mensajeParaMostrar
import co.edu.ufps.desafiosports.presentacion.comun.ErrorDePantalla
import co.edu.ufps.desafiosports.presentacion.comun.aErrorDePantalla
import co.edu.ufps.desafiosports.presentacion.navigation.DatosDePagoTorneo
import kotlinx.coroutines.launch

data class DatosDePagoState(
    val torneo: String,
    val cargando: Boolean = true,
    val error: ErrorDePantalla? = null,
    /** Lo que se escribe; la cuota en pesos, solo dígitos. */
    val cuota: String = "",
    val medio: String = "",
    val numero: String = "",
    val titular: String = "",
    val guardando: Boolean = false,
    /** Por qué no se puede guardar; se muestra en el formulario. */
    val errorFormulario: String? = null,
    /** Mensaje pasajero: guardado o el fallo del backend. */
    val aviso: String? = null,
    val guardado: Boolean = false,
) {
    val cobra: Boolean get() = (cuota.toLongOrNull() ?: 0) > 0
}

/** La cuota y a dónde se le paga al organizador (MOV-0017). */
class DatosDePagoViewModel(
    private val torneoId: String,
    torneo: String,
    private val obtenerDatosUseCase: ObtenerDatosDePagoUseCase,
    private val guardarDatosUseCase: GuardarDatosDePagoUseCase,
) : ViewModel() {

    var state by mutableStateOf(DatosDePagoState(torneo = torneo))
        private set

    init {
        cargar()
    }

    fun cargar() {
        state = state.copy(cargando = true, error = null)
        viewModelScope.launch {
            obtenerDatosUseCase(torneoId)
                .onSuccess { datos ->
                    state = state.copy(
                        cargando = false,
                        cuota = if (datos.cuota > 0) datos.cuota.toString() else "",
                        medio = datos.medio,
                        numero = datos.numero,
                        titular = datos.titular,
                    )
                }
                .onFailure { state = state.copy(cargando = false, error = it.aErrorDePantalla()) }
        }
    }

    fun onCuota(valor: String) {
        state = state.copy(cuota = valor.filter { it.isDigit() }.take(CUOTA_MAXIMA_DIGITOS), errorFormulario = null, guardado = false)
    }

    fun onMedio(valor: String) {
        state = state.copy(medio = valor.take(TEXTO_MAXIMO), errorFormulario = null, guardado = false)
    }

    fun onNumero(valor: String) {
        state = state.copy(numero = valor.take(TEXTO_MAXIMO), errorFormulario = null, guardado = false)
    }

    fun onTitular(valor: String) {
        state = state.copy(titular = valor.take(TEXTO_MAXIMO), errorFormulario = null, guardado = false)
    }

    fun guardar() {
        if (state.guardando || state.cargando) return
        val datos = DatosDePago(
            cuota = state.cuota.toLongOrNull() ?: 0,
            medio = state.medio,
            numero = state.numero,
            titular = state.titular,
        )
        state = state.copy(guardando = true, errorFormulario = null)
        viewModelScope.launch {
            val fallo = guardarDatosUseCase(torneoId, datos).exceptionOrNull()
            state = when (fallo) {
                null -> state.copy(guardando = false, guardado = true, aviso = MENSAJE_GUARDADO)
                // Lo que falta en el formulario se dice ahí mismo; lo demás, como aviso.
                is AppError.Validacion -> state.copy(guardando = false, errorFormulario = fallo.mensaje)
                else -> state.copy(guardando = false, aviso = fallo.mensajeParaMostrar())
            }
        }
    }

    fun onAvisoMostrado() {
        state = state.copy(aviso = null)
    }

    companion object {
        const val MENSAJE_GUARDADO = "Datos de pago guardados."
        private const val CUOTA_MAXIMA_DIGITOS = 9
        private const val TEXTO_MAXIMO = 80

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as DesafioSportsApp
                val ruta = createSavedStateHandle().toRoute<DatosDePagoTorneo>()
                DatosDePagoViewModel(
                    torneoId = ruta.torneoId,
                    torneo = ruta.nombre,
                    obtenerDatosUseCase = app.container.obtenerDatosDePago,
                    guardarDatosUseCase = app.container.guardarDatosDePago,
                )
            }
        }
    }
}
