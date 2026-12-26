package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "receipt-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedReceiptLong: ImageVector? = null

val SimpIcons.ReceiptLong: ImageVector
    get() =
        cachedReceiptLong ?: ImageVector
            .Builder(
                name = "ReceiptLong",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M160,336L160,48L192,64L224,48L255.94,64L288.31,48L320,64L351.79,48L383.72,64L416,48L448.01,64L480,48L480,272"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M480,272V384a80,80,0,0,1-80,80h0a80,80,0,0,1-80-80V336H48a15.86,15.86,0,0,0-16,16c0,64,6.74,112,80,112H400"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M224,144L416,144"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M288,224L416,224"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedReceiptLong = it }
