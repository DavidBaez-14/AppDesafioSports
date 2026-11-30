package co.edu.ufps.desafiosports.testutil

import co.edu.ufps.desafiosports.domain.model.Comprobante
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.UrlSubida
import co.edu.ufps.desafiosports.domain.repository.ComprobanteRepository
import kotlinx.coroutines.CompletableDeferred

/** Repositorio falso de comprobantes de pago (MOV-0016). */
class FakeComprobanteRepository : ComprobanteRepository {
    val llamadas = mutableListOf<String>()

    var resultadoUrlSubida: Result<UrlSubida> = Result.success(UrlSubida("https://storage.test/upload", "files/comprobante.jpg"))
    var resultadoSubirArchivo: Result<Unit> = Result.success(Unit)
    var resultadoRegistrar: Result<Comprobante> = Result.success(Comprobante("c-1", EstadoComprobante.EN_REVISION))

    var bloqueo: CompletableDeferred<Unit>? = null

    override suspend fun solicitarUrlSubida(equipoTorneoId: String): Result<UrlSubida> {
        llamadas += "urlSubida:$equipoTorneoId"
        bloqueo?.await()
        return resultadoUrlSubida
    }

    override suspend fun subirArchivo(uploadUrl: String, bytes: ByteArray, mimeType: String): Result<Unit> {
        llamadas += "subirArchivo:$uploadUrl:$mimeType:${bytes.size}B"
        bloqueo?.await()
        return resultadoSubirArchivo
    }

    override suspend fun registrarComprobante(equipoTorneoId: String, fileKey: String): Result<Comprobante> {
        llamadas += "registrar:$equipoTorneoId:$fileKey"
        bloqueo?.await()
        return resultadoRegistrar
    }
}
