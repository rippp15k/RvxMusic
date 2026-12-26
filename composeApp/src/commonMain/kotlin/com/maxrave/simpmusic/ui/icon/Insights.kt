package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "analytics-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedInsights: ImageVector? = null

val SimpIcons.Insights: ImageVector
    get() =
        cachedInsights ?: ImageVector
            .Builder(
                name = "Insights",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M344,280L432,192"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M232,216L296,280"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M80,320L184,216"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M432.0,168.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M296.0,304.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M184.0,192.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M32.0,344.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedInsights = it }
