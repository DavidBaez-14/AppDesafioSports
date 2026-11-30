package co.edu.ufps.desafiosports.domain.model

// Comprobante de pago de inscripción (MOV-0016).

/** URL pre-firmada para subir un archivo a Supabase Storage, con la clave para registrarlo. */
data class UrlSubida(val uploadUrl: String, val fileKey: String)

/** El resultado de registrar un comprobante en el backend. */
data class Comprobante(val id: String, val estado: EstadoComprobante)

enum class EstadoComprobante {
    EN_REVISION, APROBADO, RECHAZADO, DESCONOCIDO;

    companion object {
        fun desde(codigo: String?): EstadoComprobante =
            entries.firstOrNull { it.name == codigo } ?: DESCONOCIDO
    }
}
