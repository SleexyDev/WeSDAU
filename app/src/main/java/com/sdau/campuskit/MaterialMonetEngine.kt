@file:Suppress("RestrictedApi")

package com.sdau.campuskit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.QuantizerCelebi
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.Score

/**
 * 基于 Google 官方 Material Color Utilities 的 HCT 莫奈取色引擎，
 * 从 App 内设置的背景图片中提取主色并生成完整的 Material You 浅/深色板。
 */
internal object MaterialMonetEngine {
    const val DEFAULT_SEED_COLOR: Int = 0xFF3159D9.toInt()
    private const val MAX_SAMPLE_DIMENSION = 112
    private const val MAX_QUANTIZE_COLORS = 128

    fun extractSeedColor(bitmap: Bitmap): Int {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return DEFAULT_SEED_COLOR
        }
        val longestSide = maxOf(bitmap.width, bitmap.height)
        val scale = if (longestSide > MAX_SAMPLE_DIMENSION) {
            MAX_SAMPLE_DIMENSION.toFloat() / longestSide.toFloat()
        } else {
            1f
        }
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)

        val sampledBitmap: Bitmap
        val createdNew: Boolean
        if (bitmap.config == Bitmap.Config.HARDWARE || targetW != bitmap.width || targetH != bitmap.height) {
            sampledBitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            Canvas(sampledBitmap).drawBitmap(
                bitmap,
                null,
                android.graphics.Rect(0, 0, targetW, targetH),
                paint
            )
            createdNew = true
        } else {
            sampledBitmap = bitmap
            createdNew = false
        }

        val pixels = try {
            IntArray(targetW * targetH).also { buffer ->
                sampledBitmap.getPixels(buffer, 0, targetW, 0, 0, targetW, targetH)
            }
        } finally {
            if (createdNew && !sampledBitmap.isRecycled) {
                sampledBitmap.recycle()
            }
        }

        val quantized = QuantizerCelebi.quantize(pixels, MAX_QUANTIZE_COLORS)
        val primaryScored = Score.score(quantized, 4, DEFAULT_SEED_COLOR, true)
        val chosen = primaryScored.firstOrNull()
        if (chosen != null && chosen != DEFAULT_SEED_COLOR) {
            return chosen
        }
        val relaxedScored = Score.score(quantized, 1, DEFAULT_SEED_COLOR, false)
        return relaxedScored.firstOrNull() ?: chosen ?: DEFAULT_SEED_COLOR
    }

    fun tokensFromSeed(seedColor: Int): Pair<CampusMaterialTokens, CampusMaterialTokens> {
        val sourceHct = Hct.fromInt(seedColor)
        val mdc = MaterialDynamicColors()

        fun build(isDark: Boolean): CampusMaterialTokens {
            val scheme = SchemeTonalSpot(sourceHct, isDark, 0.0)
            return CampusMaterialTokens(
                primary = Color(mdc.primary().getArgb(scheme)),
                onPrimary = Color(mdc.onPrimary().getArgb(scheme)),
                primaryContainer = Color(mdc.primaryContainer().getArgb(scheme)),
                onPrimaryContainer = Color(mdc.onPrimaryContainer().getArgb(scheme)),
                secondary = Color(mdc.secondary().getArgb(scheme)),
                onSecondary = Color(mdc.onSecondary().getArgb(scheme)),
                secondaryContainer = Color(mdc.secondaryContainer().getArgb(scheme)),
                onSecondaryContainer = Color(mdc.onSecondaryContainer().getArgb(scheme)),
                tertiary = Color(mdc.tertiary().getArgb(scheme)),
                tertiaryContainer = Color(mdc.tertiaryContainer().getArgb(scheme)),
                onTertiaryContainer = Color(mdc.onTertiaryContainer().getArgb(scheme)),
                background = Color(mdc.background().getArgb(scheme)),
                surface = Color(mdc.surface().getArgb(scheme)),
                surfaceContainerLowest = Color(mdc.surfaceContainerLowest().getArgb(scheme)),
                surfaceContainerLow = Color(mdc.surfaceContainerLow().getArgb(scheme)),
                surfaceContainer = Color(mdc.surfaceContainer().getArgb(scheme)),
                surfaceContainerHigh = Color(mdc.surfaceContainerHigh().getArgb(scheme)),
                surfaceContainerHighest = Color(mdc.surfaceContainerHighest().getArgb(scheme)),
                onSurface = Color(mdc.onSurface().getArgb(scheme)),
                onSurfaceVariant = Color(mdc.onSurfaceVariant().getArgb(scheme)),
                outline = Color(mdc.outline().getArgb(scheme)),
                outlineVariant = Color(mdc.outlineVariant().getArgb(scheme)),
                inverseSurface = Color(mdc.inverseSurface().getArgb(scheme)),
                inverseOnSurface = Color(mdc.inverseOnSurface().getArgb(scheme)),
                error = Color(mdc.error().getArgb(scheme)),
                errorContainer = Color(mdc.errorContainer().getArgb(scheme)),
                onErrorContainer = Color(mdc.onErrorContainer().getArgb(scheme))
            )
        }

        return build(false) to build(true)
    }
}
