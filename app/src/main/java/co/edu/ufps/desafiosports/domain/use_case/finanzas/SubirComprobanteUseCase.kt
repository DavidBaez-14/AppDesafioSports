package co.edu.ufps.desafiosports.domain.use_case.finanzas

import co.edu.ufps.desafiosports.domain.model.Comprobante
import co.edu.ufps.desafiosports.domain.repository.ComprobanteRepository

/** Orquesta los tres pasos para subir un comprobante de pago (MOV-0016). */
class SubirComprobanteUseCase(private val repositorio: ComprobanteRepository) {

    suspend operator fun invoke(
        equipoTorneoId: String,
        bytes: ByteArray,
        mimeType: String,
    ): Result<Comprobante> {
        val urlSubida = repositorio.solicitarUrlSubida(equipoTorneoId)
            .getOrElse { return Result.failure(it) }
        repositorio.subirArchivo(urlSubida.uploadUrl, bytes, mimeType)
            .getOrElse { return Result.failure(it) }
        return repositorio.registrarComprobante(equipoTorneoId, urlSubida.fileKey)
    }
}
