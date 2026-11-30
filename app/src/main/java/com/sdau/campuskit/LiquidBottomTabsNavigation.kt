package com.sdau.campuskit

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.RuntimeShader
import com.kyant.backdrop.asComposeShader
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRuntimeShaderSupported
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign

internal fun createCampusLiquidBottomTabsView(
    context: Context,
    initialIndex: Int,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    hasTrailingAction: Boolean = true,
    onTabSelected: (Int, View) -> Unit
): CampusLiquidBottomTabsView = CampusLiquidBottomTabsView(
    context = context,
    initialIndex = initialIndex,
    pageBackgroundBitmap = pageBackgroundBitmap,
    pageBackgroundScrim = pageBackgroundScrim,
    hasTrailingAction = hasTrailingAction,
    onTabSelected = onTabSelected
)

internal class CampusLiquidBottomTabsView(
    context: Context,
    initialIndex: Int,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    private val hasTrailingAction: Boolean = true,
    private val onTabSelected: (Int, View) -> Unit
) : FrameLayout(context) {
    private var backgroundBitmapState by mutableStateOf(pageBackgroundBitmap)
    private var backgroundScrimState by mutableIntStateOf(pageBackgroundScrim)
    private var backgroundCropState by mutableStateOf<BackgroundCropSpec?>(null)
    private var selectedIndexState by mutableIntStateOf(initialIndex.coerceIn(0, 3))
    private var compactModeState by mutableStateOf(false)
    private var reselectPulseTokenState by mutableIntStateOf(0)

    init {
        clipChildren = false
        clipToPadding = false
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val composeView = ComposeView(context).apply {
            clipChildren = false
            clipToPadding = false
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setCampusContent {
                val themeColors = CampusComposeTheme.colors
                if (themeColors.isMaterialDesign) {
                    MaterialBottomNavigationBar(
                        selectedIndex = selectedIndexState,
                        onTabSelected = { index ->
                            selectedIndexState = index
                            post {
                                onTabSelected(index, this@CampusLiquidBottomTabsView)
                            }
                        }
                    )
                    return@setCampusContent
                }
                var hostOffsetInPage by remember { mutableStateOf(Offset.Zero) }
                var pageSize by remember { mutableStateOf(IntSize.Zero) }
                val pageBackgroundBitmap = backgroundBitmapState
                val pageBackgroundScrim = backgroundScrimState
                val pageBackgroundCrop = backgroundCropState
                val backgroundImage = remember(pageBackgroundBitmap) {
                    pageBackgroundBitmap?.asImageBitmap()
                }
                val backdrop = remember(
                    hostOffsetInPage,
                    pageSize,
                    backgroundImage,
                    pageBackgroundScrim,
                    pageBackgroundCrop,
                    themeColors.isDark
                ) {
                    SilkyPageGradientBackdrop(
                        hostOffsetInPage = hostOffsetInPage,
                        pageSize = pageSize,
                        pageBackgroundImage = backgroundImage,
                        pageBackgroundScrim = Color(pageBackgroundScrim),
                        pageBackgroundCrop = pageBackgroundCrop,
                        gradientColors = smoothGradientSamples(themeColors.pageGradient)
                    )
                }

                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned {
                            val page = this@CampusLiquidBottomTabsView.parent as? View
                                ?: return@onGloballyPositioned
                            val hostLocation = IntArray(2)
                            val pageLocation = IntArray(2)
                            this@CampusLiquidBottomTabsView.getLocationInWindow(hostLocation)
                            page.getLocationInWindow(pageLocation)
                            val nextOffset = Offset(
                                (hostLocation[0] - pageLocation[0]).toFloat(),
                                (hostLocation[1] - pageLocation[1]).toFloat()
                            )
                            val nextSize = IntSize(page.width, page.height)
                            if (hostOffsetInPage != nextOffset) hostOffsetInPage = nextOffset
                            if (pageSize != nextSize) pageSize = nextSize
                        },
                    contentAlignment = Alignment.BottomStart
                ) {
                    val barHeight = 64.dp
                    val indicatorHeight = 56.dp
                    val trailingCircleSize = 64.dp
                    val trailingGap = 12.dp
                    val fullCapsuleWidth = if (hasTrailingAction) {
                        (maxWidth - 20.dp * 2 - trailingGap - trailingCircleSize)
                            .coerceIn(240.dp, 292.dp)
                    } else {
                        (maxWidth - 28.dp * 2).coerceIn(240.dp, 296.dp)
                    }
                    val sideMargin = if (hasTrailingAction) {
                        ((maxWidth - (fullCapsuleWidth + trailingGap + trailingCircleSize)) / 2f)
                            .coerceAtLeast(16.dp)
                    } else {
                        ((maxWidth - fullCapsuleWidth) / 2f).coerceAtLeast(20.dp)
                    }
                    val compactLeftMargin = sideMargin.coerceAtMost(20.dp)
                    val maxSafeCompactWidth = (
                        maxWidth -
                            (sideMargin + trailingCircleSize / 2f) -
                            84.dp -
                            23.dp -
                            compactLeftMargin -
                            10.dp
                        ).coerceAtLeast(168.dp)
                    val compactCapsuleWidth = minOf(220.dp, maxSafeCompactWidth)
                    val compactTabWidth = (compactCapsuleWidth - 8.dp) / 4f
                    // 保持与未展开态（56/71 ≈ 0.78）一致的扁胶囊宽高比，避免展开后变成正圆大球挤占相邻图标。
                    val compactIndicatorHeight = minOf(44.dp, compactTabWidth * 0.78f)
                    val compactBarHeight = compactIndicatorHeight + 8.dp
                    // 收起（弧形菜单展开）：先让左侧快速收缩让位；
                    // 展开（弧形菜单褪去）：等待弧形气泡收起后再流畅展开详细栏。
                    val compactTarget = if (compactModeState && hasTrailingAction) 1f else 0f
                    val compactProgress by animateFloatAsState(
                        targetValue = compactTarget,
                        animationSpec = tween(
                            durationMillis = if (compactTarget > 0.5f) 240 else 320,
                            delayMillis = if (compactTarget > 0.5f) 0 else 130,
                            easing = FastOutSlowInEasing
                        ),
                        label = "bottomTabsCompact"
                    )
                    val animatedWidth = androidx.compose.ui.unit.lerp(
                        fullCapsuleWidth,
                        compactCapsuleWidth,
                        compactProgress
                    )
                    val animatedBarHeight = androidx.compose.ui.unit.lerp(
                        barHeight,
                        compactBarHeight,
                        compactProgress
                    )
                    val animatedIndicatorHeight = androidx.compose.ui.unit.lerp(
                        indicatorHeight,
                        compactIndicatorHeight,
                        compactProgress
                    )
                    val animatedStartPadding = androidx.compose.ui.unit.lerp(
                        sideMargin,
                        compactLeftMargin,
                        compactProgress
                    )
                    val animatedBottomPadding = 16.dp + (barHeight - animatedBarHeight) / 2f
                    val iconSize = androidx.compose.ui.unit.lerp(22.dp, 20.dp, compactProgress)
                    val labelAlpha = (1f - compactProgress * 2.2f).coerceIn(0f, 1f)
                    val labelHeight = androidx.compose.ui.unit.lerp(15.dp, 0.dp, compactProgress)

                    val labels = remember { listOf("课表", "考试", "成绩", "空教室") }
                    val tabTextColor = if (themeColors.isDark) {
                        Color.White.copy(alpha = 0.94f)
                    } else {
                        themeColors.primaryText
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = animatedStartPadding, bottom = animatedBottomPadding),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        LiquidBottomTabs(
                            selectedTabIndex = { selectedIndexState },
                            onTabSelected = { index ->
                                selectedIndexState = index
                                post {
                                    onTabSelected(index, this@CampusLiquidBottomTabsView)
                                }
                            },
                            backdrop = backdrop,
                            tabsCount = 4,
                            containerHeight = animatedBarHeight,
                            indicatorHeight = animatedIndicatorHeight,
                            reselectPulseToken = reselectPulseTokenState,
                            pressedScale = 78f / 56f,
                            contentPressedScale = 1.2f,
                            indicatorLensHorizontal = 10.dp,
                            indicatorLensVertical = 14.dp,
                            indicatorChromaticAberration = true,
                            indicatorShadowEnabled = true,
                            indicatorInset = 0.dp,
                            indicatorOutset = 0.dp,
                            referenceStyle = false,
                            containerSurfaceAlpha = if (themeColors.isDark) 0.40f else 0.36f,
                            restingIndicatorAlpha = if (themeColors.isDark) 0.12f else 0.10f,
                            modifier = Modifier
                                .width(animatedWidth)
                                .height(animatedBarHeight)
                        ) {
                            labels.forEachIndexed { index, label ->
                                LiquidBottomTab(
                                    onClick = {
                                        if (selectedIndexState == index) {
                                            reselectPulseTokenState += 1
                                            onTabSelected(index, this@CampusLiquidBottomTabsView)
                                        } else {
                                            selectedIndexState = index
                                        }
                                    }
                                ) {
                                    LegacyNavigationIcon(
                                        index = index,
                                        color = tabTextColor,
                                        iconSize = iconSize
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(labelHeight)
                                            .graphicsLayer { alpha = labelAlpha },
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        BasicText(
                                            text = label,
                                            style = TextStyle(
                                                color = tabTextColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        addView(composeView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun setCompactMode(compact: Boolean) {
        if (compactModeState == compact) return
        compactModeState = compact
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

    fun setSelectedIndex(index: Int) {
        selectedIndexState = index.coerceIn(0, 3)
    }
}

internal fun createCampusRadialSwitcherView(
    context: Context,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    onInteractionChanged: (Boolean) -> Unit = {},
    onAnchorLongPress10s: () -> Unit = {},
    onActionSelected: (CampusRadialQuickAction) -> Unit
): CampusRadialSwitcherView = CampusRadialSwitcherView(
    context = context,
    pageBackgroundBitmap = pageBackgroundBitmap,
    pageBackgroundScrim = pageBackgroundScrim,
    onInteractionChanged = onInteractionChanged,
    onAnchorLongPress10s = onAnchorLongPress10s,
    onActionSelected = onActionSelected
)

internal enum class CampusRadialQuickAction {
    TRAINING_PLAN,
    LIBRARY_RESERVATION,
    SMART_LOCK
}

/**
 * An overlay-only radial page switcher. The Android host deliberately ignores
 * pointer downs outside the collapsed anchor, so the transparent part of this
 * view never steals touches from the schedule or the existing bottom tabs.
 */
internal class CampusRadialSwitcherView(
    context: Context,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    private val onInteractionChanged: (Boolean) -> Unit,
    private val onAnchorLongPress10s: () -> Unit = {},
    private val onActionSelected: (CampusRadialQuickAction) -> Unit
) : FrameLayout(context) {
    private var backgroundBitmapState by mutableStateOf(pageBackgroundBitmap)
    private var backgroundScrimState by mutableIntStateOf(pageBackgroundScrim)
    private var backgroundCropState by mutableStateOf<BackgroundCropSpec?>(null)
    private var radialGestureActive = false
    private var radialMenuExpanded by mutableStateOf(false)
    private var collapseTriggerState by mutableIntStateOf(0)
    private var interactionVisible = false

    private val anchorDiameterPx: Float
        get() = (if (CampusThemeController.isMaterialDesign) 56f else 64f) * resources.displayMetrics.density
    private val anchorRightMarginPx: Float
        get() {
            val density = resources.displayMetrics.density
            if (CampusThemeController.isMaterialDesign) return 16f * density
            val parentWidthDp = ((parent as? View)?.width?.takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels) / density
            val capsuleW = (parentWidthDp - 40f - 12f - 64f).coerceIn(240f, 292f)
            return (((parentWidthDp - (capsuleW + 12f + 64f)) / 2f).coerceAtLeast(16f)) * density
        }
    private val anchorBottomMarginPx: Float
        get() = 16f * resources.displayMetrics.density

    fun collapseIfExpanded() {
        if (!radialMenuExpanded) return
        collapseTriggerState += 1
    }

    init {
        clipChildren = false
        clipToPadding = false
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val composeView = ComposeView(context).apply {
            clipChildren = false
            clipToPadding = false
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setCampusContent {
                val themeColors = CampusComposeTheme.colors
                if (themeColors.isMaterialDesign) {
                    MaterialSpeedDialFab(
                        expanded = radialMenuExpanded,
                        onExpandedChange = { next ->
                            radialMenuExpanded = next
                            updateInteractionVisible(next)
                        },
                        onActionSelected = { action ->
                            radialMenuExpanded = false
                            updateInteractionVisible(false)
                            onActionSelected(action)
                        }
                    )
                    return@setCampusContent
                }
                val density = LocalDensity.current
                var hostOffsetInPage by remember { mutableStateOf(Offset.Zero) }
                var pageSize by remember { mutableStateOf(IntSize.Zero) }
                val radialAnimationScope = rememberCoroutineScope()
                val releasedExpansion = remember { Animatable(0f) }
                var radialDragging by remember { mutableStateOf(false) }
                var dragExpansion by remember { mutableFloatStateOf(0f) }
                var gestureStartPosition by remember { mutableStateOf(Offset.Zero) }
                var gestureStartedExpanded by remember { mutableStateOf(false) }
                var radialAutoCloseToken by remember { mutableIntStateOf(0) }
                var hoveredAction by remember {
                    mutableStateOf<CampusRadialQuickAction?>(null)
                }
                val expansionProgress = if (radialDragging) {
                    dragExpansion
                } else {
                    releasedExpansion.value
                }
                val anchorAlpha = 1f
                LaunchedEffect(Unit) {
                    // Start the idle countdown only once a drag has actually finished.  Using
                    // a state flow (rather than a single effect keyed only to "expanded")
                    // makes every new touch cancel and restart the countdown reliably.
                    snapshotFlow {
                        Triple(radialMenuExpanded, radialDragging, radialAutoCloseToken)
                    }.collectLatest { (expanded, dragging, token) ->
                        if (!expanded || dragging) return@collectLatest
                        delay(5_500L)
                        if (
                            radialMenuExpanded &&
                            !radialDragging &&
                            radialAutoCloseToken == token
                        ) {
                            hoveredAction = null
                            radialMenuExpanded = false
                            updateInteractionVisible(false)
                            radialAnimationScope.launch {
                                releasedExpansion.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = 320,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                    }
                }
                LaunchedEffect(collapseTriggerState) {
                    if (collapseTriggerState <= 0) return@LaunchedEffect
                    if (!radialMenuExpanded && releasedExpansion.value <= 0.01f) return@LaunchedEffect
                    hoveredAction = null
                    radialDragging = false
                    radialMenuExpanded = false
                    updateInteractionVisible(false)
                    releasedExpansion.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 280,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
                val pageBackgroundBitmap = backgroundBitmapState
                val pageBackgroundScrim = backgroundScrimState
                val pageBackgroundCrop = backgroundCropState
                val backgroundImage = remember(pageBackgroundBitmap) {
                    pageBackgroundBitmap?.asImageBitmap()
                }
                val backdrop = remember(
                    hostOffsetInPage,
                    pageSize,
                    backgroundImage,
                    pageBackgroundScrim,
                    pageBackgroundCrop,
                    themeColors.isDark
                ) {
                    SilkyPageGradientBackdrop(
                        hostOffsetInPage = hostOffsetInPage,
                        pageSize = pageSize,
                        pageBackgroundImage = backgroundImage,
                        pageBackgroundScrim = Color(pageBackgroundScrim),
                        pageBackgroundCrop = pageBackgroundCrop,
                        gradientColors = smoothGradientSamples(themeColors.pageGradient)
                    )
                }

                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned {
                            val page = this@CampusRadialSwitcherView.parent as? View
                                ?: return@onGloballyPositioned
                            val hostLocation = IntArray(2)
                            val pageLocation = IntArray(2)
                            this@CampusRadialSwitcherView.getLocationInWindow(hostLocation)
                            page.getLocationInWindow(pageLocation)
                            val nextOffset = Offset(
                                (hostLocation[0] - pageLocation[0]).toFloat(),
                                (hostLocation[1] - pageLocation[1]).toFloat()
                            )
                            val nextSize = IntSize(page.width, page.height)
                            if (hostOffsetInPage != nextOffset) hostOffsetInPage = nextOffset
                            if (pageSize != nextSize) pageSize = nextSize
                        }
                ) {
                    val anchorDiameter = 64.dp
                    val targetDiameter = 46.dp
                    // The liquid lens grows while highlighted. Keep a generous, non-clipped
                    // drawing box around both the anchor and targets so a fast swipe cannot
                    // turn their circular edges into straight clipped lines.
                    val anchorContainerDiameter = 96.dp
                    val targetContainerDiameter = 76.dp
                    val pageWidthDp = ((pageSize.width.takeIf { it > 0 }
                        ?: resources.displayMetrics.widthPixels) / density.density)
                    val capsuleW = (pageWidthDp - 40f - 12f - 64f).coerceIn(240f, 292f)
                    val rightMarginDp = ((pageWidthDp - (capsuleW + 12f + 64f)) / 2f)
                        .coerceAtLeast(16f).dp
                    val bottomMarginDp = 16.dp
                    val widthPx = constraints.maxWidth.toFloat()
                    val heightPx = constraints.maxHeight.toFloat()
                    val anchorRadiusPx = with(density) { anchorDiameter.toPx() / 2f }
                    val targetRadiusPx = with(density) { targetDiameter.toPx() / 2f }
                    val anchorContainerRadiusPx = with(density) {
                        anchorContainerDiameter.toPx() / 2f
                    }
                    val targetContainerRadiusPx = with(density) {
                        targetContainerDiameter.toPx() / 2f
                    }
                    val rightMarginPx = with(density) { rightMarginDp.toPx() }
                    val bottomMarginPx = with(density) { bottomMarginDp.toPx() }
                    val revealStartPx = with(density) { 10.dp.toPx() }
                    val revealEndPx = with(density) { 74.dp.toPx() }
                    val tapSlopPx = with(density) { 12.dp.toPx() }
                    val anchorCenter = Offset(
                        widthPx - rightMarginPx - anchorRadiusPx,
                        heightPx - bottomMarginPx - anchorRadiusPx
                    )
                    val expandTowardLeft = pageSize.width <= 0 ||
                        hostOffsetInPage.x + widthPx / 2f >= pageSize.width / 2f
                    val horizontalDirection = if (expandTowardLeft) -1f else 1f
                    val targetActions = remember {
                        listOf(
                            CampusRadialQuickAction.TRAINING_PLAN,
                            CampusRadialQuickAction.LIBRARY_RESERVATION,
                            CampusRadialQuickAction.SMART_LOCK
                        )
                    }
                    val radialOffsetsDp = remember {
                        // 三个 46dp 气泡按 90°/45°/0° 均匀排布在半径 84dp 的弧上，
                        // 相邻中心距约 64dp，舒展且互不重叠。
                        listOf(
                            Offset(0f, -84f),
                            Offset(59.4f, -59.4f),
                            Offset(84f, 0f)
                        )
                    }
                    val fullTargetCenters = targetActions.mapIndexed { slot, _ ->
                        val offset = radialOffsetsDp[slot]
                        Offset(
                            anchorCenter.x + with(density) { offset.x.dp.toPx() } * horizontalDirection,
                            anchorCenter.y + with(density) { offset.y.dp.toPx() }
                        )
                    }
                    fun targetAt(position: Offset): CampusRadialQuickAction? {
                        var closestAction: CampusRadialQuickAction? = null
                        var closestDistance = Float.MAX_VALUE
                        fullTargetCenters.forEachIndexed { slot, center ->
                            val distance = hypot(position.x - center.x, position.y - center.y)
                            if (distance <= targetRadiusPx * 1.34f && distance < closestDistance) {
                                closestDistance = distance
                                closestAction = targetActions[slot]
                            }
                        }
                        return closestAction
                    }

                    val latestOnAnchorLongPress10s by rememberUpdatedState(onAnchorLongPress10s)
                    var anchorLongPressJob by remember { mutableStateOf<Job?>(null) }
                    var longPressConsumed by remember { mutableStateOf(false) }
                    DisposableEffect(Unit) {
                        onDispose {
                            anchorLongPressJob?.cancel()
                            anchorLongPressJob = null
                        }
                    }

                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(anchorCenter, horizontalDirection, radialMenuExpanded) {
                                inspectDragGestures(
                                    onDragStart = { down ->
                                        anchorLongPressJob?.cancel()
                                        anchorLongPressJob = null
                                        longPressConsumed = false
                                        val startedOnAnchor = hypot(
                                            down.position.x - anchorCenter.x,
                                            down.position.y - anchorCenter.y
                                        ) <= anchorContainerRadiusPx * 1.15f
                                        updateInteractionVisible(true)
                                        gestureStartPosition = down.position
                                        gestureStartedExpanded = radialMenuExpanded
                                        if (gestureStartedExpanded) radialAutoCloseToken += 1
                                        radialDragging = true
                                        dragExpansion = if (radialMenuExpanded) 1f else 0f
                                        hoveredAction = if (radialMenuExpanded) {
                                            targetAt(down.position)
                                        } else {
                                            null
                                        }
                                        radialAnimationScope.launch {
                                            releasedExpansion.stop()
                                            releasedExpansion.snapTo(
                                                if (gestureStartedExpanded) 1f else 0f
                                            )
                                        }
                                        if (startedOnAnchor) {
                                            anchorLongPressJob = radialAnimationScope.launch {
                                                delay(10_000L)
                                                longPressConsumed = true
                                                hoveredAction = null
                                                radialDragging = false
                                                radialMenuExpanded = false
                                                updateInteractionVisible(false)
                                                releasedExpansion.snapTo(0f)
                                                this@CampusRadialSwitcherView.performHapticFeedback(
                                                    HapticFeedbackConstants.LONG_PRESS
                                                )
                                                latestOnAnchorLongPress10s()
                                            }
                                        }
                                    },
                                    onDragEnd = { change ->
                                        anchorLongPressJob?.cancel()
                                        anchorLongPressJob = null
                                        if (longPressConsumed) {
                                            longPressConsumed = false
                                            return@inspectDragGestures
                                        }
                                        val gestureDistance = hypot(
                                            change.position.x - gestureStartPosition.x,
                                            change.position.y - gestureStartPosition.y
                                        )
                                        val progressAtRelease = dragExpansion
                                        val isTap = gestureDistance <= tapSlopPx
                                        val releaseDistanceFromAnchor = hypot(
                                            change.position.x - anchorCenter.x,
                                            change.position.y - anchorCenter.y
                                        )
                                        val tappedAnchor = isTap && hypot(
                                            change.position.x - anchorCenter.x,
                                            change.position.y - anchorCenter.y
                                        ) <= anchorContainerRadiusPx * 1.1f
                                        val selected = when {
                                            gestureStartedExpanded -> targetAt(change.position)
                                            progressAtRelease >= 0.72f -> targetAt(change.position)
                                            else -> null
                                        }
                                        hoveredAction = null
                                        if (tappedAnchor) {
                                            radialDragging = false
                                            if (gestureStartedExpanded) {
                                                // A second tap on an opened gear closes the menu.
                                                radialMenuExpanded = false
                                                updateInteractionVisible(false)
                                                radialAnimationScope.launch {
                                                    releasedExpansion.snapTo(progressAtRelease)
                                                    releasedExpansion.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = tween(
                                                            durationMillis = 300,
                                                            easing = FastOutSlowInEasing
                                                        )
                                                    )
                                                }
                                            } else {
                                                // Tapping the docked button immediately expands.
                                                radialMenuExpanded = true
                                                radialAutoCloseToken += 1
                                                radialAnimationScope.launch {
                                                    releasedExpansion.snapTo(progressAtRelease)
                                                    releasedExpansion.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = 420,
                                                            easing = FastOutSlowInEasing
                                                        )
                                                    )
                                                }
                                            }
                                            return@inspectDragGestures
                                        }
                                        // Once the secondary menu is visible, avoid treating a
                                        // fast pass between bubbles as an instruction to close.
                                        // Closing by drag is explicit: the finger must come back
                                        // inside the primary gear's safe hit area. This also
                                        // prevents a quick inward flick from being interpreted as
                                        // another request to settle at the fully expanded state.
                                        val returnedToAnchor = gestureStartedExpanded &&
                                            releaseDistanceFromAnchor <=
                                            anchorContainerRadiusPx * 1.15f
                                        val keepExpanded = selected == null && when {
                                            gestureStartedExpanded -> !returnedToAnchor
                                            else -> progressAtRelease >= 0.72f
                                        }
                                        if (keepExpanded) {
                                            radialDragging = false
                                            radialMenuExpanded = true
                                            radialAutoCloseToken += 1
                                            radialAnimationScope.launch {
                                                releasedExpansion.snapTo(progressAtRelease)
                                                releasedExpansion.animateTo(
                                                    targetValue = 1f,
                                                    // A deliberately slower settle makes a
                                                    // full outward swipe feel like the bubbles
                                                    // are floating into place instead of snapping.
                                                    animationSpec = tween(
                                                        durationMillis = 420,
                                                        easing = FastOutSlowInEasing
                                                    )
                                                )
                                            }
                                        } else {
                                            radialDragging = false
                                            radialMenuExpanded = false
                                            updateInteractionVisible(false)
                                            radialAnimationScope.launch {
                                                releasedExpansion.snapTo(progressAtRelease)
                                                releasedExpansion.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(
                                                        durationMillis = 300,
                                                        easing = FastOutSlowInEasing
                                                    )
                                                )
                                            }
                                            if (selected != null) {
                                                onActionSelected(selected)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        anchorLongPressJob?.cancel()
                                        anchorLongPressJob = null
                                        if (longPressConsumed) {
                                            longPressConsumed = false
                                            return@inspectDragGestures
                                        }
                                        val progressAtCancel = dragExpansion
                                        hoveredAction = null
                                        radialDragging = false
                                        radialMenuExpanded = false
                                        updateInteractionVisible(false)
                                        radialAnimationScope.launch {
                                            releasedExpansion.snapTo(progressAtCancel)
                                            releasedExpansion.animateTo(
                                                targetValue = 0f,
                                                animationSpec = tween(
                                                    durationMillis = 300,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (longPressConsumed) return@inspectDragGestures
                                        val gestureDistance = hypot(
                                            change.position.x - gestureStartPosition.x,
                                            change.position.y - gestureStartPosition.y
                                        )
                                        val distanceFromAnchor = hypot(
                                            change.position.x - anchorCenter.x,
                                            change.position.y - anchorCenter.y
                                        )
                                        dragExpansion = if (gestureStartedExpanded) {
                                            ((distanceFromAnchor - revealStartPx) /
                                                (revealEndPx - revealStartPx))
                                                .coerceIn(0f, 1f)
                                        } else {
                                            ((gestureDistance - revealStartPx) /
                                                (revealEndPx - revealStartPx))
                                                .coerceIn(0f, 1f)
                                        }
                                        if (distanceFromAnchor > anchorContainerRadiusPx * 1.25f || dragExpansion >= 0.35f) {
                                            anchorLongPressJob?.cancel()
                                            anchorLongPressJob = null
                                        }
                                        hoveredAction = if (dragExpansion >= 0.68f) {
                                            targetAt(change.position)
                                        } else {
                                            null
                                        }
                                    }
                                )
                            }
                    ) {
                        targetActions.forEachIndexed { slot, action ->
                            val offset = radialOffsetsDp[slot]
                            val center = Offset(
                                anchorCenter.x + with(density) { offset.x.dp.toPx() } *
                                    horizontalDirection * expansionProgress,
                                anchorCenter.y + with(density) { offset.y.dp.toPx() } *
                                    expansionProgress
                            )
                            RadialLiquidBubble(
                                iconRes = when (action) {
                                    CampusRadialQuickAction.TRAINING_PLAN -> R.drawable.ic_training_plan
                                    CampusRadialQuickAction.LIBRARY_RESERVATION -> R.drawable.ic_radial_library
                                    CampusRadialQuickAction.SMART_LOCK -> R.drawable.ic_radial_smart_lock
                                },
                                backdrop = backdrop,
                                highlighted = hoveredAction == action,
                                accentIcon = hoveredAction == action,
                                bubbleDiameter = targetDiameter,
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (center.x - targetContainerRadiusPx).roundToInt(),
                                            (center.y - targetContainerRadiusPx).roundToInt()
                                        )
                                    }
                                    .size(targetContainerDiameter)
                                    .alpha(expansionProgress)
                            )
                        }
                        RadialLiquidBubble(
                            iconRes = R.drawable.ic_radial_settings,
                            backdrop = backdrop,
                            highlighted = expansionProgress > 0.04f,
                            accentIcon = expansionProgress > 0.04f,
                            bubbleDiameter = anchorDiameter,
                            iconSizeDp = 25.dp,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (anchorCenter.x - anchorContainerRadiusPx).roundToInt(),
                                        (anchorCenter.y - anchorContainerRadiusPx).roundToInt()
                                    )
                                }
                                .size(anchorContainerDiameter)
                                .alpha(anchorAlpha)
                        )
                    }
                }
            }
        }
        addView(composeView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            val radius = anchorDiameterPx / 2f
            val centerX = if (CampusThemeController.isMaterialDesign) {
                width - radius
            } else {
                width - anchorRightMarginPx - radius
            }
            val centerY = if (CampusThemeController.isMaterialDesign) {
                height - radius
            } else {
                height - anchorBottomMarginPx - radius
            }
            radialGestureActive = radialMenuExpanded ||
                hypot(event.x - centerX, event.y - centerY) <= radius * 1.15f
            if (!radialGestureActive) return false
        }
        if (!radialGestureActive) return false
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            radialGestureActive = false
        }
        return handled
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

    override fun onDetachedFromWindow() {
        updateInteractionVisible(false)
        super.onDetachedFromWindow()
    }

    private fun updateInteractionVisible(visible: Boolean) {
        if (interactionVisible == visible) return
        interactionVisible = visible
        onInteractionChanged(visible)
    }
}

@Composable
private fun RadialLiquidBubble(
    iconRes: Int,
    backdrop: Backdrop,
    highlighted: Boolean,
    accentIcon: Boolean,
    bubbleDiameter: Dp,
    iconSizeDp: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    val themeColors = CampusComposeTheme.colors
    val visualDiameter by animateDpAsState(
        targetValue = bubbleDiameter * if (highlighted) 1.16f else 1f,
        // No overshoot: overshooting a circular host is what made the edge look clipped
        // during a very fast pass over a radial item.
        animationSpec = spring(dampingRatio = 1f, stiffness = 520f),
        label = "radialSwitcherBubbleDiameter"
    )
    Box(
        modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
            .size(visualDiameter)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(if (highlighted) 10.dp.toPx() else 8.dp.toPx())
                    lens(
                        if (highlighted) 20.dp.toPx() else 14.dp.toPx(),
                        if (highlighted) 30.dp.toPx() else 24.dp.toPx(),
                        chromaticAberration = true
                    )
                },
                highlight = {
                    Highlight.Default.copy(
                        alpha = if (highlighted) {
                            if (themeColors.isDark) 0.72f else 0.92f
                        } else {
                            if (themeColors.isDark) 0.45f else 0.72f
                        }
                    )
                },
                shadow = {
                    Shadow(
                        radius = 12.dp,
                        color = Color.Black.copy(alpha = if (themeColors.isDark) 0.28f else 0.10f)
                    )
                },
                innerShadow = {
                    InnerShadow(
                        radius = if (highlighted) 7.dp else 4.dp,
                        alpha = if (highlighted) 0.52f else 0.20f
                    )
                },
                onDrawSurface = {
                    drawRect(
                        when {
                            highlighted -> themeColors.glassStrongSurface
                            themeColors.isDark -> Color(0xFF121212).copy(alpha = 0.40f)
                            else -> Color(0xFFFAFAFA).copy(alpha = 0.36f)
                        }
                    )
                }
            )
            .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(if (highlighted) iconSizeDp + 2.dp else iconSizeDp),
                colorFilter = ColorFilter.tint(
                    when {
                        accentIcon -> themeColors.accent
                        themeColors.isDark -> Color.White.copy(alpha = 0.94f)
                        else -> themeColors.primaryText
                    }
                )
            )
        }
    }
}

internal fun createLoginLiquidModeToggleView(
    context: Context,
    initialIndex: Int,
    onTabSelected: (Int) -> Unit,
    onPositionDragged: (Float) -> Unit,
    onDragFinished: (Float, Float) -> Unit
): LoginLiquidModeToggleView = LoginLiquidModeToggleView(
    context = context,
    initialIndex = initialIndex,
    onTabSelected = onTabSelected,
    onPositionDragged = onPositionDragged,
    onDragFinished = onDragFinished
)

internal class LoginLiquidModeToggleView(
    context: Context,
    initialIndex: Int,
    private val onTabSelected: (Int) -> Unit,
    private val onPositionDragged: (Float) -> Unit,
    private val onDragFinished: (Float, Float) -> Unit
) : FrameLayout(context) {
    private var positionState by mutableFloatStateOf(initialIndex.toFloat())
    private var selectedIndexState by mutableIntStateOf(initialIndex)

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false
        addView(
            ComposeView(context).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                clipChildren = false
                clipToPadding = false
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setCampusContent {
                    val themeColors = CampusComposeTheme.colors
                    if (themeColors.isMaterialDesign) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MaterialSegmentedControl(
                                options = listOf(0 to "个人课表", 1 to "全校课表"),
                                selected = selectedIndexState,
                                onSelect = { index ->
                                    selectedIndexState = index
                                    onTabSelected(index)
                                },
                                height = 46.dp
                            )
                        }
                        return@setCampusContent
                    }
                    val backdrop = rememberCanvasBackdrop {
                        // 登录页没有独立的页面位图，使用所在卡片的底色作为真实折射源。
                        drawRect(themeColors.surface)
                    }
                    LiquidBottomTabs(
                        selectedTabIndex = { selectedIndexState },
                        onTabSelected = { index ->
                            selectedIndexState = index
                            onTabSelected(index)
                        },
                        backdrop = backdrop,
                        tabsCount = 2,
                        containerHeight = 60.dp,
                        indicatorHeight = 52.dp,
                        externalPosition = { positionState },
                        onPositionChanged = { position ->
                            updatePosition(position)
                            onPositionDragged(position)
                        },
                        onDragFinished = onDragFinished,
                        referenceStyle = true,
                        refractContent = true,
                        pressedScale = 1.14f,
                        contentPressedScale = 1.08f,
                        indicatorLensHorizontal = 10.dp,
                        indicatorLensVertical = 14.dp,
                        indicatorChromaticAberration = true,
                        containerSurfaceAlpha = 0.40f,
                        restingIndicatorAlpha = 0.10f,
                        indicatorShadowEnabled = false,
                        containerShadowEnabled = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        LiquidBottomTab(onClick = { selectedIndexState = 0 }) {
                            LoginLiquidTabLabel("个人课表")
                        }
                        LiquidBottomTab(onClick = { selectedIndexState = 1 }) {
                            LoginLiquidTabLabel("全校课表")
                        }
                    }
                }
            },
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
    }

    fun setSelectionPosition(position: Float) {
        updatePosition(position)
    }

    private fun updatePosition(position: Float) {
        positionState = position.coerceIn(0f, 1f)
    }

    fun setSettledIndex(index: Int) {
        selectedIndexState = index.coerceIn(0, 1)
        positionState = selectedIndexState.toFloat()
    }
}

@Composable
private fun LoginLiquidTabLabel(label: String) {
    val themeColors = CampusComposeTheme.colors
    BasicText(
        text = label,
        style = TextStyle(
            color = themeColors.primaryText,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    )
}

internal class SilkyPageGradientBackdrop(
    private val hostOffsetInPage: Offset,
    private val pageSize: IntSize,
    private val pageBackgroundImage: ImageBitmap? = null,
    private val pageBackgroundScrim: Color = Color.Transparent,
    private val pageBackgroundCrop: BackgroundCropSpec? = null,
    private val gradientColors: List<Color>
) : Backdrop {
    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val targetOffsetInHost =
            if (coordinates?.isAttached == true) coordinates.positionInRoot() else Offset.Zero
        val targetOffsetInPage = hostOffsetInPage + targetOffsetInHost
        val pageWidth = pageSize.width.takeIf { it > 0 }?.toFloat() ?: size.width
        val pageHeight = pageSize.height.takeIf { it > 0 }?.toFloat() ?: size.height
        val image = pageBackgroundImage
        drawRect(
            brush = Brush.linearGradient(
                colors = gradientColors,
                start = Offset(-targetOffsetInPage.x, -targetOffsetInPage.y),
                end = Offset(
                    pageWidth - targetOffsetInPage.x,
                    pageHeight - targetOffsetInPage.y
                )
            )
        )
        if (image != null) {
            val crop = pageBackgroundCrop
            val cropLeft = (crop?.left ?: 0f) * image.width
            val cropTop = (crop?.top ?: 0f) * image.height
            val cropRight = (crop?.right ?: 1f) * image.width
            val cropBottom = (crop?.bottom ?: 1f) * image.height
            val cropWidth = (cropRight - cropLeft).coerceAtLeast(1f)
            val cropHeight = (cropBottom - cropTop).coerceAtLeast(1f)
            val cropCenterX = (cropLeft + cropRight) / 2f
            val cropCenterY = (cropTop + cropBottom) / 2f
            val scale = maxOf(
                pageWidth / cropWidth,
                pageHeight / cropHeight
            )
            val scaledWidth = image.width * scale
            val scaledHeight = image.height * scale
            val pageImageLeft = pageWidth / 2f - cropCenterX * scale
            val pageImageTop = pageHeight / 2f - cropCenterY * scale
            drawImage(
                image = image,
                dstOffset = IntOffset(
                    (pageImageLeft - targetOffsetInPage.x).fastRoundToInt(),
                    (pageImageTop - targetOffsetInPage.y).fastRoundToInt()
                ),
                dstSize = IntSize(
                    scaledWidth.fastRoundToInt().coerceAtLeast(1),
                    scaledHeight.fastRoundToInt().coerceAtLeast(1)
                )
            )
            if (pageBackgroundScrim.alpha > 0f) drawRect(pageBackgroundScrim)
        }
    }
}

private fun smoothGradientSamples(anchors: List<Color>): List<Color> = List(65) { sampleIndex ->
    val position = sampleIndex / 64f
    val lastSegment = anchors.size - 2
    val scaled = position * (anchors.size - 1)
    val segment = scaled.toInt().coerceIn(0, lastSegment)
    val t = (scaled - segment).coerceIn(0f, 1f)
    val p0 = anchors[(segment - 1).coerceAtLeast(0)]
    val p1 = anchors[segment]
    val p2 = anchors[segment + 1]
    val p3 = anchors[(segment + 2).coerceAtMost(anchors.lastIndex)]
    fun channel(a: Float, b: Float, c: Float, d: Float): Float {
        val t2 = t * t
        val t3 = t2 * t
        return (0.5f * (
            2f * b + (-a + c) * t +
                (2f * a - 5f * b + 4f * c - d) * t2 +
                (-a + 3f * b - 3f * c + d) * t3
            )).coerceIn(0f, 1f)
    }
    Color(
        red = channel(p0.red, p1.red, p2.red, p3.red),
        green = channel(p0.green, p1.green, p2.green, p3.green),
        blue = channel(p0.blue, p1.blue, p2.blue, p3.blue),
        alpha = 1f
    )
}

private val LocalLiquidBottomTabScale = staticCompositionLocalOf { { 1f } }

@Composable
internal fun RowScope.LiquidBottomTab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scale = LocalLiquidBottomTabScale.current
    Column(
        modifier
            .clip(Capsule())
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val currentScale = scale()
                scaleX = currentScale
                scaleY = currentScale
            },
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
internal fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    containerHeight: Dp,
    indicatorHeight: Dp,
    externalPosition: (() -> Float)? = null,
    onPositionChanged: ((Float) -> Unit)? = null,
    onDragFinished: ((Float, Float) -> Unit)? = null,
    referenceStyle: Boolean = false,
    refractContent: Boolean = true,
    pressedScale: Float = 78f / 56f,
    contentPressedScale: Float = 1.2f,
    indicatorLensHorizontal: Dp = 10.dp,
    indicatorLensVertical: Dp = 14.dp,
    indicatorInset: Dp = 0.dp,
    indicatorChromaticAberration: Boolean = true,
    /** 选中指示器四边凸出轨道的宽度：0 表示不凸出；>0 时指示器比轨道高出一圈并加白色外描边（主页导航玻璃珠效果）。 */
    indicatorOutset: Dp = 0.dp,
    containerSurfaceAlpha: Float? = null,
    restingIndicatorAlpha: Float = 0.10f,
    indicatorShadowEnabled: Boolean = referenceStyle,
    containerShadowEnabled: Boolean = true,
    tapSelectionEnabled: Boolean = false,
    reselectPulseToken: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val accentColor = themeColors.accent
    val containerColor = if (themeColors.isDark) {
        Color(0xFF121212).copy(
            alpha = containerSurfaceAlpha ?: 0.40f
        )
    } else {
        Color(0xFFFAFAFA).copy(
            alpha = containerSurfaceAlpha ?: 0.38f
        )
    }
    val tabsBackdrop = rememberLayerBackdrop()
    val isLtr = androidx.compose.ui.platform.LocalLayoutDirection.current == LayoutDirection.Ltr
    var tappedIndex by remember { mutableIntStateOf(-1) }
    val tapSelectionModifier = if (tapSelectionEnabled) {
        Modifier.pointerInput(tabsCount, isLtr) {
            detectTapGestures { offset ->
                val tabWidth = size.width.toFloat() / tabsCount.coerceAtLeast(1)
                val visualIndex = (offset.x / tabWidth)
                    .toInt()
                    .fastCoerceIn(0, tabsCount - 1)
                tappedIndex = if (isLtr) visualIndex else tabsCount - 1 - visualIndex
            }
        }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier.then(tapSelectionModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val horizontalInset = 4.dp
        val horizontalInsetPx = with(density) { horizontalInset.toPx() }
        val indicatorInsetPx = with(density) { indicatorInset.toPx() }
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - horizontalInsetPx * 2f) / tabsCount
        }
        val latestTabWidth by rememberUpdatedState(tabWidth)
        val tabWidthDp = with(density) { tabWidth.toDp() }
        val indicatorOutsetPx = with(density) { indicatorOutset.toPx() }
        // reference 样式指示器缩进轨道（窄一圈）；带 outset 时四边均匀凸出轨道，
        // 并横向加长形成扁长胶囊。
        val indicatorExtraWidth = with(density) { 8.dp.toPx() }
        val indicatorWidth = if (referenceStyle) {
            (tabWidthDp - indicatorInset * 2f).coerceAtLeast(0.dp)
        } else if (indicatorOutsetPx > 0f) {
            tabWidthDp + indicatorOutset * 2 + 8.dp
        } else {
            tabWidthDp
        }
        val indicatorVisualHeight = when {
            referenceStyle -> (indicatorHeight - indicatorInset * 2f).coerceAtLeast(0.dp)
            // 与左右凸出量一致：轨道可见高度基础上四边各凸 indicatorOutset。
            indicatorOutsetPx > 0f -> indicatorHeight + indicatorOutset * 2
            else -> indicatorHeight
        }
        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember(selectedTabIndex) {
            mutableIntStateOf(selectedTabIndex())
        }
        val dampedDragAnimation = remember(animationScope) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                dragValueRange = -0.10f..((tabsCount - 1).toFloat() + 0.10f),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = pressedScale,
                onDragStarted = {},
                onDragStopped = {
                    onDragFinished?.invoke(targetValue, velocity)
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    val currentTabWidth = latestTabWidth.coerceAtLeast(1f)
                    val nextValue =
                        (targetValue + dragAmount.x / currentTabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(-0.10f, (tabsCount - 1).toFloat() + 0.10f)
                    updateValue(nextValue)
                    onPositionChanged?.invoke(nextValue)
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }
        val latestSelectedTabIndex by rememberUpdatedState(selectedTabIndex)
        LaunchedEffect(Unit) {
            snapshotFlow { latestSelectedTabIndex() }.collectLatest { index ->
                currentIndex = index.fastCoerceIn(0, tabsCount - 1)
            }
        }
        LaunchedEffect(tappedIndex) {
            if (tappedIndex >= 0) {
                currentIndex = tappedIndex.fastCoerceIn(0, tabsCount - 1)
            }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }.drop(1).collectLatest { index ->
                dampedDragAnimation.animateToValue(index.toFloat())
                onTabSelected(index)
            }
        }
        LaunchedEffect(reselectPulseToken) {
            if (reselectPulseToken > 0) {
                dampedDragAnimation.pulseTap()
            }
        }
        val indicatorValueState = remember(externalPosition, dampedDragAnimation, tabsCount) {
            derivedStateOf {
                (
                    if (dampedDragAnimation.isDragging) dampedDragAnimation.value
                    else externalPosition?.invoke() ?: dampedDragAnimation.value
                    ).fastCoerceIn(0f, (tabsCount - 1).toFloat())
            }
        }
        val indicatorValue = indicatorValueState.value
        val currentIndicatorValue = rememberUpdatedState(indicatorValue)
        val interactiveHighlight = remember(animationScope, themeColors.isDark) {
            InteractiveHighlight(
                animationScope = animationScope,
                isDark = themeColors.isDark,
                position = { size, offset ->
                    val activeTabWidth = (size.width - horizontalInsetPx * 2f) / tabsCount.coerceAtLeast(1)
                    Offset(
                        if (isLtr) horizontalInsetPx +
                            (currentIndicatorValue.value + 0.5f) * activeTabWidth + panelOffset
                        else size.width - horizontalInsetPx -
                            (currentIndicatorValue.value + 0.5f) * activeTabWidth + panelOffset,
                        size.height / 2f
                    )
                }
            )
        }

        Row(
            Modifier
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(8f.dp.toPx())
                        // 保留对壁纸折射的彩虹色散边缘。
                        lens(24f.dp.toPx(), 24f.dp.toPx(), chromaticAberration = true)
                    },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = if (themeColors.isDark) 0.45f else 0.72f)
                    },
                    innerShadow = null,
                    shadow = if (containerShadowEnabled) {
                        {
                            Shadow(
                                radius = 12f.dp,
                                color = Color.Black.copy(alpha = if (themeColors.isDark) 0.28f else 0.10f)
                            )
                        }
                    } else {
                        null
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .clip(Capsule())
                .then(interactiveHighlight.modifier)
                .height(containerHeight)
                .fillMaxWidth()
                .padding(horizontal = horizontalInset, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )

        if (refractContent) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, contentPressedScale, dampedDragAnimation.pressProgress)
                }
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer { translationX = panelOffset }
                        .clip(Capsule())
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(8f.dp.toPx())
                                lens(
                                    24f.dp.toPx() * progress,
                                    24f.dp.toPx() * progress,
                                    chromaticAberration = true
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress * 0.85f)
                            },
                            shadow = null,
                            onDrawSurface = {
                                drawRect(
                                    containerColor.copy(
                                        alpha = containerColor.alpha *
                                            (1f - 0.55f * dampedDragAnimation.pressProgress)
                                    )
                                )
                            }
                        )
                        .height(indicatorHeight)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }

        val indicatorBackdrop = if (refractContent) {
            rememberCombinedBackdrop(backdrop, tabsBackdrop)
        } else {
            backdrop
        }

        Box(
            Modifier
                .graphicsLayer {
                    val baseOffset = when {
                        referenceStyle -> indicatorInsetPx
                        indicatorOutsetPx > 0f -> -(indicatorOutsetPx + indicatorExtraWidth / 2f)
                        else -> 0f
                    }
                    translationX =
                        if (isLtr) horizontalInsetPx +
                            indicatorValue * tabWidth + baseOffset + panelOffset
                        else constraints.maxWidth.toFloat() - horizontalInsetPx -
                            (indicatorValue + 1f) * tabWidth + baseOffset + panelOffset
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = indicatorBackdrop,
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        if (indicatorOutsetPx > 0f) {
                            lens(
                                lerp(12f, 34f, progress),
                                lerp(8f, 30f, progress),
                                chromaticAberration = indicatorChromaticAberration
                            )
                        } else {
                            // 对齐示范图 1：纯正克制折射参数，无 depthEffect 暗边，保留彩虹色散与双层悬浮感。
                            lens(
                                indicatorLensHorizontal.toPx() * progress,
                                indicatorLensVertical.toPx() * progress,
                                chromaticAberration = indicatorChromaticAberration
                            )
                        }
                    },
                    highlight = {
                        Highlight.Default.copy(
                            alpha = lerp(
                                if (themeColors.isDark) 0.12f else 0.18f,
                                if (themeColors.isDark) 0.92f else 0.88f,
                                dampedDragAnimation.pressProgress
                            )
                        )
                    },
                    shadow = if (indicatorShadowEnabled) {
                        {
                            Shadow(
                                alpha = (if (themeColors.isDark) 0.35f else 0.22f) *
                                    dampedDragAnimation.pressProgress
                            )
                        }
                    } else {
                        null
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 8f.dp * progress,
                            alpha = (if (themeColors.isDark) 0.85f else 0.48f) * progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        // reference 样式（登录页切换条）不做速度拉伸，避免快速滑动时
                        // 指示器被拉出轨道，出现“灰色框超出来一块”。
                        if (!referenceStyle) {
                            val velocity = dampedDragAnimation.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        }
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        if (indicatorOutsetPx > 0f) {
                            val gapPx = with(density) { 2.dp.toPx() }
                            val insetX = indicatorOutsetPx + indicatorExtraWidth / 2f + gapPx
                            val insetY = indicatorOutsetPx + gapPx
                            val rect = Rect(
                                left = insetX,
                                top = insetY,
                                right = size.width - insetX,
                                bottom = size.height - insetY
                            )
                            drawRoundRect(
                                (if (themeColors.isDark) Color.White else Color.Black)
                                    .copy(restingIndicatorAlpha),
                                topLeft = rect.topLeft,
                                size = rect.size,
                                cornerRadius = CornerRadius(rect.height / 2f),
                                alpha = 1f - progress
                            )
                        } else {
                            drawRect(
                                (if (themeColors.isDark) Color.White else Color.Black)
                                    .copy(restingIndicatorAlpha),
                                alpha = 1f - progress
                            )
                            if (progress > 0.005f) {
                                drawRect(
                                    Color.Black.copy(
                                        alpha = (if (themeColors.isDark) 0.02f else 0.03f) * progress
                                    )
                                )
                            }
                        }
                    }
                )
                .height(indicatorVisualHeight)
                .width(indicatorWidth),
            contentAlignment = Alignment.Center
        ) {}

        // 白色描边必须是最后一个子元素（最顶层）：玻璃珠在最左/最右时会横向超出
        // 轨道边缘，描边画在更早的层级会被玻璃珠盖住，导致两端缺失。
        if (indicatorOutsetPx > 0f) {
            Box(
                Modifier
                    .graphicsLayer { translationX = panelOffset }
                    .matchParentSize()
                    // 白描边带垂直渐变过渡：顶部/底部淡出、中段最亮（对齐例图效果）。
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0f),
                                if (themeColors.isDark) Color.White.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.55f),
                                if (themeColors.isDark) Color.White.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0f)
                            )
                        ),
                        shape = Capsule()
                    )
            )
        }
    }
}

@Composable
private fun LegacyNavigationIcon(
    index: Int,
    color: Color = CampusComposeTheme.colors.primaryText,
    iconSize: Dp = 20.dp
) {
    val iconColor = color
    androidx.compose.foundation.Canvas(Modifier.size(iconSize)) {
        val s = (iconSize * 0.4f).toPx()
        fun drawGlyph(color: Color, stroke: Stroke, verticalOffset: Float) {
            val cx = size.width / 2f
            val cy = size.height / 2f + verticalOffset
            when (index) {
                0 -> {
                    val left = cx - s
                    val top = cy - s * .72f
                    val right = cx + s
                    val bottom = cy + s * .78f
                    drawRoundRect(
                        color,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5.dp.toPx()),
                        style = stroke
                    )
                    drawLine(color, Offset(left, cy - s * .28f), Offset(right, cy - s * .28f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx - s * .48f, cy - s), Offset(cx - s * .48f, cy - s * .5f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx + s * .48f, cy - s), Offset(cx + s * .48f, cy - s * .5f), stroke.width, stroke.cap)
                }
                1 -> {
                    val left = cx - s * .72f
                    val top = cy - s
                    val right = cx + s * .72f
                    val bottom = cy + s
                    drawRoundRect(
                        color,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                        style = stroke
                    )
                    drawLine(color, Offset(cx - s * .4f, cy - s * .48f), Offset(cx + s * .38f, cy - s * .48f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx - s * .4f, cy - s * .08f), Offset(cx + s * .2f, cy - s * .08f), stroke.width, stroke.cap)
                    drawCircle(color, s * .28f, Offset(cx + s * .34f, cy + s * .48f), style = stroke)
                    drawLine(color, Offset(cx + s * .34f, cy + s * .48f), Offset(cx + s * .34f, cy + s * .31f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx + s * .34f, cy + s * .48f), Offset(cx + s * .47f, cy + s * .56f), stroke.width, stroke.cap)
                }
                2 -> {
                    drawLine(color, Offset(cx - s, cy + s * .9f), Offset(cx + s, cy + s * .9f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx - s * .65f, cy + s * .9f), Offset(cx - s * .65f, cy + s * .1f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx, cy + s * .9f), Offset(cx, cy - s * .45f), stroke.width, stroke.cap)
                    drawLine(color, Offset(cx + s * .65f, cy + s * .9f), Offset(cx + s * .65f, cy - s), stroke.width, stroke.cap)
                }
                3 -> {
                    drawCircle(color, s * .58f, Offset(cx - s * .18f, cy - s * .18f), style = stroke)
                    drawLine(
                        color,
                        Offset(cx + s * .23f, cy + s * .23f),
                        Offset(cx + s * .86f, cy + s * .86f),
                        stroke.width,
                        stroke.cap
                    )
                }
                4 -> {
                    // Settings: a compact gear that stays legible inside the 56dp anchor.
                    drawCircle(color, s * .42f, Offset(cx, cy), style = stroke)
                    drawCircle(color, s * .12f, Offset(cx, cy), style = stroke)
                    repeat(8) { step ->
                        val angle = Math.toRadians((step * 45.0) - 90.0)
                        val inner = s * .58f
                        val outer = s * .88f
                        drawLine(
                            color,
                            Offset(
                                cx + kotlin.math.cos(angle).toFloat() * inner,
                                cy + kotlin.math.sin(angle).toFloat() * inner
                            ),
                            Offset(
                                cx + kotlin.math.cos(angle).toFloat() * outer,
                                cy + kotlin.math.sin(angle).toFloat() * outer
                            ),
                            stroke.width,
                            stroke.cap
                        )
                    }
                }
                5 -> {
                    // Training plan: an open book.
                    val top = cy - s * .72f
                    val bottom = cy + s * .78f
                    drawLine(color, Offset(cx, top), Offset(cx, bottom), stroke.width, stroke.cap)
                    drawPath(
                        Path().apply {
                            moveTo(cx, top + s * .12f)
                            cubicTo(
                                cx - s * .28f, top - s * .08f,
                                cx - s * .92f, top,
                                cx - s * .92f, top + s * .3f
                            )
                            lineTo(cx - s * .92f, bottom)
                            cubicTo(
                                cx - s * .5f, bottom - s * .2f,
                                cx - s * .22f, bottom - s * .16f,
                                cx, bottom
                            )
                        },
                        color = color,
                        style = stroke
                    )
                    drawPath(
                        Path().apply {
                            moveTo(cx, top + s * .12f)
                            cubicTo(
                                cx + s * .28f, top - s * .08f,
                                cx + s * .92f, top,
                                cx + s * .92f, top + s * .3f
                            )
                            lineTo(cx + s * .92f, bottom)
                            cubicTo(
                                cx + s * .5f, bottom - s * .2f,
                                cx + s * .22f, bottom - s * .16f,
                                cx, bottom
                            )
                        },
                        color = color,
                        style = stroke
                    )
                }
                6 -> {
                    // Appearance: sun icon.
                    drawCircle(color, s * .36f, Offset(cx, cy), style = stroke)
                    repeat(8) { step ->
                        val angle = Math.toRadians((step * 45.0) - 90.0)
                        val inner = s * .58f
                        val outer = s * .92f
                        drawLine(
                            color,
                            Offset(
                                cx + kotlin.math.cos(angle).toFloat() * inner,
                                cy + kotlin.math.sin(angle).toFloat() * inner
                            ),
                            Offset(
                                cx + kotlin.math.cos(angle).toFloat() * outer,
                                cy + kotlin.math.sin(angle).toFloat() * outer
                            ),
                            stroke.width,
                            stroke.cap
                        )
                    }
                }
            }
        }

        drawGlyph(
            color = iconColor,
            stroke = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            verticalOffset = 0f
        )
    }
}

internal class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    private val valueRange: ClosedRange<Float>,
    private val dragValueRange: ClosedRange<Float> = valueRange,
    visibilityThreshold: Float,
    private val initialScale: Float,
    private val pressedScale: Float,
    private val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    private val onDragStopped: DampedDragAnimation.() -> Unit,
    private val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)
    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)
    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()
    var isDragging by mutableStateOf(false)
        private set

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                isDragging = true
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                onDragStopped()
                isDragging = false
                release()
            },
            onDragCancel = {
                onDragStopped()
                isDragging = false
                release()
            }
        ) { _, dragAmount -> onDrag(size, dragAmount) }
    }

    private fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    private fun release() {
        animationScope.launch {
            withFrameNanos { }
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun updateValue(value: Float) {
        val target = value.coerceIn(dragValueRange)
        animationScope.launch {
            launch { valueAnimation.animateTo(target, valueAnimationSpec) { updateVelocity() } }
        }
    }

    fun animateToValue(value: Float) {
        animationScope.launch {
            mutatorMutex.mutate {
                val startMs = SystemClock.uptimeMillis()
                press()
                val target = value.coerceIn(valueRange)
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                val elapsed = SystemClock.uptimeMillis() - startMs
                if (elapsed < 145L) delay(145L - elapsed)
                release()
            }
        }
    }

    fun pulseTap() {
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                delay(130L)
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(SystemClock.uptimeMillis(), Offset(value, 0f))
        val targetVelocity = velocityTracker.calculateVelocity().x /
            (valueRange.endInclusive - valueRange.start)
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}

internal class InteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val isDark: Boolean = false,
    private val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset }
) {
    private val pressProgressAnimationSpec = spring(0.5f, 300f, 0.001f)
    private val positionAnimationSpec = spring(0.5f, 300f, Offset.VisibilityThreshold)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val positionAnimation =
        Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private var startPosition = Offset.Zero
    val pressProgress: Float get() = pressProgressAnimation.value
    val offset: Offset get() = positionAnimation.value - startPosition
    private val shader = if (isRuntimeShaderSupported()) {
        RuntimeShader(
            """
            uniform float2 size;
            layout(color) uniform half4 color;
            uniform float radius;
            uniform float2 position;

            half4 main(float2 coord) {
                float dist = distance(coord, position);
                float intensity = smoothstep(radius, radius * 0.5, dist);
                return color * intensity;
            }
            """.trimIndent()
        )
    } else null

    val modifier: Modifier = Modifier.drawWithContent {
        val progress = pressProgressAnimation.value
        if (progress > 0f) {
            val baseAlpha = if (isDark) 0.02f else 0.008f
            val spotAlpha = if (isDark) 0.055f else 0.022f
            val fallbackAlpha = if (isDark) 0.06f else 0.03f
            if (shader != null) {
                drawRect(Color.White.copy(baseAlpha * progress), blendMode = BlendMode.Plus)
                shader.apply {
                    val currentPosition = position(size, positionAnimation.value)
                    setFloatUniform("size", size.width, size.height)
                    setColorUniform("color", Color.White.copy(spotAlpha * progress))
                    setFloatUniform("radius", size.minDimension * 0.92f)
                    setFloatUniform(
                        "position",
                        currentPosition.x.fastCoerceIn(0f, size.width),
                        currentPosition.y.fastCoerceIn(0f, size.height)
                    )
                }
                drawRect(ShaderBrush(shader.asComposeShader()), blendMode = BlendMode.Plus)
            } else {
                drawRect(Color.White.copy(fallbackAlpha * progress), blendMode = BlendMode.Plus)
            }
        }
        drawContent()
    }

    val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
        inspectDragGestures(
            onDragStart = { down ->
                startPosition = down.position
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
                    launch { positionAnimation.snapTo(startPosition) }
                }
            },
            onDragEnd = {
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                }
            },
            onDragCancel = {
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                }
            }
        ) { change, _ ->
            animationScope.launch { positionAnimation.snapTo(change.position) }
        }
    }
}

private suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (down: PointerInputChange) -> Unit = {},
    onDragEnd: (change: PointerInputChange) -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val initialDown = awaitFirstDown(false, PointerEventPass.Initial)
        val down = awaitFirstDown(false)
        val drag = initialDown
        onDragStart(down)
        onDrag(drag, Offset.Zero)
        val upEvent = drag(drag.id) { onDrag(it, it.positionChange()) }
        if (upEvent == null) onDragCancel() else onDragEnd(upEvent)
    }
}

private suspend inline fun AwaitPointerEventScope.drag(
    pointerId: PointerId,
    onDrag: (PointerInputChange) -> Unit
): PointerInputChange? {
    if (currentEvent.changes.fastFirstOrNull { it.id == pointerId }?.pressed != true) return null
    var pointer = pointerId
    while (true) {
        val change = awaitDragOrUp(pointer) ?: return null
        if (change.isConsumed) return null
        if (change.changedToUpIgnoreConsumed()) return change
        onDrag(change)
        pointer = change.id
    }
}

private suspend inline fun AwaitPointerEventScope.awaitDragOrUp(
    pointerId: PointerId
): PointerInputChange? {
    var pointer = pointerId
    while (true) {
        val event = awaitPointerEvent()
        val dragEvent = event.changes.fastFirstOrNull { it.id == pointer } ?: return null
        if (dragEvent.changedToUpIgnoreConsumed()) {
            val otherDown = event.changes.fastFirstOrNull { it.pressed }
            if (otherDown == null) return dragEvent
            pointer = otherDown.id
        } else if (dragEvent.previousPosition != dragEvent.position) {
            return dragEvent
        }
    }
}

@Composable
private fun MaterialBottomNavigationBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val m = themeColors.material
    val labels = remember { listOf("课表", "考试", "成绩", "空教室") }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clipToBounds()
                .background(m.surfaceContainer)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(m.outlineVariant.copy(alpha = if (themeColors.isDark) 0.35f else 0.45f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = selectedIndex == index
                    val itemInteractionSource = remember { MutableInteractionSource() }
                    val pressed by itemInteractionSource.collectIsPressedAsState()
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 64.dp else 24.dp,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 460f),
                        label = "m3NavIndicatorWidth"
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) m.secondaryContainer else Color.Transparent,
                        animationSpec = tween(160),
                        label = "m3NavIndicatorColor"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) m.onSecondaryContainer else m.onSurfaceVariant,
                        animationSpec = tween(160),
                        label = "m3NavContentColor"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = itemInteractionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onTabSelected(index) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(indicatorColor, CircleShape)
                                .then(
                                    if (pressed) {
                                        Modifier.background(
                                            m.onSecondaryContainer.copy(alpha = 0.08f),
                                            CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            MaterialNavigationIcon(
                                index = index,
                                selected = selected,
                                color = if (selected) m.onSecondaryContainer else m.onSurfaceVariant,
                                iconSize = 21.dp
                            )
                        }
                        BasicText(
                            text = label,
                            modifier = Modifier.padding(top = 4.dp),
                            style = TextStyle(
                                color = if (selected) m.onSurface else contentColor,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialSpeedDialFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onActionSelected: (CampusRadialQuickAction) -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val m = themeColors.material
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "m3FabRotation"
    )
    val fabCorner by animateDpAsState(
        targetValue = if (expanded) 28.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "m3FabCorner"
    )
    val items = remember {
        listOf(
            Triple(CampusRadialQuickAction.TRAINING_PLAN, "培养方案", R.drawable.ic_training_plan),
            Triple(CampusRadialQuickAction.LIBRARY_RESERVATION, "图书馆预约", R.drawable.ic_radial_library),
            Triple(CampusRadialQuickAction.SMART_LOCK, "智能门锁", R.drawable.ic_radial_smart_lock)
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd
    ) {
        if (expanded) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) }
                    )
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180, easing = MaterialEmphasizedDecelerate)) +
                    expandVertically(
                        expandFrom = Alignment.Bottom,
                        animationSpec = tween(240, easing = MaterialEmphasizedDecelerate)
                    ),
                exit = fadeOut(tween(130, easing = MaterialEmphasizedAccelerate)) +
                    shrinkVertically(
                        shrinkTowards = Alignment.Bottom,
                        animationSpec = tween(180, easing = MaterialEmphasizedAccelerate)
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .width(IntrinsicSize.Max)
                ) {
                    items.forEachIndexed { index, (action, label, iconRes) ->
                        // 自下而上交错弹入（底部索引 2 最先展开，顶部索引 0 稍后跟进）
                        val reverseOrder = (items.lastIndex - index).coerceAtLeast(0)
                        val itemProgress by animateFloatAsState(
                            targetValue = if (expanded) 1f else 0f,
                            animationSpec = tween(
                                durationMillis = if (expanded) 220 else 120,
                                delayMillis = if (expanded) reverseOrder * 36 else 0,
                                easing = if (expanded) MaterialEmphasizedDecelerate else MaterialEmphasizedAccelerate
                            ),
                            label = "m3SpeedDialItem$index"
                        )
                        val pillShape = CircleShape
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = itemProgress
                                    val s = 0.84f + 0.16f * itemProgress
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - itemProgress) * 14.dp.toPx()
                                }
                                .shadow(
                                    elevation = 4.dp,
                                    shape = pillShape,
                                    ambientColor = themeColors.shadow,
                                    spotColor = themeColors.shadow
                                )
                                .clip(pillShape)
                                .background(m.secondaryContainer, pillShape)
                                .materialRippleClickable(
                                    rippleColor = m.onSecondaryContainer,
                                    role = Role.Button,
                                    onClick = { onActionSelected(action) }
                                )
                                .padding(start = 16.dp, end = 18.dp, top = 11.dp, bottom = 11.dp)
                        ) {
                            Image(
                                painter = painterResource(iconRes),
                                contentDescription = label,
                                modifier = Modifier.size(20.dp),
                                colorFilter = ColorFilter.tint(m.onSecondaryContainer)
                            )
                            BasicText(
                                label,
                                style = TextStyle(m.onSecondaryContainer, 14.sp, FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            val mainFabShape = RoundedCornerShape(fabCorner)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(6.dp, mainFabShape, ambientColor = themeColors.shadow, spotColor = themeColors.shadow)
                    .clip(mainFabShape)
                    .background(
                        if (expanded) m.primary else m.primaryContainer,
                        mainFabShape
                    )
                    .materialRippleClickable(
                        rippleColor = if (expanded) m.onPrimary else m.onPrimaryContainer,
                        role = Role.Button,
                        onClick = { onExpandedChange(!expanded) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (expanded) {
                    androidx.compose.foundation.Canvas(
                        Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = rotation }
                    ) {
                        val strokeWidth = 2.2.dp.toPx()
                        val pad = size.minDimension * 0.18f
                        drawLine(
                            color = m.onPrimary,
                            start = Offset(pad, pad),
                            end = Offset(size.width - pad, size.height - pad),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = m.onPrimary,
                            start = Offset(size.width - pad, pad),
                            end = Offset(pad, size.height - pad),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    Image(
                        painter = painterResource(R.drawable.ic_radial_settings),
                        contentDescription = "校园服务快捷菜单",
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = rotation },
                        colorFilter = ColorFilter.tint(m.onPrimaryContainer)
                    )
                }
            }
        }
    }
}
