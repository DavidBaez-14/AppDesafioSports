package co.edu.ufps.desafiosports.data.remote.api

import co.edu.ufps.desafiosports.data.remote.dto.ComprobanteRespuestaDto
import co.edu.ufps.desafiosports.data.remote.dto.MultaDto
import co.edu.ufps.desafiosports.data.remote.dto.SolicitudUrlSubidaRequestDto
import co.edu.ufps.desafiosports.data.remote.dto.SubirComprobanteRequestDto
import co.edu.ufps.desafiosports.data.remote.dto.UrlSubidaDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Módulo de finanzas de BackendCodeCup (MOV-0004 y MOV-0016). */
interface FinanzasApi {
    @GET("api/finanzas/multas/mias")
    suspend fun misMultas(): List<MultaDto>

    @POST("api/finanzas/comprobantes/upload-url")
    suspend fun solicitarUrlSubida(@Body req: SolicitudUrlSubidaRequestDto): UrlSubidaDto

    @POST("api/finanzas/comprobantes")
    suspend fun subirComprobante(@Body req: SubirComprobanteRequestDto): ComprobanteRespuestaDto
}
