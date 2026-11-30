package co.edu.ufps.desafiosports.domain.repository

import co.edu.ufps.desafiosports.domain.model.EventoPartido
import co.edu.ufps.desafiosports.domain.model.PartidoArbitro
import co.edu.ufps.desafiosports.domain.model.Penales
import co.edu.ufps.desafiosports.domain.model.Planilla

/** Sección Árbitro y planilla del partido (MOV-0009). Todo pasa por el backend. */
interface ArbitrajeRepository {
    suspend fun misPartidos(): Result<List<PartidoArbitro>>
    suspend fun planilla(partidoId: String): Result<Planilla>
    suspend fun registrarEvento(partidoId: String, personaId: String, equipoTorneoId: String, tipo: String): Result<EventoPartido>
    suspend fun quitarEvento(partidoId: String, eventoId: String): Result<Unit>
    suspend fun alinear(partidoId: String, personaId: String, equipoTorneoId: String): Result<Unit>
    suspend fun quitarDeAlineacion(partidoId: String, personaId: String): Result<Unit>
    suspend fun alinearEquipo(partidoId: String, equipoTorneoId: String): Result<Unit>
    /** [penales] solo para una eliminatoria empatada (MOV-0016); sin ellos se cierra como siempre. */
    suspend fun cerrarPartido(partidoId: String, penales: Penales? = null): Result<Unit>

    /** Cierra el partido por W.O.: gana 3–0 el equipo que se presentó (MOV-0016). */
    suspend fun declararWo(partidoId: String, ganadorEquipoTorneoId: String): Result<Unit>

    /** Vuelve a abrir un partido cerrado. Solo lo puede hacer quien organiza el torneo. */
    suspend fun reabrirPartido(partidoId: String): Result<Unit>
}
