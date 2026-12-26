package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "film-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedMovie: ImageVector? = null

val SimpIcons.Movie: ImageVector
    get() =
        cachedMovie ?: ImageVector
            .Builder(
                name = "Movie",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M76.0,96.0h360.0a28.0,28.0 0 0 1 28.0,28.0v264.0a28.0,28.0 0 0 1 -28.0,28.0h-360.0a28.0,28.0 0 0 1 -28.0,-28.0v-264.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M412.0,336.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M412.0,256.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M412.0,176.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M412.0,96.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M76.0,336.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M76.0,256.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M76.0,176.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M76.0,96.0h24.0a28.0,28.0 0 0 1 28.0,28.0v24.0a28.0,28.0 0 0 1 -28.0,28.0h-24.0a28.0,28.0 0 0 1 -28.0,-28.0v-24.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M156.0,96.0h200.0a28.0,28.0 0 0 1 28.0,28.0v104.0a28.0,28.0 0 0 1 -28.0,28.0h-200.0a28.0,28.0 0 0 1 -28.0,-28.0v-104.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M156.0,256.0h200.0a28.0,28.0 0 0 1 28.0,28.0v104.0a28.0,28.0 0 0 1 -28.0,28.0h-200.0a28.0,28.0 0 0 1 -28.0,-28.0v-104.0a28.0,28.0 0 0 1 28.0,-28.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedMovie = it }
