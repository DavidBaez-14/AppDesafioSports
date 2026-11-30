package co.edu.ufps.desafiosports.data.remote.red

import co.edu.ufps.desafiosports.domain.error.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Sube y baja archivos de Supabase Storage con las URL firmadas que da el backend (MOV-0017).
 *
 * Usa un [OkHttpClient] propio, sin el interceptor que agrega el token de la sesión: la URL firmada
 * ya lleva su permiso y el token del backend no tiene nada que hacer en Storage.
 */
class ArchivosFirmados(private val cliente: OkHttpClient) {

    /** PUT de la foto. El backend firmó con "reemplazar": volver a subir pisa la anterior. */
    suspend fun subir(url: String, bytes: ByteArray, tipo: String = "image/jpeg"): Result<Unit> = llamar {
        val pedido = Request.Builder()
            .url(url)
            .put(bytes.toRequestBody(tipo.toMediaType()))
            .header("x-upsert", "true")
            .build()
        cliente.newCall(pedido).execute().use { respuesta ->
            if (!respuesta.isSuccessful) throw fallo(respuesta.code, MENSAJE_SUBIDA)
        }
    }

    suspend fun descargar(url: String): Result<ByteArray> = llamar {
        cliente.newCall(Request.Builder().url(url).get().build()).execute().use { respuesta ->
            if (!respuesta.isSuccessful) throw fallo(respuesta.code, MENSAJE_DESCARGA)
            respuesta.body?.bytes() ?: throw fallo(respuesta.code, MENSAJE_DESCARGA)
        }
    }

    private suspend fun <T> llamar(bloque: () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(bloque())
        } catch (e: AppError) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            // La URL que mandó el backend no se pudo usar.
            Result.failure(AppError.Desconocido(e))
        } catch (e: IOException) {
            Result.failure(AppError.SinConexion(e))
        }
    }

    private fun fallo(codigo: Int, mensaje: String): AppError = when (codigo) {
        // Supabase responde 413 (o 400 con "Payload too large") si pasa el límite del bucket.
        413 -> AppError.Validacion("La foto pesa más de 5 MB. Prueba con una captura de pantalla.")
        else -> AppError.Negocio("STORAGE_$codigo", mensaje)
    }

    private companion object {
        const val MENSAJE_SUBIDA = "No pudimos subir la foto. Prueba otra vez en un momento."
        const val MENSAJE_DESCARGA = "No pudimos abrir la foto del comprobante. Prueba otra vez."
    }
}
