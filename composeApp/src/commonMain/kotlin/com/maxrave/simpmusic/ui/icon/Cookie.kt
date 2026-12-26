package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "nutrition-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedCookie: ImageVector? = null

val SimpIcons.Cookie: ImageVector
    get() =
        cachedCookie ?: ImageVector
            .Builder(
                name = "Cookie",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M352,128c-32.26-2.89-64,16-96,16s-63.75-19-96-16c-64,6-96,64-96,160,0,80,64,192,111.2,192s51.94-24,80.8-24,33.59,24,80.8,24S448,368,448,288C448,192,419,134,352,128Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M323.92,83.14c-21,21-45.66,27-58.82,28.79A8,8,0,0,1,256,103.2a97.6,97.6,0,0,1,28.61-59.33c22-22,46-26.9,58.72-27.85A8,8,0,0,1,352,24.94,98,98,0,0,1,323.92,83.14Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M192.0,304.0a24.0,48.0 0 1,0 48.0,0a24.0,48.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M272.0,304.0a24.0,48.0 0 1,0 48.0,0a24.0,48.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
            }.build()
            .also { cachedCookie = it }
