package com.sdau.campuskit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.view.View
import android.widget.FrameLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow as BackdropShadow
import com.kyant.shapes.Capsule
import kotlin.math.roundToInt
import kotlin.math.tanh

/** Compose implementation of the schedule header with the legacy dimensions preserved. */
internal class ScheduleHeaderComposeView(
    context: Context,
    initialDate: String,
    initialWeek: String,
    initialPalette: ScheduleTextPalette,
    private val showRefresh: Boolean,
    pageBackgroundBitmap: Bitmap? = null,
    pageBackgroundScrim: Int = android.graphics.Color.TRANSPARENT,
    onLogout: () -> Unit,
    onRefresh: () -> Unit,
    onMore: (Rect) -> Unit
) : FrameLayout(context) {
    private var date by mutableStateOf(initialDate)
    private var week by mutableStateOf(initialWeek)
    private var palette by mutableStateOf(initialPalette)
    private var refreshInProgress by mutableStateOf(false)
    private var moreMenuOpenState by mutableStateOf(false)
    private var backgroundBitmapState by mutableStateOf(pageBackgroundBitmap)
    private var backgroundScrimState by mutableIntStateOf(pageBackgroundScrim)
    private var backgroundCropState by mutableStateOf<BackgroundCropSpec?>(null)

    init {
        clipChildren = false
        clipToPadding = false
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val host = composeHostView(context) {
                val themeColors = CampusComposeTheme.colors
                val primary = Color(palette.primary)
                val haloRadius = with(LocalDensity.current) {
                    (if (palette.highContrast) 1.4.dp else 1.1.dp).toPx()
                }
                val shadow = if (palette.adaptive) {
                    Shadow(Color(palette.halo), Offset.Zero, haloRadius)
                } else {
                    null
                }
                var hostOffsetInPage by remember { mutableStateOf(Offset.Zero) }
                var pageSize by remember { mutableStateOf(IntSize.Zero) }
                val pageBackgroundBitmap = backgroundBitmapState
                val pageBackgroundScrim = backgroundScrimState
                val pageBackgroundCrop = backgroundCropState
                val backgroundImage = remember(pageBackgroundBitmap) {
                    pageBackgroundBitmap?.asImageBitmap()
                }
                val headerBackdrop = remember(
                    hostOffsetInPage,
                    pageSize,
                    backgroundImage,
                    pageBackgroundScrim,
                    pageBackgroundCrop,
                    themeColors.isDark,
                    themeColors.uiStyle
                ) {
                    SilkyPageGradientBackdrop(
                        hostOffsetInPage = hostOffsetInPage,
                        pageSize = pageSize,
                        pageBackgroundImage = backgroundImage,
                        pageBackgroundScrim = Color(pageBackgroundScrim),
                        pageBackgroundCrop = pageBackgroundCrop,
                        gradientColors = themeColors.pageGradient
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned {
                            val page = this@ScheduleHeaderComposeView.rootView
                                ?.findViewById<View>(android.R.id.content)
                                ?: return@onGloballyPositioned
                            val hostLocation = IntArray(2)
                            val pageLocation = IntArray(2)
                            this@ScheduleHeaderComposeView.getLocationInWindow(hostLocation)
                            page.getLocationInWindow(pageLocation)
                            val nextOffset = Offset(
                                (hostLocation[0] - pageLocation[0]).toFloat(),
                                (hostLocation[1] - pageLocation[1]).toFloat()
                            )
                            val nextSize = IntSize(page.width, page.height)
                            if (hostOffsetInPage != nextOffset) hostOffsetInPage = nextOffset
                            if (pageSize != nextSize) pageSize = nextSize
                        }
                        .padding(
                            start = 20.dp,
                            top = 10.dp,
                            end = if (themeColors.isMaterialDesign) 4.dp else 16.dp,
                            bottom = 14.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 1.dp)
                    ) {
                        AdaptiveHeaderText(
                            text = date,
                            modifier = Modifier.padding(bottom = if (themeColors.isMaterialDesign && !palette.adaptive) 4.dp else 7.dp),
                            maxSizeSp = 26f,
                            minSizeSp = 20f,
                            color = primary,
                            weight = FontWeight.Bold,
                            shadow = shadow
                        )
                        val weekColor = if (themeColors.isMaterialDesign && !palette.adaptive) {
                            themeColors.material.primary
                        } else {
                            primary
                        }
                        AdaptiveHeaderText(
                            text = week,
                            maxSizeSp = 13f,
                            minSizeSp = 11f,
                            color = weekColor,
                            weight = when {
                                palette.adaptive -> FontWeight.Bold
                                themeColors.isMaterialDesign -> FontWeight.Medium
                                else -> FontWeight.Normal
                            },
                            shadow = shadow
                        )
                    }
                    var moreBounds by remember { mutableStateOf(Rect()) }
                    if (themeColors.isMaterialDesign) {
                        val hasWallpaper = backgroundImage != null
                        HeaderIconButton(
                            iconRes = R.drawable.ic_menu_login,
                            description = "退出登录",
                            widthDp = 44,
                            enabled = true,
                            hasWallpaper = hasWallpaper,
                            onClick = onLogout
                        )
                        if (showRefresh) {
                            HeaderIconButton(
                                iconRes = R.drawable.ic_menu_refresh,
                                description = "刷新课表",
                                widthDp = 44,
                                enabled = !refreshInProgress,
                                hasWallpaper = hasWallpaper,
                                alpha = if (refreshInProgress) .5f else 1f,
                                onClick = onRefresh
                            )
                        }
                        HeaderIconButton(
                            iconRes = R.drawable.ic_more,
                            description = "更多操作",
                            widthDp = 52,
                            enabled = true,
                            hasWallpaper = hasWallpaper,
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInWindow()
                                moreBounds = Rect(
                                    bounds.left.roundToInt(),
                                    bounds.top.roundToInt(),
                                    bounds.right.roundToInt(),
                                    bounds.bottom.roundToInt()
                                )
                            },
                            onClick = { onMore(moreBounds) }
                        )
                    } else {
                        val capsuleTint = when {
                            palette.adaptive -> primary
                            themeColors.isDark -> Color.White.copy(alpha = 0.94f)
                            else -> themeColors.primaryText
                        }
                        val capsuleScope = rememberCoroutineScope()
                        val capsuleHighlight = remember(capsuleScope, themeColors.isDark) {
                            InteractiveHighlight(
                                animationScope = capsuleScope,
                                isDark = themeColors.isDark
                            )
                        }
                        var logoutPressed by remember { mutableStateOf(false) }
                        var refreshPressed by remember { mutableStateOf(false) }
                        var morePressed by remember { mutableStateOf(false) }
                        var capsulePointerOffset by remember { mutableStateOf(Offset.Zero) }
                        var capsuleTouchDown by remember { mutableStateOf(false) }
                        val capsulePressed = logoutPressed || refreshPressed || morePressed ||
                            capsuleTouchDown || moreMenuOpenState
                        val capsulePressProgress by animateFloatAsState(
                            targetValue = if (capsulePressed) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
                            label = "headerCapsulePressProgress"
                        )
                        Row(
                            modifier = Modifier
                                .height(44.dp)
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val active = event.changes.firstOrNull { it.pressed }
                                            if (active != null) {
                                                if (!capsuleTouchDown) {
                                                    capsuleTouchDown = true
                                                }
                                                capsulePointerOffset = Offset(
                                                    active.position.x - size.width / 2f,
                                                    active.position.y - size.height / 2f
                                                )
                                            } else if (capsuleTouchDown) {
                                                capsuleTouchDown = false
                                                capsulePointerOffset = Offset.Zero
                                            }
                                        }
                                    }
                                }
                                .then(capsuleHighlight.gestureModifier)
                                .drawBackdrop(
                                    backdrop = headerBackdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        vibrancy()
                                        blur(8.dp.toPx())
                                        lens(
                                            12.dp.toPx(),
                                            24.dp.toPx(),
                                            chromaticAberration = true
                                        )
                                    },
                                    layerBlock = {
                                        val scale = lerp(1f, 1.06f, capsulePressProgress)
                                        scaleX = scale
                                        scaleY = scale
                                        val maxShift = 1.5.dp.toPx()
                                        translationX = maxShift * tanh(capsulePointerOffset.x / (size.width * 0.45f).coerceAtLeast(1f))
                                        translationY = maxShift * tanh(capsulePointerOffset.y / (size.height * 0.45f).coerceAtLeast(1f))
                                    },
                                    highlight = {
                                        Highlight.Default.copy(
                                            alpha = lerp(
                                                if (themeColors.isDark) 0.36f else 0.76f,
                                                if (themeColors.isDark) 0.68f else 0.95f,
                                                capsulePressProgress
                                            )
                                        )
                                    },
                                    innerShadow = {
                                        InnerShadow(
                                            radius = 4.dp,
                                            alpha = if (themeColors.isDark) 0.28f else 0.12f
                                        )
                                    },
                                    shadow = {
                                        BackdropShadow(
                                            radius = 10.dp,
                                            color = Color.Black.copy(
                                                alpha = if (themeColors.isDark) 0.38f else 0.12f
                                            )
                                        )
                                    },
                                    onDrawSurface = {
                                        drawRect(
                                            if (themeColors.isDark) {
                                                Color(0xFF121212).copy(alpha = 0.40f)
                                            } else {
                                                Color(0xFFFAFAFA).copy(alpha = 0.38f)
                                            }
                                        )
                                        if (capsulePressProgress > 0.005f) {
                                            drawRect(
                                                Color.White.copy(
                                                    alpha = (if (themeColors.isDark) 0.10f else 0.16f) *
                                                        capsulePressProgress
                                                )
                                            )
                                        }
                                    }
                                )
                                .clip(Capsule())
                                .then(capsuleHighlight.modifier)
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeaderCapsuleIconButton(
                                iconRes = R.drawable.ic_menu_login,
                                description = "退出登录",
                                tint = capsuleTint,
                                accentColor = themeColors.accent,
                                enabled = true,
                                onPressChanged = { logoutPressed = it },
                                onClick = onLogout
                            )
                            if (showRefresh) {
                                HeaderCapsuleIconButton(
                                    iconRes = R.drawable.ic_menu_refresh,
                                    description = "刷新课表",
                                    tint = capsuleTint,
                                    accentColor = themeColors.accent,
                                    enabled = !refreshInProgress,
                                    active = refreshInProgress,
                                    alpha = if (refreshInProgress) .65f else 1f,
                                    onPressChanged = { refreshPressed = it },
                                    onClick = onRefresh
                                )
                            }
                            HeaderCapsuleIconButton(
                                iconRes = R.drawable.ic_more,
                                description = "更多操作",
                                tint = capsuleTint,
                                accentColor = themeColors.accent,
                                enabled = true,
                                active = moreMenuOpenState,
                                onPressChanged = { morePressed = it },
                                modifier = Modifier.onGloballyPositioned { coordinates ->
                                    val bounds = coordinates.boundsInWindow()
                                    moreBounds = Rect(
                                        bounds.left.roundToInt(),
                                        bounds.top.roundToInt(),
                                        bounds.right.roundToInt(),
                                        bounds.bottom.roundToInt()
                                    )
                                },
                                onClick = { onMore(moreBounds) }
                            )
                        }
                    }
                }
            }.apply {
                clipChildren = false
                clipToPadding = false
            }
        addView(host, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun updateWeek(value: String) {
        week = value
    }

    fun updateDate(value: String) {
        date = value
    }

    fun updatePalette(value: ScheduleTextPalette) {
        palette = value
    }

    fun updatePageBackground(
        bitmap: Bitmap?,
        scrim: Int,
        crop: BackgroundCropSpec? = null
    ) {
        backgroundBitmapState = bitmap
        backgroundScrimState = scrim
        backgroundCropState = crop
    }

    fun setRefreshRunning(value: Boolean) {
        refreshInProgress = value
    }

    fun setMoreMenuOpen(open: Boolean) {
        moreMenuOpenState = open
    }
}

internal class ScheduleVersionComposeView(
    context: Context,
    version: String,
    initialPalette: ScheduleTextPalette
) : FrameLayout(context) {
    private var palette by mutableStateOf(initialPalette)

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        addView(
            composeHostView(context) {
                val haloRadius = with(LocalDensity.current) {
                    (if (palette.highContrast) 1.4.dp else 1.1.dp).toPx()
                }
                BasicText(
                    text = version,
                    style = TextStyle(
                        color = Color(palette.secondary),
                        fontSize = 10.sp,
                        fontWeight = if (palette.adaptive) FontWeight.Bold else FontWeight.Normal,
                        shadow = if (palette.adaptive) {
                            Shadow(Color(palette.halo), Offset.Zero, haloRadius)
                        } else {
                            null
                        }
                    ),
                    maxLines = 1
                )
            },
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        )
    }

    fun updatePalette(value: ScheduleTextPalette) {
        palette = value
    }
}

@androidx.compose.runtime.Composable
private fun AdaptiveHeaderText(
    text: String,
    maxSizeSp: Float,
    minSizeSp: Float,
    color: Color,
    weight: FontWeight,
    shadow: Shadow?,
    modifier: Modifier = Modifier
) {
    var resolvedSize by remember(text, maxSizeSp, minSizeSp) { mutableStateOf(maxSizeSp) }
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = resolvedSize.sp,
            fontWeight = weight,
            shadow = shadow
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && resolvedSize > minSizeSp) {
                resolvedSize = (resolvedSize - 1f).coerceAtLeast(minSizeSp)
            }
        }
    )
}

@androidx.compose.runtime.Composable
private fun HeaderIconButton(
    iconRes: Int,
    description: String,
    widthDp: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    hasWallpaper: Boolean = false,
    alpha: Float = 1f,
    onClick: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val iconColor = when {
        themeColors.isMaterialDesign && hasWallpaper -> themeColors.material.onSurface
        themeColors.isMaterialDesign -> themeColors.material.onSurfaceVariant
        else -> themeColors.accent
    }
    Box(
        modifier = modifier
            .size(widthDp.dp, 44.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .then(
                    if (themeColors.isMaterialDesign && hasWallpaper) {
                        Modifier.background(
                            themeColors.material.surfaceContainerHigh.copy(alpha = 0.86f),
                            CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (themeColors.isMaterialDesign) {
                        Modifier.materialRippleClickable(
                            enabled = enabled,
                            rippleColor = iconColor,
                            role = Role.Button,
                            onClick = onClick
                        )
                    } else {
                        Modifier.clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = description,
                modifier = Modifier.size(if (themeColors.isMaterialDesign) 21.dp else 20.dp),
                colorFilter = ColorFilter.tint(iconColor),
                alpha = alpha
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun HeaderCapsuleIconButton(
    iconRes: Int,
    description: String,
    tint: Color,
    accentColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    alpha: Float = 1f,
    onPressChanged: (Boolean) -> Unit = {},
    onClick: () -> Unit
) {
    val isDark = CampusComposeTheme.colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(pressed) {
        onPressChanged(pressed)
    }
    var tapHighlight by remember { mutableStateOf(false) }
    LaunchedEffect(tapHighlight) {
        if (tapHighlight) {
            delay(280L)
            tapHighlight = false
        }
    }
    val highlighted = active || ((pressed || tapHighlight) && enabled)
    val scale by animateFloatAsState(
        targetValue = if (pressed || active) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "headerCapsuleIconScale"
    )
    val resolvedTint by animateColorAsState(
        targetValue = if (highlighted) accentColor else tint,
        animationSpec = tween(140),
        label = "headerCapsuleTint"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0f,
        animationSpec = tween(150),
        label = "headerCapsulePillAlpha"
    )
    Box(
        modifier = modifier
            .size(40.dp, 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    tapHighlight = true
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (pillAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 34.dp)
                    .clip(Capsule())
                    .background(
                        (if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.07f))
                            .copy(alpha = (if (isDark) 0.16f else 0.07f) * pillAlpha),
                        Capsule()
                    )
                    .background(
                        accentColor.copy(alpha = (if (isDark) 0.12f else 0.09f) * pillAlpha),
                        Capsule()
                    )
            )
        }
        Image(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(resolvedTint),
            alpha = alpha
        )
    }
}
