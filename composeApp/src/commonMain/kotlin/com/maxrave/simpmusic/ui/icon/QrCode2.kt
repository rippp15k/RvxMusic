package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "qr-code-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedQrCode2: ImageVector? = null

val SimpIcons.QrCode2: ImageVector
    get() =
        cachedQrCode2 ?: ImageVector
            .Builder(
                name = "QrCode2",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M344.0,336.0h64.0a8.0,8.0 0 0 1 8.0,8.0v64.0a8.0,8.0 0 0 1 -8.0,8.0h-64.0a8.0,8.0 0 0 1 -8.0,-8.0v-64.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M280.0,272.0h48.0a8.0,8.0 0 0 1 8.0,8.0v48.0a8.0,8.0 0 0 1 -8.0,8.0h-48.0a8.0,8.0 0 0 1 -8.0,-8.0v-48.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M424.0,416.0h48.0a8.0,8.0 0 0 1 8.0,8.0v48.0a8.0,8.0 0 0 1 -8.0,8.0h-48.0a8.0,8.0 0 0 1 -8.0,-8.0v-48.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M440.0,272.0h32.0a8.0,8.0 0 0 1 8.0,8.0v32.0a8.0,8.0 0 0 1 -8.0,8.0h-32.0a8.0,8.0 0 0 1 -8.0,-8.0v-32.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M280.0,432.0h32.0a8.0,8.0 0 0 1 8.0,8.0v32.0a8.0,8.0 0 0 1 -8.0,8.0h-32.0a8.0,8.0 0 0 1 -8.0,-8.0v-32.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M344.0,96.0h64.0a8.0,8.0 0 0 1 8.0,8.0v64.0a8.0,8.0 0 0 1 -8.0,8.0h-64.0a8.0,8.0 0 0 1 -8.0,-8.0v-64.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M304.0,48.0h144.0a16.0,16.0 0 0 1 16.0,16.0v144.0a16.0,16.0 0 0 1 -16.0,16.0h-144.0a16.0,16.0 0 0 1 -16.0,-16.0v-144.0a16.0,16.0 0 0 1 16.0,-16.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M104.0,96.0h64.0a8.0,8.0 0 0 1 8.0,8.0v64.0a8.0,8.0 0 0 1 -8.0,8.0h-64.0a8.0,8.0 0 0 1 -8.0,-8.0v-64.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M64.0,48.0h144.0a16.0,16.0 0 0 1 16.0,16.0v144.0a16.0,16.0 0 0 1 -16.0,16.0h-144.0a16.0,16.0 0 0 1 -16.0,-16.0v-144.0a16.0,16.0 0 0 1 16.0,-16.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M104.0,336.0h64.0a8.0,8.0 0 0 1 8.0,8.0v64.0a8.0,8.0 0 0 1 -8.0,8.0h-64.0a8.0,8.0 0 0 1 -8.0,-8.0v-64.0a8.0,8.0 0 0 1 8.0,-8.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M64.0,288.0h144.0a16.0,16.0 0 0 1 16.0,16.0v144.0a16.0,16.0 0 0 1 -16.0,16.0h-144.0a16.0,16.0 0 0 1 -16.0,-16.0v-144.0a16.0,16.0 0 0 1 16.0,-16.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedQrCode2 = it }
