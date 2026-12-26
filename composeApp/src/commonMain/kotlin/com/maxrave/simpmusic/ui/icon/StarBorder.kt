package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "star-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedStarBorder: ImageVector? = null

val SimpIcons.StarBorder: ImageVector
    get() =
        cachedStarBorder ?: ImageVector
            .Builder(
                name = "StarBorder",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M480,208H308L256,48,204,208H32l140,96L118,464,256,364,394,464,340,304Z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedStarBorder = it }
