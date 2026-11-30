package co.edu.ufps.desafiosports.data.remote.dto

import kotlinx.serialization.Serializable

// DTOs del módulo de comprobantes de pago (MOV-0016).

/** Cuerpo de `POST /api/finanzas/comprobantes/upload-url`. */
@Serializable
data class SolicitudUrlSubidaRequestDto(val equipoTorneoId: String)

/** Respuesta de `POST /api/finanzas/comprobantes/upload-url`. */
@Serializable
data class UrlSubidaDto(
    val uploadUrl: String? = null,
    val fileKey: String? = null,
)

/** Cuerpo de `POST /api/finanzas/comprobantes`. Los null no viajan. */
@Serializable
data class SubirComprobanteRequestDto(
    val tipo: String,
    val referenciaId: String,
    val urlArchivo: String,
)

/** Respuesta de `POST /api/finanzas/comprobantes` (solo los campos que se usan). */
@Serializable
data class ComprobanteRespuestaDto(
    val id: String? = null,
    val estado: String? = null,
)
