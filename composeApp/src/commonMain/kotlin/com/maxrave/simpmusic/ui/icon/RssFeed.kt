package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "logo-rss", MIT License, Copyright (c) 2015-present Ionic.
private var cachedRssFeed: ImageVector? = null

val SimpIcons.RssFeed: ImageVector
    get() =
        cachedRssFeed ?: ImageVector
            .Builder(
                name = "RssFeed",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M108.56,342.78a60.34,60.34,0,1,0,60.56,60.44A60.63,60.63,0,0,0,108.56,342.78Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M48,186.67v86.55c52,0,101.94,15.39,138.67,52.11s52,86.56,52,138.67h86.66C325.33,312.44,199.67,186.67,48,186.67Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M48,48v86.56c185.25,0,329.22,144.08,329.22,329.44H464C464,234.66,277.67,48,48,48Z"), fill = SolidColor(Color.Black))
            }.build()
            .also { cachedRssFeed = it }
