package de.fisch981.scadroid.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Forces custom micro-interactions to run at normal speed even when Android
 * developer options disable system animator duration scale (ANIMATOR_DURATION_SCALE == 0f).
 */
object ForceMotionDurationScale : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

/**
 * Enabled in Paparazzi screenshot tests so static snapshots render at settled alpha/scale = 1f
 * and immediately snapped positions without waiting for coroutine animation frames.
 */
val LocalStaticSnapshotMode = staticCompositionLocalOf { false }

/**
 * Subtle squash-and-stretch feedback for Switches/Toggles using GPU-accelerated graphicsLayer.
 */
@Composable
fun ToggleSquashBox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val staticSnapshot = LocalStaticSnapshotMode.current
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (staticSnapshot) {
            scaleXAnim.snapTo(1f)
            scaleYAnim.snapTo(1f)
            return@LaunchedEffect
        }
        withContext(ForceMotionDurationScale) {
            launch {
                scaleXAnim.animateTo(1.08f, animationSpec = tween(55))
                scaleXAnim.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = 0.55f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                scaleYAnim.animateTo(0.92f, animationSpec = tween(55))
                scaleYAnim.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = 0.55f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scaleXAnim.value
            scaleY = scaleYAnim.value
        }
    ) {
        content()
    }
}

/**
 * Origin-aware menu content reveal using GPU-accelerated scale and alpha from the anchor point.
 */
@Composable
fun OriginAwareMenuContent(
    expanded: Boolean,
    transformOrigin: TransformOrigin,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val staticSnapshot = LocalStaticSnapshotMode.current
    val scale = remember { Animatable(1f) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(expanded) {
        if (expanded && !staticSnapshot) {
            withContext(ForceMotionDurationScale) {
                scale.snapTo(0.92f)
                alpha.snapTo(0f)
                launch {
                    scale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                launch {
                    alpha.animateTo(1f, animationSpec = tween(140))
                }
            }
        } else {
            scale.snapTo(1f)
            alpha.snapTo(1f)
        }
    }

    Column(
        modifier = modifier.graphicsLayer {
            this.transformOrigin = transformOrigin
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
        },
        content = content
    )
}

data class GlidingNavItem(
    val label: String,
    val icon: ImageVector
)

/**
 * Bottom navigation bar with a GPU-accelerated gliding active indicator pill,
 * subtle haptic feedback, and preserved Material 3 touch ripples.
 */
@Composable
fun GlidingBottomNavigationBar(
    items: List<GlidingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    containerColor: Color,
    indicatorColor: Color,
    selectedIconColor: Color,
    selectedTextColor: Color,
    unselectedColor: Color,
    modifier: Modifier = Modifier
) {
    val staticSnapshot = LocalStaticSnapshotMode.current
    val haptic = LocalHapticFeedback.current
    val animatedIndex = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        if (staticSnapshot) {
            animatedIndex.snapTo(selectedIndex.toFloat())
        } else {
            withContext(ForceMotionDurationScale) {
                animatedIndex.animateTo(
                    selectedIndex.toFloat(),
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val pillWidthDp = 64.dp
    val pillHeightDp = 32.dp
    val pillWidthPx = with(LocalDensity.current) { pillWidthDp.toPx() }

    Surface(
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            val tabWidthPx = constraints.maxWidth.toFloat() / items.size.coerceAtLeast(1)

            // Gliding indicator pill behind the icons
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .width(pillWidthDp)
                    .height(pillHeightDp)
                    .graphicsLayer {
                        translationX = animatedIndex.value * tabWidthPx + (tabWidthPx - pillWidthPx) / 2f
                    }
                    .background(indicatorColor, RoundedCornerShape(16.dp))
            )

            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = false, radius = 40.dp)
                            ) {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .width(pillWidthDp)
                                .height(pillHeightDp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) selectedIconColor else unselectedColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) selectedTextColor else unselectedColor,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
