package com.sdau.campuskit

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.RoundedRectangle
/** Exam result page. */

/**
 * Exam result page backed by the same live LayerBackdrop used by score cards.
 * Keeping the background source and the scrolling cards in one composition lets
 * every card sample its current screen coordinates on each scroll frame.
 */
internal fun createExamLiquidScrollPageView(
    context: Context,
    term: String,
    records: List<RemoteExam>,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette
): View = composeHostView(context) {
    ExamLiquidScrollPage(
        term = term,
        records = records,
        pageBackgroundBitmap = pageBackgroundBitmap,
        pageBackgroundScrim = pageBackgroundScrim,
        textPalette = textPalette
    )
}

@Composable
private fun ExamLiquidScrollPage(
    term: String,
    records: List<RemoteExam>,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette
) {
    val themeColors = CampusComposeTheme.colors
    val backdrop = rememberLayerBackdrop()
    val pageBackgroundImage = remember(pageBackgroundBitmap) {
        pageBackgroundBitmap?.asImageBitmap()
    }
    val secondaryFontWeight = if (textPalette.adaptive) FontWeight.ExtraBold else FontWeight.Normal
    val courseNameFontWeight = if (textPalette.adaptive) FontWeight.ExtraBold else FontWeight.Bold
    val textPrimary = Color(textPalette.primary)
    val textSecondary = Color(textPalette.secondary)
    val textShadow = scheduleTextShadow(textPalette)
    val pageGradient = Brush.linearGradient(themeColors.pageGradient)
    val sortedRecords = remember(records) {
        records.sortedWith(
            compareBy<RemoteExam>(
                { it.examWeek.toIntOrNull() ?: Int.MAX_VALUE },
                { it.examWeekday.toIntOrNull() ?: Int.MAX_VALUE },
                { Regex("\\d+").find(it.examSessions)?.value?.toIntOrNull() ?: Int.MAX_VALUE }
            )
        )
    }

    val isMaterial = themeColors.isMaterialDesign
    val hasCustomWallpaper = pageBackgroundImage != null
    val cardPrimary = if (isMaterial) themeColors.material.onSurface else textPrimary
    val cardSecondary = if (isMaterial) themeColors.material.onSurfaceVariant else textSecondary
    val cardShadow = if (isMaterial) null else textShadow

    Box(Modifier.fillMaxSize()) {
        PageAlignedBackdropSource(
            backdrop = backdrop,
            pageBackgroundImage = pageBackgroundImage,
            pageBackgroundScrim = pageBackgroundScrim,
            pageGradient = pageGradient
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 28.dp)
        ) {
            BasicText(
                "考试安排",
                modifier = Modifier.padding(bottom = 7.dp),
                style = TextStyle(
                    color = textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = textShadow
                )
            )
            BasicText(
                "$term 学期 · ${records.size} 门考试",
                modifier = Modifier.padding(bottom = 18.dp),
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 13.sp,
                    fontWeight = secondaryFontWeight,
                    shadow = textShadow
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                sortedRecords.forEach { exam ->
                    Column(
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
                                        highlight = {
                                            Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.42f)
                                        },
                                        onDrawSurface = {
                                            if (themeColors.isDark) drawRect(themeColors.glassSurface)
                                        }
                                    )
                                }
                            )
                            .padding(horizontal = 18.dp, vertical = 17.dp)
                    ) {
                        BasicText(
                            exam.courseName.ifBlank { "未命名考试" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 15.dp),
                            style = TextStyle(
                                color = cardPrimary,
                                fontSize = 18.sp,
                                fontWeight = courseNameFontWeight,
                                shadow = cardShadow
                            )
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 13.dp)
                        ) {
                            ExamDetail(
                                label = "考试周数",
                                value = exam.examWeek.takeIf { it.isNotBlank() }?.let { "第${it}周" } ?: "-",
                                textPrimary = cardPrimary,
                                textSecondary = cardSecondary,
                                secondaryFontWeight = secondaryFontWeight,
                                textShadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                            ExamDetail(
                                label = "考试星期",
                                value = exam.examWeekday,
                                textPrimary = cardPrimary,
                                textSecondary = cardSecondary,
                                secondaryFontWeight = secondaryFontWeight,
                                textShadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth()) {
                            ExamDetail(
                                label = "考试节次",
                                value = exam.examSessions.takeIf { it.isNotBlank() }?.let { "${it}节" } ?: "-",
                                textPrimary = cardPrimary,
                                textSecondary = cardSecondary,
                                secondaryFontWeight = secondaryFontWeight,
                                textShadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                            ExamDetail(
                                label = "考试教室",
                                value = exam.classroom,
                                textPrimary = cardPrimary,
                                textSecondary = cardSecondary,
                                secondaryFontWeight = secondaryFontWeight,
                                textShadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamDetail(
    label: String,
    value: String,
    textPrimary: Color,
    textSecondary: Color,
    secondaryFontWeight: FontWeight,
    textShadow: Shadow?,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        BasicText(
            label,
            modifier = Modifier.padding(bottom = 5.dp),
            style = TextStyle(
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = secondaryFontWeight,
                shadow = textShadow
            )
        )
        BasicText(
            value.ifBlank { "-" },
            style = TextStyle(
                color = textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                shadow = textShadow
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
