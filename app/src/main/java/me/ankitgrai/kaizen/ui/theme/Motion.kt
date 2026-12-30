package me.ankitgrai.kaizen.ui.theme

import androidx.compose.animation.core.CubicBezierEasing

/** Shared motion timings: quick feedback, standard state changes, one calm focal sweep. */
object MotionTokens {
    const val QuickMs = 160
    const val StandardMs = 220
    const val CountMs = 500
    const val EmphasizedMs = 650

    /** Confident deceleration for authored reveals; settles without overshoot. */
    val ArriveEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
}
