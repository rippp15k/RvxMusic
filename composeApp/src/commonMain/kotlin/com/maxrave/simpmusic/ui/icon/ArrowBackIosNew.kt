package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "chevron-back", MIT License, Copyright (c) 2015-present Ionic.
private var cachedArrowBackIosNew: ImageVector? = null

val SimpIcons.ArrowBackIosNew: ImageVector
    get() =
        cachedArrowBackIosNew ?: ImageVector
            .Builder(
                name = "ArrowBackIosNew",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M328,112L184,256L328,400"), stroke = SolidColor(Color.Black), strokeLineWidth = 48.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedArrowBackIosNew = it }
