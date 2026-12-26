package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.maxrave.common.LOCAL_PLAYLIST_ID
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.simpmusic.RvxRecent
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.MusicNote
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import org.koin.compose.koinInject

private class Tile(
    val name: String,
    val art: String?,
    val liked: Boolean = false,
    val open: () -> Unit,
)

/** The two-column shortcuts at the top of Home: liked songs, then what was played last. */
@Composable
fun RvxHomeGrid(navController: NavController) {
    val recent by RvxRecent.items.collectAsStateWithLifecycle()
    val repository = koinInject<LocalPlaylistRepository>()
    var local by remember { mutableStateOf<List<LocalPlaylistEntity>?>(null) }
    LaunchedEffect(recent) {
        repository.getAllLocalPlaylists().collect { local = it }
    }
    val indonesian = Locale.current.language.let { it == "id" || it == "in" }

    val byQueueId = local.orEmpty().associateBy { LOCAL_PLAYLIST_ID + it.id }
    val played =
        recent.mapNotNull { item ->
            if (item.id.startsWith(LOCAL_PLAYLIST_ID)) {
                // Current title and cover; a deleted playlist drops out.
                byQueueId[item.id]?.let { item.id to Tile(it.title, it.thumbnail ?: item.art) { navController.navigate(LocalPlaylistDestination(it.id)) } }
            } else {
                item.id to
                    Tile(item.name, item.art) {
                        if (item.id.startsWith("MPRE")) {
                            navController.navigate(AlbumDestination(item.id))
                        } else {
                            navController.navigate(PlaylistDestination(item.id))
                        }
                    }
            }
        }
    // Until enough has been played, the newest own playlists fill the free places.
    val shown = played.map { it.first }.toSet()
    val fill =
        local
            .orEmpty()
            .filter { LOCAL_PLAYLIST_ID + it.id !in shown }
            .sortedByDescending { it.inLibrary }
            .map { Tile(it.title, it.thumbnail) { navController.navigate(LocalPlaylistDestination(it.id)) } }
    val liked =
        Tile(if (indonesian) "Lagu yang disukai" else "Liked songs", null, liked = true) {
            navController.navigate(LibraryDynamicPlaylistDestination(type = LibraryDynamicPlaylistType.Favorite.toStringParams()))
        }
    val tiles = (listOf(liked) + played.map { it.second } + fill).take(8)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().rvxAppear(row)) {
                pair.forEach { RvxTile(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RvxTile(
    tile: Tile,
    modifier: Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .rvxPress()
                .height(56.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = tile.open),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(56.dp)
                    .background(
                        Brush.linearGradient(
                            if (tile.liked) {
                                listOf(Color(0xFF7B2FF7), Color(0xFFFA2D48))
                            } else {
                                listOf(Color(0xFF3A3A40), Color(0xFF26262B))
                            },
                        ),
                    ),
        ) {
            Icon(
                if (tile.liked) SimpIcons.Favorite else SimpIcons.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
            if (tile.art != null) {
                AsyncImage(
                    model = tile.art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp),
                )
            }
        }
        Text(
            tile.name,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
