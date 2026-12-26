package me.ankitgrai.kaizen.ui.design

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
            .background(if (selected) selectedContainer else unselectedContainer)
            .padding(contentPadding),
        contentAlignment = if (fill) Alignment.Center else Alignment.CenterStart,
    ) {
        Text(
            text = label,
            color = if (selected) selectedContent else unselectedContent,
            style = textStyle,
            fontWeight = if (selected) selectedFontWeight else unselectedFontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (fill) TextAlign.Center else TextAlign.Start,
        )
    }
}
