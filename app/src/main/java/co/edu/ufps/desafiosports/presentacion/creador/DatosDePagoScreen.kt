package co.edu.ufps.desafiosports.presentacion.creador

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.ufps.desafiosports.R
import co.edu.ufps.desafiosports.presentacion.acceso.BotonPrincipal
import co.edu.ufps.desafiosports.presentacion.comun.Cargando
import co.edu.ufps.desafiosports.presentacion.comun.EstadoError
import co.edu.ufps.desafiosports.ui.formato.Formatos
import co.edu.ufps.desafiosports.ui.theme.DesafioSportsTheme

/** La cuota y a dónde se le paga al organizador (MOV-0017). */
@Composable
fun DatosDePagoScreen(
    onVolver: () -> Unit,
    viewModel: DatosDePagoViewModel = viewModel(factory = DatosDePagoViewModel.Factory),
) {
    DatosDePagoContenido(
        state = viewModel.state,
        onVolver = onVolver,
        onReintentar = viewModel::cargar,
        onCuota = viewModel::onCuota,
        onMedio = viewModel::onMedio,
        onNumero = viewModel::onNumero,
        onTitular = viewModel::onTitular,
        onGuardar = viewModel::guardar,
        onAvisoMostrado = viewModel::onAvisoMostrado,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun DatosDePagoContenido(
    state: DatosDePagoState,
    onVolver: () -> Unit,
    onReintentar: () -> Unit,
    onCuota: (String) -> Unit,
    onMedio: (String) -> Unit,
    onNumero: (String) -> Unit,
    onTitular: (String) -> Unit,
    onGuardar: () -> Unit,
    onAvisoMostrado: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(state.aviso) {
        val aviso = state.aviso ?: return@LaunchedEffect
        avisos.showSnackbar(aviso)
        onAvisoMostrado()
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { TituloConTorneo(stringResource(R.string.pago_datos_titulo), state.torneo) },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.testTag("datos_pago_atras")) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.accion_atras))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (!state.cargando && state.error == null) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars).imePadding()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BotonPrincipal(
                            texto = stringResource(R.string.pago_datos_guardar),
                            textoEnProceso = stringResource(R.string.pago_datos_guardando),
                            enProceso = state.guardando,
                            onClick = onGuardar,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("datos_pago_guardar"),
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
            state.cargando -> Cargando(Modifier.padding(relleno))
            state.error != null -> EstadoError(state.error, onReintentar, Modifier.padding(relleno), testTagBoton = "datos_pago_reintentar")
            else -> Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .padding(relleno)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Text(stringResource(R.string.pago_datos_explicacion), style = MaterialTheme.typography.bodyMedium)
                Campo(
                    valor = state.cuota,
                    onCambio = onCuota,
                    etiqueta = stringResource(R.string.pago_datos_cuota),
                    ayuda = state.cuota.toLongOrNull()?.takeIf { it > 0 }?.let { Formatos.pesos(it) }
                        ?: stringResource(R.string.pago_datos_cuota_ayuda),
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    tag = "datos_pago_cuota",
                )
                Campo(
                    valor = state.medio,
                    onCambio = onMedio,
                    etiqueta = stringResource(R.string.pago_datos_medio),
                    ayuda = stringResource(R.string.pago_datos_medio_ayuda),
                    teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    tag = "datos_pago_medio",
                )
                Campo(
                    valor = state.numero,
                    onCambio = onNumero,
                    etiqueta = stringResource(R.string.pago_datos_numero),
                    ayuda = null,
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                    tag = "datos_pago_numero",
                )
                Campo(
                    valor = state.titular,
                    onCambio = onTitular,
                    etiqueta = stringResource(R.string.pago_datos_titular),
                    ayuda = stringResource(R.string.pago_datos_titular_ayuda),
                    teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    tag = "datos_pago_titular",
                )
                state.errorFormulario?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("datos_pago_error"),
                    )
                }
            }
        }
    }
}

@Composable
private fun Campo(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    ayuda: String?,
    teclado: KeyboardOptions,
    tag: String,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        supportingText = ayuda?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = teclado,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    )
}

@Preview(name = "Datos de pago · oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, widthDp = 390, heightDp = 844)
@Preview(name = "Datos de pago · claro", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DatosDePagoPreview() {
    DesafioSportsTheme {
        DatosDePagoContenido(
            DatosDePagoState(torneo = "Copa Prueba 2026", cargando = false, cuota = "80000", medio = "Nequi", numero = "300 123 4567"),
            {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}
