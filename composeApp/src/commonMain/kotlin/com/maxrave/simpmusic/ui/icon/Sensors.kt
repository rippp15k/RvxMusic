package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "radio-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedSensors: ImageVector? = null

val SimpIcons.Sensors: ImageVector
    get() =
        cachedSensors ?: ImageVector
            .Builder(
                name = "Sensors",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M224.0,256.02a32.0,32.0 0 1,0 64.0,0a32.0,32.0 0 1,0 -64.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M184.25,192.25a96,96,0,0,0,0,127.52"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M327.77,319.77a96,96,0,0,0,0-127.52"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M133.28,141.28a168,168,0,0,0,0,229.44"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M378.72,370.72a168,168,0,0,0,0-229.44"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M435,416a240.34,240.34,0,0,0,0-320"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M77,96a240.34,240.34,0,0,0,0,320"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedSensors = it }
