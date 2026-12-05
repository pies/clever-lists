package pl.ninozaur.lists.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.ninozaur.lists.R

/**
 * Google Play's "prominent disclosure" for background location: says what the location is used for
 * and that it's used while the app is closed. Shown right before the system's permission screens,
 * and only "Allow" goes on to them.
 */
@Composable
fun BackgroundLocationDisclosure(allow: () -> Unit, dismiss: () -> Unit, icon: (@Composable () -> Unit)? = null) {
  AlertDialog(dismiss,
    icon = icon,
    title = { Text(stringResource(R.string.background_title)) },
    text = { Text(stringResource(R.string.background_disclosure)) },
    confirmButton = { TextButton(allow) { Text(stringResource(R.string.allow)) } },
    dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.not_now)) } },
  )
}
