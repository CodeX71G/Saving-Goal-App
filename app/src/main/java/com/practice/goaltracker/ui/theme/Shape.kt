package com.practice.goaltracker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Corner radii from the canvas: chips 6, fields 12, jar squares 18, cards 24, sheets 32.
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Fully round ends, for pill buttons, the Active/Completed toggle and the active nav pill. */
val PillShape = RoundedCornerShape(percent = 50)
