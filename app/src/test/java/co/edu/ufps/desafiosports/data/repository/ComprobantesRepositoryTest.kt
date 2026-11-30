package co.edu.ufps.desafiosports.data.repository

import co.edu.ufps.desafiosports.data.remote.api.ComprobantesApi
import co.edu.ufps.desafiosports.data.remote.api.CreadorApi
import co.edu.ufps.desafiosports.data.remote.red.ArchivosFirmados
import co.edu.ufps.desafiosports.data.remote.red.ClienteHttp
import co.edu.ufps.desafiosports.data.remote.red.ErroresHttp
import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.EstadoInscripcion
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** MOV-0017: el comprobante de punta a punta en la capa data (backend 0032 + Supabase Storage). */
class ComprobantesRepositoryTest {

    private val servidor = MockWebServer()
    private lateinit var repositorio: ComprobantesRepositoryImpl
    private lateinit var creador: CreadorRepositoryImpl

    @Before
    fun setUp() {
        servidor.start()
        val retrofit = ClienteHttp.retrofit(servidor.url("/").toString(), OkHttpClient())
        val errores = ErroresHttp(ClienteHttp.json)
        repositorio = ComprobantesRepositoryImpl(retrofit.create(ComprobantesApi::class.java), ArchivosFirmados(OkHttpClient()), errores)
        creador = CreadorRepositoryImpl(retrofit.create(CreadorApi::class.java), errores)
    }

    @After
    fun tearDown() {
        runCatching { servidor.shutdown() }
    }

    private fun json(cuerpo: String) =
        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(cuerpo)

    @Test
    fun `CA-1 el pago de la inscripcion trae cuota, datos, estado y motivo`() = runTest {
        servidor.enqueue(
            json(
                """{"equipoTorneoId":"et1","montoInscripcion":80000.00,"cuentaDestino":" 3001234567 ","bancoDestino":"Nequi",
                   "titularCuenta":"Laura Méndez","estadoComprobante":"RECHAZADO","estadoInscripcion":"PENDIENTE_PAGO",
                   "motivoRechazoComprobante":"Borrosa"}""",
            ),
        )

        val pago = repositorio.pagoDeInscripcion("t1").getOrThrow()

        assertEquals("/api/supercopa/delegado/torneos/t1/inscripcion-info", servidor.takeRequest().path)
        assertEquals(DatosDePago(80_000, "Nequi", "3001234567", "Laura Méndez"), pago.datos)
        assertEquals(EstadoComprobante.RECHAZADO, pago.comprobante)
        assertEquals(EstadoInscripcion.PENDIENTE_PAGO, pago.estadoInscripcion)
        assertEquals("Borrosa", pago.motivoRechazo)
        assertTrue(pago.puedeSubir)
    }

    @Test
    fun `CA-3 subir firma, sube la foto directo a Storage sin el token y la registra`() = runTest {
        val urlFirmada = servidor.url("/storage/v1/object/upload/sign/comprobantes-inscripcion/et1/comprobante?token=t").toString()
        servidor.enqueue(json("""{"uploadUrl":"$urlFirmada","fileKey":"et1/comprobante"}"""))
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("""{"Key":"x"}"""))
        servidor.enqueue(json("""{"id":"c1","estado":"PENDIENTE_REVISION"}"""))
        val foto = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3)

        val resultado = repositorio.subirComprobante("et1", foto)

        assertTrue(resultado.isSuccess)
        val firma = servidor.takeRequest()
        assertEquals("/api/finanzas/comprobantes/upload-url", firma.path)
        assertEquals("""{"equipoTorneoId":"et1"}""", firma.body.readUtf8())
        val subida = servidor.takeRequest()
        assertEquals("PUT", subida.method)
        assertEquals("/storage/v1/object/upload/sign/comprobantes-inscripcion/et1/comprobante?token=t", subida.path)
        assertEquals("image/jpeg", subida.getHeader("Content-Type"))
        assertEquals("true", subida.getHeader("x-upsert"))
        assertNull("el token de la sesión no va a Storage", subida.getHeader("Authorization"))
        assertArrayEquals(foto, subida.body.readByteArray())
        val registro = servidor.takeRequest()
        assertEquals("/api/finanzas/comprobantes", registro.path)
        assertEquals("""{"tipo":"INSCRIPCION","referenciaId":"et1","urlArchivo":"et1/comprobante"}""", registro.body.readUtf8())
    }

    @Test
    fun `CA-3 si Storage rechaza la foto no se registra nada`() = runTest {
        val urlFirmada = servidor.url("/storage/subida").toString()
        servidor.enqueue(json("""{"uploadUrl":"$urlFirmada","fileKey":"et1/comprobante"}"""))
        servidor.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":"Duplicate"}"""))

        val error = repositorio.subirComprobante("et1", byteArrayOf(1)).exceptionOrNull()

        assertEquals("STORAGE_400", (error as AppError.Negocio).codigo)
        assertEquals(2, servidor.requestCount)
    }

    @Test
    fun `CA-5 la foto del comprobante se baja con la URL firmada`() = runTest {
        val urlFirmada = servidor.url("/storage/v1/object/sign/comprobantes-inscripcion/et1/comprobante?token=d").toString()
        servidor.enqueue(json("""{"url":"$urlFirmada"}"""))
        servidor.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(byteArrayOf(9, 8, 7))))

        val bytes = repositorio.fotoDeComprobante("c1").getOrThrow()

        assertEquals("/api/finanzas/comprobantes/c1/download-url", servidor.takeRequest().path)
        assertEquals("GET", servidor.takeRequest().method)
        assertArrayEquals(byteArrayOf(9, 8, 7), bytes)
    }

    @Test
    fun `CA-5 aprobar y rechazar la foto van a su comprobante`() = runTest {
        servidor.enqueue(json("{}"))
        servidor.enqueue(json("{}"))

        repositorio.aprobarComprobante("c1")
        repositorio.rechazarComprobante("c1", "Borrosa")

        assertEquals("/api/finanzas/comprobantes/c1/aprobar", servidor.takeRequest().path)
        val rechazo = servidor.takeRequest()
        assertEquals("/api/finanzas/comprobantes/c1/rechazar", rechazo.path)
        assertEquals("""{"motivo":"Borrosa"}""", rechazo.body.readUtf8())
    }

    @Test
    fun `CA-7 los datos de pago se leen de finanzas-config y se guardan completos`() = runTest {
        servidor.enqueue(json("""{"inscripcion":{"monto":50000,"cuentaDestino":"300","bancoDestino":"Nequi"},"multas":{}}"""))
        servidor.enqueue(json("{}"))

        val datos = repositorio.datosDePago("t1").getOrThrow()
        repositorio.guardarDatosDePago("t1", DatosDePago(60_000, "Daviplata", "311", ""))

        assertEquals(DatosDePago(50_000, "Nequi", "300", ""), datos)
        assertEquals("/api/supercopa/admin/torneos/t1/finanzas-config", servidor.takeRequest().path)
        val guardado = servidor.takeRequest()
        assertEquals("PUT", guardado.method)
        assertEquals("/api/supercopa/admin/torneos/t1/inscripcion-config", guardado.path)
        assertEquals("""{"monto":60000.0,"cuentaDestino":"311","bancoDestino":"Daviplata"}""", guardado.body.readUtf8())
    }

    @Test
    fun `CA-4 la inscripcion del creador trae su comprobante`() = runTest {
        servidor.enqueue(
            json(
                """[{"id":"et1","equipoNombre":"Halcones FC","estadoInscripcion":"PENDIENTE_PAGO","montoInscripcion":50000,
                    "comprobante":{"id":"c1","estado":"PENDIENTE_REVISION","fechaSubida":"2026-11-29T18:30:00"}},
                   {"id":"et2","equipoNombre":"Tiburones FC","estadoInscripcion":"PENDIENTE_PAGO","comprobante":null}]""",
            ),
        )

        val lista = creador.inscripciones("t1").getOrThrow()

        val conFoto = lista.first { it.id == "et1" }.comprobante!!
        assertEquals("c1", conFoto.id)
        assertTrue(conFoto.porRevisar)
        assertNull(lista.first { it.id == "et2" }.comprobante)
    }
}
