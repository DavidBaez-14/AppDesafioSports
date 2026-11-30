package co.edu.ufps.desafiosports.data.repository

import co.edu.ufps.desafiosports.data.remote.api.ArbitrajeApi
import co.edu.ufps.desafiosports.data.remote.red.ClienteHttp
import co.edu.ufps.desafiosports.data.remote.red.ErroresHttp
import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.EstadoPartido
import co.edu.ufps.desafiosports.domain.model.Marcador
import co.edu.ufps.desafiosports.domain.model.Penales
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** MOV-0016: el contrato del cierre (backend 0031), de punta a punta en la capa data. */
class CierreDePartidoRepositoryTest {

    private val servidor = MockWebServer()
    private lateinit var repositorio: ArbitrajeRepositoryImpl

    @Before
    fun setUp() {
        servidor.start()
        val retrofit = ClienteHttp.retrofit(servidor.url("/").toString(), OkHttpClient())
        repositorio = ArbitrajeRepositoryImpl(retrofit.create(ArbitrajeApi::class.java), ErroresHttp(ClienteHttp.json))
    }

    @After
    fun tearDown() {
        runCatching { servidor.shutdown() }
    }

    private fun json(cuerpo: String) =
        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(cuerpo)

    private val partidoCerrado = """{"id":"p1","estado":"FINALIZADO","golesLocal":1,"golesVisitante":1,"arbitros":[]}"""

    @Test
    fun `CA-4 cerrar con penales los envia en el cuerpo`() = runTest {
        servidor.enqueue(json(partidoCerrado))

        val resultado = repositorio.cerrarPartido("p1", Penales(4, 3))

        val pedido = servidor.takeRequest()
        assertTrue(resultado.isSuccess)
        assertEquals("/api/supercopa/admin/partidos/p1/cerrar", pedido.path)
        assertEquals("""{"penalesLocal":4,"penalesVisitante":3}""", pedido.body.readUtf8())
    }

    @Test
    fun `CA-5 cerrar sin penales envia un cuerpo vacio`() = runTest {
        servidor.enqueue(json(partidoCerrado))

        repositorio.cerrarPartido("p1")

        assertEquals("{}", servidor.takeRequest().body.readUtf8())
    }

    @Test
    fun `CA-4 FALTAN_PENALES llega con su codigo y el mensaje del backend`() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(409).setHeader("Content-Type", "application/problem+json")
                .setBody("""{"status":409,"code":"FALTAN_PENALES","mensaje":"Anota cómo quedó la tanda de penales."}"""),
        )

        val error = repositorio.cerrarPartido("p1").exceptionOrNull()

        assertEquals("FALTAN_PENALES", (error as AppError.Negocio).codigo)
        assertEquals("Anota cómo quedó la tanda de penales.", error.mensaje)
    }

    @Test
    fun `CA-3 el WO envia el equipo que se presento`() = runTest {
        servidor.enqueue(json("""{"id":"p1","estado":"WO","golesLocal":0,"golesVisitante":3,"arbitros":[]}"""))

        val resultado = repositorio.declararWo("p1", "eq-visita")

        val pedido = servidor.takeRequest()
        assertTrue(resultado.isSuccess)
        assertEquals("POST", pedido.method)
        assertEquals("/api/supercopa/admin/partidos/p1/wo", pedido.path)
        assertEquals("""{"ganadorEquipoTorneoId":"eq-visita","motivo":"No se presentó"}""", pedido.body.readUtf8())
    }

    @Test
    fun `CA-1 CA-6 la planilla trae eliminatoria, penales y el estado DESCANSO`() = runTest {
        servidor.enqueue(
            json(
                """
                {"partido":{"partidoId":"p1","torneoId":"t1","torneo":"Copa","deporte":"FUTSAL","fase":"Semifinal",
                  "local":{"equipoTorneoId":"e1","nombre":"Halcones FC"},
                  "visitante":{"equipoTorneoId":"e2","nombre":"Tiburones FC"},
                  "estado":"FINALIZADO","eliminatoria":true,
                  "marcador":{"local":1,"visitante":1,"penalesLocal":4,"penalesVisitante":3},"asignado":true},
                 "tiposEvento":["GOL"],"local":{"equipoTorneoId":"e1","nombre":"Halcones FC","jugadores":[]},
                 "visitante":{"equipoTorneoId":"e2","nombre":"Tiburones FC","jugadores":[]},
                 "eventos":[],"editable":false,"puedeReabrir":true}
                """,
            ),
        )
        servidor.enqueue(json("""[{"partidoId":"p2","estado":"DESCANSO","local":{"equipoTorneoId":"e1","nombre":"Halcones FC"}}]"""))

        val planilla = repositorio.planilla("p1").getOrThrow()
        val partidos = repositorio.misPartidos().getOrThrow()

        assertTrue(planilla.partido.eliminatoria)
        assertEquals(Marcador(1, 1, 4, 3), planilla.marcador)
        assertFalse("ya tiene penales y está cerrado", planilla.editable)
        assertEquals(EstadoPartido.DESCANSO, partidos.single().estado)
        assertFalse(partidos.single().eliminatoria)
    }
}
