package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "chevron-down", MIT License, Copyright (c) 2015-present Ionic.
private var cachedKeyboardArrowDown: ImageVector? = null

val SimpIcons.KeyboardArrowDown: ImageVector
    get() =
        cachedKeyboardArrowDown ?: ImageVector
            .Builder(
                name = "KeyboardArrowDown",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M112,184L256,328L400,184"), stroke = SolidColor(Color.Black), strokeLineWidth = 48.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedKeyboardArrowDown = it }
