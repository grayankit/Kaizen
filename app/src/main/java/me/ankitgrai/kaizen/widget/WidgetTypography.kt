package me.ankitgrai.kaizen.widget

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.unit.ColorProvider
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle

internal fun widgetTitleStyle(
    fontSize: TextUnit,
    color: ColorProvider,
    align: TextAlign? = null,
) = TextStyle(
    color = color,
    fontSize = fontSize,
    fontWeight = FontWeight.Bold,
    textAlign = align,
)

internal fun widgetLabelStyle(
    color: ColorProvider,
    align: TextAlign? = null,
    fontSize: TextUnit = 13.sp,
) = TextStyle(
    color = color,
    fontSize = fontSize,
    fontWeight = FontWeight.Medium,
    textAlign = align,
)
