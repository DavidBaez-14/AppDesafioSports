package co.edu.ufps.desafiosports.data.remote.dto

import kotlinx.serialization.Serializable

// DTO del comprobante de pago de la inscripción (MOV-0017, backend 0032), tal cual BackendCodeCup.

/** `InscripcionInfoDTO` de `GET /api/supercopa/delegado/torneos/{id}/inscripcion-info`. */
@Serializable
data class InscripcionInfoDto(
    val equipoTorneoId: String? = null,
    val montoInscripcion: Double? = null,
    val cuentaDestino: String? = null,
    val bancoDestino: String? = null,
    val titularCuenta: String? = null,
    val estadoComprobante: String? = null,
    val estadoInscripcion: String? = null,
    val motivoRechazoComprobante: String? = null,
)

/** Cuerpo de `POST /api/finanzas/comprobantes/upload-url`. */
@Serializable
data class SolicitudSubidaDto(val equipoTorneoId: String)

/** `UploadUrlResponse`: a dónde subir la foto (URL firmada de Supabase Storage) y su clave. */
@Serializable
data class UrlDeSubidaDto(
    val uploadUrl: String? = null,
    val fileKey: String? = null,
)

/** Cuerpo de `POST /api/finanzas/comprobantes`. [urlArchivo] es la clave que dio `upload-url`. */
@Serializable
data class RegistrarComprobanteDto(
    val tipo: String,
    val referenciaId: String,
    val urlArchivo: String,
)

/** Respuesta de `GET /api/finanzas/comprobantes/{id}/download-url`. */
@Serializable
data class UrlDeDescargaDto(val url: String? = null)

/** `comprobante` de cada `InscripcionDTO` (backend 0032). */
@Serializable
data class ComprobanteResumenDto(
    val id: String? = null,
    val estado: String? = null,
    val fechaSubida: String? = null,
    val motivoRechazo: String? = null,
)

/** `InscripcionConfigDTO`: la cuota y los datos de pago del torneo. */
@Serializable
data class InscripcionConfigDto(
    val monto: Double? = null,
    val cuentaDestino: String? = null,
    val bancoDestino: String? = null,
    val titularCuenta: String? = null,
)

/** `FinanzasConfigDTO` de `GET …/finanzas-config`; aquí solo se usa la inscripción. */
@Serializable
data class FinanzasConfigDto(val inscripcion: InscripcionConfigDto? = null)
