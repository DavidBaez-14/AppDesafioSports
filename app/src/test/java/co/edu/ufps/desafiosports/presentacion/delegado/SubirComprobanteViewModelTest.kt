package co.edu.ufps.desafiosports.presentacion.delegado

import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.use_case.finanzas.SubirComprobanteUseCase
import co.edu.ufps.desafiosports.testutil.FakeComprobanteRepository
import co.edu.ufps.desafiosports.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** MOV-0016: subir comprobante de pago, visto desde el ViewModel. */
class SubirComprobanteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = FakeComprobanteRepository()
    private val bytes = byteArrayOf(1, 2, 3)
    private val mimeType = "image/jpeg"

    private fun crear() = SubirComprobanteViewModel(
        equipoTorneoId = "et-1",
        equipo = "Halcones FC",
        torneo = "Copa Prueba",
        cuota = 50_000,
        subirComprobanteUseCase = SubirComprobanteUseCase(repositorio),
    )

    @Test
    fun `CA-1 sin archivo elegido el botón está deshabilitado`() {
        val vm = crear()

        assertNull(vm.state.archivoUri)
        assertFalse(vm.state.sePuedeSubir)
    }

    @Test
    fun `CA-1 con archivo elegido el botón se habilita`() {
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")

        assertTrue(vm.state.sePuedeSubir)
        assertEquals("content://test/1", vm.state.archivoUri)
        assertEquals("comprobante.jpg", vm.state.nombreArchivo)
    }

    @Test
    fun `CA-2 subida exitosa actualiza estado a hecho`() {
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")
        vm.subirArchivo(bytes, mimeType)

        assertTrue(vm.state.hecho)
        assertFalse(vm.state.subiendo)
        assertNull(vm.state.error)
        assertEquals(3, repositorio.llamadas.size)
    }

    @Test
    fun `CA-3 error en la subida del archivo muestra mensaje y permite reintentar`() {
        repositorio.resultadoSubirArchivo = Result.failure(AppError.SinConexion())
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")
        vm.subirArchivo(bytes, mimeType)

        assertFalse(vm.state.hecho)
        assertFalse(vm.state.subiendo)
        assertNotNull(vm.state.error)
        assertTrue(vm.state.sePuedeSubir)
    }

    @Test
    fun `CA-3 error al solicitar la URL muestra mensaje`() {
        repositorio.resultadoUrlSubida = Result.failure(AppError.Negocio("INSCRIPCION_NO_ENCONTRADA", "No encontrada."))
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")
        vm.subirArchivo(bytes, mimeType)

        assertFalse(vm.state.hecho)
        assertNotNull(vm.state.error)
        assertEquals("No encontrada.", vm.state.error)
    }

    @Test
    fun `CA-4 mientras sube el archivo el botón queda deshabilitado`() {
        val deferred = CompletableDeferred<Unit>()
        repositorio.bloqueo = deferred
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")
        vm.subirArchivo(bytes, mimeType)

        assertTrue(vm.state.subiendo)
        assertFalse(vm.state.sePuedeSubir)
        deferred.complete(Unit)
    }

    @Test
    fun `CA-4 un segundo toque durante la subida no envía otra vez`() {
        val deferred = CompletableDeferred<Unit>()
        repositorio.bloqueo = deferred
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")
        vm.subirArchivo(bytes, mimeType)
        vm.subirArchivo(bytes, mimeType)

        // Solo una llamada a urlSubida, no dos.
        assertEquals(1, repositorio.llamadas.count { it.startsWith("urlSubida") })
        deferred.complete(Unit)
    }

    @Test
    fun `quitar el archivo limpia la URI del estado`() {
        val vm = crear()
        vm.onArchivoElegido("content://test/1", "comprobante.jpg")
        vm.onArchivoQuitado()

        assertNull(vm.state.archivoUri)
        assertNull(vm.state.nombreArchivo)
        assertFalse(vm.state.sePuedeSubir)
    }
}
