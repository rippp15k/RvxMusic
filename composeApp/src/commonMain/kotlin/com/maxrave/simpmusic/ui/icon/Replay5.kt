package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Based on Ionicons line style, MIT License, Copyright (c) 2015-present Ionic.
private var cachedReplay5: ImageVector? = null

val SimpIcons.Replay5: ImageVector
    get() =
        cachedReplay5 ?: ImageVector
            .Builder(
                name = "Replay5",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M256,88C158,88 80,166 80,264S158,440 256,440S432,362 432,264"), stroke = SolidColor(Color.Black), strokeLineWidth = 32f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M300,40L252,88L300,136"), stroke = SolidColor(Color.Black), strokeLineWidth = 32f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M288,200H236L228,260C244,246 292,246 292,290C292,330 244,338 222,316"), stroke = SolidColor(Color.Black), strokeLineWidth = 28f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedReplay5 = it }
