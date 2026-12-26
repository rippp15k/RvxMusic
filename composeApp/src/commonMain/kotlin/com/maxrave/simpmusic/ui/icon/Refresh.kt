package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "refresh", MIT License, Copyright (c) 2015-present Ionic.
private var cachedRefresh: ImageVector? = null

val SimpIcons.Refresh: ImageVector
    get() =
        cachedRefresh ?: ImageVector
            .Builder(
                name = "Refresh",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M320,146s24.36-12-64-12A160,160,0,1,0,416,294"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M256,58L336,138L256,218"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedRefresh = it }
