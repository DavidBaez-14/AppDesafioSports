package co.edu.ufps.desafiosports.presentacion.delegado

import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.EstadoInscripcion
import co.edu.ufps.desafiosports.domain.use_case.finanzas.ObtenerPagoDeInscripcionUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.SubirComprobanteUseCase
import co.edu.ufps.desafiosports.testutil.FakeComprobantesRepository
import co.edu.ufps.desafiosports.testutil.MainDispatcherRule
import co.edu.ufps.desafiosports.testutil.pagoDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** MOV-0017 · CA-1 a CA-3: el delegado paga la inscripción y sube la foto. */
class PagoInscripcionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = FakeComprobantesRepository()

    private fun crear() = PagoInscripcionViewModel(
        torneoId = "t1",
        torneo = "Copa Prueba 2026",
        equipo = "Halcones FC",
        obtenerPagoUseCase = ObtenerPagoDeInscripcionUseCase(repositorio),
        subirComprobanteUseCase = SubirComprobanteUseCase(repositorio),
    )

    private fun subidas() = repositorio.llamadas.filter { it.startsWith("subir") }

    @Test
    fun `CA-1 carga la cuota, los datos de pago y el estado`() {
        val vm = crear()

        assertEquals(listOf("pago:t1"), repositorio.llamadas)
        assertFalse(vm.state.cargando)
        assertEquals(50_000L, vm.state.pago!!.datos.cuota)
        assertTrue(vm.state.puedeSubir)
    }

    @Test
    fun `CA-3 subir la foto la envia, vuelve a pedir el estado y avisa`() {
        val vm = crear()
        repositorio.alActuar = { repositorio.pago = Result.success(pagoDePrueba(comprobante = EstadoComprobante.PENDIENTE_REVISION)) }

        assertTrue(vm.alPreparar())
        assertTrue(vm.state.preparando)
        vm.subir(ByteArray(120))

        assertEquals(listOf("subir:et1:120"), subidas())
        assertEquals(2, repositorio.llamadas.count { it == "pago:t1" })
        assertEquals(EstadoComprobante.PENDIENTE_REVISION, vm.state.pago!!.comprobante)
        assertFalse(vm.state.ocupado)
        assertEquals(AvisoPago.FotoEnviada, vm.state.aviso)
    }

    @Test
    fun `CA-3 una foto que no se pudo leer no se envia`() {
        val vm = crear()

        vm.alPreparar()
        vm.subir(null)

        assertTrue(subidas().isEmpty())
        assertFalse(vm.state.preparando)
        assertEquals(PagoInscripcionViewModel.MENSAJE_FOTO_ILEGIBLE, (vm.state.aviso as AvisoPago.Fallo).mensaje)
    }

    @Test
    fun `CA-3 si la subida falla el estado no cambia y se ve el mensaje`() {
        repositorio.resultadoSubir = Result.failure(AppError.Negocio("STORAGE_400", "No pudimos subir la foto. Prueba otra vez en un momento."))
        val vm = crear()

        vm.alPreparar()
        vm.subir(ByteArray(10))

        assertEquals(null, vm.state.pago!!.comprobante)
        assertEquals("No pudimos subir la foto. Prueba otra vez en un momento.", (vm.state.aviso as AvisoPago.Fallo).mensaje)
        assertEquals(1, repositorio.llamadas.count { it == "pago:t1" })
    }

    @Test
    fun `CA-2 con el pago aprobado o un torneo gratis no se ofrece subir`() {
        repositorio.pago = Result.success(pagoDePrueba(estadoInscripcion = EstadoInscripcion.APROBADO, comprobante = EstadoComprobante.APROBADO))
        val aprobado = crear()
        assertFalse(aprobado.state.puedeSubir)
        assertFalse(aprobado.alPreparar())

        repositorio.pago = Result.success(pagoDePrueba(cuota = 0))
        val gratis = crear()
        assertFalse(gratis.state.puedeSubir)
        assertTrue(subidas().isEmpty())
    }

    @Test
    fun `si la carga falla se ve el error`() {
        repositorio.pago = Result.failure(AppError.SinConexion())
        val vm = crear()

        assertNotNull(vm.state.error)
        assertFalse(vm.state.cargando)
    }
}
