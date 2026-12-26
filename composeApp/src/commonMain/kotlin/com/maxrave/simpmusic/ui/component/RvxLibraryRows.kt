package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.maxrave.simpmusic.ui.icon.Bolt
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.Replay
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Star
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType

/** Built-in collections shown as ordinary playlists, each with its own cover. */
@Composable
fun RvxLibraryRows(navController: NavController) {
    val indonesian = androidx.compose.ui.text.intl.Locale.current.language.let { it == "id" || it == "in" }
    val rows =
        listOf(
            Entry(if (indonesian) "Lagu yang disukai" else "Liked songs", SimpIcons.Favorite, Color(0xFF7B2FF7), Color(0xFFFA2D48), LibraryDynamicPlaylistType.Favorite),
            Entry(if (indonesian) "Di cache" else "Cached", SimpIcons.Bolt, Color(0xFF0F766E), Color(0xFF14B8A6), LibraryDynamicPlaylistType.Cached),
            Entry(if (indonesian) "Diunduh" else "Downloaded", SimpIcons.Download, Color(0xFF14532D), Color(0xFF22C55E), LibraryDynamicPlaylistType.Downloaded),
            Entry(if (indonesian) "Paling sering diputar" else "Most played", SimpIcons.Replay, Color(0xFF9A3412), Color(0xFFF59E0B), LibraryDynamicPlaylistType.MostPlayed),
            Entry(if (indonesian) "Artis diikuti" else "Followed artists", SimpIcons.Star, Color(0xFF1E3A8A), Color(0xFF3B82F6), LibraryDynamicPlaylistType.Followed),
        )
    Column {
        rows.forEach { entry ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .rvxPress(0.97f)
                        .clickable {
                            navController.navigate(LibraryDynamicPlaylistDestination(type = entry.type.toStringParams()))
                        }.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(entry.from, entry.to))),
                ) {
                    Icon(entry.symbol, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Text(
                    entry.title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 14.dp),
                )
            }
        }
    }
}

private data class Entry(
    val title: String,
    val symbol: ImageVector,
    val from: Color,
    val to: Color,
    val type: LibraryDynamicPlaylistType,
)
