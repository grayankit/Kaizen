package me.ankitgrai.kaizen.ui.components

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.ui.theme.chartSelectedColor
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

enum class CurrentScreen {
    Overview,
    Apps,
    History,
}

@Composable
fun floatingNavBarHeight(): Dp {
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val labelLineHeight = with(density) {
        MaterialTheme.typography.labelMedium.lineHeight.toDp()
    }
    val itemHeight = when {
        fontScale > 1.6f -> maxOf(
            ItemHeight,
            24.dp + 2.dp + labelLineHeight * 2 + 12.dp,
        )
        fontScale > 1.25f -> maxOf(70.dp, 24.dp + 2.dp + labelLineHeight + 12.dp)
        else -> ItemHeight
    }
    val barPadding = if (fontScale > 1.25f) 4.dp else 6.dp
    return itemHeight + barPadding * 2
}

@Composable
fun floatingNavBarBottomSpace(): Dp {
    val navBars = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return floatingNavBarHeight() + navBars + 16.dp
}

@Composable
fun FloatingNavigationBar(
    selectedDestination: CurrentScreen,
    onScreenSelected: (CurrentScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val activeColor = chartSelectedColor(scheme)
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val labelLineHeight = with(density) {
        MaterialTheme.typography.labelMedium.lineHeight.toDp()
    }
    val largeText = fontScale > 1.25f
    val veryLargeText = fontScale > 1.6f
    val desiredItemWidth = when {
        veryLargeText -> 128.dp
        largeText -> 112.dp
        else -> ItemWidth
    }
    val itemHeight = when {
        veryLargeText -> maxOf(
            ItemHeight,
            24.dp + 2.dp + labelLineHeight * 2 + 12.dp,
        )
        largeText -> maxOf(70.dp, 24.dp + 2.dp + labelLineHeight + 12.dp)
        else -> ItemHeight
    }
    val barPadding = if (largeText) 4.dp else 6.dp
    val itemGap = if (largeText) 2.dp else ItemGap
    val itemHorizontalPadding = if (veryLargeText) 0.dp else 4.dp
    val itemShape: Shape = if (veryLargeText) RoundedCornerShape(28.dp) else CircleShape

    BoxWithConstraints(modifier = modifier) {
    val availableItemWidth = ((maxWidth - barPadding * 2 - itemGap * 2) / 3)
        .coerceAtLeast(64.dp)
    val itemWidth = minOf(desiredItemWidth, availableItemWidth)
    val indicatorOffset by animateDpAsState(
        targetValue = (itemWidth + itemGap) * selectedDestination.ordinal,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "navIndicator",
    )

    Box(
        modifier = Modifier
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                clip = false,
            )
            .clip(CircleShape)
            .background(chartSurfaceColor(strength = 0.16f))
            .padding(barPadding),
    ) {
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(itemWidth)
                .height(itemHeight)
                .clip(itemShape)
                .background(activeColor),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemGap),
        ) {
            NavigationItem(
                label = stringResource(R.string.nav_overview),
                width = itemWidth,
                height = itemHeight,
                horizontalPadding = itemHorizontalPadding,
                shape = itemShape,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Dashboard,
                        contentDescription = null,
                    )
                },
                selected = selectedDestination == CurrentScreen.Overview,
            ) {
                onScreenSelected(CurrentScreen.Overview)
            }
            NavigationItem(
                label = stringResource(R.string.nav_apps),
                width = itemWidth,
                height = itemHeight,
                horizontalPadding = itemHorizontalPadding,
                shape = itemShape,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Apps,
                        contentDescription = null,
                    )
                },
                selected = selectedDestination == CurrentScreen.Apps,
            ) {
                onScreenSelected(CurrentScreen.Apps)
            }
            NavigationItem(
                label = stringResource(R.string.nav_history),
                width = itemWidth,
                height = itemHeight,
                horizontalPadding = itemHorizontalPadding,
                shape = itemShape,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                    )
                },
                selected = selectedDestination == CurrentScreen.History,
            ) {
                onScreenSelected(CurrentScreen.History)
            }
        }
    }
    }
}

@Composable
private fun NavigationItem(
    label: String,
    width: Dp,
    height: Dp,
    horizontalPadding: Dp,
    shape: Shape,
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        animationSpec = tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
        label = "navItemColor",
    )
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .roundedClickable(shape, onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor,
            ) {
                icon()
            }
        }
        val labelStyle = MaterialTheme.typography.labelMedium
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            color = contentColor,
            style = if (LocalDensity.current.fontScale > 1.5f) {
                labelStyle.copy(letterSpacing = 0.sp)
            } else {
                labelStyle
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private val ItemHeight = 58.dp
private val ItemWidth = 92.dp
private val ItemGap = 4.dp

@Preview(showBackground = true)
@Composable
private fun FloatingNavigationBarPreview() {
    KaizenTheme {
        FloatingNavigationBar(
            selectedDestination = CurrentScreen.Overview,
            onScreenSelected = {},
        )
    }
}
