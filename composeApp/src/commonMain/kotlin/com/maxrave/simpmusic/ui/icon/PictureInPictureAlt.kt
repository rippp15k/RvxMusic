package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "albums-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedPictureInPictureAlt: ImageVector? = null

val SimpIcons.PictureInPictureAlt: ImageVector
    get() =
        cachedPictureInPictureAlt ?: ImageVector
            .Builder(
                name = "PictureInPictureAlt",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M92.87,176.0h326.26a28.87,28.87 0 0 1 28.87,28.87v198.26a28.87,28.87 0 0 1 -28.87,28.87h-326.26a28.87,28.87 0 0 1 -28.87,-28.87v-198.26a28.87,28.87 0 0 1 28.87,-28.87z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M144,80L368,80"), fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M112,128L400,128"), fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter)
            }.build()
            .also { cachedPictureInPictureAlt = it }
