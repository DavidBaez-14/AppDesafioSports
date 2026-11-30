package co.edu.ufps.desafiosports.presentacion.creador

import co.edu.ufps.desafiosports.domain.error.AppError
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.use_case.competicion.AprobarInscripcionUseCase
import co.edu.ufps.desafiosports.domain.use_case.competicion.ObtenerInscripcionesUseCase
import co.edu.ufps.desafiosports.domain.use_case.competicion.RechazarInscripcionUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.AprobarComprobanteUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.GuardarDatosDePagoUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.ObtenerDatosDePagoUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.ObtenerFotoDeComprobanteUseCase
import co.edu.ufps.desafiosports.domain.use_case.finanzas.RechazarComprobanteUseCase
import co.edu.ufps.desafiosports.testutil.FakeComprobantesRepository
import co.edu.ufps.desafiosports.testutil.FakeCreadorRepository
import co.edu.ufps.desafiosports.testutil.MainDispatcherRule
import co.edu.ufps.desafiosports.testutil.comprobanteDePrueba
import co.edu.ufps.desafiosports.testutil.inscripcionDePrueba
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** MOV-0017 · CA-4 a CA-7: el organizador revisa la foto del pago y pone sus datos de pago. */
class ComprobanteDelCreadorTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val creador = FakeCreadorRepository()
    private val comprobantes = FakeComprobantesRepository()
    private val conFoto = inscripcionDePrueba("et1", "Halcones FC").copy(comprobante = comprobanteDePrueba("c1"))

    private fun crearInscripciones() = InscripcionesViewModel(
        torneoId = "t1",
        torneoNombre = "Copa Prueba 2026",
        obtenerInscripcionesUseCase = ObtenerInscripcionesUseCase(creador),
        aprobarInscripcionUseCase = AprobarInscripcionUseCase(creador),
        rechazarInscripcionUseCase = RechazarInscripcionUseCase(creador),
        obtenerFotoUseCase = ObtenerFotoDeComprobanteUseCase(comprobantes),
        aprobarComprobanteUseCase = AprobarComprobanteUseCase(comprobantes),
        rechazarComprobanteUseCase = RechazarComprobanteUseCase(comprobantes),
    )

    private fun acciones() = comprobantes.llamadas.filter { !it.startsWith("foto") }

    @Test
    fun `CA-5 ver el comprobante abre la foto del backend`() {
        creador.inscripciones = Result.success(listOf(conFoto))
        comprobantes.foto = Result.success(byteArrayOf(4, 5, 6))
        val vm = crearInscripciones()

        vm.verComprobante(conFoto)

        assertEquals(listOf("foto:c1"), comprobantes.llamadas)
        val visor = vm.state.visor!!
        assertFalse(visor.cargando)
        assertArrayEquals(byteArrayOf(4, 5, 6), visor.foto!!.bytes)
    }

    @Test
    fun `CA-5 si la foto no baja se ve el error y se puede reintentar`() {
        creador.inscripciones = Result.success(listOf(conFoto))
        comprobantes.foto = Result.failure(AppError.SinConexion())
        val vm = crearInscripciones()

        vm.verComprobante(conFoto)
        assertTrue(vm.state.visor!!.error != null)

        comprobantes.foto = Result.success(byteArrayOf(1))
        vm.reintentarFoto()

        assertNull(vm.state.visor!!.error)
        assertEquals(2, comprobantes.llamadas.count { it == "foto:c1" })
    }

    @Test
    fun `CA-5 aprobar el pago aprueba el comprobante, cierra el visor y recarga`() {
        creador.inscripciones = Result.success(listOf(conFoto))
        val vm = crearInscripciones()
        vm.verComprobante(conFoto)

        vm.aprobarPago()

        assertEquals(listOf("aprobar-comprobante:c1"), acciones())
        assertNull(vm.state.visor)
        assertEquals(AvisoInscripciones.PagoAprobado("Halcones FC"), vm.state.aviso)
        assertTrue("no aprueba la inscripción por el otro camino", creador.llamadas.none { it.startsWith("aprobar") })
    }

    @Test
    fun `CA-6 rechazar la foto pide el motivo y lo envia`() {
        creador.inscripciones = Result.success(listOf(conFoto))
        val vm = crearInscripciones()
        vm.verComprobante(conFoto)

        vm.pedirRechazoFoto()
        assertTrue(vm.state.visor!!.rechazando)
        vm.confirmarRechazoFoto()
        assertEquals(RechazarComprobanteUseCase.MENSAJE_MOTIVO, vm.state.errorMotivo)
        assertTrue(acciones().isEmpty())

        vm.onMotivoChange("No se lee el valor")
        vm.confirmarRechazoFoto()

        assertEquals(listOf("rechazar-comprobante:c1:No se lee el valor"), acciones())
        assertNull(vm.state.visor)
        assertEquals(AvisoInscripciones.FotoRechazada("Halcones FC"), vm.state.aviso)
    }

    @Test
    fun `CA-4 una inscripcion sin comprobante no abre el visor`() {
        val sinFoto = inscripcionDePrueba("et2")
        creador.inscripciones = Result.success(listOf(sinFoto))
        val vm = crearInscripciones()

        vm.verComprobante(sinFoto)

        assertNull(vm.state.visor)
        assertTrue(comprobantes.llamadas.isEmpty())
        assertTrue(conFoto.comprobante!!.porRevisar)
        assertFalse(comprobanteDePrueba(estado = EstadoComprobante.RECHAZADO).porRevisar)
    }

    // ── Datos de pago (CA-7) ────────────────────────────────────────────────

    private fun crearDatos() = DatosDePagoViewModel(
        torneoId = "t1",
        torneo = "Copa Prueba 2026",
        obtenerDatosUseCase = ObtenerDatosDePagoUseCase(comprobantes),
        guardarDatosUseCase = GuardarDatosDePagoUseCase(comprobantes),
    )

    @Test
    fun `CA-7 los datos de pago se cargan y se guardan`() {
        val vm = crearDatos()
        assertEquals("50000", vm.state.cuota)
        assertEquals("Nequi", vm.state.medio)

        vm.onCuota("80.000 pesos")
        vm.onMedio("Daviplata")
        vm.guardar()

        assertEquals(DatosDePago(80_000, "Daviplata", "3001234567", "Laura Méndez"), comprobantes.guardados.single())
        assertTrue(vm.state.guardado)
        assertEquals(DatosDePagoViewModel.MENSAJE_GUARDADO, vm.state.aviso)
    }

    @Test
    fun `CA-7 si cobra sin a donde pagar no se guarda y se dice en el formulario`() {
        val vm = crearDatos()

        vm.onNumero("")
        vm.guardar()

        assertTrue(comprobantes.guardados.isEmpty())
        assertEquals(GuardarDatosDePagoUseCase.MENSAJE_INCOMPLETOS, vm.state.errorFormulario)
        assertFalse(vm.state.guardando)
    }
}
