package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "chevron-up-circle-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedKeyboardDoubleArrowUp: ImageVector? = null

val SimpIcons.KeyboardDoubleArrowUp: ImageVector
    get() =
        cachedKeyboardDoubleArrowUp ?: ImageVector
            .Builder(
                name = "KeyboardDoubleArrowUp",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M352,296L256,200L160,296"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M256,64C150,64,64,150,64,256s86,192,192,192,192-86,192-192S362,64,256,64Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
            }.build()
            .also { cachedKeyboardDoubleArrowUp = it }
