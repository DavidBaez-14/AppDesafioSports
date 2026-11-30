package co.edu.ufps.desafiosports.domain.repository

import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.PagoDeInscripcion

/** El comprobante de pago de la inscripción y los datos de pago del torneo (MOV-0017, backend 0032). */
interface ComprobantesRepository {
    /** Para el delegado: cuánto y a dónde pagar, y cómo va su comprobante. */
    suspend fun pagoDeInscripcion(torneoId: String): Result<PagoDeInscripcion>

    /** Sube la foto ([foto] en JPEG) y la deja en revisión. Si ya había una, la reemplaza. */
    suspend fun subirComprobante(equipoTorneoId: String, foto: ByteArray): Result<Unit>

    /** Para el organizador: la foto del comprobante, en bytes. */
    suspend fun fotoDeComprobante(comprobanteId: String): Result<ByteArray>

    /** El pago llegó: aprueba la inscripción. */
    suspend fun aprobarComprobante(comprobanteId: String): Result<Unit>

    /** La foto no sirve: la inscripción sigue pendiente y el delegado puede subir otra. */
    suspend fun rechazarComprobante(comprobanteId: String, motivo: String): Result<Unit>

    suspend fun datosDePago(torneoId: String): Result<DatosDePago>
    suspend fun guardarDatosDePago(torneoId: String, datos: DatosDePago): Result<Unit>
}
