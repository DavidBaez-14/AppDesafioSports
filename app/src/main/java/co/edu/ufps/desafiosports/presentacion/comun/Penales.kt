package co.edu.ufps.desafiosports.presentacion.comun

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import co.edu.ufps.desafiosports.R

/**
 * "(4)": los penales de un equipo en una fila de fixture (MOV-0016). Va en secundaria, antes de
 * la cifra de goles, para que las cifras queden en columna.
 */
@Composable
internal fun CifraDePenales(penales: Int, modifier: Modifier = Modifier) {
    val lectura = stringResource(R.string.partido_penales_equipo, penales)
    Text(
        text = "($penales)",
        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = 8.dp)
            .semantics { contentDescription = lectura },
    )
}
