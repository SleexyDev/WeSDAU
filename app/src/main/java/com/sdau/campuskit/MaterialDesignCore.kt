package com.sdau.campuskit

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlinx.coroutines.launch

/** Material 3 Expressive / Emphasized motion easings. */
internal val MaterialEmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
internal val MaterialEmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
internal val MaterialStandardDecelerate = CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)

internal enum class MaterialSurfaceLevel {
    LOWEST,
    LOW,
    DEFAULT,
    HIGH,
    HIGHEST,
    PRIMARY_CONTAINER,
    SECONDARY_CONTAINER
}

@Composable
internal fun materialContainerColor(level: MaterialSurfaceLevel): Color {
    val m = CampusComposeTheme.colors.material
    return when (level) {
        MaterialSurfaceLevel.LOWEST -> m.surfaceContainerLowest
        MaterialSurfaceLevel.LOW -> m.surfaceContainerLow
        MaterialSurfaceLevel.DEFAULT -> m.surfaceContainer
        MaterialSurfaceLevel.HIGH -> m.surfaceContainerHigh
        MaterialSurfaceLevel.HIGHEST -> m.surfaceContainerHighest
        MaterialSurfaceLevel.PRIMARY_CONTAINER -> m.primaryContainer
        MaterialSurfaceLevel.SECONDARY_CONTAINER -> m.secondaryContainer
    }
}

@Composable
internal fun Modifier.materialSurface(
    shape: Shape,
    level: MaterialSurfaceLevel = MaterialSurfaceLevel.LOW,
    border: Boolean = false,
    borderColor: Color? = null,
    elevationDp: Dp = 0.dp,
    translucentOverWallpaper: Boolean = false
): Modifier {
    val themeColors = CampusComposeTheme.colors
    val m = themeColors.material
    val baseColor = materialContainerColor(level)
    val fillColor = if (translucentOverWallpaper) {
        baseColor.copy(alpha = if (themeColors.isDark) 0.90f else 0.92f)
    } else {
        baseColor
    }
    val resolvedBorder = borderColor ?: m.outlineVariant.copy(
        alpha = if (themeColors.isDark) 0.72f else 0.85f
    )
    return this
        .then(
            if (elevationDp > 0.dp) {
                Modifier.shadow(
                    elevation = elevationDp,
                    shape = shape,
                    ambientColor = themeColors.shadow,
                    spotColor = themeColors.shadow
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(fillColor, shape)
        .then(
            if (border) {
                Modifier.border(1.dp, resolvedBorder, shape)
            } else {
                Modifier
            }
        )
}

/**
 * Pure Compose Material Design 3 radial ripple + press state layer.
 * Keeps full compatibility with the project's View/ComposeView setup without
 * relying on `material3` or `material-ripple` Gradle dependencies.
 */
internal fun Modifier.materialRippleClickable(
    enabled: Boolean = true,
    rippleColor: Color = Color.Unspecified,
    role: Role? = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val m = CampusComposeTheme.colors.material
    val resolvedRipple = if (rippleColor == Color.Unspecified) m.onSurface else rippleColor
    val scope = rememberCoroutineScope()
    var pressOrigin by remember { mutableStateOf(Offset.Zero) }
    val rippleRadius = remember { androidx.compose.animation.core.Animatable(0f) }
    val rippleAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }

    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pressOrigin = down.position
                val corners = listOf(
                    Offset.Zero,
                    Offset(size.width.toFloat(), 0f),
                    Offset(0f, size.height.toFloat()),
                    Offset(size.width.toFloat(), size.height.toFloat())
                )
                val targetRadius = corners.maxOf { c ->
                    hypot((c.x - down.position.x).toDouble(), (c.y - down.position.y).toDouble()).toFloat()
                }.coerceAtLeast(maxOf(size.width, size.height).toFloat() * 0.65f)
                scope.launch {
                    rippleRadius.snapTo(targetRadius * 0.16f)
                    rippleRadius.animateTo(
                        targetRadius * 1.06f,
                        tween(260, easing = MaterialStandardDecelerate)
                    )
                }
                scope.launch {
                    rippleAlpha.animateTo(1f, tween(90))
                }
                waitForUpOrCancellation()
                scope.launch {
                    rippleAlpha.animateTo(0f, tween(210))
                }
            }
        }
        .drawWithContent {
            drawContent()
            val alphaProgress = rippleAlpha.value
            if (alphaProgress > 0.005f) {
                clipRect {
                    drawRect(resolvedRipple.copy(alpha = 0.05f * alphaProgress))
                    if (rippleRadius.value > 0f) {
                        drawCircle(
                            color = resolvedRipple.copy(alpha = 0.10f * alphaProgress),
                            radius = rippleRadius.value,
                            center = pressOrigin
                        )
                    }
                }
            }
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            role = role,
            onClick = onClick
        )
}

internal enum class MaterialButtonVariant {
    FILLED,
    TONAL,
    OUTLINED,
    TEXT,
    ERROR_FILLED,
    ERROR_TONAL
}

@Composable
internal fun MaterialButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: MaterialButtonVariant = MaterialButtonVariant.FILLED,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    horizontalPadding: Dp = 18.dp,
    content: @Composable RowScope.(foregroundColor: Color) -> Unit
) {
    val m = CampusComposeTheme.colors.material
    val containerColor = when (variant) {
        MaterialButtonVariant.FILLED -> m.primary
        MaterialButtonVariant.TONAL -> m.secondaryContainer
        MaterialButtonVariant.OUTLINED, MaterialButtonVariant.TEXT -> Color.Transparent
        MaterialButtonVariant.ERROR_FILLED -> m.error
        MaterialButtonVariant.ERROR_TONAL -> m.errorContainer
    }.let { color ->
        if (!enabled && variant != MaterialButtonVariant.TEXT && variant != MaterialButtonVariant.OUTLINED) {
            m.onSurface.copy(alpha = 0.12f)
        } else {
            color
        }
    }
    val contentColor = when (variant) {
        MaterialButtonVariant.FILLED -> m.onPrimary
        MaterialButtonVariant.TONAL -> m.onSecondaryContainer
        MaterialButtonVariant.OUTLINED -> m.primary
        MaterialButtonVariant.TEXT -> m.primary
        MaterialButtonVariant.ERROR_FILLED -> Color.White
        MaterialButtonVariant.ERROR_TONAL -> m.onErrorContainer
    }.let { color ->
        if (!enabled) m.onSurface.copy(alpha = 0.38f) else color
    }
    val borderColor = if (variant == MaterialButtonVariant.OUTLINED) {
        if (enabled) m.outline else m.onSurface.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .materialRippleClickable(
                enabled = enabled,
                rippleColor = contentColor,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        content(contentColor)
    }
}

internal enum class MaterialIconButtonVariant {
    STANDARD,
    FILLED,
    TONAL,
    ERROR_TONAL
}

@Composable
internal fun MaterialIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: MaterialIconButtonVariant = MaterialIconButtonVariant.STANDARD,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    content: @Composable (iconTint: Color) -> Unit
) {
    val m = CampusComposeTheme.colors.material
    val pressScaleTarget = remember { mutableStateOf(1f) }
    val scale by animateFloatAsState(
        targetValue = pressScaleTarget.value,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "m3IconBtnScale"
    )
    val containerColor = when (variant) {
        MaterialIconButtonVariant.STANDARD -> Color.Transparent
        MaterialIconButtonVariant.FILLED -> m.primary
        MaterialIconButtonVariant.TONAL -> m.secondaryContainer
        MaterialIconButtonVariant.ERROR_TONAL -> m.errorContainer
    }.let { if (!enabled && variant != MaterialIconButtonVariant.STANDARD) m.onSurface.copy(alpha = 0.12f) else it }
    val iconTint = when (variant) {
        MaterialIconButtonVariant.STANDARD -> m.onSurfaceVariant
        MaterialIconButtonVariant.FILLED -> m.onPrimary
        MaterialIconButtonVariant.TONAL -> m.onSecondaryContainer
        MaterialIconButtonVariant.ERROR_TONAL -> m.onErrorContainer
    }.let { if (!enabled) m.onSurface.copy(alpha = 0.38f) else it }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .materialRippleClickable(
                enabled = enabled,
                rippleColor = iconTint,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content(iconTint)
    }
}

/**
 * Pure Compose Material Design 3 indeterminate circular progress indicator
 * with standard 1332ms head/tail sweep animation and rounded track.
 */
@Composable
internal fun MaterialCircularProgressIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    strokeWidth: Dp = 3.6.dp,
    color: Color = CampusComposeTheme.colors.material.primary,
    trackColor: Color = CampusComposeTheme.colors.material.secondaryContainer.copy(alpha = 0.55f)
) {
    val transition = rememberInfiniteTransition(label = "m3CircularProgress")
    val baseRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1560, easing = LinearEasing)
        ),
        label = "m3CircularBase"
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1332, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))
        ),
        label = "m3CircularPhase"
    )
    // Head advances fast in first half; tail catches up in second half.
    val headFraction = (phase * 2f).coerceIn(0f, 1f)
    val tailFraction = ((phase - 0.5f) * 2f).coerceIn(0f, 1f)
    val headEased = MaterialStandardDecelerate.transform(headFraction)
    val tailEased = MaterialEmphasizedAccelerate.transform(tailFraction)
    val sweepAngle = (24f + (headEased - tailEased) * 260f).coerceIn(22f, 286f)
    val startAngle = baseRotation + tailEased * 360f - 90f

    Canvas(modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        drawCircle(
            color = trackColor,
            style = Stroke(width = strokePx)
        )
        drawArc(
            color = color,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

internal fun createMaterialLoadingSpinnerView(
    context: Context,
    sizeDp: Int = 40
): View = composeHostView(context) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        MaterialCircularProgressIndicator(size = sizeDp.dp)
    }
}

/** Unified Material Design 3 Dialog shell with scrim fade and Emphasized Decelerate entry motion. */
@Composable
internal fun MaterialDialogScaffold(
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    maxWidth: Dp = 360.dp,
    horizontalPadding: Dp = 28.dp,
    cardModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val m = themeColors.material
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (entered) (if (themeColors.isDark) 0.52f else 0.34f) else 0f,
        animationSpec = tween(durationMillis = 220, easing = MaterialStandardDecelerate),
        label = "m3DialogScrim"
    )
    val cardProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = MaterialEmphasizedDecelerate),
        label = "m3DialogEntry"
    )
    val shape = RoundedCornerShape(28.dp)

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    enabled = dismissEnabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Column(
            modifier = Modifier
                .padding(horizontal = horizontalPadding, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(max = maxWidth)
                .then(cardModifier)
                .graphicsLayer {
                    val scale = 0.90f + 0.10f * cardProgress
                    scaleX = scale
                    scaleY = scale
                    alpha = cardProgress
                    translationY = (1f - cardProgress) * 16.dp.toPx()
                }
                .materialSurface(
                    shape = shape,
                    level = MaterialSurfaceLevel.HIGH,
                    border = themeColors.isDark,
                    borderColor = m.outlineVariant.copy(alpha = 0.52f),
                    elevationDp = if (themeColors.isDark) 6.dp else 10.dp
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            content = content
        )
    }
}

/** Material Symbols Rounded dual-state navigation icon (Outlined when unselected, Filled when selected). */
@Composable
internal fun MaterialNavigationIcon(
    index: Int,
    selected: Boolean,
    color: Color,
    iconSize: Dp = 22.dp
) {
    val m = CampusComposeTheme.colors.material
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 480f),
        label = "m3NavIconScale"
    )
    Canvas(
        Modifier
            .size(iconSize)
            .graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
    ) {
        val s = size.minDimension * 0.40f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val stroke = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cutout = if (selected) m.secondaryContainer else Color.Transparent
        when (index) {
            0 -> {
                // Calendar (Schedule): 以简洁日历轮廓统一，选中态仅加粗线条而不额外添加圆点或实心填充
                val left = cx - s
                val top = cy - s * .72f
                val right = cx + s
                val bottom = cy + s * .80f
                val r = CornerRadius(2.8.dp.toPx(), 2.8.dp.toPx())
                val calStroke = if (selected) {
                    Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                } else {
                    stroke
                }
                drawRoundRect(color, Offset(left, top), Size(right - left, bottom - top), r, style = calStroke)
                drawLine(color, Offset(left, cy - s * .26f), Offset(right, cy - s * .26f), calStroke.width, StrokeCap.Round)
                drawLine(color, Offset(cx - s * .48f, cy - s * 1.02f), Offset(cx - s * .48f, cy - s * .50f), calStroke.width, StrokeCap.Round)
                drawLine(color, Offset(cx + s * .48f, cy - s * 1.02f), Offset(cx + s * .48f, cy - s * .50f), calStroke.width, StrokeCap.Round)
            }
            1 -> {
                // Assignment / Exam document
                val left = cx - s * .74f
                val top = cy - s
                val right = cx + s * .74f
                val bottom = cy + s
                val r = CornerRadius(2.6.dp.toPx(), 2.6.dp.toPx())
                if (selected) {
                    drawRoundRect(color, Offset(left, top), Size(right - left, bottom - top), r)
                    drawLine(cutout, Offset(cx - s * .40f, cy - s * .44f), Offset(cx + s * .40f, cy - s * .44f), stroke.width, StrokeCap.Round)
                    drawLine(cutout, Offset(cx - s * .40f, cy - s * .02f), Offset(cx + s * .28f, cy - s * .02f), stroke.width, StrokeCap.Round)
                    drawCircle(cutout, radius = 2.0.dp.toPx(), center = Offset(cx + s * .22f, cy + s * .46f))
                } else {
                    drawRoundRect(color, Offset(left, top), Size(right - left, bottom - top), r, style = stroke)
                    drawLine(color, Offset(cx - s * .4f, cy - s * .48f), Offset(cx + s * .38f, cy - s * .48f), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(cx - s * .4f, cy - s * .08f), Offset(cx + s * .2f, cy - s * .08f), stroke.width, StrokeCap.Round)
                    drawCircle(color, radius = s * .24f, center = Offset(cx + s * .22f, cy + s * .42f), style = stroke)
                }
            }
            2 -> {
                // Bar chart (Scores)
                if (selected) {
                    val barW = s * .44f
                    val r = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    drawRoundRect(color, Offset(cx - s * .88f, cy + s * .08f), Size(barW, s * .82f), r)
                    drawRoundRect(color, Offset(cx - s * .22f, cy - s * .46f), Size(barW, s * 1.36f), r)
                    drawRoundRect(color, Offset(cx + s * .44f, cy - s * .92f), Size(barW, s * 1.82f), r)
                } else {
                    drawLine(color, Offset(cx - s, cy + s * .9f), Offset(cx + s, cy + s * .9f), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(cx - s * .65f, cy + s * .9f), Offset(cx - s * .65f, cy + s * .1f), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(cx, cy + s * .9f), Offset(cx, cy - s * .45f), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(cx + s * .65f, cy + s * .9f), Offset(cx + s * .65f, cy - s), stroke.width, StrokeCap.Round)
                }
            }
            3 -> {
                // Search / Empty room
                val center = Offset(cx - s * .16f, cy - s * .16f)
                val radius = s * .60f
                if (selected) {
                    drawCircle(color, radius, center)
                    drawCircle(cutout, radius * .44f, center)
                    drawLine(
                        color,
                        Offset(cx + s * .22f, cy + s * .22f),
                        Offset(cx + s * .88f, cy + s * .88f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                } else {
                    drawCircle(color, s * .58f, Offset(cx - s * .18f, cy - s * .18f), style = stroke)
                    drawLine(
                        color,
                        Offset(cx + s * .23f, cy + s * .23f),
                        Offset(cx + s * .86f, cy + s * .86f),
                        stroke.width,
                        StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
internal fun MaterialHorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = CampusComposeTheme.colors.material.outlineVariant
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color.copy(alpha = if (CampusComposeTheme.colors.isDark) 0.7f else 0.85f))
    )
}

/** Google Material Design 3 规范 Switch（52×32dp 轨道 + 24/16dp 弹性滑块 + 选中态对勾）。 */
@Composable
internal fun MaterialSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val m = CampusComposeTheme.colors.material
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> m.onSurface.copy(alpha = 0.12f)
            !enabled -> m.surfaceContainerHighest.copy(alpha = 0.38f)
            checked -> m.primary
            else -> m.surfaceContainerHighest
        },
        animationSpec = tween(180),
        label = "m3SwitchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> m.onSurface.copy(alpha = 0.12f)
            checked -> Color.Transparent
            else -> m.outline
        },
        animationSpec = tween(180),
        label = "m3SwitchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> m.surface
            !enabled -> m.onSurface.copy(alpha = 0.38f)
            checked -> m.onPrimary
            else -> m.outline
        },
        animationSpec = tween(180),
        label = "m3SwitchThumb"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "m3SwitchThumbSize"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "m3SwitchThumbOffset"
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(140),
        label = "m3SwitchCheckAlpha"
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .then(
                if (!checked || !enabled) {
                    Modifier.border(2.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .semantics {
                role = Role.Switch
                if (!enabled) disabled()
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checkAlpha > 0.05f) {
                Canvas(Modifier.size(12.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.18f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.76f)
                        lineTo(size.width * 0.84f, size.height * 0.26f)
                    }
                    drawPath(
                        path = path,
                        color = (if (enabled) m.onPrimaryContainer else m.onSurface).copy(alpha = checkAlpha),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
internal fun <T> MaterialSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val m = CampusComposeTheme.colors.material
    val shape = CircleShape
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(1.dp, m.outline, shape)
            .background(m.surfaceContainerLowest.copy(alpha = 0.55f), shape)
    ) {
        options.forEachIndexed { index, (value, label) ->
            val isSelected = value == selected
            if (index > 0) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .padding(vertical = 1.dp)
                        .background(m.outline)
                        .size(width = 1.dp, height = height)
                )
            }
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) m.secondaryContainer else Color.Transparent,
                animationSpec = tween(160),
                label = "m3SegmentBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) m.onSecondaryContainer else m.onSurface,
                animationSpec = tween(160),
                label = "m3SegmentText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(bgColor)
                    .materialRippleClickable(
                        rippleColor = textColor,
                        role = Role.RadioButton,
                        onClick = { onSelect(value) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        BasicText(
                            "✓",
                            style = TextStyle(textColor, 13.sp, FontWeight.Bold)
                        )
                    }
                    BasicText(
                        label,
                        style = TextStyle(
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun MaterialSectionChip(
    label: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val m = CampusComposeTheme.colors.material
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .clip(shape)
            .background(
                if (selected) m.secondaryContainer else m.surfaceContainerHigh,
                shape
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            label,
            style = TextStyle(
                color = if (selected) m.onSecondaryContainer else m.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
