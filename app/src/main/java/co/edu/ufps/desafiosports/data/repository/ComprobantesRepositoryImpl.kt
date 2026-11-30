package co.edu.ufps.desafiosports.data.repository

import co.edu.ufps.desafiosports.data.remote.api.ComprobantesApi
import co.edu.ufps.desafiosports.data.remote.dto.ComprobanteResumenDto
import co.edu.ufps.desafiosports.data.remote.dto.InscripcionConfigDto
import co.edu.ufps.desafiosports.data.remote.dto.InscripcionInfoDto
import co.edu.ufps.desafiosports.data.remote.dto.RechazoRequestDto
import co.edu.ufps.desafiosports.data.remote.dto.RegistrarComprobanteDto
import co.edu.ufps.desafiosports.data.remote.dto.SolicitudSubidaDto
import co.edu.ufps.desafiosports.data.remote.red.ArchivosFirmados
import co.edu.ufps.desafiosports.data.remote.red.ErroresHttp
import co.edu.ufps.desafiosports.data.remote.red.llamarApi
import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.ComprobanteDeInscripcion
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.EstadoInscripcion
import co.edu.ufps.desafiosports.domain.model.PagoDeInscripcion
import co.edu.ufps.desafiosports.domain.repository.ComprobantesRepository

class ComprobantesRepositoryImpl(
    private val api: ComprobantesApi,
    private val archivos: ArchivosFirmados,
    private val errores: ErroresHttp,
) : ComprobantesRepository {

    override suspend fun pagoDeInscripcion(torneoId: String): Result<PagoDeInscripcion> =
        llamarApi(errores) { api.pagoDeInscripcion(torneoId) }.map { it.aDominio() }

    /** Tres pasos: el backend firma, la foto va directo a Storage y el backend la registra. */
    override suspend fun subirComprobante(equipoTorneoId: String, foto: ByteArray): Result<Unit> {
        val firma = llamarApi(errores) { api.urlDeSubida(SolicitudSubidaDto(equipoTorneoId)) }
            .getOrElse { return Result.failure(it) }
        val url = firma.uploadUrl?.takeIf { it.isNotBlank() }
        val clave = firma.fileKey?.takeIf { it.isNotBlank() }
        if (url == null || clave == null) return Result.failure(AppError.Desconocido())
        archivos.subir(url, foto).getOrElse { return Result.failure(it) }
        return llamarApi(errores) {
            api.registrarComprobante(RegistrarComprobanteDto(TIPO_INSCRIPCION, equipoTorneoId, clave))
        }
    }

    override suspend fun fotoDeComprobante(comprobanteId: String): Result<ByteArray> {
        val url = llamarApi(errores) { api.urlDeDescarga(comprobanteId) }
            .getOrElse { return Result.failure(it) }
            .url?.takeIf { it.isNotBlank() } ?: return Result.failure(AppError.Desconocido())
        return archivos.descargar(url)
    }

    override suspend fun aprobarComprobante(comprobanteId: String): Result<Unit> =
        llamarApi(errores) { api.aprobarComprobante(comprobanteId) }

    override suspend fun rechazarComprobante(comprobanteId: String, motivo: String): Result<Unit> =
        llamarApi(errores) { api.rechazarComprobante(comprobanteId, RechazoRequestDto(motivo)) }

    override suspend fun datosDePago(torneoId: String): Result<DatosDePago> =
        llamarApi(errores) { api.configuracionDeFinanzas(torneoId) }
            .map { (it.inscripcion ?: InscripcionConfigDto()).aDominio() }

    override suspend fun guardarDatosDePago(torneoId: String, datos: DatosDePago): Result<Unit> =
        llamarApi(errores) {
            api.guardarDatosDePago(
                torneoId,
                InscripcionConfigDto(
                    monto = datos.cuota.toDouble(),
                    cuentaDestino = datos.numero.ifBlank { null },
                    bancoDestino = datos.medio.ifBlank { null },
                    titularCuenta = datos.titular.ifBlank { null },
                ),
            )
        }

    private companion object {
        const val TIPO_INSCRIPCION = "INSCRIPCION"
    }
}

// ── DTO → modelo ────────────────────────────────────────────────────────────

internal fun InscripcionInfoDto.aDominio(): PagoDeInscripcion = PagoDeInscripcion(
    equipoTorneoId = equipoTorneoId?.takeIf { it.isNotBlank() },
    datos = DatosDePago(
        cuota = montoInscripcion?.toLong() ?: 0,
        medio = bancoDestino.orEmpty().trim(),
        numero = cuentaDestino.orEmpty().trim(),
        titular = titularCuenta.orEmpty().trim(),
    ),
    estadoInscripcion = estadoInscripcion?.takeIf { it.isNotBlank() }?.let { EstadoInscripcion.desde(it) },
    comprobante = EstadoComprobante.desde(estadoComprobante),
    motivoRechazo = motivoRechazoComprobante?.takeIf { it.isNotBlank() },
)

internal fun InscripcionConfigDto.aDominio(): DatosDePago = DatosDePago(
    cuota = monto?.toLong() ?: 0,
    medio = bancoDestino.orEmpty().trim(),
    numero = cuentaDestino.orEmpty().trim(),
    titular = titularCuenta.orEmpty().trim(),
)

/** Un comprobante sin id no se puede abrir: es como si no hubiera. */
internal fun ComprobanteResumenDto?.aDominio(): ComprobanteDeInscripcion? {
    val id = this?.id?.takeIf { it.isNotBlank() } ?: return null
    return ComprobanteDeInscripcion(
        id = id,
        estado = EstadoComprobante.desde(estado) ?: EstadoComprobante.DESCONOCIDO,
        fechaSubida = fechaSubida.aFechaHora(),
        motivoRechazo = motivoRechazo?.takeIf { it.isNotBlank() },
    )
}
