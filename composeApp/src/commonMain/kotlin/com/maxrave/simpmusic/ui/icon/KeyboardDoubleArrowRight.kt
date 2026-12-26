package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "chevron-forward-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedKeyboardDoubleArrowRight: ImageVector? = null

val SimpIcons.KeyboardDoubleArrowRight: ImageVector
    get() =
        cachedKeyboardDoubleArrowRight ?: ImageVector
            .Builder(
                name = "KeyboardDoubleArrowRight",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M64,256c0,106,86,192,192,192s192-86,192-192S362,64,256,64,64,150,64,256Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M216,352L312,256L216,160"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedKeyboardDoubleArrowRight = it }
