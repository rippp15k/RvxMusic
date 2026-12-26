package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private var cachedSubtitles: ImageVector? = null

val SimpIcons.Subtitles: ImageVector
    get() =
        cachedSubtitles ?: ImageVector
            .Builder(
                name = "Subtitles",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                addPath(pathData = addPathNodes("M5,4.5h14a3,3 0 0 1 3,3v9a3,3 0 0 1 -3,3h-14a3,3 0 0 1 -3,-3v-9a3,3 0 0 1 3,-3zM5.5,11h5v2h-5zM12,11h6.500v2h-6.500zM5.5,14.800h8v2h-8zM15,14.800h3.500v2h-3.500z"), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd)
            }.build()
            .also { cachedSubtitles = it }
