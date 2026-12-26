package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "arrow-down-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedDownloadForOfflineOutlined: ImageVector? = null

val SimpIcons.DownloadForOfflineOutlined: ImageVector
    get() =
        cachedDownloadForOfflineOutlined ?: ImageVector
            .Builder(
                name = "DownloadForOfflineOutlined",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M176,262.62L256,342L336,262.62"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M256,330.97L256,170"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M256,64C150,64,64,150,64,256s86,192,192,192,192-86,192-192S362,64,256,64Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
            }.build()
            .also { cachedDownloadForOfflineOutlined = it }
