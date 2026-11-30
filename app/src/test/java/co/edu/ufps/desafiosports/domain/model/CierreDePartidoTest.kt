package co.edu.ufps.desafiosports.domain.model

import co.edu.ufps.desafiosports.testutil.jugadorDePrueba
import co.edu.ufps.desafiosports.testutil.planillaDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** MOV-0016: las reglas del cierre que la app decide por su cuenta. */
class CierreDePartidoTest {

    @Test
    fun `CA-1 DESCANSO se reconoce y cuenta como cerrado`() {
        assertEquals(EstadoPartido.DESCANSO, EstadoPartido.desde("DESCANSO"))
        assertTrue(EstadoPartido.DESCANSO.cerrado)
        assertEquals(EstadoPartido.DESCONOCIDO, EstadoPartido.desde("OTRO"))
    }

    @Test
    fun `CA-2 un alineado que no es apto no es candidato para un evento`() {
        val equipo = EquipoPlanilla(
            "eq", "Halcones FC",
            listOf(
                jugadorDePrueba("j1", numero = 10, alineado = true),
                jugadorDePrueba("j2", numero = 7, alineado = true, apto = false),
                jugadorDePrueba("j3", numero = 4),
            ),
        )

        assertEquals(listOf("j1"), equipo.candidatos().map { it.personaId })
    }

    @Test
    fun `CA-4 solo una eliminatoria empatada se define por penales`() {
        assertTrue(planillaDePrueba(marcador = Marcador(1, 1), eliminatoria = true).definePorPenales)
        // Sin marcador todavía es 0–0: también empatada.
        assertTrue(planillaDePrueba(eliminatoria = true).definePorPenales)
        assertFalse(planillaDePrueba(marcador = Marcador(2, 1), eliminatoria = true).definePorPenales)
        assertFalse(planillaDePrueba(marcador = Marcador(1, 1)).definePorPenales)
    }

    @Test
    fun `CA-6 el ganador por penales es el de la tanda, y por goles el de los goles`() {
        assertEquals(Lado.LOCAL, Marcador(1, 1, penalesLocal = 4, penalesVisitante = 3).ganador)
        assertEquals(Lado.VISITANTE, Marcador(1, 1, penalesLocal = 2, penalesVisitante = 4).ganador)
        assertEquals(Lado.VISITANTE, Marcador(0, 2).ganador)
        assertNull(Marcador(1, 1).ganador)
        assertTrue(Marcador(1, 1, 4, 3).porPenales)
        assertFalse(Marcador(1, 1, 4, null).porPenales)
    }

    @Test
    fun `CA-6 el partido del creador arma su marcador con los penales`() {
        val partido = PartidoDeTorneo(
            id = "p1", fecha = null, estado = EstadoPartido.FINALIZADO, estadoCodigo = "FINALIZADO",
            local = "Halcones FC", visitante = "Tiburones FC", golesLocal = 1, golesVisitante = 1,
            fase = FasePartido.desde("SEMIS"), faseCodigo = "SEMIS", jornada = 1, grupo = null, lugar = null,
            arbitros = emptyList(), penalesLocal = 5, penalesVisitante = 4,
        )

        assertEquals(Marcador(1, 1, 5, 4), partido.marcador)
        assertEquals(Lado.LOCAL, partido.marcador.ganador)
        assertFalse(partido.descansa)
        assertTrue(partido.copy(estado = EstadoPartido.DESCANSO, estadoCodigo = "DESCANSO").descansa)
    }
}
