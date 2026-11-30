package co.edu.ufps.desafiosports.testutil

import co.edu.ufps.desafiosports.domain.model.ComprobanteDeInscripcion
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.EstadoInscripcion
import co.edu.ufps.desafiosports.domain.model.PagoDeInscripcion
import co.edu.ufps.desafiosports.domain.repository.ComprobantesRepository
import java.time.LocalDateTime

/** Repositorio falso del comprobante (MOV-0017). Guarda cada llamada en [llamadas] como texto. */
class FakeComprobantesRepository : ComprobantesRepository {
    val llamadas = mutableListOf<String>()

    var pago: Result<PagoDeInscripcion> = Result.success(pagoDePrueba())

    /** Si no es null, se ejecuta justo antes de responder una acción: deja listo lo siguiente. */
    var alActuar: (() -> Unit)? = null
    var resultadoSubir: Result<Unit> = Result.success(Unit)
    var foto: Result<ByteArray> = Result.success(byteArrayOf(1, 2, 3))
    var resultadoAccion: Result<Unit> = Result.success(Unit)
    var datos: Result<DatosDePago> = Result.success(DatosDePago(50_000, "Nequi", "3001234567", "Laura Méndez"))
    val guardados = mutableListOf<DatosDePago>()

    override suspend fun pagoDeInscripcion(torneoId: String): Result<PagoDeInscripcion> {
        llamadas += "pago:$torneoId"
        return pago
    }

    override suspend fun subirComprobante(equipoTorneoId: String, foto: ByteArray): Result<Unit> {
        llamadas += "subir:$equipoTorneoId:${foto.size}"
        alActuar?.invoke()
        return resultadoSubir
    }

    override suspend fun fotoDeComprobante(comprobanteId: String): Result<ByteArray> {
        llamadas += "foto:$comprobanteId"
        return foto
    }

    override suspend fun aprobarComprobante(comprobanteId: String): Result<Unit> = accion("aprobar-comprobante:$comprobanteId")

    override suspend fun rechazarComprobante(comprobanteId: String, motivo: String): Result<Unit> =
        accion("rechazar-comprobante:$comprobanteId:$motivo")

    override suspend fun datosDePago(torneoId: String): Result<DatosDePago> {
        llamadas += "datos:$torneoId"
        return datos
    }

    override suspend fun guardarDatosDePago(torneoId: String, datos: DatosDePago): Result<Unit> {
        guardados += datos
        return accion("guardar-datos:$torneoId")
    }

    private fun accion(nombre: String): Result<Unit> {
        llamadas += nombre
        alActuar?.invoke()
        return resultadoAccion
    }
}

fun pagoDePrueba(
    comprobante: EstadoComprobante? = null,
    estadoInscripcion: EstadoInscripcion? = EstadoInscripcion.PENDIENTE_PAGO,
    cuota: Long = 50_000,
    motivoRechazo: String? = null,
    equipoTorneoId: String? = "et1",
) = PagoDeInscripcion(
    equipoTorneoId = equipoTorneoId,
    datos = DatosDePago(cuota, "Nequi", "3001234567", "Laura Méndez"),
    estadoInscripcion = estadoInscripcion,
    comprobante = comprobante,
    motivoRechazo = motivoRechazo,
)

fun comprobanteDePrueba(
    id: String = "c1",
    estado: EstadoComprobante = EstadoComprobante.PENDIENTE_REVISION,
) = ComprobanteDeInscripcion(id, estado, LocalDateTime.of(2026, 11, 29, 18, 30), null)
