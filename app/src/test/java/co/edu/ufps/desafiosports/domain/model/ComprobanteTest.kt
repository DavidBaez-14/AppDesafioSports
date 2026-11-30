package co.edu.ufps.desafiosports.domain.model

import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.use_case.finanzas.GuardarDatosDePagoUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.RechazarComprobanteUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.SubirComprobanteUseCase
import co.edu.ufps.desafiosports.testutil.FakeComprobantesRepository
import co.edu.ufps.desafiosports.testutil.pagoDePrueba
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** MOV-0017: las reglas del comprobante que la app decide por su cuenta. */
class ComprobanteTest {

    private val repositorio = FakeComprobantesRepository()

    @Test
    fun `CA-2 se puede subir mientras la inscripcion espera el pago y la foto no esta aprobada`() {
        assertTrue(pagoDePrueba().puedeSubir)
        assertTrue(pagoDePrueba(comprobante = EstadoComprobante.RECHAZADO).puedeSubir)
        assertTrue("cambiar la foto en revisión", pagoDePrueba(comprobante = EstadoComprobante.PENDIENTE_REVISION).puedeSubir)
        assertFalse(pagoDePrueba(comprobante = EstadoComprobante.APROBADO).puedeSubir)
        assertFalse(pagoDePrueba(estadoInscripcion = EstadoInscripcion.APROBADO).puedeSubir)
        assertFalse("sin inscripción no hay a qué subir", pagoDePrueba(equipoTorneoId = null).puedeSubir)
        assertTrue(pagoDePrueba(estadoInscripcion = EstadoInscripcion.APROBADO).aprobado)
    }

    @Test
    fun `el estado del comprobante se lee del backend y lo desconocido no se pierde`() {
        assertNull(EstadoComprobante.desde(null))
        assertNull(EstadoComprobante.desde(""))
        assertEquals(EstadoComprobante.RECHAZADO, EstadoComprobante.desde("RECHAZADO"))
        assertEquals(EstadoComprobante.DESCONOCIDO, EstadoComprobante.desde("OTRO"))
    }

    @Test
    fun `los datos de pago estan completos con medio y numero`() {
        assertTrue(DatosDePago(1000, "Nequi", "300", "").completos)
        assertFalse(DatosDePago(1000, "Nequi", " ", "Ana").completos)
        assertFalse(DatosDePago(0, "", "", "").cobra)
    }

    @Test
    fun `CA-3 una foto vacia o de mas de 5 MB no se envia`() = runTest {
        val subir = SubirComprobanteUseCase(repositorio)

        assertTrue(subir("et1", ByteArray(0)).exceptionOrNull() is AppError.Validacion)
        assertTrue(subir("et1", ByteArray(SubirComprobanteUseCase.TAMANO_MAXIMO + 1)).exceptionOrNull() is AppError.Validacion)
        assertTrue(repositorio.llamadas.isEmpty())

        assertTrue(subir("et1", ByteArray(10)).isSuccess)
        assertEquals(listOf("subir:et1:10"), repositorio.llamadas)
    }

    @Test
    fun `CA-6 rechazar la foto exige un motivo y lo envia limpio`() = runTest {
        val rechazar = RechazarComprobanteUseCase(repositorio)

        assertTrue(rechazar("c1", "  ").exceptionOrNull() is AppError.Validacion)
        rechazar("c1", "  Borrosa  ")

        assertEquals(listOf("rechazar-comprobante:c1:Borrosa"), repositorio.llamadas)
    }

    @Test
    fun `CA-7 si cobra hacen falta el medio y el numero, y si no cobra no`() = runTest {
        val guardar = GuardarDatosDePagoUseCase(repositorio)

        val incompleto = guardar("t1", DatosDePago(50_000, "Nequi", "", ""))
        assertEquals(GuardarDatosDePagoUseCase.MENSAJE_INCOMPLETOS, (incompleto.exceptionOrNull() as AppError.Validacion).mensaje)
        assertTrue(guardar("t1", DatosDePago(0, "", "", "")).isSuccess)
        assertTrue(guardar("t1", DatosDePago(50_000, " Nequi ", " 300 ", "")).isSuccess)

        assertEquals(listOf(DatosDePago(0, "", "", ""), DatosDePago(50_000, "Nequi", "300", "")), repositorio.guardados)
    }
}
