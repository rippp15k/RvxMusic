package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxrave.simpmusic.RvxAccount

/** Opens the import screen; spins and says so while an import is running. */
@Composable
fun RvxImportButton(modifier: Modifier = Modifier) {
    val importing by RvxAccount.importing.collectAsStateWithLifecycle()
    val indonesian = Locale.current.language.let { it == "id" || it == "in" }
    FilledTonalButton(
        onClick = { RvxAccount.importPlaylist() },
        modifier = modifier.rvxPress(0.92f).animateContentSize(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (importing) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(if (indonesian) "Sedang mengimpor" else "Importing")
            } else {
                Text(if (indonesian) "Impor" else "Import")
            }
        }
    }
}
