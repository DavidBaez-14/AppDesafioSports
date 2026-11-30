package co.edu.ufps.desafiosports.data.remote.api

import co.edu.ufps.desafiosports.data.remote.dto.FinanzasConfigDto
import co.edu.ufps.desafiosports.data.remote.dto.InscripcionConfigDto
import co.edu.ufps.desafiosports.data.remote.dto.InscripcionInfoDto
import co.edu.ufps.desafiosports.data.remote.dto.RechazoRequestDto
import co.edu.ufps.desafiosports.data.remote.dto.RegistrarComprobanteDto
import co.edu.ufps.desafiosports.data.remote.dto.SolicitudSubidaDto
import co.edu.ufps.desafiosports.data.remote.dto.UrlDeDescargaDto
import co.edu.ufps.desafiosports.data.remote.dto.UrlDeSubidaDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * El comprobante de pago de la inscripción (MOV-0017, backend 0032). La foto no pasa por aquí:
 * el backend firma una URL de Supabase Storage y la app la sube directo con [ArchivosFirmados].
 */
interface ComprobantesApi {
    @GET("api/supercopa/delegado/torneos/{torneoId}/inscripcion-info")
    suspend fun pagoDeInscripcion(@Path("torneoId") torneoId: String): InscripcionInfoDto

    /** Solo para la inscripción propia y pendiente de pago (spec 0001). */
    @POST("api/finanzas/comprobantes/upload-url")
    suspend fun urlDeSubida(@Body cuerpo: SolicitudSubidaDto): UrlDeSubidaDto

    /** Responde el comprobante; no se usa porque la pantalla vuelve a pedir el estado. */
    @POST("api/finanzas/comprobantes")
    suspend fun registrarComprobante(@Body cuerpo: RegistrarComprobanteDto)

    @GET("api/finanzas/comprobantes/{id}/download-url")
    suspend fun urlDeDescarga(@Path("id") comprobanteId: String): UrlDeDescargaDto

    @POST("api/finanzas/comprobantes/{id}/aprobar")
    suspend fun aprobarComprobante(@Path("id") comprobanteId: String)

    @POST("api/finanzas/comprobantes/{id}/rechazar")
    suspend fun rechazarComprobante(@Path("id") comprobanteId: String, @Body cuerpo: RechazoRequestDto)

    @GET("api/supercopa/admin/torneos/{torneoId}/finanzas-config")
    suspend fun configuracionDeFinanzas(@Path("torneoId") torneoId: String): FinanzasConfigDto

    @PUT("api/supercopa/admin/torneos/{torneoId}/inscripcion-config")
    suspend fun guardarDatosDePago(@Path("torneoId") torneoId: String, @Body cuerpo: InscripcionConfigDto)
}
