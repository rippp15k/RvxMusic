package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "alert-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedError: ImageVector? = null

val SimpIcons.Error: ImageVector
    get() =
        cachedError ?: ImageVector
            .Builder(
                name = "Error",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M448,256c0-106-86-192-192-192S64,150,64,256s86,192,192,192S448,362,448,256Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M250.26,166.05,256,288l5.73-121.95a5.74,5.74,0,0,0-5.79-6h0A5.74,5.74,0,0,0,250.26,166.05Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M256,367.91a20,20,0,1,1,20-20A20,20,0,0,1,256,367.91Z"), fill = SolidColor(Color.Black))
            }.build()
            .also { cachedError = it }
