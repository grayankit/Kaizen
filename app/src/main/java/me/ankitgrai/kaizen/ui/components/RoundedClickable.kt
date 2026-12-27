package me.ankitgrai.kaizen.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role

@Composable
fun Modifier.roundedClickable(
    shape: Shape,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .graphicsLayer {
            this.shape = shape
            clip = true
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun Modifier.roundedToggleable(
    shape: Shape,
    checked: Boolean,
    enabled: Boolean = true,
    role: Role = Role.Switch,
    onCheckedChange: (Boolean) -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .graphicsLayer {
            this.shape = shape
            clip = true
        }
        .toggleable(
            value = checked,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            role = role,
            onValueChange = onCheckedChange
        )
}

@Composable
fun Modifier.roundedSelectable(
    shape: Shape,
    selected: Boolean,
    role: Role,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .graphicsLayer {
            this.shape = shape
            clip = true
        }
        .selectable(
            selected = selected,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}
