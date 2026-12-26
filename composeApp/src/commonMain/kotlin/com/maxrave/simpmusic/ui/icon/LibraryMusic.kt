package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "library", MIT License, Copyright (c) 2015-present Ionic.
private var cachedLibraryMusic: ImageVector? = null

val SimpIcons.LibraryMusic: ImageVector
    get() =
        cachedLibraryMusic ?: ImageVector
            .Builder(
                name = "LibraryMusic",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M64,480H48a32,32,0,0,1-32-32V112A32,32,0,0,1,48,80H64a32,32,0,0,1,32,32V448A32,32,0,0,1,64,480Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M240,176a32,32,0,0,0-32-32H144a32,32,0,0,0-32,32v28a4,4,0,0,0,4,4H236a4,4,0,0,0,4-4Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M112,448a32,32,0,0,0,32,32h64a32,32,0,0,0,32-32V418a2,2,0,0,0-2-2H114a2,2,0,0,0-2,2Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M114.0,240.0h124.0a2.0,2.0 0 0 1 2.0,2.0v140.0a2.0,2.0 0 0 1 -2.0,2.0h-124.0a2.0,2.0 0 0 1 -2.0,-2.0v-140.0a2.0,2.0 0 0 1 2.0,-2.0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M320,480H288a32,32,0,0,1-32-32V64a32,32,0,0,1,32-32h32a32,32,0,0,1,32,32V448A32,32,0,0,1,320,480Z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M495.89,445.45l-32.23-340c-1.48-15.65-16.94-27-34.53-25.31l-31.85,3c-17.59,1.67-30.65,15.71-29.17,31.36l32.23,340c1.48,15.65,16.94,27,34.53,25.31l31.85-3C484.31,475.14,497.37,461.1,495.89,445.45Z"), fill = SolidColor(Color.Black))
            }.build()
            .also { cachedLibraryMusic = it }
