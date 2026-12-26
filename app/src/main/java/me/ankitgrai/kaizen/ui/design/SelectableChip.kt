package me.ankitgrai.kaizen.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.ui.components.roundedSelectable

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    selectedContainer: Color,
    unselectedContainer: Color,
    selectedContent: Color,
    unselectedContent: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    style: TextStyle? = null,
    selectedFontWeight: FontWeight = FontWeight.Normal,
    unselectedFontWeight: FontWeight = FontWeight.Normal,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    fill: Boolean = false,
    role: Role? = Role.RadioButton,
) {
    val textStyle = style ?: MaterialTheme.typography.labelLarge
    val containerColor by animateColorAsState(
        targetValue = if (selected) selectedContainer else unselectedContainer,
        animationSpec = tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
        label = "chipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContent else unselectedContent,
        animationSpec = tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
        label = "chipContent",
    )
    val clickModifier = if (role != null) {
        Modifier.roundedSelectable(
            shape = shape,
            selected = selected,
            role = role,
            onClick = onClick,
        )
    } else {
        Modifier.roundedClickable(shape, onClick = onClick)
    }
    Box(
        modifier = modifier
            .then(if (fill) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 48.dp)
            .then(clickModifier)
            .background(containerColor)
            .padding(contentPadding),
        contentAlignment = if (fill) Alignment.Center else Alignment.CenterStart,
    ) {
        Text(
            text = label,
            color = contentColor,
            style = textStyle,
            fontWeight = if (selected) selectedFontWeight else unselectedFontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (fill) TextAlign.Center else TextAlign.Start,
        )
    }
}
