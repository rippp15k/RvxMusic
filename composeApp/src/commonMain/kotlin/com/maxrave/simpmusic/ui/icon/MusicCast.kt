package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "tv-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedMusicCast: ImageVector? = null

val SimpIcons.MusicCast: ImageVector
    get() =
        cachedMusicCast ?: ImageVector
            .Builder(
                name = "MusicCast",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M64.14,96.0h383.72a32.14,32.14 0 0 1 32.14,32.14v207.72a32.14,32.14 0 0 1 -32.14,32.14h-383.72a32.14,32.14 0 0 1 -32.14,-32.14v-207.72a32.14,32.14 0 0 1 32.14,-32.14z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M128,416L384,416"), fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter)
            }.build()
            .also { cachedMusicCast = it }
