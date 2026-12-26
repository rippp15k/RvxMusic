package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "ellipsis-vertical", MIT License, Copyright (c) 2015-present Ionic.
private var cachedMoreVert: ImageVector? = null

val SimpIcons.MoreVert: ImageVector
    get() =
        cachedMoreVert ?: ImageVector
            .Builder(
                name = "MoreVert",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M208.0,256.0a48.0,48.0 0 1,0 96.0,0a48.0,48.0 0 1,0 -96.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M208.0,416.0a48.0,48.0 0 1,0 96.0,0a48.0,48.0 0 1,0 -96.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M208.0,96.0a48.0,48.0 0 1,0 96.0,0a48.0,48.0 0 1,0 -96.0,0z"), fill = SolidColor(Color.Black))
            }.build()
            .also { cachedMoreVert = it }
