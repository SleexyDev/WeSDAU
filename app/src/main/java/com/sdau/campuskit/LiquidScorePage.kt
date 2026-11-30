package com.sdau.campuskit

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.roundToInt
/** Score list, metrics, term action, and export control. */
/** View 页面和参考项目 Compose Liquid Dialog 之间的桥接层。 */
internal fun createScoreLiquidScrollPageView(
    context: Context,
    result: RemoteScoreResult,
    scoreColors: List<Int>,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette,
    modeSelectorExpanded: State<Boolean>,
    termSelectorExpanded: State<Boolean>,
    scoreUpdatesEnabled: State<Boolean>,
    onModeClick: (android.graphics.Rect) -> Unit,
    onTermClick: (android.graphics.Rect) -> Unit,
    onScoreReminderClick: () -> Unit,
    onScoreClick: (RemoteScore) -> Unit,
    onExport: () -> Unit
): View = composeHostView(context) {
    ScoreLiquidScrollPage(
        result = result,
        scoreColors = scoreColors,
        pageBackgroundBitmap = pageBackgroundBitmap,
        pageBackgroundScrim = pageBackgroundScrim,
        textPalette = textPalette,
        modeSelectorExpanded = modeSelectorExpanded.value,
        termSelectorExpanded = termSelectorExpanded.value,
        scoreUpdatesEnabled = scoreUpdatesEnabled.value,
        onModeClick = onModeClick,
        onTermClick = onTermClick,
        onScoreReminderClick = onScoreReminderClick,
        onScoreClick = onScoreClick,
        onExport = onExport
    )
}

internal fun createScoreModeTitleView(
    context: Context,
    title: String,
    textPalette: ScheduleTextPalette,
    expanded: State<Boolean>,
    onClick: (android.graphics.Rect) -> Unit
): View = composeHostView(context) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        ScoreModeTitleSelector(
            title = title,
            expanded = expanded.value,
            textPalette = textPalette,
            onClick = onClick
        )
    }
}

@Composable
internal fun ScoreModeTitleSelector(
    title: String,
    expanded: Boolean,
    textPalette: ScheduleTextPalette,
    onClick: (android.graphics.Rect) -> Unit
) {
    val textPrimary = Color(textPalette.primary)
    val textSecondary = Color(textPalette.secondary)
    val textShadow = scheduleTextShadow(textPalette)
    var bounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "scoreModeArrowRotation"
    )
    val m3Chip = CampusComposeTheme.colors.isMaterialDesign
    val m = CampusComposeTheme.colors.material
    Row(
        modifier = Modifier
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                bounds = android.graphics.Rect(
                    position.x.roundToInt(),
                    position.y.roundToInt(),
                    (position.x + coordinates.size.width).roundToInt(),
                    (position.y + coordinates.size.height).roundToInt()
                )
            }
            .clip(if (m3Chip) CircleShape else RoundedCornerShape(10.dp))
            .then(
                if (m3Chip) {
                    Modifier.materialRippleClickable(
                        rippleColor = textPrimary,
                        role = Role.Button,
                        onClick = { bounds?.let(onClick) }
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = { bounds?.let(onClick) }
                    )
                }
            )
            .padding(start = 2.dp, end = if (m3Chip) 6.dp else 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (m3Chip) 8.dp else 6.dp)
    ) {
        BasicText(
            text = title,
            style = TextStyle(
                color = textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                shadow = textShadow
            )
        )
        if (m3Chip) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(m.secondaryContainer.copy(alpha = 0.92f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = arrowRotation }
                ) {
                    val strokeWidth = 2.0.dp.toPx()
                    val tip = Offset(size.width * 0.5f, size.height * 0.64f)
                    drawLine(
                        color = m.onSecondaryContainer,
                        start = Offset(size.width * 0.22f, size.height * 0.36f),
                        end = tip,
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = m.onSecondaryContainer,
                        start = tip,
                        end = Offset(size.width * 0.78f, size.height * 0.36f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
            ) {
                val strokeWidth = 2.2.dp.toPx()
                val tip = Offset(size.width * 0.5f, size.height * 0.64f)
                drawLine(
                    color = textSecondary,
                    start = Offset(size.width * 0.22f, size.height * 0.36f),
                    end = tip,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = textSecondary,
                    start = tip,
                    end = Offset(size.width * 0.78f, size.height * 0.36f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

internal fun createScoreReminderButtonView(
    context: Context,
    textPalette: ScheduleTextPalette,
    scoreUpdatesEnabled: State<Boolean>,
    onClick: () -> Unit
): View = composeHostView(context) {
    ScoreReminderButton(
        enabled = scoreUpdatesEnabled.value,
        textPalette = textPalette,
        onClick = onClick
    )
}

internal fun createScoreTermSelectorView(
    context: Context,
    term: String,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette,
    termSelectorExpanded: State<Boolean>,
    onTermClick: (android.graphics.Rect) -> Unit
): View = composeHostView(context) {
    val themeColors = CampusComposeTheme.colors
    if (themeColors.isMaterialDesign) {
        ScoreTermSelector(
            term = term,
            backdrop = null,
            expanded = termSelectorExpanded.value,
            textPalette = textPalette,
            onClick = onTermClick
        )
        return@composeHostView
    }
    val backdrop = rememberLayerBackdrop()
    val pageBackgroundImage = remember(pageBackgroundBitmap) {
        pageBackgroundBitmap?.asImageBitmap()
    }
    val pageGradient = Brush.linearGradient(themeColors.pageGradient)
    Box(
        Modifier
            // 背景源图层必须随容器一起裁剪进胶囊形状：否则源矩形
            // （渐变/scrim）会在玻璃胶囊之外露出，形成灰色矩形。
            .clip(RoundedRectangle(14.dp))
    ) {
        PageAlignedBackdropSource(
            backdrop = backdrop,
            pageBackgroundImage = pageBackgroundImage,
            pageBackgroundScrim = pageBackgroundScrim,
            pageGradient = pageGradient,
            // The source must follow the selector after Box measurement. A
            // fillMaxSize child would otherwise make this wrap-content bridge
            // consume the whole native score page while switching terms.
            modifier = Modifier.matchParentSize()
        )
        ScoreTermSelector(
            term = term,
            backdrop = backdrop,
            expanded = termSelectorExpanded.value,
            textPalette = textPalette,
            onClick = onTermClick
        )
    }
}

@Composable
private fun ScoreTermSelector(
    term: String,
    backdrop: Backdrop?,
    expanded: Boolean,
    textPalette: ScheduleTextPalette,
    onClick: (android.graphics.Rect) -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val textPrimary = Color(textPalette.primary)
    val textSecondary = Color(textPalette.secondary)
    val textShadow = scheduleTextShadow(textPalette)
    val termFontWeight = if (textPalette.adaptive) FontWeight.Bold else FontWeight.Normal
    var bounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "scoreTermArrowRotation"
    )

    val m3Chip = themeColors.isMaterialDesign
    val m = themeColors.material
    val m3ContainerColor = if (expanded) {
        m.primaryContainer
    } else {
        m.secondaryContainer.copy(alpha = 0.96f)
    }
    val m3ContentColor = if (expanded) m.onPrimaryContainer else m.onSecondaryContainer
    val chipTextPrimary = if (m3Chip) m3ContentColor else textPrimary
    val chipTextSecondary = if (m3Chip) m3ContentColor else textSecondary
    val chipTextShadow = if (m3Chip) null else textShadow
    val selectorModifier = if (m3Chip) {
        Modifier
            .clip(CircleShape)
            .background(m3ContainerColor, CircleShape)
    } else if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { RoundedRectangle(14.dp) },
            effects = {
                vibrancy()
                if (themeColors.isDark) {
                    colorControls(brightness = 0f, saturation = 0.54f)
                }
                blur(4.dp.toPx())
                lens(8.dp.toPx(), 16.dp.toPx())
            },
            shadow = null,
            highlight = {
                Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.46f)
            },
            onDrawSurface = {
                drawRect(
                    if (themeColors.isDark) Color.White.copy(alpha = 0.08f)
                    else Color.White.copy(alpha = 0.16f)
                )
            }
        )
    } else {
        Modifier
    }

    Row(
        Modifier
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                bounds = android.graphics.Rect(
                    position.x.roundToInt(),
                    position.y.roundToInt(),
                    (position.x + coordinates.size.width).roundToInt(),
                    (position.y + coordinates.size.height).roundToInt()
                )
            }
            .then(selectorModifier)
            .then(
                if (m3Chip) {
                    Modifier.materialRippleClickable(
                        rippleColor = chipTextPrimary,
                        role = Role.Button,
                        onClick = { bounds?.let(onClick) }
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = { bounds?.let(onClick) }
                    )
                }
            )
            .then(
                if (m3Chip) {
                    Modifier
                        .height(40.dp)
                        .padding(start = 14.dp, end = 10.dp)
                } else {
                    Modifier
                        .heightIn(min = 36.dp)
                        .padding(start = 11.dp, top = 8.dp, end = 9.dp, bottom = 8.dp)
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            term,
            style = TextStyle(
                color = chipTextPrimary,
                fontSize = if (m3Chip) 13.sp else 12.sp,
                fontWeight = if (m3Chip) FontWeight.SemiBold else termFontWeight,
                shadow = chipTextShadow
            )
        )
        Canvas(
            modifier = Modifier
                .padding(start = 5.dp)
                .size(width = 15.dp, height = 20.dp)
                .graphicsLayer { rotationZ = arrowRotation }
        ) {
            val strokeWidth = 1.8.dp.toPx()
            val center = Offset(size.width * 0.5f, size.height * 0.62f)
            drawLine(
                color = chipTextSecondary,
                start = Offset(size.width * 0.20f, size.height * 0.36f),
                end = center,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = chipTextSecondary,
                start = center,
                end = Offset(size.width * 0.80f, size.height * 0.36f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ScoreLiquidScrollPage(
    result: RemoteScoreResult,
    scoreColors: List<Int>,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette,
    modeSelectorExpanded: Boolean,
    termSelectorExpanded: Boolean,
    scoreUpdatesEnabled: Boolean,
    onModeClick: (android.graphics.Rect) -> Unit,
    onTermClick: (android.graphics.Rect) -> Unit,
    onScoreReminderClick: () -> Unit,
    onScoreClick: (RemoteScore) -> Unit,
    onExport: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val backdrop = rememberLayerBackdrop()
    val pageBackgroundImage = remember(pageBackgroundBitmap) {
        pageBackgroundBitmap?.asImageBitmap()
    }
    val secondaryFontWeight = if (textPalette.adaptive) FontWeight.Bold else FontWeight.Normal
    val scoreMetricFontWeight = if (textPalette.adaptive) FontWeight.ExtraBold else FontWeight.Bold
    val textPrimary = Color(textPalette.primary)
    val textSecondary = Color(textPalette.secondary)
    val textShadow = scheduleTextShadow(textPalette)
    val pageGradient = Brush.linearGradient(themeColors.pageGradient)
    val isMaterial = themeColors.isMaterialDesign
    val hasCustomWallpaper = pageBackgroundImage != null
    val cardTextPrimary = if (isMaterial) themeColors.material.onSurface else textPrimary
    val cardTextSecondary = if (isMaterial) themeColors.material.onSurfaceVariant else textSecondary
    val cardTextShadow = if (isMaterial) null else textShadow
    Box(Modifier.fillMaxSize()) {
        // This is the actual source sampled by every card and by the export button.
        PageAlignedBackdropSource(
            backdrop = backdrop,
            pageBackgroundImage = pageBackgroundImage,
            pageBackgroundScrim = pageBackgroundScrim,
            pageGradient = pageGradient
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "score_header") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScoreModeTitleSelector(
                        title = "成绩",
                        expanded = modeSelectorExpanded,
                        textPalette = textPalette,
                        onClick = onModeClick
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScoreReminderButton(
                            enabled = scoreUpdatesEnabled,
                            textPalette = textPalette,
                            onClick = onScoreReminderClick
                        )
                        ScoreTermSelector(
                            term = result.term,
                            backdrop = backdrop,
                            expanded = termSelectorExpanded,
                            textPalette = textPalette,
                            onClick = onTermClick
                        )
                    }
                }
            }

            item(key = "score_summary") {
                val summaryBorderColor = themeColors.material.outlineVariant.copy(
                    alpha = if (themeColors.isDark) 0.65f else 0.80f
                )
                val summaryLabelColor = if (isMaterial) {
                    themeColors.material.onSurface.copy(
                        alpha = if (themeColors.isDark) 0.84f else 0.80f
                    )
                } else {
                    cardTextSecondary
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .then(
                            if (isMaterial) {
                                Modifier.materialSurface(
                                    shape = RoundedCornerShape(24.dp),
                                    level = MaterialSurfaceLevel.LOWEST,
                                    border = true,
                                    borderColor = summaryBorderColor,
                                    elevationDp = if (themeColors.isDark) 0.dp else 2.dp,
                                    translucentOverWallpaper = false
                                )
                            } else {
                                Modifier.drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { RoundedRectangle(24.dp) },
                                    effects = {
                                        vibrancy()
                                        if (themeColors.isDark) {
                                            colorControls(brightness = 0f, saturation = 0.54f)
                                        }
                                        blur(5.dp.toPx())
                                        lens(12.dp.toPx(), 24.dp.toPx())
                                    },
                                    shadow = null,
                                    highlight = {
                                        Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.50f)
                                    },
                                    onDrawSurface = {
                                        drawRect(
                                            if (themeColors.isDark) themeColors.glassSurface
                                            else Color.White.copy(alpha = 0.18f)
                                        )
                                    }
                                )
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScoreMetric(
                        label = "平均成绩",
                        value = result.averageScore,
                        valueColor = Color(0xFFF56C7E),
                        textSecondary = summaryLabelColor,
                        secondaryFontWeight = secondaryFontWeight,
                        secondaryShadow = cardTextShadow,
                        valueFontWeight = scoreMetricFontWeight,
                        isMaterial = isMaterial
                    )
                    if (isMaterial) {
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(themeColors.material.outlineVariant.copy(alpha = 0.55f))
                        )
                    }
                    ScoreMetric(
                        label = "平均绩点",
                        value = result.averageCreditGpa,
                        valueColor = Color(0xFF838CC7),
                        textSecondary = summaryLabelColor,
                        secondaryFontWeight = secondaryFontWeight,
                        secondaryShadow = cardTextShadow,
                        valueFontWeight = scoreMetricFontWeight,
                        isMaterial = isMaterial
                    )
                    if (isMaterial) {
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(themeColors.material.outlineVariant.copy(alpha = 0.55f))
                        )
                    }
                    ScoreMetric(
                        label = "总学分",
                        value = result.totalCredits,
                        valueColor = if (themeColors.isDark) Color(0xFF8EA4FF) else Color(0xFF324099),
                        textSecondary = summaryLabelColor,
                        secondaryFontWeight = secondaryFontWeight,
                        secondaryShadow = cardTextShadow,
                        valueFontWeight = scoreMetricFontWeight,
                        isMaterial = isMaterial
                    )
                }
            }

            itemsIndexed(
                items = result.records,
                key = { index, record ->
                    record.scoreRecordId.ifBlank { "${index}_${record.courseCode}_${record.courseName}" }
                }
            ) { index, record ->
                val resolvedScoreColor = Color(scoreColors.getOrElse(index) { 0xFF324099.toInt() })
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (isMaterial) {
                                Modifier.materialSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    level = MaterialSurfaceLevel.LOW,
                                    border = true,
                                    elevationDp = 0.dp,
                                    translucentOverWallpaper = hasCustomWallpaper
                                )
                            } else {
                                Modifier.drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { RoundedRectangle(20.dp) },
                                    effects = {
                                        vibrancy()
                                        if (themeColors.isDark) {
                                            colorControls(brightness = 0f, saturation = 0.54f)
                                        }
                                        lens(16.dp.toPx(), 32.dp.toPx())
                                    },
                                    shadow = null,
                                    highlight = {
                                        Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.42f)
                                    },
                                    onDrawSurface = {
                                        if (themeColors.isDark) drawRect(themeColors.glassSurface)
                                    }
                                )
                            }
                        )
                        .then(
                            if (isMaterial) {
                                Modifier.materialRippleClickable(
                                    rippleColor = cardTextPrimary,
                                    role = Role.Button,
                                    onClick = { onScoreClick(record) }
                                )
                            } else {
                                Modifier.clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onScoreClick(record) }
                                )
                            }
                        )
                        .padding(horizontal = 17.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        BasicText(
                            record.courseName.ifBlank { "未命名课程" },
                            modifier = Modifier.padding(bottom = 7.dp),
                            style = TextStyle(
                                color = cardTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = cardTextShadow
                            )
                        )
                        val details = buildList {
                            if (record.courseCode.isNotBlank()) add(record.courseCode)
                            if (record.credit.isNotBlank()) add("${record.credit} 学分")
                        }.joinToString("  ·  ")
                        BasicText(
                            details.ifBlank { "课程成绩" },
                            style = TextStyle(
                                color = cardTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = secondaryFontWeight,
                                shadow = cardTextShadow
                            )
                        )
                    }
                    Box(
                        Modifier
                            .size(width = 52.dp, height = 46.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        BasicText(
                            record.score.ifBlank { "-" },
                            style = TextStyle(
                                resolvedScoreColor,
                                21.sp,
                                scoreMetricFontWeight
                            )
                        )
                    }
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            SurfaceLiquidExportButton(backdrop = backdrop, onClick = onExport)
        }
    }
}

@Composable
private fun ScoreReminderButton(
    enabled: Boolean,
    textPalette: ScheduleTextPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val m3BgModifier = if (isMaterial) {
        if (enabled) {
            Modifier.background(m.primaryContainer, CircleShape)
        } else {
            Modifier
                .background(m.surfaceContainerHigh.copy(alpha = 0.96f), CircleShape)
                .border(
                    1.dp,
                    m.outlineVariant.copy(alpha = if (themeColors.isDark) 0.55f else 0.72f),
                    CircleShape
                )
        }
    } else {
        Modifier
    }
    val rippleTint = when {
        isMaterial && enabled -> m.onPrimaryContainer
        isMaterial -> m.onSurfaceVariant
        else -> m.onSurface
    }
    Row(
        modifier
            .size(if (isMaterial) 40.dp else 38.dp)
            .clip(CircleShape)
            .then(m3BgModifier)
            .then(
                if (isMaterial) {
                    Modifier.materialRippleClickable(
                        rippleColor = rippleTint,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                }
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(if (enabled) R.drawable.ic_push_on else R.drawable.ic_push_off),
            contentDescription = if (enabled) "成绩更新提醒已开启" else "成绩更新提醒已关闭",
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(
                when {
                    isMaterial && enabled -> m.onPrimaryContainer
                    isMaterial -> m.onSurfaceVariant
                    else -> themeColors.accent
                }
            )
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ScoreMetric(
    label: String,
    value: String,
    valueColor: Color,
    textSecondary: Color,
    secondaryFontWeight: FontWeight,
    secondaryShadow: Shadow?,
    valueFontWeight: FontWeight,
    isMaterial: Boolean = false
) {
    Column(
        Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BasicText(
            value.ifBlank { "-" },
            modifier = Modifier.padding(bottom = 5.dp),
            style = TextStyle(
                color = valueColor,
                fontSize = if (isMaterial) 23.sp else 21.sp,
                fontWeight = if (isMaterial) FontWeight.ExtraBold else valueFontWeight
            )
        )
        BasicText(
            label,
            style = TextStyle(
                color = textSecondary,
                fontSize = if (isMaterial) 12.sp else 11.sp,
                fontWeight = if (isMaterial) FontWeight.SemiBold else secondaryFontWeight,
                shadow = secondaryShadow
            )
        )
    }
}

private fun scheduleTextShadow(textPalette: ScheduleTextPalette): Shadow? =
    if (textPalette.adaptive) {
        Shadow(
            color = Color(textPalette.halo),
            offset = Offset.Zero,
            blurRadius = 2.6f
        )
    } else null

@Composable
private fun SurfaceLiquidExportButton(
    backdrop: com.kyant.backdrop.Backdrop,
    onClick: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "scoreExportLiquidScale"
    )
    if (themeColors.isMaterialDesign) {
        val m = themeColors.material
        val fabShape = RoundedCornerShape(16.dp)
        Box(
            Modifier
                .size(56.dp)
                .shadow(6.dp, fabShape, ambientColor = themeColors.shadow, spotColor = themeColors.shadow)
                .clip(fabShape)
                .background(m.primaryContainer, fabShape)
                .materialRippleClickable(
                    rippleColor = m.onPrimaryContainer,
                    role = Role.Button,
                    onClick = onClick
                )
                .semantics { contentDescription = "保存成绩图片" },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(24.dp)) {
                val color = m.onPrimaryContainer
                val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                val cx = size.width / 2f
                drawLine(color, Offset(cx, size.height * 0.13f), Offset(cx, size.height * 0.62f), stroke.width, stroke.cap)
                drawLine(color, Offset(cx, size.height * 0.62f), Offset(size.width * 0.31f, size.height * 0.43f), stroke.width, stroke.cap)
                drawLine(color, Offset(cx, size.height * 0.62f), Offset(size.width * 0.69f, size.height * 0.43f), stroke.width, stroke.cap)
                drawLine(color, Offset(size.width * 0.20f, size.height * 0.84f), Offset(size.width * 0.80f, size.height * 0.84f), stroke.width, stroke.cap)
            }
        }
        return
    }
    Box(
        Modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(8.dp.toPx())
                    lens(12.dp.toPx(), 24.dp.toPx())
                },
                highlight = {
                    Highlight.Default.copy(alpha = if (themeColors.isDark) 0.12f else 0.72f)
                },
                onDrawSurface = { drawRect(themeColors.glassSurface) }
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "保存成绩图片" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(24.dp)) {
            val color = themeColors.accent
            val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            val cx = size.width / 2f
            drawLine(color, Offset(cx, size.height * 0.13f), Offset(cx, size.height * 0.62f), stroke.width, stroke.cap)
            drawLine(color, Offset(cx, size.height * 0.62f), Offset(size.width * 0.31f, size.height * 0.43f), stroke.width, stroke.cap)
            drawLine(color, Offset(cx, size.height * 0.62f), Offset(size.width * 0.69f, size.height * 0.43f), stroke.width, stroke.cap)
            drawLine(color, Offset(size.width * 0.20f, size.height * 0.84f), Offset(size.width * 0.80f, size.height * 0.84f), stroke.width, stroke.cap)
        }
    }
}
