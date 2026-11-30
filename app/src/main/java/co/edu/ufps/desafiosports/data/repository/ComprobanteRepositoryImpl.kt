package co.edu.ufps.desafiosports.data.repository

import co.edu.ufps.desafiosports.data.remote.api.FinanzasApi
import co.edu.ufps.desafiosports.data.remote.dto.SolicitudUrlSubidaRequestDto
import co.edu.ufps.desafiosports.data.remote.dto.SubirComprobanteRequestDto
import co.edu.ufps.desafiosports.data.remote.red.ErroresHttp
import co.edu.ufps.desafiosports.data.remote.red.llamarApi
import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.Comprobante
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.UrlSubida
import co.edu.ufps.desafiosports.domain.repository.ComprobanteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class ComprobanteRepositoryImpl(
    private val api: FinanzasApi,
    private val errores: ErroresHttp,
    /** Cliente sin interceptores de auth: las URLs de Supabase ya están pre-firmadas. */
    private val clienteSubida: OkHttpClient,
) : ComprobanteRepository {

    override suspend fun solicitarUrlSubida(equipoTorneoId: String): Result<UrlSubida> =
        llamarApi(errores) {
            api.solicitarUrlSubida(SolicitudUrlSubidaRequestDto(equipoTorneoId))
        }.map { dto ->
            UrlSubida(uploadUrl = dto.uploadUrl.orEmpty(), fileKey = dto.fileKey.orEmpty())
        }

    override suspend fun subirArchivo(uploadUrl: String, bytes: ByteArray, mimeType: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val body = bytes.toRequestBody(mimeType.toMediaType())
                val request = Request.Builder().url(uploadUrl).put(body).build()
                clienteSubida.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Result.success(Unit)
                    } else {
                        Result.failure(AppError.Negocio("UPLOAD_FALLIDO", "No se pudo subir el archivo (${response.code})."))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Result.failure(AppError.SinConexion(e))
            }
        }

    override suspend fun registrarComprobante(equipoTorneoId: String, fileKey: String): Result<Comprobante> =
        llamarApi(errores) {
            api.subirComprobante(
                SubirComprobanteRequestDto(
                    tipo = "INSCRIPCION",
                    referenciaId = equipoTorneoId,
                    urlArchivo = fileKey,
                )
            )
        }.map { dto ->
            Comprobante(id = dto.id.orEmpty(), estado = EstadoComprobante.desde(dto.estado))
        }
}
