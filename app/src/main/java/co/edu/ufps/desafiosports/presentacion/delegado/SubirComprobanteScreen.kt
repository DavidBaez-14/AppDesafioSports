package co.edu.ufps.desafiosports.presentacion.delegado

import android.content.res.Configuration
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.ufps.desafiosports.R
import co.edu.ufps.desafiosports.presentacion.comun.BotonContorno
import co.edu.ufps.desafiosports.presentacion.comun.BotonPrimario
import co.edu.ufps.desafiosports.presentacion.comun.EstadoVacio
import co.edu.ufps.desafiosports.presentacion.comun.colorDePanel
import co.edu.ufps.desafiosports.presentacion.creador.TituloConTorneo
import co.edu.ufps.desafiosports.ui.formato.Formatos
import co.edu.ufps.desafiosports.ui.theme.DesafioSportsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Subir comprobante de pago de inscripción (MOV-0016). */
@Composable
fun SubirComprobanteScreen(
    onVolver: () -> Unit,
    viewModel: SubirComprobanteViewModel = viewModel(factory = SubirComprobanteViewModel.Factory),
) {
    SubirComprobanteContenido(
        state = viewModel.state,
        onVolver = onVolver,
        onArchivoElegido = viewModel::onArchivoElegido,
        onArchivoQuitado = viewModel::onArchivoQuitado,
        onSubir = viewModel::subirArchivo,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SubirComprobanteContenido(
    state: SubirComprobanteState,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    onArchivoElegido: (uri: String, nombre: String) -> Unit = { _, _ -> },
    onArchivoQuitado: () -> Unit = {},
    onSubir: (bytes: ByteArray, mimeType: String) -> Unit = { _, _ -> },
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { TituloConTorneo(stringResource(R.string.comprobante_titulo), state.torneo) },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.testTag("comprobante_atras")) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.accion_atras))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        modifier = modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
    ) { relleno ->
        if (state.hecho) {
            Exito(onVolver, Modifier.padding(relleno))
        } else {
            Formulario(state, onVolver, onArchivoElegido, onArchivoQuitado, onSubir, Modifier.padding(relleno))
        }
    }
}

@Composable
private fun Formulario(
    state: SubirComprobanteState,
    onVolver: () -> Unit,
    onArchivoElegido: (uri: String, nombre: String) -> Unit,
    onArchivoQuitado: () -> Unit,
    onSubir: (bytes: ByteArray, mimeType: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sinNombre = stringResource(R.string.comprobante_archivo_sin_nombre)

    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val nombre = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?: uri.lastPathSegment
            ?: sinNombre
        onArchivoElegido(uri.toString(), nombre)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.comprobante_explicacion, Formatos.pesos(state.cuota)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        if (state.archivoUri != null) {
            ArchivoElegido(
                nombre = state.nombreArchivo ?: stringResource(R.string.comprobante_archivo_sin_nombre),
                habilitado = !state.subiendo,
                onCambiar = { lanzador.launch("image/*") },
                onQuitar = onArchivoQuitado,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        } else {
            BotonContorno(
                texto = stringResource(R.string.comprobante_elegir),
                onClick = { lanzador.launch("image/*") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("comprobante_elegir"),
            )
        }

        state.error?.let { mensaje ->
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("comprobante_error"),
            )
        }

        BotonPrimario(
            texto = stringResource(R.string.comprobante_confirmar),
            onClick = {
                val uriString = state.archivoUri ?: return@BotonPrimario
                val uri = Uri.parse(uriString)
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                scope.launch {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }
                    if (bytes != null) onSubir(bytes, mimeType)
                }
            },
            habilitado = state.sePuedeSubir,
            enProceso = state.subiendo,
            textoEnProceso = stringResource(R.string.comprobante_subiendo),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("comprobante_confirmar"),
        )
    }
}

@Composable
private fun ArchivoElegido(
    nombre: String,
    habilitado: Boolean,
    onCambiar: () -> Unit,
    onQuitar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = colorDePanel(),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.testTag("comprobante_archivo"),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_image),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = nombre,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 2,
            )
            TextButton(
                onClick = onCambiar,
                enabled = habilitado,
                modifier = Modifier.testTag("comprobante_cambiar"),
            ) {
                Text(stringResource(R.string.comprobante_elegir_otra))
            }
            IconButton(
                onClick = onQuitar,
                enabled = habilitado,
                modifier = Modifier.testTag("comprobante_quitar"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.comprobante_quitar),
                )
            }
        }
    }
}

@Composable
private fun Exito(onListo: () -> Unit, modifier: Modifier = Modifier) {
    EstadoVacio(
        icono = R.drawable.ic_check_circle,
        titulo = stringResource(R.string.comprobante_hecho_titulo),
        detalle = stringResource(R.string.comprobante_hecho_detalle),
        accion = {
            BotonContorno(
                stringResource(R.string.accion_listo),
                onListo,
                Modifier.testTag("comprobante_listo"),
            )
        },
        modifier = modifier
            .padding(top = 32.dp)
            .testTag("comprobante_hecho"),
    )
}

// ── Vistas previas ──────────────────────────────────────────────────────────

@Preview(name = "Comprobante · claro", showBackground = true, widthDp = 390, heightDp = 844)
@Preview(name = "Comprobante · oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ComprobantePreview() {
    DesafioSportsTheme {
        SubirComprobanteContenido(
            state = SubirComprobanteState(equipo = "Halcones FC", torneo = "Copa Prueba 2026", cuota = 50_000),
            onVolver = {},
        )
    }
}

@Preview(name = "Comprobante · archivo elegido", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ComprobanteConArchivoPreview() {
    DesafioSportsTheme {
        SubirComprobanteContenido(
            state = SubirComprobanteState(
                equipo = "Halcones FC",
                torneo = "Copa Prueba 2026",
                cuota = 50_000,
                archivoUri = "content://media/external/images/media/123",
                nombreArchivo = "comprobante_pago.jpg",
            ),
            onVolver = {},
        )
    }
}

@Preview(name = "Comprobante · éxito", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ComprobanteExitoPreview() {
    DesafioSportsTheme {
        SubirComprobanteContenido(
            state = SubirComprobanteState(
                equipo = "Halcones FC",
                torneo = "Copa Prueba 2026",
                cuota = 50_000,
                hecho = true,
            ),
            onVolver = {},
        )
    }
}
