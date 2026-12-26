package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "copy-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedContentCopy: ImageVector? = null

val SimpIcons.ContentCopy: ImageVector
    get() =
        cachedContentCopy ?: ImageVector
            .Builder(
                name = "ContentCopy",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M185.0,128.0h222.0a57.0,57.0 0 0 1 57.0,57.0v222.0a57.0,57.0 0 0 1 -57.0,57.0h-222.0a57.0,57.0 0 0 1 -57.0,-57.0v-222.0a57.0,57.0 0 0 1 57.0,-57.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M383.5,128l.5-24a56.16,56.16,0,0,0-56-56H112a64.19,64.19,0,0,0-64,64V328a56.16,56.16,0,0,0,56,56h24"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedContentCopy = it }
