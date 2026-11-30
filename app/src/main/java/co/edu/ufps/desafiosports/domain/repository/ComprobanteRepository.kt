package co.edu.ufps.desafiosports.domain.repository

import co.edu.ufps.desafiosports.domain.model.Comprobante
import co.edu.ufps.desafiosports.domain.model.UrlSubida

/** Subida de comprobantes de pago de inscripción (MOV-0016). */
interface ComprobanteRepository {
    suspend fun solicitarUrlSubida(equipoTorneoId: String): Result<UrlSubida>
    suspend fun subirArchivo(uploadUrl: String, bytes: ByteArray, mimeType: String): Result<Unit>
    suspend fun registrarComprobante(equipoTorneoId: String, fileKey: String): Result<Comprobante>
}
