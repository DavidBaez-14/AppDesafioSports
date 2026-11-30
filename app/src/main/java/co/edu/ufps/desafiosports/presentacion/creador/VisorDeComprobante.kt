package co.edu.ufps.desafiosports.presentacion.creador

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import co.edu.ufps.desafiosports.R
import co.edu.ufps.desafiosports.presentacion.comun.BotonContorno
import co.edu.ufps.desafiosports.presentacion.comun.BotonPrimario
import co.edu.ufps.desafiosports.presentacion.delegado.decodificarFoto
import co.edu.ufps.desafiosports.ui.formato.Formatos
import java.time.LocalDate

/**
 * La foto del pago a pantalla completa (MOV-0017). El organizador la mira, revisa por su cuenta que
 * el dinero llegó y decide: aprobar el pago (aprueba la inscripción) o rechazar la foto con un
 * motivo, para que el delegado suba otra.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun VisorDeComprobante(
    visor: VisorComprobante,
    hoy: LocalDate,
    motivo: String,
    errorMotivo: String?,
    onCerrar: () -> Unit,
    onReintentar: () -> Unit,
    onAprobar: () -> Unit,
    onPedirRechazo: () -> Unit,
    onMotivo: (String) -> Unit,
    onCancelarRechazo: () -> Unit,
    onConfirmarRechazo: () -> Unit,
) {
    val inscripcion = visor.inscripcion
    val porRevisar = inscripcion.comprobante?.porRevisar == true
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true }
                .testTag("visor_comprobante"),
        ) {
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 16.dp, top = 4.dp)) {
                    IconButton(onClick = onCerrar, modifier = Modifier.testTag("visor_cerrar")) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.accion_cerrar))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.comprobante_titulo), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        val subido = inscripcion.comprobante?.fechaSubida?.let { Formatos.fecha(it.toLocalDate(), hoy) }
                        Text(
                            text = listOfNotNull(inscripcion.equipo, subido).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    val foto = visor.foto
                    when {
                        visor.cargando -> CircularProgressIndicator(Modifier.testTag("visor_cargando"))
                        visor.error != null -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(visor.error, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                            BotonContorno(stringResource(R.string.accion_reintentar), onReintentar, Modifier.testTag("visor_reintentar"))
                        }
                        foto != null -> {
                            val imagen = remember(foto) { decodificarFoto(foto.bytes)?.asImageBitmap() }
                            if (imagen != null) {
                                Image(
                                    bitmap = imagen,
                                    contentDescription = stringResource(R.string.comprobante_foto_de, inscripcion.equipo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("visor_foto"),
                                )
                            } else {
                                Text(stringResource(R.string.comprobante_no_imagen), textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                if (porRevisar) {
                    Text(
                        text = stringResource(R.string.comprobante_revisa_antes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        BotonContorno(
                            stringResource(R.string.comprobante_rechazar),
                            onPedirRechazo,
                            Modifier
                                .weight(1f)
                                .testTag("visor_rechazar"),
                        )
                        BotonPrimario(
                            stringResource(R.string.comprobante_aprobar),
                            onAprobar,
                            Modifier
                                .weight(1f)
                                .testTag("visor_aprobar"),
                        )
                    }
                }
            }
        }
    }

    if (visor.rechazando) {
        AlertDialog(
            onDismissRequest = onCancelarRechazo,
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            title = { Text(stringResource(R.string.comprobante_rechazar_titulo)) },
            text = {
                OutlinedTextField(
                    value = motivo,
                    onValueChange = onMotivo,
                    label = { Text(stringResource(R.string.inscripciones_motivo_etiqueta)) },
                    isError = errorMotivo != null,
                    supportingText = { Text(errorMotivo ?: stringResource(R.string.comprobante_motivo_ayuda)) },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rechazo_foto_motivo"),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmarRechazo, modifier = Modifier.testTag("rechazo_foto_confirmar")) {
                    Text(stringResource(R.string.comprobante_rechazar), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelarRechazo, modifier = Modifier.testTag("rechazo_foto_cancelar")) {
                    Text(stringResource(R.string.accion_cancelar), color = MaterialTheme.colorScheme.onSurface)
                }
            },
        )
    }
}
