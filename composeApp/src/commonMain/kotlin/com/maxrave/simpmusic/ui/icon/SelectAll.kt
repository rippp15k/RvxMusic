package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "checkbox-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedSelectAll: ImageVector? = null

val SimpIcons.SelectAll: ImageVector
    get() =
        cachedSelectAll ?: ImageVector
            .Builder(
                name = "SelectAll",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M352,176L217.6,336L160,272"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M112.0,64.0h288.0a48.0,48.0 0 0 1 48.0,48.0v288.0a48.0,48.0 0 0 1 -48.0,48.0h-288.0a48.0,48.0 0 0 1 -48.0,-48.0v-288.0a48.0,48.0 0 0 1 48.0,-48.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedSelectAll = it }
