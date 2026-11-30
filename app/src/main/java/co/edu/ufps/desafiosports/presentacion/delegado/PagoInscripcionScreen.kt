package co.edu.ufps.desafiosports.presentacion.delegado

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.ufps.desafiosports.R
import co.edu.ufps.desafiosports.domain.model.DatosDePago
import co.edu.ufps.desafiosports.domain.model.EstadoComprobante
import co.edu.ufps.desafiosports.domain.model.EstadoInscripcion
import co.edu.ufps.desafiosports.domain.model.PagoDeInscripcion
import co.edu.ufps.desafiosports.presentacion.acceso.BotonPrincipal
import co.edu.ufps.desafiosports.presentacion.comun.Cargando
import co.edu.ufps.desafiosports.presentacion.comun.ChipEstado
import co.edu.ufps.desafiosports.presentacion.comun.EstadoError
import co.edu.ufps.desafiosports.presentacion.comun.Tono
import co.edu.ufps.desafiosports.presentacion.comun.colorDePanel
import co.edu.ufps.desafiosports.presentacion.creador.TituloConTorneo
import co.edu.ufps.desafiosports.ui.formato.Formatos
import co.edu.ufps.desafiosports.ui.theme.DesafioSportsTheme
import kotlinx.coroutines.launch

/** El delegado paga la inscripción y sube la foto del comprobante (MOV-0017). */
@Composable
fun PagoInscripcionScreen(
    onVolver: () -> Unit,
    viewModel: PagoInscripcionViewModel = viewModel(factory = PagoInscripcionViewModel.Factory),
) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    // El selector de fotos del sistema: no pide permisos y solo deja elegir imágenes.
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && viewModel.alPreparar()) {
            alcance.launch { viewModel.subir(leerFotoComoJpeg(contexto, uri)) }
        }
    }
    PagoInscripcionContenido(
        state = viewModel.state,
        onVolver = onVolver,
        onReintentar = viewModel::cargar,
        onRefrescar = viewModel::refrescar,
        onElegirFoto = { selector.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onAvisoMostrado = viewModel::onAvisoMostrado,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PagoInscripcionContenido(
    state: PagoInscripcionState,
    onVolver: () -> Unit,
    onReintentar: () -> Unit,
    onRefrescar: () -> Unit,
    onElegirFoto: () -> Unit,
    onAvisoMostrado: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val avisos = remember { SnackbarHostState() }
    val textoAviso = when (val aviso = state.aviso) {
        AvisoPago.FotoEnviada -> stringResource(R.string.pago_aviso_enviada)
        AvisoPago.SinActualizar -> stringResource(R.string.pago_aviso_sin_actualizar)
        is AvisoPago.Fallo -> aviso.mensaje
        null -> null
    }
    LaunchedEffect(state.aviso) {
        if (state.aviso == null) return@LaunchedEffect
        avisos.showSnackbar(textoAviso.orEmpty())
        onAvisoMostrado()
    }

    val pago = state.pago
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { TituloConTorneo(stringResource(R.string.pago_titulo), state.torneo) },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.testTag("pago_atras")) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.accion_atras))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (pago != null && state.puedeSubir) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BotonPrincipal(
                            texto = stringResource(
                                when (pago.comprobante) {
                                    null -> R.string.pago_subir
                                    EstadoComprobante.RECHAZADO -> R.string.pago_subir_otra
                                    else -> R.string.pago_cambiar
                                },
                            ),
                            textoEnProceso = stringResource(if (state.preparando) R.string.pago_preparando else R.string.pago_subiendo),
                            enProceso = state.ocupado,
                            onClick = onElegirFoto,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("pago_subir"),
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(avisos) },
        modifier = modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
    ) { relleno ->
        when {
            state.cargando && pago == null -> Cargando(Modifier.padding(relleno))
            state.error != null && pago == null ->
                EstadoError(state.error, onReintentar, Modifier.padding(relleno), testTagBoton = "pago_reintentar")
            pago != null -> PullToRefreshBox(
                isRefreshing = state.refrescando,
                onRefresh = onRefrescar,
                modifier = Modifier
                    .padding(relleno)
                    .fillMaxSize(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .testTag("pago_contenido"),
                ) {
                    Cuota(pago.datos, state.equipo)
                    if (pago.datos.cobra) {
                        ComoPagar(pago.datos)
                        TuComprobante(pago)
                    }
                }
            }
        }
    }
}

@Composable
private fun Panel(contenido: @Composable () -> Unit) {
    Surface(color = colorDePanel(), shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) { contenido() }
    }
}

@Composable
private fun TituloDePanel(texto: String) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Cuota(datos: DatosDePago, equipo: String) {
    Panel {
        TituloDePanel(stringResource(R.string.pago_cuota))
        if (datos.cobra) {
            Text(
                text = Formatos.pesos(datos.cuota),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.testTag("pago_cuota"),
            )
        } else {
            Text(stringResource(R.string.pago_sin_cuota), style = MaterialTheme.typography.bodyLarge)
        }
        if (equipo.isNotBlank()) {
            Text(
                stringResource(R.string.pago_equipo, equipo),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ComoPagar(datos: DatosDePago) {
    Panel {
        TituloDePanel(stringResource(R.string.pago_como_pagar))
        if (datos.completos) {
            DatoDePago(stringResource(R.string.pago_medio), datos.medio)
            // Se puede seleccionar y copiar con un toque largo, para pegarlo en la app del banco.
            DatoDePago(stringResource(R.string.pago_numero), datos.numero, seleccionable = true)
            if (datos.titular.isNotBlank()) DatoDePago(stringResource(R.string.pago_titular), datos.titular)
        } else {
            Text(
                stringResource(R.string.pago_sin_datos),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("pago_sin_datos"),
            )
        }
    }
}

@Composable
private fun DatoDePago(etiqueta: String, valor: String, seleccionable: Boolean = false) {
    Row {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp),
        )
        val texto: @Composable () -> Unit = {
            Text(valor, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
        }
        if (seleccionable) SelectionContainer(Modifier.testTag("pago_numero")) { texto() } else texto()
    }
}

@Composable
private fun TuComprobante(pago: PagoDeInscripcion) {
    Panel {
        TituloDePanel(stringResource(R.string.pago_tu_comprobante))
        val (chip, tono, detalle) = when {
            pago.aprobado -> Triple(R.string.pago_estado_aprobado, Tono.EXITO, stringResource(R.string.pago_detalle_aprobado))
            pago.estadoInscripcion != null && pago.estadoInscripcion != EstadoInscripcion.PENDIENTE_PAGO ->
                Triple(R.string.pago_estado_cerrada, Tono.NEUTRO, stringResource(R.string.pago_detalle_cerrada))
            pago.comprobante == EstadoComprobante.PENDIENTE_REVISION ->
                Triple(R.string.tramite_en_revision, Tono.INFO, stringResource(R.string.pago_detalle_en_revision))
            pago.comprobante == EstadoComprobante.RECHAZADO -> Triple(
                R.string.pago_estado_rechazado,
                Tono.ERROR,
                pago.motivoRechazo?.let { stringResource(R.string.pago_detalle_rechazado, it) }
                    ?: stringResource(R.string.pago_detalle_rechazado_sin_motivo),
            )
            else -> Triple(R.string.pago_estado_falta, Tono.ADVERTENCIA, stringResource(R.string.pago_detalle_falta))
        }
        ChipEstado(stringResource(chip), tono = tono, modifier = Modifier.testTag("pago_estado"))
        Text(detalle, style = MaterialTheme.typography.bodyMedium)
    }
}

// ── Vistas previas ──────────────────────────────────────────────────────────

private val pagoDeEjemplo = PagoDeInscripcion(
    equipoTorneoId = "et1",
    datos = DatosDePago(cuota = 80_000, medio = "Nequi", numero = "300 123 4567", titular = "Laura Méndez"),
    estadoInscripcion = EstadoInscripcion.PENDIENTE_PAGO,
    comprobante = EstadoComprobante.RECHAZADO,
    motivoRechazo = "La foto salió borrosa: no se lee el valor.",
)

@Preview(name = "Pago · oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, widthDp = 390, heightDp = 844)
@Preview(name = "Pago · claro", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PagoInscripcionPreview() {
    DesafioSportsTheme {
        PagoInscripcionContenido(
            PagoInscripcionState(torneo = "Copa Prueba 2026", equipo = "Halcones FC", cargando = false, pago = pagoDeEjemplo),
            {}, {}, {}, {}, {},
        )
    }
}
