package com.maxrave.simpmusic.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Ionicons "calendar-outline", MIT License, Copyright (c) 2015-present Ionic.
private var cachedCalendarToday: ImageVector? = null

val SimpIcons.CalendarToday: ImageVector
    get() =
        cachedCalendarToday ?: ImageVector
            .Builder(
                name = "CalendarToday",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 512f,
                viewportHeight = 512f,
            ).apply {
                addPath(pathData = addPathNodes("M96.0,80.0h320.0a48.0,48.0 0 0 1 48.0,48.0v288.0a48.0,48.0 0 0 1 -48.0,48.0h-320.0a48.0,48.0 0 0 1 -48.0,-48.0v-288.0a48.0,48.0 0 0 1 48.0,-48.0z"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M272.0,232.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M352.0,232.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M272.0,312.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M352.0,312.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M112.0,312.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M192.0,312.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M112.0,392.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M192.0,392.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M272.0,392.0a24.0,24.0 0 1,0 48.0,0a24.0,24.0 0 1,0 -48.0,0z"), fill = SolidColor(Color.Black))
                addPath(pathData = addPathNodes("M128,48L128,80"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M384,48L384,80"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = addPathNodes("M464,160L48,160"), stroke = SolidColor(Color.Black), strokeLineWidth = 32.0f, strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Round)
            }.build()
            .also { cachedCalendarToday = it }
