package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "chevron-back-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedKeyboardDoubleArrowLeft: ImageVector? = null

val SimpIcons.KeyboardDoubleArrowLeft: ImageVector
    get() =
        cachedKeyboardDoubleArrowLeft ?: ImageVector
            .Builder(
                name = "KeyboardDoubleArrowLeft",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M256,64C150,64,64,150,64,256s86,192,192,192,192-86,192-192S362,64,256,64Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M296,352L200,256L296,160"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedKeyboardDoubleArrowLeft = it }
