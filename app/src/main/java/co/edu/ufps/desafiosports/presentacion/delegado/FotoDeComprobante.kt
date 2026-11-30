package co.edu.ufps.desafiosports.presentacion.delegado

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/** El lado más largo de la foto que se sube: de sobra para leer un comprobante. */
private const val LADO_MAXIMO = 1600

/**
 * Lee la foto elegida y la deja lista para subir (MOV-0017): enderezada según su EXIF, con el lado
 * más largo en [LADO_MAXIMO] como máximo y en JPEG. Una captura o una foto del celular quedan en
 * unos cientos de KB, muy por debajo del límite de 5 MB del bucket. Null si no se pudo leer.
 */
internal suspend fun leerFotoComoJpeg(contexto: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = contexto.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        val lado = max(limites.outWidth, limites.outHeight)
        if (lado <= 0) return@runCatching null

        // Se decodifica ya reducida (potencia de 2) para no llenar la memoria con una foto de 12 MP.
        var muestra = 1
        while (lado / (muestra * 2) >= LADO_MAXIMO) muestra *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        val leida = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: return@runCatching null

        val grados = resolver.openInputStream(uri)?.use { entrada ->
            when (ExifInterface(entrada).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val escala = LADO_MAXIMO.toFloat() / max(leida.width, leida.height)
        val matriz = Matrix().apply {
            if (escala < 1f) postScale(escala, escala)
            if (grados != 0f) postRotate(grados)
        }
        val lista = if (matriz.isIdentity) leida else Bitmap.createBitmap(leida, 0, 0, leida.width, leida.height, matriz, true)

        var calidad = 85
        var bytes: ByteArray
        do {
            bytes = ByteArrayOutputStream().use { salida ->
                lista.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
                salida.toByteArray()
            }
            calidad -= 15
        } while (bytes.size > TAMANO_OBJETIVO && calidad >= 40)
        bytes
    }.getOrNull()
}

/** Muy por debajo de los 5 MB del bucket. */
private const val TAMANO_OBJETIVO = 2 * 1024 * 1024

/** La foto del comprobante para mostrarla (la del creador). Null si los bytes no son una imagen. */
internal fun decodificarFoto(bytes: ByteArray): Bitmap? =
    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
