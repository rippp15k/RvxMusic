package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private var cachedSubtitlesOff: ImageVector? = null

val SimpIcons.SubtitlesOff: ImageVector
    get() =
        cachedSubtitlesOff ?: ImageVector
            .Builder(
                name = "SubtitlesOff",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                addPath(pathData = addPathNodes("M5,4.5h14a3,3 0 0 1 3,3v9a3,3 0 0 1 -3,3h-14a3,3 0 0 1 -3,-3v-9a3,3 0 0 1 3,-3z"), stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M6,12h4M13,12h5M6,15.800h7M16,15.800h2"), stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M3,2.500L21,21.500"), stroke = SolidColor(Color.Black), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedSubtitlesOff = it }
