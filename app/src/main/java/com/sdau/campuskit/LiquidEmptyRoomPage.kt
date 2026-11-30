package com.sdau.campuskit

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import java.util.Locale
import kotlin.math.roundToInt

/** 空教室查询页（方案二：日历周条 + 紧凑时间轴 + 4列楼层矩阵 + 底部单手搜索岛）。 */

@Immutable
internal data class EmptyRoomBuildingGroup(
    val title: String,
    val accentColor: Int,
    val rooms: List<String>
)

@Immutable
internal data class EmptyRoomSectionSlot(
    val code: String,
    val shortLabel: String,
    val fullLabel: String,
    val startTime: String
)

@Immutable
internal data class EmptyRoomUiState(
    val campus: String = "泮河校区",
    val week: Int = 1,
    val weekday: Int = 1,
    val sectionCode: String = "0102",
    val todayWeek: Int = 1,
    val todayWeekday: Int = 1,
    val loading: Boolean = false,
    val continuousLoading: Boolean = false,
    val fullDayLoading: Boolean = false,
    val loadError: String? = null,
    val groups: List<EmptyRoomBuildingGroup> = emptyList(),
    val preferredGroupTitle: String? = null,
    val daySectionRoomKeys: Map<String, Set<String>> = emptyMap(),
    val favorites: Set<String> = emptySet(),
    val onlyContinuous: Boolean = false,
    val onlyFavorites: Boolean = false,
    val searchQuery: String = "",
    val selectedRoom: Pair<String, String>? = null
)

private val EMPTY_ROOM_CAMPUSES = listOf("泮河校区", "岱宗校区", "西北片区")
private val EMPTY_ROOM_WEEKDAYS = listOf("一", "二", "三", "四", "五", "六", "日")
private val EMPTY_ROOM_FLOOR_REGEX = Regex("(?<!\\d)([1-9])\\d{2}(?!\\d)")

internal fun emptyRoomSectionSlots(): List<EmptyRoomSectionSlot> {
    val ranges = ScheduleTimePolicy.displayRanges(ScheduleTimePolicy.currentMode())
    return listOf(
        EmptyRoomSectionSlot("0102", "1-2", "第一大节", ranges.getOrNull(0)?.first ?: "8:00"),
        EmptyRoomSectionSlot("0304", "3-4", "第二大节", ranges.getOrNull(2)?.first ?: "10:00"),
        EmptyRoomSectionSlot("中午", "午", "中午", "12:00"),
        EmptyRoomSectionSlot("0506", "5-6", "第三大节", ranges.getOrNull(4)?.first ?: "14:00"),
        EmptyRoomSectionSlot("0708", "7-8", "第四大节", ranges.getOrNull(6)?.first ?: "16:00"),
        EmptyRoomSectionSlot("0910", "9-10", "第五大节", ranges.getOrNull(8)?.first ?: "19:00"),
        EmptyRoomSectionSlot("晚间", "晚", "晚间", "21:00")
    )
}

internal fun nextEmptyRoomSectionCode(code: String): String? {
    val slots = emptyRoomSectionSlots()
    val index = slots.indexOfFirst { it.code == code }
    return if (index in 0 until slots.lastIndex) slots[index + 1].code else null
}

internal fun emptyRoomMatchKey(room: String): String = room
    .replace(Regex("\\s+"), "")
    .replace('＃', '#')
    .replace('Ｓ', 'S')
    .uppercase(Locale.ROOT)

internal fun extractEmptyRoomFloor(room: String): String? {
    val match = EMPTY_ROOM_FLOOR_REGEX.find(room) ?: return null
    val floor = match.groupValues.getOrNull(1) ?: return null
    return "${floor}F"
}

private fun emptyRoomFloorOrder(floor: String?): Int =
    floor?.removeSuffix("F")?.toIntOrNull() ?: Int.MAX_VALUE

internal fun createEmptyRoomLiquidPageView(
    context: Context,
    uiState: State<EmptyRoomUiState>,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette,
    onCampusChange: (String) -> Unit,
    onWeekChange: (Int) -> Unit,
    onPickWeekClick: () -> Unit,
    onWeekdayChange: (Int) -> Unit,
    onSectionChange: (String) -> Unit,
    onNowClick: () -> Unit,
    onToggleContinuous: () -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    onRoomClick: (String, String) -> Unit,
    onCloseInspector: () -> Unit,
    onToggleRoomFavorite: (String) -> Unit,
    onCopyRoom: (String, String) -> Unit,
    onLoadFullDay: () -> Unit,
    onRetry: () -> Unit
): View = composeHostView(context) {
    EmptyRoomLiquidPage(
        state = uiState.value,
        pageBackgroundBitmap = pageBackgroundBitmap,
        pageBackgroundScrim = pageBackgroundScrim,
        textPalette = textPalette,
        onCampusChange = onCampusChange,
        onWeekChange = onWeekChange,
        onPickWeekClick = onPickWeekClick,
        onWeekdayChange = onWeekdayChange,
        onSectionChange = onSectionChange,
        onNowClick = onNowClick,
        onToggleContinuous = onToggleContinuous,
        onToggleOnlyFavorites = onToggleOnlyFavorites,
        onSearchQueryChange = onSearchQueryChange,
        onClearAllFilters = onClearAllFilters,
        onRoomClick = onRoomClick,
        onCloseInspector = onCloseInspector,
        onToggleRoomFavorite = onToggleRoomFavorite,
        onCopyRoom = onCopyRoom,
        onLoadFullDay = onLoadFullDay,
        onRetry = onRetry
    )
}

@Composable
private fun EmptyRoomLiquidPage(
    state: EmptyRoomUiState,
    pageBackgroundBitmap: Bitmap?,
    pageBackgroundScrim: Int,
    textPalette: ScheduleTextPalette,
    onCampusChange: (String) -> Unit,
    onWeekChange: (Int) -> Unit,
    onPickWeekClick: () -> Unit,
    onWeekdayChange: (Int) -> Unit,
    onSectionChange: (String) -> Unit,
    onNowClick: () -> Unit,
    onToggleContinuous: () -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    onRoomClick: (String, String) -> Unit,
    onCloseInspector: () -> Unit,
    onToggleRoomFavorite: (String) -> Unit,
    onCopyRoom: (String, String) -> Unit,
    onLoadFullDay: () -> Unit,
    onRetry: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val backdrop = rememberLayerBackdrop()
    val pageBackgroundImage = remember(pageBackgroundBitmap) {
        pageBackgroundBitmap?.asImageBitmap()
    }
    val pageGradient = Brush.linearGradient(themeColors.pageGradient)
    val isMaterial = themeColors.isMaterialDesign
    val hasCustomWallpaper = pageBackgroundImage != null
    val textPrimary = Color(textPalette.primary)
    val textSecondary = Color(textPalette.secondary)
    val textShadow = if (isMaterial) null else scheduleTextShadow(textPalette)
    val cardPrimary = if (isMaterial) themeColors.material.onSurface else textPrimary
    val cardSecondary = if (isMaterial) themeColors.material.onSurfaceVariant else textSecondary
    val secondaryWeight = if (textPalette.adaptive && !isMaterial) FontWeight.Bold else FontWeight.Medium

    val slots = remember { emptyRoomSectionSlots() }
    val currentSlot = slots.firstOrNull { it.code == state.sectionCode } ?: slots.first()
    val nextCode = remember(state.sectionCode) { nextEmptyRoomSectionCode(state.sectionCode) }
    val nextSectionRooms = nextCode?.let { state.daySectionRoomKeys[it] }

    var campusMenuExpanded by remember { mutableStateOf(false) }
    var campusAnchorOffset by remember { mutableStateOf(IntOffset.Zero) }
    var campusAnchorSize by remember { mutableStateOf(IntSize.Zero) }
    var manualExpandedOverrides by remember(state.campus) { mutableStateOf(mapOf<String, Boolean>()) }

    val filteredGroups = remember(
        state.groups,
        state.searchQuery,
        state.onlyFavorites,
        state.favorites
    ) {
        val query = state.searchQuery.trim()
        state.groups.mapNotNull { group ->
            val buildingMatchesQuery = query.isNotBlank() && group.title.contains(query, ignoreCase = true)
            val rooms = group.rooms.filter { room ->
                val key = emptyRoomMatchKey(room)
                val matchesFavorite = !state.onlyFavorites || key in state.favorites
                val matchesQuery = query.isBlank() || buildingMatchesQuery ||
                    room.contains(query, ignoreCase = true)
                matchesFavorite && matchesQuery
            }
            if (rooms.isEmpty()) null else group.copy(rooms = rooms)
        }
    }

    val defaultExpandedTitle = remember(filteredGroups, state.preferredGroupTitle) {
        state.preferredGroupTitle?.takeIf { pref -> filteredGroups.any { it.title == pref } }
            ?: filteredGroups.firstOrNull()?.title
    }
    val hasLocalFilter = state.searchQuery.isNotBlank() || state.onlyFavorites
    val bottomPadding = if (state.selectedRoom != null) 172.dp else 24.dp

    Box(Modifier.fillMaxSize()) {
        PageAlignedBackdropSource(
            backdrop = backdrop,
            pageBackgroundImage = pageBackgroundImage,
            pageBackgroundScrim = pageBackgroundScrim,
            pageGradient = pageGradient
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "empty_room_header") {
                EmptyRoomHeaderBar(
                    campus = state.campus,
                    campusMenuExpanded = campusMenuExpanded,
                    backdrop = backdrop,
                    textPrimary = textPrimary,
                    textShadow = textShadow,
                    onCampusButtonPositioned = { offset, size ->
                        if (campusAnchorOffset != offset) campusAnchorOffset = offset
                        if (campusAnchorSize != size) campusAnchorSize = size
                    },
                    onToggleCampusMenu = { campusMenuExpanded = !campusMenuExpanded },
                    onNowClick = {
                        campusMenuExpanded = false
                        onNowClick()
                    }
                )
            }

            item(key = "empty_room_controls") {
                EmptyRoomScheduleControlsCard(
                    state = state,
                    currentSlot = currentSlot,
                    slots = slots,
                    backdrop = backdrop,
                    hasCustomWallpaper = hasCustomWallpaper,
                    cardPrimary = cardPrimary,
                    cardSecondary = cardSecondary,
                    cardShadow = textShadow,
                    secondaryWeight = secondaryWeight,
                    onWeekChange = onWeekChange,
                    onPickWeekClick = onPickWeekClick,
                    onWeekdayChange = onWeekdayChange,
                    onSectionChange = onSectionChange,
                    onLoadFullDay = onLoadFullDay
                )
            }

            item(key = "empty_room_search") {
                EmptyRoomInlineSearchBar(
                    searchQuery = state.searchQuery,
                    onlyFavorites = state.onlyFavorites,
                    backdrop = backdrop,
                    hasCustomWallpaper = hasCustomWallpaper,
                    cardPrimary = cardPrimary,
                    cardSecondary = cardSecondary,
                    onSearchQueryChange = onSearchQueryChange,
                    onToggleOnlyFavorites = onToggleOnlyFavorites
                )
            }

            when {
                state.loading && state.groups.isEmpty() -> {
                    item(key = "empty_room_loading") {
                        EmptyRoomStateCard(
                            backdrop = backdrop,
                            hasCustomWallpaper = hasCustomWallpaper,
                            clickable = false,
                            onClick = {}
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                MaterialCircularProgressIndicator(
                                    size = 34.dp,
                                    strokeWidth = 3.2.dp,
                                    color = if (isMaterial) themeColors.material.primary else themeColors.accent,
                                    trackColor = if (isMaterial) {
                                        themeColors.material.secondaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        themeColors.glassOutline.copy(alpha = 0.35f)
                                    }
                                )
                                BasicText(
                                    "正在整理空闲教室",
                                    style = TextStyle(
                                        color = cardSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = secondaryWeight,
                                        shadow = textShadow
                                    )
                                )
                            }
                        }
                    }
                }

                !state.loadError.isNullOrBlank() && state.groups.isEmpty() -> {
                    item(key = "empty_room_error") {
                        EmptyRoomStateCard(
                            backdrop = backdrop,
                            hasCustomWallpaper = hasCustomWallpaper,
                            clickable = true,
                            onClick = onRetry
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(
                                    "!",
                                    style = TextStyle(
                                        color = if (isMaterial) themeColors.material.error else themeColors.error,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                BasicText(
                                    state.loadError,
                                    style = TextStyle(
                                        color = cardSecondary,
                                        fontSize = 13.5f.sp,
                                        fontWeight = secondaryWeight,
                                        textAlign = TextAlign.Center,
                                        shadow = textShadow
                                    )
                                )
                                BasicText(
                                    "点击重试",
                                    style = TextStyle(
                                        color = if (isMaterial) themeColors.material.primary else themeColors.accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                filteredGroups.isEmpty() -> {
                    item(key = "empty_room_empty") {
                        EmptyRoomStateCard(
                            backdrop = backdrop,
                            hasCustomWallpaper = hasCustomWallpaper,
                            clickable = false,
                            onClick = {}
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val titleText = if (hasLocalFilter && state.groups.isNotEmpty()) {
                                    "当前筛选下暂无匹配教室"
                                } else {
                                    "暂无空闲教室"
                                }
                                val subText = if (hasLocalFilter && state.groups.isNotEmpty()) {
                                    "可以尝试关闭「仅看连空 / 收藏」或更换关键字"
                                } else {
                                    "当前校区与时段暂未找到可用教室，可切换星期或节次"
                                }
                                BasicText(
                                    titleText,
                                    style = TextStyle(
                                        color = cardPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        shadow = textShadow
                                    )
                                )
                                BasicText(
                                    subText,
                                    style = TextStyle(
                                        color = cardSecondary,
                                        fontSize = 12.5f.sp,
                                        fontWeight = secondaryWeight,
                                        textAlign = TextAlign.Center,
                                        shadow = textShadow
                                    )
                                )
                                if (hasLocalFilter && state.groups.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    val clearBg = if (isMaterial) {
                                        themeColors.material.primaryContainer
                                    } else {
                                        themeColors.glassStrongSurface
                                    }
                                    val clearText = if (isMaterial) {
                                        themeColors.material.onPrimaryContainer
                                    } else {
                                        cardPrimary
                                    }
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(clearBg, CircleShape)
                                            .then(
                                                if (isMaterial) {
                                                    Modifier.materialRippleClickable(
                                                        rippleColor = clearText,
                                                        onClick = onClearAllFilters
                                                    )
                                                } else {
                                                    Modifier
                                                        .border(1.dp, themeColors.glassOutline, CircleShape)
                                                        .clickable(role = Role.Button, onClick = onClearAllFilters)
                                                }
                                            )
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        BasicText(
                                            "清空筛选",
                                            style = TextStyle(
                                                color = clearText,
                                                fontSize = 12.5f.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    items(
                        items = filteredGroups,
                        key = { "${state.campus}:${it.title}" }
                    ) { group ->
                        val groupKey = "${state.campus}:${group.title}"
                        val expanded = if (hasLocalFilter) {
                            true
                        } else {
                            manualExpandedOverrides[groupKey] ?: (group.title == defaultExpandedTitle)
                        }
                        EmptyRoomMatrixBuildingCard(
                            group = group,
                            expanded = expanded,
                            selectedRoom = state.selectedRoom,
                            favorites = state.favorites,
                            nextSectionRooms = nextSectionRooms,
                            backdrop = backdrop,
                            hasCustomWallpaper = hasCustomWallpaper,
                            cardPrimary = cardPrimary,
                            cardSecondary = cardSecondary,
                            cardShadow = textShadow,
                            secondaryWeight = secondaryWeight,
                            onToggleExpand = {
                                manualExpandedOverrides = manualExpandedOverrides + (groupKey to !expanded)
                            },
                            onRoomClick = { room -> onRoomClick(group.title, room) }
                        )
                    }
                }
            }
        }

        if (state.selectedRoom != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            ) {
                EmptyRoomInspectorCard(
                    buildingTitle = state.selectedRoom.first,
                    room = state.selectedRoom.second,
                    state = state,
                    slots = slots,
                    backdrop = backdrop,
                    onSectionChange = onSectionChange,
                    onClose = onCloseInspector,
                    onToggleFavorite = { onToggleRoomFavorite(state.selectedRoom.second) }
                )
            }
        }

        if (campusMenuExpanded) {
            EmptyRoomCampusDropdownOverlay(
                selectedCampus = state.campus,
                anchorOffset = campusAnchorOffset,
                anchorSize = campusAnchorSize,
                backdrop = backdrop,
                onDismiss = { campusMenuExpanded = false },
                onSelectCampus = { campus ->
                    campusMenuExpanded = false
                    onCampusChange(campus)
                }
            )
        }
    }
}

@Composable
private fun EmptyRoomHeaderBar(
    campus: String,
    campusMenuExpanded: Boolean,
    backdrop: Backdrop,
    textPrimary: Color,
    textShadow: Shadow?,
    onCampusButtonPositioned: (IntOffset, IntSize) -> Unit,
    onToggleCampusMenu: () -> Unit,
    onNowClick: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val arrowRotation by animateFloatAsState(
        targetValue = if (campusMenuExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "emptyRoomCampusArrow"
    )

    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            "空教室查询",
            modifier = Modifier.weight(1f),
            style = TextStyle(
                color = textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                shadow = textShadow
            )
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val chipShape = if (isMaterial) CircleShape else RoundedRectangle(18.dp)
            val chipTextColor = if (isMaterial) m.onSecondaryContainer else textPrimary
            Row(
                Modifier
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        onCampusButtonPositioned(
                            IntOffset(pos.x.roundToInt(), pos.y.roundToInt()),
                            coords.size
                        )
                    }
                    .height(36.dp)
                    .then(
                        if (isMaterial) {
                            Modifier.materialSurface(
                                shape = CircleShape,
                                level = MaterialSurfaceLevel.SECONDARY_CONTAINER,
                                border = false,
                                elevationDp = if (themeColors.isDark) 0.dp else 1.dp
                            )
                        } else {
                            Modifier.drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    if (themeColors.isDark) colorControls(brightness = 0f, saturation = 0.54f)
                                    blur(8.dp.toPx())
                                    lens(10.dp.toPx(), 20.dp.toPx())
                                },
                                shadow = null,
                                highlight = {
                                    Highlight.Default.copy(alpha = if (themeColors.isDark) 0.14f else 0.60f)
                                },
                                onDrawSurface = { drawRect(themeColors.glassSurface) }
                            )
                        }
                    )
                    .clip(if (isMaterial) CircleShape else RoundedCornerShape(18.dp))
                    .then(
                        if (isMaterial) {
                            Modifier.materialRippleClickable(rippleColor = chipTextColor, onClick = onToggleCampusMenu)
                        } else {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onToggleCampusMenu
                            )
                        }
                    )
                    .padding(start = 12.dp, end = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                BasicText(
                    campus,
                    style = TextStyle(
                        color = chipTextColor,
                        fontSize = 12.5f.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = if (isMaterial) null else textShadow
                    ),
                    maxLines = 1
                )
                Canvas(
                    Modifier
                        .size(13.dp)
                        .graphicsLayer { rotationZ = arrowRotation }
                ) {
                    val sw = 1.7.dp.toPx()
                    val tip = Offset(size.width * 0.5f, size.height * 0.65f)
                    drawLine(chipTextColor, Offset(size.width * 0.20f, size.height * 0.35f), tip, sw, StrokeCap.Round)
                    drawLine(chipTextColor, tip, Offset(size.width * 0.80f, size.height * 0.35f), sw, StrokeCap.Round)
                }
            }

            val nowIconColor = if (isMaterial) m.onPrimaryContainer else themeColors.accent
            Box(
                Modifier
                    .size(36.dp)
                    .then(
                        if (isMaterial) {
                            Modifier.materialSurface(
                                shape = CircleShape,
                                level = MaterialSurfaceLevel.PRIMARY_CONTAINER,
                                border = false,
                                elevationDp = if (themeColors.isDark) 0.dp else 1.dp
                            )
                        } else {
                            Modifier.drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    if (themeColors.isDark) colorControls(brightness = 0f, saturation = 0.54f)
                                    blur(8.dp.toPx())
                                    lens(10.dp.toPx(), 20.dp.toPx())
                                },
                                shadow = null,
                                highlight = {
                                    Highlight.Default.copy(alpha = if (themeColors.isDark) 0.14f else 0.60f)
                                },
                                onDrawSurface = { drawRect(themeColors.glassSurface) }
                            )
                        }
                    )
                    .clip(CircleShape)
                    .then(
                        if (isMaterial) {
                            Modifier.materialRippleClickable(rippleColor = nowIconColor, onClick = onNowClick)
                        } else {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onNowClick
                            )
                        }
                    )
                    .semantics { contentDescription = "定位到此刻时段" },
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(17.dp)) {
                    val sw = 1.8.dp.toPx()
                    drawCircle(
                        color = nowIconColor,
                        radius = size.minDimension * 0.42f,
                        style = Stroke(width = sw)
                    )
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    drawLine(nowIconColor, center, Offset(size.width * 0.5f, size.height * 0.27f), sw, StrokeCap.Round)
                    drawLine(nowIconColor, center, Offset(size.width * 0.68f, size.height * 0.58f), sw, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun EmptyRoomScheduleControlsCard(
    state: EmptyRoomUiState,
    currentSlot: EmptyRoomSectionSlot,
    slots: List<EmptyRoomSectionSlot>,
    backdrop: Backdrop,
    hasCustomWallpaper: Boolean,
    cardPrimary: Color,
    cardSecondary: Color,
    cardShadow: Shadow?,
    secondaryWeight: FontWeight,
    onWeekChange: (Int) -> Unit,
    onPickWeekClick: () -> Unit,
    onWeekdayChange: (Int) -> Unit,
    onSectionChange: (String) -> Unit,
    onLoadFullDay: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val cardShape = RoundedCornerShape(20.dp)
    val glassShape = RoundedRectangle(20.dp)

    Box(
        Modifier
            .fillMaxWidth()
            .clip(if (isMaterial) cardShape else RoundedCornerShape(20.dp))
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(
                    if (isMaterial) {
                        Modifier.materialSurface(
                            shape = cardShape,
                            level = MaterialSurfaceLevel.LOW,
                            border = true,
                            elevationDp = 0.dp,
                            translucentOverWallpaper = hasCustomWallpaper
                        )
                    } else {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { glassShape },
                            effects = {
                                vibrancy()
                                if (themeColors.isDark) colorControls(brightness = 0f, saturation = 0.54f)
                            },
                            shadow = null,
                            highlight = {
                                Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.50f)
                            },
                            onDrawSurface = {
                                drawRect(
                                    if (themeColors.isDark) themeColors.glassSurface
                                    else Color(0xFFEEF1F8).copy(alpha = 0.28f)
                                )
                            }
                        )
                    }
                )
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 上排：周次微调 + 当前日期摘要 + 仅看连空开关
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val stepBtnBg = if (isMaterial) m.surfaceContainerHigh else themeColors.glassSubtleSurface
                    val canPrev = state.week > 1
                    val canNext = state.week < 20
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(stepBtnBg, RoundedCornerShape(8.dp))
                            .clickable(enabled = canPrev, role = Role.Button) {
                                onWeekChange((state.week - 1).coerceAtLeast(1))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "‹",
                            style = TextStyle(
                                color = if (canPrev) cardPrimary else cardSecondary.copy(alpha = 0.35f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onPickWeekClick)
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "第${state.week}周",
                            style = TextStyle(
                                color = cardPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = cardShadow
                            )
                        )
                    }
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(stepBtnBg, RoundedCornerShape(8.dp))
                            .clickable(enabled = canNext, role = Role.Button) {
                                onWeekChange((state.week + 1).coerceAtMost(20))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "›",
                            style = TextStyle(
                                color = if (canNext) cardPrimary else cardSecondary.copy(alpha = 0.35f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    BasicText(
                        "周${EMPTY_ROOM_WEEKDAYS[(state.weekday - 1).coerceIn(0, 6)]} · ${currentSlot.fullLabel}",
                        style = TextStyle(
                            color = cardSecondary,
                            fontSize = 11.5f.sp,
                            fontWeight = secondaryWeight,
                            shadow = cardShadow
                        ),
                        modifier = Modifier.padding(start = 4.dp),
                        maxLines = 1
                    )
                }

                // 查全天按钮
                val allSectionsLoaded = slots.all { it.code in state.daySectionRoomKeys }
                val fullDayBg = when {
                    allSectionsLoaded && isMaterial -> if (themeColors.isDark) Color(0xFF153D31) else Color(0xFFD7F5E8)
                    allSectionsLoaded -> Color(0xFF10B981).copy(alpha = if (themeColors.isDark) 0.28f else 0.20f)
                    isMaterial -> m.primaryContainer
                    else -> themeColors.accent.copy(alpha = if (themeColors.isDark) 0.24f else 0.16f)
                }
                val fullDayBorder = when {
                    allSectionsLoaded -> Color(0xFF10B981).copy(alpha = 0.55f)
                    isMaterial -> Color.Transparent
                    else -> themeColors.glassOutline.copy(alpha = 0.55f)
                }
                val fullDayTextColor = when {
                    allSectionsLoaded -> if (themeColors.isDark) Color(0xFF7BE8BE) else Color(0xFF0A6B46)
                    isMaterial -> m.onPrimaryContainer
                    else -> if (themeColors.isDark) Color.White else themeColors.accent
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(fullDayBg, CircleShape)
                        .then(
                            if (fullDayBorder != Color.Transparent) Modifier.border(1.dp, fullDayBorder, CircleShape)
                            else Modifier
                        )
                        .then(
                            if (isMaterial) {
                                Modifier.materialRippleClickable(
                                    enabled = !allSectionsLoaded && !state.fullDayLoading,
                                    rippleColor = fullDayTextColor,
                                    onClick = onLoadFullDay
                                )
                            } else {
                                Modifier.clickable(
                                    enabled = !allSectionsLoaded && !state.fullDayLoading,
                                    role = Role.Button,
                                    onClick = onLoadFullDay
                                )
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        when {
                            state.fullDayLoading -> "查询中…"
                            allSectionsLoaded -> "已加载全天"
                            else -> "查全天"
                        },
                        style = TextStyle(
                            color = fullDayTextColor,
                            fontSize = 11.5f.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // 中排：7 列日历星期条
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EMPTY_ROOM_WEEKDAYS.forEachIndexed { index, label ->
                    val day = index + 1
                    val selected = day == state.weekday
                    val isToday = state.week == state.todayWeek && day == state.todayWeekday
                    val dayBg = when {
                        selected && isMaterial -> m.primary
                        selected -> if (themeColors.isDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.88f)
                        else -> Color.Transparent
                    }
                    val dayTextColor = when {
                        selected && isMaterial -> m.onPrimary
                        selected -> if (themeColors.isDark) Color.White else themeColors.accent
                        else -> cardPrimary.copy(alpha = 0.78f)
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(dayBg, RoundedCornerShape(11.dp))
                            .then(
                                if (selected && !isMaterial) {
                                    Modifier.border(
                                        1.dp,
                                        themeColors.glassOutline.copy(alpha = 0.75f),
                                        RoundedCornerShape(11.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(role = Role.Button) { onWeekdayChange(day) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = dayTextColor,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                shadow = if (selected) null else cardShadow
                            )
                        )
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isToday && selected && isMaterial -> m.onPrimary
                                        isToday -> Color(0xFF10B981)
                                        else -> Color.Transparent
                                    },
                                    CircleShape
                                )
                        )
                    }
                }
            }

            // 细分割线
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        if (isMaterial) m.outlineVariant.copy(alpha = 0.5f)
                        else cardSecondary.copy(alpha = 0.16f)
                    )
            )

            // 下排：紧凑时间轴节次条 + 右下角图例
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { }
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                slots.forEach { slot ->
                    val selected = slot.code == state.sectionCode
                    val slotBg = when {
                        selected && isMaterial -> m.onSurface
                        selected -> if (themeColors.isDark) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.90f)
                        isMaterial -> m.surfaceContainerHigh
                        else -> themeColors.glassSubtleSurface
                    }
                    val slotTextColor = when {
                        selected && isMaterial -> m.surface
                        selected -> if (themeColors.isDark) Color.White else themeColors.accent
                        else -> cardPrimary
                    }
                    val slotSubColor = when {
                        selected && isMaterial -> m.surface.copy(alpha = 0.78f)
                        selected -> slotTextColor.copy(alpha = 0.80f)
                        else -> cardSecondary
                    }
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(slotBg, RoundedCornerShape(11.dp))
                            .then(
                                if (selected && !isMaterial) {
                                    Modifier.border(1.dp, themeColors.glassOutline, RoundedCornerShape(11.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(role = Role.Button) { onSectionChange(slot.code) }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BasicText(
                            slot.shortLabel,
                            style = TextStyle(
                                color = slotTextColor,
                                fontSize = 11.5f.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        BasicText(
                            slot.startTime,
                            style = TextStyle(
                                color = slotSubColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotItem(
                        dotColor = Color(0xFF10B981),
                        label = "连空",
                        textColor = cardSecondary,
                        textShadow = cardShadow,
                        fontWeight = secondaryWeight
                    )
                    LegendDotItem(
                        dotColor = Color(0xFFF59E0B),
                        label = "收藏",
                        textColor = cardSecondary,
                        textShadow = cardShadow,
                        fontWeight = secondaryWeight
                    )
                }
            }
        }
    }
}

private data class EmptyRoomMatrixRow(
    val key: String,
    val floorLabel: String?,
    val showFloorBadge: Boolean,
    val topGapDp: Int,
    val rooms: List<String>
)

@Composable
private fun EmptyRoomMatrixBuildingCard(
    group: EmptyRoomBuildingGroup,
    expanded: Boolean,
    selectedRoom: Pair<String, String>?,
    favorites: Set<String>,
    nextSectionRooms: Set<String>?,
    backdrop: Backdrop,
    hasCustomWallpaper: Boolean,
    cardPrimary: Color,
    cardSecondary: Color,
    cardShadow: Shadow?,
    secondaryWeight: FontWeight,
    onToggleExpand: () -> Unit,
    onRoomClick: (String) -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val cardShape = RoundedCornerShape(18.dp)
    val glassShape = RoundedRectangle(20.dp)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "emptyRoomBuildingChevron"
    )

    val floorSections = remember(group.rooms) {
        val grouped = linkedMapOf<String, MutableList<String>>()
        var hasRecognizedFloor = false
        group.rooms.forEach { room ->
            val floor = extractEmptyRoomFloor(room)
            if (floor != null) hasRecognizedFloor = true
            val key = floor ?: "其他"
            grouped.getOrPut(key) { mutableListOf() }.add(room)
        }
        if (!hasRecognizedFloor) {
            listOf(null to group.rooms)
        } else {
            grouped.entries
                .sortedBy { (floor, _) -> if (floor == "其他") Int.MAX_VALUE else emptyRoomFloorOrder(floor) }
                .map { (floor, rooms) -> floor to rooms }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(if (isMaterial) cardShape else RoundedCornerShape(20.dp))
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(
                    if (isMaterial) {
                        Modifier.materialSurface(
                            shape = cardShape,
                            level = MaterialSurfaceLevel.LOW,
                            border = true,
                            elevationDp = 0.dp,
                            translucentOverWallpaper = hasCustomWallpaper
                        )
                    } else {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { glassShape },
                            effects = {
                                vibrancy()
                                if (themeColors.isDark) colorControls(brightness = 0f, saturation = 0.54f)
                            },
                            shadow = null,
                            highlight = {
                                Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.50f)
                            },
                            onDrawSurface = {
                                drawRect(
                                    if (themeColors.isDark) themeColors.glassSurface
                                    else Color(0xFFEEF1F8).copy(alpha = 0.28f)
                                )
                            }
                        )
                    }
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleExpand
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .padding(end = 9.dp)
                        .size(width = 4.5f.dp, height = 19.dp)
                        .clip(CircleShape)
                        .background(Color(group.accentColor), CircleShape)
                )
                BasicText(
                    group.title,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        color = cardPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = cardShadow
                    )
                )
                BasicText(
                    "${group.rooms.size} 间",
                    style = TextStyle(
                        color = cardSecondary,
                        fontSize = 12.sp,
                        fontWeight = secondaryWeight,
                        shadow = cardShadow
                    ),
                    modifier = Modifier.padding(end = 6.dp)
                )
                Canvas(
                    Modifier
                        .size(width = 24.dp, height = 20.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                ) {
                    val c = Color(group.accentColor)
                    val sw = 1.9.dp.toPx()
                    val tip = Offset(size.width * 0.5f, size.height * 0.62f)
                    drawLine(c, Offset(size.width * 0.28f, size.height * 0.38f), tip, sw, StrokeCap.Round)
                    drawLine(c, tip, Offset(size.width * 0.72f, size.height * 0.38f), sw, StrokeCap.Round)
                }
            }

            if (expanded) {
                val matrixRows = remember(floorSections) {
                    buildList {
                        floorSections.forEachIndexed { floorIndex, (floorLabel, rooms) ->
                            rooms.chunked(4).forEachIndexed { rowIndex, rowRooms ->
                                add(
                                    EmptyRoomMatrixRow(
                                        key = "${floorLabel ?: "all"}_$rowIndex",
                                        floorLabel = floorLabel,
                                        showFloorBadge = floorLabel != null && rowIndex == 0,
                                        topGapDp = if (floorIndex > 0 && rowIndex == 0) 4 else 0,
                                        rooms = rowRooms
                                    )
                                )
                            }
                        }
                    }
                }
                val listState = rememberLazyListState()
                val canScroll by remember(listState) {
                    derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
                }
                val scrollFraction by remember(listState, matrixRows.size) {
                    derivedStateOf {
                        val total = matrixRows.size.coerceAtLeast(1)
                        val visibleInfo = listState.layoutInfo.visibleItemsInfo
                        val visibleCount = visibleInfo.size
                        if (!listState.canScrollForward && !listState.canScrollBackward ||
                            visibleCount <= 0 || visibleCount >= total
                        ) {
                            null
                        } else {
                            val thumbRatio = (visibleCount.toFloat() / total).coerceIn(0.18f, 0.85f)
                            val scrollableRange = (total - visibleCount).coerceAtLeast(1)
                            val firstOffsetFraction = visibleInfo.firstOrNull()?.let { first ->
                                val itemHeight = first.size.coerceAtLeast(1).toFloat()
                                (-first.offset / itemHeight).coerceIn(0f, 1f)
                            } ?: 0f
                            val progress = ((listState.firstVisibleItemIndex + firstOffsetFraction) / scrollableRange)
                                .coerceIn(0f, 1f)
                            thumbRatio to progress
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(max = 264.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = if (canScroll) 9.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = matrixRows,
                            key = { it.key }
                        ) { row ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = row.topGapDp.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (row.floorLabel != null) {
                                    Box(
                                        Modifier.width(30.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (row.showFloorBadge) {
                                            BasicText(
                                                row.floorLabel,
                                                style = TextStyle(
                                                    color = cardSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    shadow = cardShadow
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Row(
                                    Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    row.rooms.forEach { room ->
                                        val matchKey = emptyRoomMatchKey(room)
                                        val isSelected = selectedRoom != null &&
                                            selectedRoom.first == group.title &&
                                            emptyRoomMatchKey(selectedRoom.second) == matchKey
                                        val isContinuous = nextSectionRooms != null && matchKey in nextSectionRooms
                                        val isFavorite = matchKey in favorites

                                        val cellShape = RoundedCornerShape(10.dp)
                                        val cellBg = when {
                                            isSelected && isMaterial -> m.primary
                                            isSelected -> if (themeColors.isDark) {
                                                Color.White.copy(alpha = 0.30f)
                                            } else {
                                                themeColors.accent
                                            }
                                            isMaterial -> m.surfaceContainerHigh
                                            else -> if (themeColors.isDark) {
                                                Color.White.copy(alpha = 0.12f)
                                            } else {
                                                Color.White.copy(alpha = 0.28f)
                                            }
                                        }
                                        val cellBorder = when {
                                            isSelected && !isMaterial -> themeColors.glassOutline
                                            isMaterial -> m.outlineVariant.copy(alpha = 0.45f)
                                            else -> themeColors.glassOutline.copy(alpha = 0.36f)
                                        }
                                        val cellText = when {
                                            isSelected && isMaterial -> m.onPrimary
                                            isSelected -> Color.White
                                            else -> cardPrimary
                                        }

                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .clip(cellShape)
                                                .background(cellBg, cellShape)
                                                .border(1.dp, cellBorder, cellShape)
                                                .clickable(
                                                    interactionSource = null,
                                                    indication = null,
                                                    role = Role.Button
                                                ) {
                                                    onRoomClick(room)
                                                }
                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isContinuous || isFavorite) {
                                                Row(
                                                    Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 1.dp, end = 1.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    if (isContinuous) {
                                                        Box(
                                                            Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFF10B981), CircleShape)
                                                        )
                                                    }
                                                    if (isFavorite) {
                                                        Box(
                                                            Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFFF59E0B), CircleShape)
                                                        )
                                                    }
                                                }
                                            }
                                            BasicText(
                                                room,
                                                style = TextStyle(
                                                    color = cellText,
                                                    fontSize = 11.5f.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                    shadow = if (isSelected) null else cardShadow
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    repeat(4 - row.rooms.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    scrollFraction?.let { (thumbRatio, progress) ->
                        val trackColor = when {
                            isMaterial -> m.outlineVariant.copy(alpha = 0.35f)
                            themeColors.isDark -> Color.White.copy(alpha = 0.14f)
                            else -> Color.Black.copy(alpha = 0.08f)
                        }
                        val thumbColor = when {
                            isMaterial -> m.primary.copy(alpha = 0.58f)
                            themeColors.isDark -> Color.White.copy(alpha = 0.52f)
                            else -> themeColors.accent.copy(alpha = 0.58f)
                        }
                        Canvas(
                            Modifier
                                .align(Alignment.TopEnd)
                                .fillMaxHeight()
                                .padding(vertical = 2.dp)
                                .width(3.dp)
                        ) {
                            val corner = CornerRadius(size.width / 2f, size.width / 2f)
                            drawRoundRect(
                                color = trackColor,
                                cornerRadius = corner
                            )
                            val thumbH = size.height * thumbRatio
                            val thumbTop = (size.height - thumbH) * progress
                            drawRoundRect(
                                color = thumbColor,
                                topLeft = Offset(0f, thumbTop),
                                size = Size(size.width, thumbH),
                                cornerRadius = corner
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRoomInspectorCard(
    buildingTitle: String,
    room: String,
    state: EmptyRoomUiState,
    slots: List<EmptyRoomSectionSlot>,
    backdrop: Backdrop,
    onSectionChange: (String) -> Unit,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val matchKey = emptyRoomMatchKey(room)
    val isFavorite = matchKey in state.favorites

    val cardShape = RoundedCornerShape(20.dp)
    val glassShape = RoundedRectangle(20.dp)
    val primaryText = if (isMaterial) m.onSurface else themeColors.primaryText
    val secondaryText = if (isMaterial) m.onSurfaceVariant else themeColors.secondaryText
    val surfaceColor = if (isMaterial) {
        m.surfaceContainerHigh
    } else if (themeColors.isDark) {
        Color(0xFF1C2438).copy(alpha = 0.88f)
    } else {
        Color(0xFFF6F8FD).copy(alpha = 0.88f)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .shadow(10.dp, cardShape, ambientColor = themeColors.shadow, spotColor = themeColors.shadow)
                        .clip(cardShape)
                        .background(surfaceColor, cardShape)
                        .border(1.dp, m.outlineVariant, cardShape)
                } else {
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { glassShape },
                            effects = {
                                vibrancy()
                                blur(12.dp.toPx())
                                lens(12.dp.toPx(), 24.dp.toPx())
                            },
                            shadow = null,
                            highlight = {
                                Highlight.Default.copy(alpha = if (themeColors.isDark) 0.16f else 0.72f)
                            },
                            onDrawSurface = { drawRect(surfaceColor) }
                        )
                        .border(1.dp, themeColors.glassOutline, RoundedCornerShape(20.dp))
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f)) {
                BasicText(
                    "$buildingTitle · $room",
                    style = TextStyle(
                        color = primaryText,
                        fontSize = 14.5f.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    "第${state.week}周 周${EMPTY_ROOM_WEEKDAYS[(state.weekday - 1).coerceIn(0, 6)]} · 今日 7 节空闲分布",
                    style = TextStyle(
                        color = secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val favBtnBg = if (isFavorite) {
                    Color(0xFFF59E0B).copy(alpha = if (themeColors.isDark) 0.24f else 0.16f)
                } else {
                    primaryText.copy(alpha = 0.08f)
                }
                val favIconColor = if (isFavorite) {
                    if (themeColors.isDark) Color(0xFFFCD34D) else Color(0xFFD97706)
                } else {
                    secondaryText
                }
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(favBtnBg, CircleShape)
                        .clickable(role = Role.Button, onClick = onToggleFavorite)
                        .semantics { contentDescription = if (isFavorite) "取消收藏" else "收藏教室" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(13.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.52f
                        val outerR = size.minDimension * 0.46f
                        val innerR = size.minDimension * 0.21f
                        val starPath = Path()
                        for (i in 0 until 10) {
                            val angleRad = Math.toRadians((-90.0 + i * 36.0))
                            val r = if (i % 2 == 0) outerR else innerR
                            val x = cx + (r * kotlin.math.cos(angleRad)).toFloat()
                            val y = cy + (r * kotlin.math.sin(angleRad)).toFloat()
                            if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                        }
                        starPath.close()
                        if (isFavorite) {
                            drawPath(starPath, color = favIconColor, style = Fill)
                        } else {
                            drawPath(
                                starPath,
                                color = favIconColor,
                                style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f), CircleShape)
                        .clickable(role = Role.Button, onClick = onClose)
                        .semantics { contentDescription = "关闭教室详情" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(10.dp)) {
                        val sw = 1.6.dp.toPx()
                        drawLine(primaryText, Offset.Zero, Offset(size.width, size.height), sw, StrokeCap.Round)
                        drawLine(primaryText, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Round)
                    }
                }
            }
        }

        // 7 格迷你时间轴
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            slots.forEach { slot ->
                val cachedRooms = state.daySectionRoomKeys[slot.code]
                val isCurrent = slot.code == state.sectionCode
                val statusLabel: String
                val slotBg: Color
                val slotTextColor: Color
                val slotBorder: Color
                when {
                    cachedRooms == null -> {
                        statusLabel = "?"
                        slotBg = if (isMaterial) m.surfaceContainer else primaryText.copy(alpha = 0.05f)
                        slotTextColor = secondaryText.copy(alpha = 0.65f)
                        slotBorder = if (isCurrent) {
                            if (isMaterial) m.primary else themeColors.accent
                        } else Color.Transparent
                    }
                    matchKey in cachedRooms -> {
                        statusLabel = "空"
                        if (isCurrent) {
                            slotBg = Color(0xFF10B981)
                            slotTextColor = Color.White
                            slotBorder = Color(0xFF10B981)
                        } else {
                            slotBg = Color(0xFF10B981).copy(alpha = if (themeColors.isDark) 0.22f else 0.14f)
                            slotTextColor = if (themeColors.isDark) Color(0xFF7BE8BE) else Color(0xFF0A6B46)
                            slotBorder = Color(0xFF10B981).copy(alpha = 0.35f)
                        }
                    }
                    else -> {
                        statusLabel = "满"
                        slotBg = if (isMaterial) m.surfaceContainerLow else primaryText.copy(alpha = 0.05f)
                        slotTextColor = secondaryText.copy(alpha = 0.45f)
                        slotBorder = if (isCurrent) {
                            if (isMaterial) m.outline else themeColors.accent.copy(alpha = 0.6f)
                        } else Color.Transparent
                    }
                }

                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(slotBg, RoundedCornerShape(8.dp))
                        .then(
                            if (slotBorder != Color.Transparent) {
                                Modifier.border(1.dp, slotBorder, RoundedCornerShape(8.dp))
                            } else Modifier
                        )
                        .clickable(role = Role.Button) { onSectionChange(slot.code) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BasicText(
                        slot.shortLabel,
                        style = TextStyle(
                            color = slotTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    BasicText(
                        statusLabel,
                        style = TextStyle(
                            color = slotTextColor,
                            fontSize = 9.5f.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyRoomInlineSearchBar(
    searchQuery: String,
    onlyFavorites: Boolean,
    backdrop: Backdrop,
    hasCustomWallpaper: Boolean,
    cardPrimary: Color,
    cardSecondary: Color,
    onSearchQueryChange: (String) -> Unit,
    onToggleOnlyFavorites: () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val barShape = RoundedCornerShape(16.dp)
    val glassShape = RoundedRectangle(16.dp)
    val textColor = if (isMaterial) m.onSurface else cardPrimary
    val hintColor = if (isMaterial) m.onSurfaceVariant else cardSecondary

    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(barShape)
            .then(
                if (isMaterial) {
                    Modifier.materialSurface(
                        shape = barShape,
                        level = MaterialSurfaceLevel.LOW,
                        border = true,
                        elevationDp = if (themeColors.isDark) 0.dp else 1.dp,
                        translucentOverWallpaper = hasCustomWallpaper
                    )
                } else {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { glassShape },
                        effects = {
                            vibrancy()
                            if (themeColors.isDark) colorControls(brightness = 0f, saturation = 0.54f)
                            lens(12.dp.toPx(), 24.dp.toPx())
                        },
                        shadow = null,
                        highlight = {
                            Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.50f)
                        },
                        onDrawSurface = {
                            drawRect(
                                if (themeColors.isDark) themeColors.glassSurface
                                else Color(0xFFEEF1F8).copy(alpha = 0.28f)
                            )
                        }
                    )
                }
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(Modifier.size(16.dp)) {
            val sw = 1.7.dp.toPx()
            val c = hintColor.copy(alpha = 0.75f)
            drawCircle(
                color = c,
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.43f, size.height * 0.43f),
                style = Stroke(width = sw)
            )
            drawLine(
                color = c,
                start = Offset(size.width * 0.67f, size.height * 0.67f),
                end = Offset(size.width * 0.90f, size.height * 0.90f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }

        BasicTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            textStyle = TextStyle(
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(if (isMaterial) m.primary else themeColors.accent),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        BasicText(
                            "搜教室 / 楼栋（如 5N203）",
                            style = TextStyle(
                                color = hintColor.copy(alpha = 0.68f),
                                fontSize = 12.5f.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
            }
        )

        if (searchQuery.isNotEmpty()) {
            BasicText(
                "清空",
                style = TextStyle(
                    color = hintColor,
                    fontSize = 11.5f.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button) { onSearchQueryChange("") }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        Box(
            Modifier
                .width(1.dp)
                .height(18.dp)
                .background(hintColor.copy(alpha = 0.22f))
        )

        val favBg = if (onlyFavorites) {
            Color(0xFFF59E0B).copy(alpha = if (themeColors.isDark) 0.26f else 0.18f)
        } else Color.Transparent
        val favTextColor = if (onlyFavorites) {
            if (themeColors.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
        } else hintColor

        Box(
            Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(favBg, RoundedCornerShape(11.dp))
                .clickable(role = Role.Button, onClick = onToggleOnlyFavorites)
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            BasicText(
                if (onlyFavorites) "★ 收藏" else "☆ 收藏",
                style = TextStyle(
                    color = favTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun EmptyRoomCampusDropdownOverlay(
    selectedCampus: String,
    anchorOffset: IntOffset,
    anchorSize: IntSize,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onSelectCampus: (String) -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val m = themeColors.material
    val density = LocalDensity.current
    val menuWidthDp = 148.dp
    val menuShape = RoundedCornerShape(16.dp)
    val glassShape = RoundedRectangle(16.dp)
    val menuBg = if (isMaterial) {
        m.surfaceContainerHigh
    } else if (themeColors.isDark) {
        Color(0xFF1B2235).copy(alpha = 0.92f)
    } else {
        Color.White.copy(alpha = 0.94f)
    }

    Box(
        Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val xPx = with(density) {
            val widthPx = menuWidthDp.toPx().roundToInt()
            (anchorOffset.x + anchorSize.width - widthPx).coerceAtLeast(16.dp.toPx().roundToInt())
        }
        val yPx = with(density) {
            anchorOffset.y + anchorSize.height + 6.dp.toPx().roundToInt()
        }
        Column(
            Modifier
                .offset { IntOffset(xPx, yPx) }
                .width(menuWidthDp)
                .then(
                    if (isMaterial) {
                        Modifier
                            .shadow(10.dp, menuShape, ambientColor = themeColors.shadow, spotColor = themeColors.shadow)
                            .clip(menuShape)
                            .background(menuBg, menuShape)
                            .border(1.dp, m.outlineVariant, menuShape)
                    } else {
                        Modifier
                            .clip(menuShape)
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { glassShape },
                                effects = {
                                    vibrancy()
                                    blur(14.dp.toPx())
                                },
                                shadow = null,
                                highlight = { Highlight.Default.copy(alpha = 0.45f) },
                                onDrawSurface = { drawRect(menuBg) }
                            )
                            .border(1.dp, themeColors.glassOutline, menuShape)
                    }
                )
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            EMPTY_ROOM_CAMPUSES.forEach { campus ->
                val selected = campus == selectedCampus
                val itemBg = when {
                    selected && isMaterial -> m.primaryContainer
                    selected -> themeColors.accent.copy(alpha = if (themeColors.isDark) 0.25f else 0.14f)
                    else -> Color.Transparent
                }
                val itemText = when {
                    selected && isMaterial -> m.onPrimaryContainer
                    selected -> if (themeColors.isDark) Color.White else themeColors.accent
                    isMaterial -> m.onSurface
                    else -> themeColors.primaryText
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(itemBg, RoundedCornerShape(11.dp))
                        .clickable(role = Role.Button) { onSelectCampus(campus) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        campus,
                        style = TextStyle(
                            color = itemText,
                            fontSize = 12.5f.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (selected) {
                        BasicText(
                            "✓",
                            style = TextStyle(
                                color = itemText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRoomStateCard(
    backdrop: Backdrop,
    hasCustomWallpaper: Boolean,
    clickable: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val themeColors = CampusComposeTheme.colors
    val isMaterial = themeColors.isMaterialDesign
    val cardShape = RoundedCornerShape(18.dp)
    val glassShape = RoundedRectangle(20.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(if (isMaterial) cardShape else RoundedCornerShape(20.dp))
            .then(
                if (isMaterial) {
                    Modifier.materialSurface(
                        shape = cardShape,
                        level = MaterialSurfaceLevel.LOW,
                        border = true,
                        elevationDp = 0.dp,
                        translucentOverWallpaper = hasCustomWallpaper
                    )
                } else {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { glassShape },
                        effects = {
                            vibrancy()
                            if (themeColors.isDark) colorControls(brightness = 0f, saturation = 0.54f)
                            blur((if (themeColors.isDark) 8.dp else 9.dp).toPx())
                            lens(14.dp.toPx(), 28.dp.toPx())
                        },
                        shadow = null,
                        highlight = {
                            Highlight.Default.copy(alpha = if (themeColors.isDark) 0.10f else 0.50f)
                        },
                        onDrawSurface = {
                            drawRect(
                                if (themeColors.isDark) themeColors.glassSurface
                                else Color(0xFFEEF1F8).copy(alpha = 0.28f)
                            )
                        }
                    )
                }
            )
            .then(
                if (clickable) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
    ) {
        content()
    }
}

@Composable
private fun LegendDotItem(
    dotColor: Color,
    label: String,
    textColor: Color,
    textShadow: Shadow?,
    fontWeight: FontWeight
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor, CircleShape)
        )
        BasicText(
            label,
            style = TextStyle(
                color = textColor,
                fontSize = 11.sp,
                fontWeight = fontWeight,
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
