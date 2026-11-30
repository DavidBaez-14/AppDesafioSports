package co.edu.ufps.desafiosports.domain.use_case.finanzas

import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.PagoDeInscripcion
import co.edu.ufps.desafiosports.domain.repository.ComprobantesRepository
import co.edu.ufps.desafiosports.domain.use_case.competicion.RechazarInscripcionUseCase

// El comprobante de pago de la inscripción (MOV-0017). Cada caso de uso es un paso directo al
// repositorio, salvo las validaciones que la pantalla también muestra.

class ObtenerPagoDeInscripcionUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(torneoId: String): Result<PagoDeInscripcion> = repositorio.pagoDeInscripcion(torneoId)
}

/** Sube la foto del pago. Una foto vacía o de más de 5 MB (el límite del bucket) no se envía. */
class SubirComprobanteUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(equipoTorneoId: String, foto: ByteArray): Result<Unit> {
        if (foto.isEmpty()) return Result.failure(AppError.Validacion("No pudimos leer esa foto. Prueba con otra."))
        if (foto.size > TAMANO_MAXIMO) {
            return Result.failure(AppError.Validacion("La foto pesa más de 5 MB. Prueba con una captura de pantalla."))
        }
        return repositorio.subirComprobante(equipoTorneoId, foto)
    }

    companion object {
        const val TAMANO_MAXIMO = 5 * 1024 * 1024
    }
}

class ObtenerFotoDeComprobanteUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(comprobanteId: String): Result<ByteArray> = repositorio.fotoDeComprobante(comprobanteId)
}

class AprobarComprobanteUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(comprobanteId: String): Result<Unit> = repositorio.aprobarComprobante(comprobanteId)
}

/** Rechazar la foto exige un motivo, como rechazar una inscripción: es lo que ve el delegado. */
class RechazarComprobanteUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(comprobanteId: String, motivo: String): Result<Unit> {
        val limpio = motivo.trim()
        if (limpio.length < RechazarInscripcionUseCase.MOTIVO_MINIMO) {
            return Result.failure(AppError.Validacion(MENSAJE_MOTIVO))
        }
        return repositorio.rechazarComprobante(comprobanteId, limpio)
    }

    companion object {
        const val MENSAJE_MOTIVO = "Escribe por qué no sirve la foto: lo verá el delegado."
    }
}

class ObtenerDatosDePagoUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(torneoId: String): Result<DatosDePago> = repositorio.datosDePago(torneoId)
}

/** Si el torneo cobra, hace falta saber a dónde pagar: el medio y el número. */
class GuardarDatosDePagoUseCase(private val repositorio: ComprobantesRepository) {
    suspend operator fun invoke(torneoId: String, datos: DatosDePago): Result<Unit> {
        val limpios = datos.copy(medio = datos.medio.trim(), numero = datos.numero.trim(), titular = datos.titular.trim())
        if (limpios.cuota < 0) return Result.failure(AppError.Validacion("La cuota no puede ser negativa."))
        if (limpios.cobra && !limpios.completos) {
            return Result.failure(AppError.Validacion(MENSAJE_INCOMPLETOS))
        }
        return repositorio.guardarDatosDePago(torneoId, limpios)
    }

    companion object {
        const val MENSAJE_INCOMPLETOS = "Si cobras la inscripción, escribe el medio de pago y el número."
    }
}
