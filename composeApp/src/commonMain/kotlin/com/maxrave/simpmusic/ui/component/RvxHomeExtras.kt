package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.maxrave.domain.repository.SongRepository
import com.maxrave.simpmusic.RvxStreak
import org.koin.compose.koinInject

/** Below the shortcuts on Home: the listening streak and the songs played most. */
@Composable
fun RvxHomeExtras(onPlay: (String) -> Unit) {
    val indonesian = Locale.current.language.let { it == "id" || it == "in" }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(top = 20.dp)) {
        RvxStreakCard(indonesian)
        RvxMostPlayed(indonesian, onPlay)
    }
}

@Composable
private fun RvxStreakCard(indonesian: Boolean) {
    val days by RvxStreak.days.collectAsStateWithLifecycle()
    val (today, hour) = RvxStreak.now()
    val streak = RvxStreak.streak(days, today)
    val litToday = RvxStreak.listened(days, today)
    val shownStreak by animateIntAsState(streak, tween(700), label = "streak")
    val minutes = (days[today] ?: 0) / 60
    val greeting =
        when (hour) {
            in 4..10 -> if (indonesian) "Selamat pagi" else "Good morning"
            in 11..14 -> if (indonesian) "Selamat siang" else "Good afternoon"
            in 15..17 -> if (indonesian) "Selamat sore" else "Good afternoon"
            else -> if (indonesian) "Selamat malam" else "Good evening"
        }
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier =
            Modifier
                .rvxAppear(1)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RvxFlame(litToday)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(greeting, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Text(
                    if (indonesian) "$shownStreak hari beruntun" else "$shownStreak day streak",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    when {
                        !litToday && indonesian -> "Putar satu lagu buat jaga apinya"
                        !litToday -> "Play a song to keep it going"
                        indonesian -> "$minutes menit hari ini"
                        else -> "$minutes minutes today"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            val names = if (indonesian) listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min") else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            // Day 0 (1 January 1970) was a Thursday.
            ((today - 6)..today).forEach { day ->
                val lit = RvxStreak.listened(days, day)
                val fill by animateColorAsState(
                    if (lit) Color(0xFFFF7A1A) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                    tween(500),
                    label = "dayFill",
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp).clip(CircleShape).background(fill)) {
                        if (lit) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        names[((day + 3).mod(7L)).toInt()],
                        color = if (day == today) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** Breathes once today is counted; still and faded, with no animation running, until then. */
@Composable
private fun RvxFlame(lit: Boolean) {
    val scale =
        if (lit) {
            rememberInfiniteTransition(label = "flame").animateFloat(
                initialValue = 1f,
                targetValue = 1.12f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "flamePulse",
            )
        } else {
            null
        }
    Text(
        "🔥",
        fontSize = 34.sp,
        modifier =
            Modifier.graphicsLayer {
                scaleX = scale?.value ?: 1f
                scaleY = scale?.value ?: 1f
                alpha = if (lit) 1f else 0.4f
            },
    )
}

@Composable
private fun RvxMostPlayed(
    indonesian: Boolean,
    onPlay: (String) -> Unit,
) {
    val repository = koinInject<SongRepository>()
    val songs by remember { repository.getMostPlayedSongs() }.collectAsStateWithLifecycle(emptyList())
    if (songs.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            if (indonesian) "Sering kamu putar" else "On repeat",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(songs.take(10), key = { _, song -> song.videoId }) { index, song ->
                Column(
                    Modifier
                        .rvxAppear(index)
                        .width(116.dp)
                        .rvxPress()
                        .clickable { onPlay(song.videoId) },
                ) {
                    AsyncImage(
                        model = song.thumbnails,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        song.title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artistName?.joinToString(", ").orEmpty(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
