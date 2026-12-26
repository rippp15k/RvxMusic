package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "help-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedHelp: ImageVector? = null

val SimpIcons.Help: ImageVector
    get() =
        cachedHelp ?: ImageVector
            .Builder(
                name = "Help",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M256,80A176,176,0,1,0,432,256,176,176,0,0,0,256,80Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M200,202.29s.84-17.5,19.57-32.57C230.68,160.77,244,158.18,256,158c10.93-.14,20.69,1.67,26.53,4.45,10,4.76,29.47,16.38,29.47,41.09,0,26-17,37.81-36.37,50.8S251,281.43,251,296"), stroke = SolidColor(Color.Black), strokeLineWidth = 28.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M230.0,348.0a20.0,20.0 0 1,0 40.0,0a20.0,20.0 0 1,0 -40.0,0z"), fill = SolidColor(Color.Black))
            }.build()
            .also { cachedHelp = it }
