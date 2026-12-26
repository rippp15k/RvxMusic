package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "reorder-two", MIT License, Copyright (c) 2015-present Ionic.
private var cachedDragHandle: ImageVector? = null

val SimpIcons.DragHandle: ImageVector
    get() =
        cachedDragHandle ?: ImageVector
            .Builder(
                name = "DragHandle",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M118,304L394,304"), stroke = SolidColor(Color.Black), strokeLineWidth = 44.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M118,208L394,208"), stroke = SolidColor(Color.Black), strokeLineWidth = 44.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedDragHandle = it }
