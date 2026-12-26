package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "flash", MIT License, Copyright (c) 2015-present Ionic.
private var cachedBolt: ImageVector? = null

val SimpIcons.Bolt: ImageVector
    get() =
        cachedBolt ?: ImageVector
            .Builder(name = "Bolt", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 512f, viewportHeight = 512f)
            .apply { addPath(pathData = addPathNodes("M194.82,496a18.36,18.36,0,0,1-18.1-21.53l0-.11L204.83,320H96a16,16,0,0,1-12.44-26.06L302.73,23a18.45,18.45,0,0,1,32.8,13.71c0,.3-.08.59-.13.89L307.19,192H416a16,16,0,0,1,12.44,26.06L209.24,489A18.45,18.45,0,0,1,194.82,496Z"), fill = SolidColor(Color.Black)) }
            .build()
            .also { cachedBolt = it }
