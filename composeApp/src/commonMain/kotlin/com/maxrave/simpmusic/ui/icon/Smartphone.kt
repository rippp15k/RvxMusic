package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "phone-portrait-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedSmartphone: ImageVector? = null

val SimpIcons.Smartphone: ImageVector
    get() =
        cachedSmartphone ?: ImageVector
            .Builder(
                name = "Smartphone",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M176.0,16.0h160.0a48.0,48.0 0 0 1 48.0,48.0v384.0a48.0,48.0 0 0 1 -48.0,48.0h-160.0a48.0,48.0 0 0 1 -48.0,-48.0v-384.0a48.0,48.0 0 0 1 48.0,-48.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M176,16h24a8,8,0,0,1,8,8h0a16,16,0,0,0,16,16h64a16,16,0,0,0,16-16h0a8,8,0,0,1,8-8h24"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedSmartphone = it }
