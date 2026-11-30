package com.sdau.campuskit

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File

internal enum class CampusThemeMode(val storedValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStoredValue(value: String?): CampusThemeMode =
            entries.firstOrNull { it.storedValue == value } ?: SYSTEM
    }
}

internal enum class CampusUiStyle(val storedValue: String) {
    LIQUID_GLASS("liquid_glass"),
    MATERIAL_DESIGN("material_design");

    companion object {
        fun fromStoredValue(value: String?): CampusUiStyle =
            entries.firstOrNull { it.storedValue == value } ?: LIQUID_GLASS
    }
}

/**
 * Process-wide theme & UI style state shared by the activity root and embedded ComposeView trees.
 */
internal object CampusThemeController {
    private const val PREFERENCES_NAME = "offline_login"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_UI_STYLE = "ui_style"
    private const val KEY_CUSTOM_BACKGROUND = "custom_background"
    private const val CUSTOM_BACKGROUND_FILE_NAME = "custom_schedule_background"
    private const val KEY_WALLPAPER_MONET_SEED = "wallpaper_monet_seed"
    private const val KEY_WALLPAPER_MONET_SIG = "wallpaper_monet_sig"

    var mode by mutableStateOf(CampusThemeMode.SYSTEM)
        private set

    var uiStyle by mutableStateOf(CampusUiStyle.LIQUID_GLASS)
        private set

    var wallpaperLightTokens by mutableStateOf<CampusMaterialTokens?>(null)
        private set

    var wallpaperDarkTokens by mutableStateOf<CampusMaterialTokens?>(null)
        private set

    var wallpaperSeedColor by mutableStateOf<Int?>(null)
        private set

    private var cachedWallpaperSignature: String? = null

    val isMaterialDesign: Boolean
        get() = uiStyle == CampusUiStyle.MATERIAL_DESIGN

    fun wallpaperFileSignature(file: File): String? {
        if (!file.isFile) return null
        return "${file.length()}:${file.lastModified()}"
    }

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        mode = CampusThemeMode.fromStoredValue(
            prefs.getString(KEY_THEME_MODE, CampusThemeMode.SYSTEM.storedValue)
        )
        uiStyle = CampusUiStyle.fromStoredValue(
            prefs.getString(KEY_UI_STYLE, CampusUiStyle.LIQUID_GLASS.storedValue)
        )
        val hasWallpaper = prefs.getBoolean(KEY_CUSTOM_BACKGROUND, false)
        val wallpaperFile = File(context.filesDir, CUSTOM_BACKGROUND_FILE_NAME)
        val currentSig = if (hasWallpaper) wallpaperFileSignature(wallpaperFile) else null
        if (currentSig != null && prefs.contains(KEY_WALLPAPER_MONET_SEED) &&
            prefs.getString(KEY_WALLPAPER_MONET_SIG, null) == currentSig
        ) {
            val savedSeed = prefs.getInt(KEY_WALLPAPER_MONET_SEED, MaterialMonetEngine.DEFAULT_SEED_COLOR)
            val (light, dark) = MaterialMonetEngine.tokensFromSeed(savedSeed)
            wallpaperLightTokens = light
            wallpaperDarkTokens = dark
            wallpaperSeedColor = savedSeed
            cachedWallpaperSignature = currentSig
        } else {
            wallpaperLightTokens = null
            wallpaperDarkTokens = null
            wallpaperSeedColor = null
            cachedWallpaperSignature = null
        }
    }

    fun setMode(context: Context, value: CampusThemeMode) {
        if (mode == value) return
        mode = value
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, value.storedValue)
            .apply()
    }

    fun setUiStyle(context: Context, value: CampusUiStyle) {
        if (uiStyle == value) return
        uiStyle = value
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UI_STYLE, value.storedValue)
            .apply()
    }

    fun applyWallpaperSeed(context: Context, seedColor: Int, signature: String) {
        if (cachedWallpaperSignature == signature && wallpaperSeedColor == seedColor &&
            wallpaperLightTokens != null && wallpaperDarkTokens != null
        ) {
            return
        }
        val (light, dark) = MaterialMonetEngine.tokensFromSeed(seedColor)
        wallpaperLightTokens = light
        wallpaperDarkTokens = dark
        wallpaperSeedColor = seedColor
        cachedWallpaperSignature = signature
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WALLPAPER_MONET_SEED, seedColor)
            .putString(KEY_WALLPAPER_MONET_SIG, signature)
            .apply()
    }

    fun syncWallpaperPaletteIfNeeded(context: Context, bitmap: Bitmap?, signature: String?): Boolean {
        if (bitmap == null || bitmap.isRecycled || signature == null) {
            val hadPalette = wallpaperLightTokens != null || wallpaperDarkTokens != null
            if (hadPalette) clearWallpaperPalette(context)
            return hadPalette
        }
        if (cachedWallpaperSignature == signature && wallpaperLightTokens != null && wallpaperDarkTokens != null) {
            return false
        }
        val seedColor = MaterialMonetEngine.extractSeedColor(bitmap)
        applyWallpaperSeed(context, seedColor, signature)
        return true
    }

    fun clearWallpaperPalette(context: Context) {
        wallpaperLightTokens = null
        wallpaperDarkTokens = null
        wallpaperSeedColor = null
        cachedWallpaperSignature = null
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_WALLPAPER_MONET_SEED)
            .remove(KEY_WALLPAPER_MONET_SIG)
            .apply()
    }

    fun isSystemDark(context: Context): Boolean =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    fun isDark(context: Context): Boolean = when (mode) {
        CampusThemeMode.SYSTEM -> isSystemDark(context)
        CampusThemeMode.LIGHT -> false
        CampusThemeMode.DARK -> true
    }
}

@Immutable
internal data class CampusMaterialTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color
)

private val LightMaterialTokens = CampusMaterialTokens(
    primary = Color(0xFF3159D9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE2FF),
    onPrimaryContainer = Color(0xFF001551),
    secondary = Color(0xFF565E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE2F9),
    onSecondaryContainer = Color(0xFF131B2C),
    tertiary = Color(0xFF705574),
    tertiaryContainer = Color(0xFFFBD7FC),
    onTertiaryContainer = Color(0xFF29132E),
    background = Color(0xFFF9F9FF),
    surface = Color(0xFFF9F9FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FA),
    surfaceContainer = Color(0xFFEDEDF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE1E2E9),
    onSurface = Color(0xFF1A1B21),
    onSurfaceVariant = Color(0xFF44464F),
    outline = Color(0xFF757780),
    outlineVariant = Color(0xFFDDE1EB),
    inverseSurface = Color(0xFF2F3036),
    inverseOnSurface = Color(0xFFF0F0F7),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkMaterialTokens = CampusMaterialTokens(
    primary = Color(0xFFB7C4FF),
    onPrimary = Color(0xFF002780),
    primaryContainer = Color(0xFF2D3A59),
    onPrimaryContainer = Color(0xFFDCE2FF),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283041),
    secondaryContainer = Color(0xFF3F4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFFDEBCDF),
    tertiaryContainer = Color(0xFF573E5C),
    onTertiaryContainer = Color(0xFFFBD7FC),
    background = Color(0xFF121318),
    surface = Color(0xFF121318),
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1A1B21),
    surfaceContainer = Color(0xFF1E1F25),
    surfaceContainerHigh = Color(0xFF292A30),
    surfaceContainerHighest = Color(0xFF33343B),
    onSurface = Color(0xFFE2E2E9),
    onSurfaceVariant = Color(0xFFC5C6D0),
    outline = Color(0xFF8F909A),
    outlineVariant = Color(0xFF44464F),
    inverseSurface = Color(0xFFE2E2E9),
    inverseOnSurface = Color(0xFF2F3036),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Immutable
internal data class CampusComposeColors(
    val isDark: Boolean,
    val uiStyle: CampusUiStyle,
    val material: CampusMaterialTokens,
    val accent: Color,
    val pageBackground: Color,
    val pageGradient: List<Color>,
    val surface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val glassSurface: Color,
    val glassSubtleSurface: Color,
    val glassStrongSurface: Color,
    val glassOutline: Color,
    val divider: Color,
    val selectedSurface: Color,
    val dialogScrim: Color,
    val shadow: Color,
    val error: Color,
    val glassBrightness: Float,
    val glassBlurDp: Float
) {
    val isMaterialDesign: Boolean get() = uiStyle == CampusUiStyle.MATERIAL_DESIGN
}

private val LightCampusColors = CampusComposeColors(
    isDark = false,
    uiStyle = CampusUiStyle.LIQUID_GLASS,
    material = LightMaterialTokens,
    accent = Color(0xFF0088FF),
    pageBackground = Color(0xFFF4F6FC),
    pageGradient = listOf(
        Color(0xFFF3F2F9),
        Color(0xFFF0F1F9),
        Color(0xFFEBEFF8),
        Color(0xFFE3EBF7),
        Color(0xFFD9E5F4)
    ),
    surface = Color(0xFFFAFAFA),
    primaryText = Color(0xFF1C2230),
    secondaryText = Color(0xFF666F85),
    tertiaryText = Color(0xFF7B8498),
    glassSurface = Color(0xFFFAFAFA).copy(alpha = 0.40f),
    glassSubtleSurface = Color.White.copy(alpha = 0.26f),
    glassStrongSurface = Color(0xFFF4F6FA).copy(alpha = 0.62f),
    glassOutline = Color.White.copy(alpha = 0.72f),
    divider = Color(0xFF6F9FC5).copy(alpha = 0.54f),
    selectedSurface = Color.Black.copy(alpha = 0.10f),
    dialogScrim = Color(0xFF29293A).copy(alpha = 0.23f),
    shadow = Color.Black.copy(alpha = 0.10f),
    error = Color(0xFFBB3038),
    glassBrightness = 0.20f,
    glassBlurDp = 16f
)

private val DarkCampusColors = CampusComposeColors(
    isDark = true,
    uiStyle = CampusUiStyle.LIQUID_GLASS,
    material = DarkMaterialTokens,
    accent = Color(0xFF0091FF),
    pageBackground = Color(0xFF1B1B1E),
    pageGradient = listOf(
        Color(0xFF242427),
        Color(0xFF212124),
        Color(0xFF1D1D20),
        Color(0xFF1F1F22),
        Color(0xFF232326)
    ),
    surface = Color(0xFF242426),
    primaryText = Color(0xFFF2F2F3),
    secondaryText = Color(0xFFB3B3B8),
    tertiaryText = Color(0xFF8C8C92),
    glassSurface = Color(0xFF2B2B2E).copy(alpha = 0.42f),
    glassSubtleSurface = Color(0xFF29292C).copy(alpha = 0.28f),
    glassStrongSurface = Color(0xFF2D2D30).copy(alpha = 0.68f),
    glassOutline = Color.White.copy(alpha = 0.08f),
    divider = Color.White.copy(alpha = 0.12f),
    selectedSurface = Color.White.copy(alpha = 0.08f),
    dialogScrim = Color(0xFF0D0D0E).copy(alpha = 0.64f),
    shadow = Color.Black.copy(alpha = 0.36f),
    error = Color(0xFFFF6B72),
    glassBrightness = 0f,
    glassBlurDp = 8f
)

private fun materialTokensFor(dark: Boolean): CampusMaterialTokens {
    val wallpaperTokens = if (dark) {
        CampusThemeController.wallpaperDarkTokens
    } else {
        CampusThemeController.wallpaperLightTokens
    }
    if (wallpaperTokens != null) return wallpaperTokens
    return if (dark) DarkMaterialTokens else LightMaterialTokens
}

private fun materialComposeColorsFromTokens(
    dark: Boolean,
    tokens: CampusMaterialTokens
): CampusComposeColors = CampusComposeColors(
    isDark = dark,
    uiStyle = CampusUiStyle.MATERIAL_DESIGN,
    material = tokens,
    accent = tokens.primary,
    pageBackground = tokens.background,
    pageGradient = listOf(tokens.background, tokens.background),
    surface = tokens.surfaceContainerLow,
    primaryText = tokens.onSurface,
    secondaryText = tokens.onSurfaceVariant,
    tertiaryText = tokens.outline,
    glassSurface = tokens.surfaceContainerLow,
    glassSubtleSurface = tokens.surfaceContainer,
    glassStrongSurface = tokens.surfaceContainerHigh,
    glassOutline = tokens.outlineVariant,
    divider = tokens.outlineVariant,
    selectedSurface = tokens.secondaryContainer,
    dialogScrim = Color.Black.copy(alpha = if (dark) 0.56f else 0.32f),
    shadow = Color.Black.copy(alpha = if (dark) 0.42f else 0.12f),
    error = tokens.error,
    glassBrightness = 0f,
    glassBlurDp = 0f
)

internal fun campusComposeColors(
    dark: Boolean,
    uiStyle: CampusUiStyle = CampusThemeController.uiStyle
): CampusComposeColors = when (uiStyle) {
    CampusUiStyle.MATERIAL_DESIGN -> materialComposeColorsFromTokens(
        dark = dark,
        tokens = materialTokensFor(dark)
    )
    CampusUiStyle.LIQUID_GLASS -> if (dark) DarkCampusColors else LightCampusColors
}

internal data class CampusAndroidColors(
    val isDark: Boolean,
    val pageBackground: Int,
    val publicPageBackground: Int,
    val surface: Int,
    val cardOutline: Int,
    val fieldDivider: Int,
    val toggleBackground: Int,
    val scheduleBackground: Int,
    val gradient: IntArray,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val primary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val navigationBar: Int,
    val outline: Int,
    val disabledOutline: Int,
    val error: Int
)

private val LightAndroidColors = CampusAndroidColors(
    isDark = false,
    pageBackground = 0xFFF4F6FC.toInt(),
    publicPageBackground = 0xFFF1F3F9.toInt(),
    surface = 0xFFF7F8FC.toInt(),
    cardOutline = 0xFFDCDFe8.toInt(),
    fieldDivider = 0xFFC2C4CC.toInt(),
    toggleBackground = 0xFFEFF1F3.toInt(),
    scheduleBackground = 0xFFEEF2FA.toInt(),
    gradient = intArrayOf(
        0xFFF3F2F9.toInt(),
        0xFFF0F1F9.toInt(),
        0xFFEBEFF8.toInt(),
        0xFFE3EBF7.toInt(),
        0xFFD9E5F4.toInt()
    ),
    primaryText = 0xFF1C2230.toInt(),
    secondaryText = 0xFF666F85.toInt(),
    accent = 0xFF0088FF.toInt(),
    primary = 0xFF4C5CC4.toInt(),
    primaryContainer = 0xFFE8EBFF.toInt(),
    onPrimaryContainer = 0xFF1C2230.toInt(),
    navigationBar = 0xFFD9E5F4.toInt(),
    outline = 0xFFDCE1ED.toInt(),
    disabledOutline = 0xFFE8EAEF.toInt(),
    error = 0xFFBB3038.toInt()
)

private val DarkAndroidColors = CampusAndroidColors(
    isDark = true,
    pageBackground = 0xFF1B1B1E.toInt(),
    publicPageBackground = 0xFF1B1B1E.toInt(),
    surface = 0xFF242426.toInt(),
    cardOutline = 0xFF303034.toInt(),
    fieldDivider = 0xFF55555B.toInt(),
    toggleBackground = 0xFF202023.toInt(),
    scheduleBackground = 0xFF1B1B1E.toInt(),
    gradient = intArrayOf(
        0xFF242427.toInt(),
        0xFF212124.toInt(),
        0xFF1D1D20.toInt(),
        0xFF1F1F22.toInt(),
        0xFF232326.toInt()
    ),
    primaryText = 0xFFF2F2F3.toInt(),
    secondaryText = 0xFFB3B3B8.toInt(),
    accent = 0xFF0091FF.toInt(),
    primary = 0xFF8DA0E8.toInt(),
    primaryContainer = 0xFF2B2B30.toInt(),
    onPrimaryContainer = 0xFFF2F2F3.toInt(),
    navigationBar = 0xFF232326.toInt(),
    outline = 0xFF343438.toInt(),
    disabledOutline = 0xFF29292C.toInt(),
    error = 0xFFFF6B72.toInt()
)

private fun materialAndroidColorsFromTokens(
    dark: Boolean,
    tokens: CampusMaterialTokens
): CampusAndroidColors {
    val bg = tokens.background.toArgb()
    return CampusAndroidColors(
        isDark = dark,
        pageBackground = bg,
        publicPageBackground = bg,
        surface = tokens.surfaceContainerLow.toArgb(),
        cardOutline = tokens.outlineVariant.toArgb(),
        fieldDivider = tokens.outline.toArgb(),
        toggleBackground = tokens.surfaceContainerHigh.toArgb(),
        scheduleBackground = bg,
        gradient = intArrayOf(bg, bg),
        primaryText = tokens.onSurface.toArgb(),
        secondaryText = tokens.onSurfaceVariant.toArgb(),
        accent = tokens.primary.toArgb(),
        primary = tokens.primary.toArgb(),
        primaryContainer = tokens.primaryContainer.toArgb(),
        onPrimaryContainer = tokens.onPrimaryContainer.toArgb(),
        navigationBar = tokens.surfaceContainer.toArgb(),
        outline = tokens.outlineVariant.toArgb(),
        disabledOutline = tokens.surfaceContainerHighest.toArgb(),
        error = tokens.error.toArgb()
    )
}

internal fun campusAndroidColors(context: Context): CampusAndroidColors {
    val dark = CampusThemeController.isDark(context)
    return if (CampusThemeController.isMaterialDesign) {
        materialAndroidColorsFromTokens(dark, materialTokensFor(dark))
    } else {
        if (dark) DarkAndroidColors else LightAndroidColors
    }
}

internal val LocalCampusComposeColors = staticCompositionLocalOf { LightCampusColors }

internal object CampusComposeTheme {
    val colors: CampusComposeColors
        @Composable get() = LocalCampusComposeColors.current
}

@Composable
internal fun CampusComposeTheme(content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (CampusThemeController.mode) {
        CampusThemeMode.SYSTEM -> systemDark
        CampusThemeMode.LIGHT -> false
        CampusThemeMode.DARK -> true
    }
    // 订阅壁纸莫奈色板状态，设置或清除 App 内背景图片时立即触发 Compose 重组。
    @Suppress("UNUSED_VARIABLE")
    val lightMonet = CampusThemeController.wallpaperLightTokens
    @Suppress("UNUSED_VARIABLE")
    val darkMonet = CampusThemeController.wallpaperDarkTokens
    val colors = campusComposeColors(
        dark = dark,
        uiStyle = CampusThemeController.uiStyle
    )
    CompositionLocalProvider(
        LocalCampusComposeColors provides colors,
        content = content
    )
}
