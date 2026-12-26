package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "image-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedAddPhotoAlternate: ImageVector? = null

val SimpIcons.AddPhotoAlternate: ImageVector
    get() =
        cachedAddPhotoAlternate ?: ImageVector
            .Builder(
                name = "AddPhotoAlternate",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M96.0,80.0h320.0a48.0,48.0 0 0 1 48.0,48.0v256.0a48.0,48.0 0 0 1 -48.0,48.0h-320.0a48.0,48.0 0 0 1 -48.0,-48.0v-256.0a48.0,48.0 0 0 1 48.0,-48.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M304.0,176.0a32.0,32.0 0 1,0 64.0,0a32.0,32.0 0 1,0 -64.0,0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Miter)
                addPath(pathData = addPathNodes("M304,335.79,213.34,245.3A32,32,0,0,0,169.47,244L48,352"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M224,432,347.34,308.66a32,32,0,0,1,43.11-2L464,368"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedAddPhotoAlternate = it }
