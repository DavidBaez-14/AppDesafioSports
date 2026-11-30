package co.edu.ufps.desafiosports.domain.model

import java.time.LocalDateTime

// El comprobante de pago de la inscripción (MOV-0017, backend 0032). Es una foto que avisa del
// pago: el organizador confirma por su cuenta que le llegó el dinero y la aprueba.

enum class EstadoComprobante {
    PENDIENTE_REVISION, APROBADO, RECHAZADO, DESCONOCIDO;

    companion object {
        /** Null si no hay comprobante; lo que la app no conoce cae en [DESCONOCIDO]. */
        fun desde(codigo: String?): EstadoComprobante? =
            codigo?.takeIf { it.isNotBlank() }?.let { c -> entries.firstOrNull { it.name == c } ?: DESCONOCIDO }
    }
}

/** El comprobante de una inscripción, visto por quien organiza el torneo. */
data class ComprobanteDeInscripcion(
    val id: String,
    val estado: EstadoComprobante,
    val fechaSubida: LocalDateTime?,
    val motivoRechazo: String?,
) {
    val porRevisar: Boolean get() = estado == EstadoComprobante.PENDIENTE_REVISION
}

/**
 * Cómo se le paga al organizador: la cuota (en pesos, 0 si no cobra) y a dónde se consigna. Los
 * textos vacíos son datos que el organizador todavía no puso.
 */
data class DatosDePago(
    val cuota: Long,
    /** Banco o billetera: "Nequi", "Bancolombia ahorros"… */
    val medio: String,
    val numero: String,
    val titular: String,
) {
    val cobra: Boolean get() = cuota > 0

    /** Se sabe a dónde pagar. */
    val completos: Boolean get() = medio.isNotBlank() && numero.isNotBlank()
}

/** Lo que el delegado ve para pagar la inscripción de su equipo (`inscripcion-info`). */
data class PagoDeInscripcion(
    /** Null si quien pregunta no inscribió un equipo en este torneo. */
    val equipoTorneoId: String?,
    val datos: DatosDePago,
    val estadoInscripcion: EstadoInscripcion?,
    /** Null si todavía no subió ninguna foto. */
    val comprobante: EstadoComprobante?,
    /** Por qué el organizador rechazó la foto; solo si está rechazada. */
    val motivoRechazo: String?,
) {
    /** La inscripción espera el pago y la foto no está aprobada: se puede subir (o cambiar). */
    val puedeSubir: Boolean
        get() = equipoTorneoId != null &&
            estadoInscripcion == EstadoInscripcion.PENDIENTE_PAGO &&
            comprobante != EstadoComprobante.APROBADO

    val aprobado: Boolean
        get() = estadoInscripcion == EstadoInscripcion.APROBADO || comprobante == EstadoComprobante.APROBADO
}
