package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Based on Ionicons line style, MIT License, Copyright (c) 2015-present Ionic.
private var cachedRepeatOne: ImageVector? = null

val SimpIcons.RepeatOne: ImageVector
    get() =
        cachedRepeatOne ?: ImageVector
            .Builder(
                name = "RepeatOne",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M352,168H144a80.24,80.24,0,0,0-80,80v16"), stroke = SolidColor(Color.Black), strokeLineWidth = 32f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M160,344H368a80.24,80.24,0,0,0,80-80V248"), stroke = SolidColor(Color.Black), strokeLineWidth = 32f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M232,224L262,202V310"), stroke = SolidColor(Color.Black), strokeLineWidth = 28f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedRepeatOne = it }
