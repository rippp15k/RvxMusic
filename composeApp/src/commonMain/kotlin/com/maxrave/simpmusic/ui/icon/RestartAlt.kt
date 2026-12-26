package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "refresh-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedRestartAlt: ImageVector? = null

val SimpIcons.RestartAlt: ImageVector
    get() =
        cachedRestartAlt ?: ImageVector
            .Builder(
                name = "RestartAlt",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M288,193s12.18-6-32-6a80,80,0,1,0,80,80"), stroke = SolidColor(Color.Black), strokeLineWidth = 28.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M256,149L296,189L256,229"), stroke = SolidColor(Color.Black), strokeLineWidth = 28.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M256,64C150,64,64,150,64,256s86,192,192,192,192-86,192-192S362,64,256,64Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
            }.build()
            .also { cachedRestartAlt = it }
