package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "list", MIT License, Copyright (c) 2015-present Ionic.
private var cachedFormatListBulleted: ImageVector? = null

val SimpIcons.FormatListBulleted: ImageVector
    get() =
        cachedFormatListBulleted ?: ImageVector
            .Builder(
                name = "FormatListBulleted",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M160,144L448,144"), stroke = SolidColor(Color.Black), strokeLineWidth = 48.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M160,256L448,256"), stroke = SolidColor(Color.Black), strokeLineWidth = 48.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M160,368L448,368"), stroke = SolidColor(Color.Black), strokeLineWidth = 48.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M64.0,144.0a16.0,16.0 0 1,0 32.0,0a16.0,16.0 0 1,0 -32.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M64.0,256.0a16.0,16.0 0 1,0 32.0,0a16.0,16.0 0 1,0 -32.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M64.0,368.0a16.0,16.0 0 1,0 32.0,0a16.0,16.0 0 1,0 -32.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedFormatListBulleted = it }
