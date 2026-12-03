package com.practice.goaltracker.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.key
import androidx.compose.foundation.gestures.detectDragGestures

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

import com.practice.goaltracker.ui.theme.BrandLight
import com.practice.goaltracker.ui.theme.CardLight
import com.practice.goaltracker.ui.theme.InkLight
import com.practice.goaltracker.ui.theme.OnBrandLight

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import com.practice.goaltracker.ui.components.GoalRowUi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.ui.components.ScreenFrame
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.data.settings.ThemeMode
import com.practice.goaltracker.ui.components.GoalRow
import com.practice.goaltracker.ui.components.GoalRowDivider
import com.practice.goaltracker.ui.components.Jar
import com.practice.goaltracker.ui.components.PreviewRows
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey

/** The Goals tab: header, Active / Completed switch and the goal list. */
@Composable
fun HomeScreen(
    onGoalClick: (String) -> Unit,
    onRemindersClick: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickAdd: (String) -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val viewModel: HomeViewModel = viewModel(viewModelStoreOwner = androidx.activity.compose.LocalActivity.current as androidx.activity.ComponentActivity, factory = HomeViewModel.factory(app.container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = GoalTheme.colors.isDark
    HomeContent(
        state = state,
        onTabSelect = viewModel::selectTab,
        onGoalClick = onGoalClick,
        onReorder = viewModel::reorder,
        onQuickAdd = onQuickAdd,
        // Same setting as in Settings: flips between Light and Dark.
        onDarkModeClick = { viewModel.setThemeMode(if (isDark) ThemeMode.Light else ThemeMode.Dark) },
        onRemindersClick = onRemindersClick,
        modifier = modifier,
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onTabSelect: (HomeTab) -> Unit,
    onGoalClick: (String) -> Unit,
    onDarkModeClick: () -> Unit,
    onRemindersClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReorder: (List<String>) -> Unit = {},
    onQuickAdd: (String) -> Unit = {},
) {
    val colors = GoalTheme.colors
    // Dark mode: the washes use the stronger fill colours, the soft ones vanish on a dark page.
    val sage = if (colors.isDark) colors.sage.fill else colors.sage.background
    val sand = if (colors.isDark) colors.sand.fill else colors.sand.background
    ScreenFrame(
        header = {
            Column {
                HomeHeader(onDarkModeClick, onRemindersClick)
                // The Active / Completed switch is part of the header, so there is no loose gap below it.
                if (!state.isLoading && (state.completedCount > 0 || state.archivedCount > 0 || state.tab != HomeTab.Active)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    ) {
                        TabSwitch(state, onTabSelect)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                // Two soft colour washes behind the header, like the canvas.
                drawRect(
                    Brush.radialGradient(
                        listOf(sage.copy(alpha = if (colors.isDark) 0.55f else 0.75f), Color.Transparent),
                        center = Offset(size.width * 0.1f, 0f),
                        radius = size.width * 0.8f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(sand.copy(alpha = if (colors.isDark) 0.4f else 0.6f), Color.Transparent),
                        center = Offset(size.width * 0.95f, size.width * 0.25f),
                        radius = size.width * 0.6f,
                    ),
                )
            },
    ) { top, bottom ->
        if (!state.isLoading) {
            val scroll = rememberScrollState()
            // Window top and bottom of the list area; used to scroll while a row is being dragged.
            val viewport = remember { FloatArray(2) }
            Column(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        val b = it.boundsInWindow()
                        viewport[0] = b.top
                        viewport[1] = b.bottom
                    }
                    .verticalScroll(scroll)
                    .padding(top = top, bottom = bottom),
            ) {
                if (state.rows.isEmpty()) {
                    EmptyBox(state.tab)
                } else {
                    // Full width, square corners, edge to edge.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(colors.card),
                    ) {
                        ReorderableRows(
                            rows = state.rows,
                            canReorder = state.tab == HomeTab.Active,
                            onGoalClick = onGoalClick,
                            onReorder = onReorder,
                            onQuickAdd = onQuickAdd,
                            scroll = scroll,
                            viewport = viewport,
                            topInset = top,
                            bottomInset = bottom,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/**
 * The goal rows. Press and hold a row, then drag it up or down to move it. The new order is
 * saved when the finger lifts.
 */
@Composable
private fun ReorderableRows(
    rows: List<GoalRowUi>,
    canReorder: Boolean,
    onGoalClick: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onQuickAdd: (String) -> Unit,
    scroll: ScrollState,
    viewport: FloatArray,
    topInset: Dp,
    bottomInset: Dp,
) {
    var moved by remember { mutableStateOf(false) }
    var order by remember(rows) { mutableStateOf(rows.map { it.id }) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    val heights = remember { mutableMapOf<String, Int>() }
    val byId = rows.associateBy { it.id }
    val haptics = LocalHapticFeedback.current
    val rowTops = remember { mutableMapOf<String, Float>() }
    val density = LocalDensity.current

    // Moves the dragged row past as many neighbours as the finger has crossed, so it can go
    // all the way to the top or the bottom in one drag.
    fun settle(id: String) {
        while (true) {
            val at = order.indexOf(id)
            val below = order.getOrNull(at + 1)
            val above = order.getOrNull(at - 1)
            if (below != null && dragOffset > (heights[below] ?: 0) / 2f) {
                dragOffset -= (heights[below] ?: 0)
                order = order.toMutableList().also { it.add(at + 1, it.removeAt(at)) }
            } else if (above != null && dragOffset < -(heights[above] ?: 0) / 2f) {
                dragOffset += (heights[above] ?: 0)
                order = order.toMutableList().also { it.add(at - 1, it.removeAt(at)) }
            } else {
                break
            }
        }
    }

    fun startDrag(id: String, fromHandle: Boolean) {
        draggedId = id
        dragOffset = 0f
        moved = fromHandle
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun dragBy(id: String, dy: Float) {
        if (Math.abs(dy) > 0.5f) moved = true
        dragOffset += dy
        settle(id)
    }

    fun endDrag(id: String) {
        draggedId = null
        dragOffset = 0f
        // Press and hold without dragging = quick Add money.
        if (moved) onReorder(order) else onQuickAdd(id)
    }

    fun cancelDrag() {
        draggedId = null
        dragOffset = 0f
    }

    // Near the top or bottom edge of the list, keep scrolling so the row can travel any distance.
    LaunchedEffect(draggedId) {
        val id = draggedId ?: return@LaunchedEffect
        val zone = with(density) { 72.dp.toPx() }
        val listTop = with(density) { topInset.toPx() }
        val listBottom = with(density) { bottomInset.toPx() }
        while (true) {
            withFrameNanos { }
            val y = (rowTops[id] ?: continue) + (heights[id] ?: 0) / 2f + dragOffset
            val topEdge = viewport[0] + listTop + zone
            val bottomEdge = viewport[1] - listBottom - zone
            val speed = when {
                y < topEdge -> -(((topEdge - y) / zone).coerceIn(0f, 1f) * 28f + 4f)
                y > bottomEdge -> ((y - bottomEdge) / zone).coerceIn(0f, 1f) * 28f + 4f
                else -> 0f
            }
            if (speed != 0f) {
                val done = scroll.dispatchRawDelta(speed)
                // The row stays under the finger while the list moves beneath it.
                dragOffset += done
                settle(id)
            }
        }
    }

    order.forEachIndexed { index, id ->
        val row = byId[id] ?: return@forEachIndexed
        // key(id): a row keeps its state (and its drag gesture) when its position changes.
        key(id) {
        if (index > 0 && draggedId != id) GoalRowDivider()
        val isDragged = draggedId == id
        Box(
            Modifier
                // Placed before the drag offset, so this is the row's resting position.
                .onGloballyPositioned { rowTops[id] = it.positionInWindow().y }
                .zIndex(if (isDragged) 1f else 0f)
                .graphicsLayer {
                    translationY = if (isDragged) dragOffset else 0f
                    shadowElevation = if (isDragged) 12.dp.toPx() else 0f
                }
                .onSizeChanged { heights[id] = it.height }
                .then(
                    if (canReorder) {
                        // Press and hold anywhere on the row, then drag.
                        Modifier.pointerInput(id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startDrag(id, false) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragBy(id, amount.y)
                                },
                                onDragEnd = { endDrag(id) },
                                onDragCancel = { cancelDrag() },
                            )
                        }
                    } else {
                        Modifier
                    },
                )
                .background(GoalTheme.colors.card),
        ) {
            GoalRow(row = row, onClick = { onGoalClick(row.id) })
            if (canReorder) {
                // Grab handle: drag from here at once, no long press needed.
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = 56.dp, height = 44.dp)
                        .pointerInput(id) {
                            detectDragGestures(
                                onDragStart = { startDrag(id, true) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragBy(id, amount.y)
                                },
                                onDragEnd = { endDrag(id) },
                                onDragCancel = { cancelDrag() },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val dot = GoalTheme.colors.mute
                    Canvas(Modifier.size(width = 14.dp, height = 18.dp)) {
                        val r = 1.6.dp.toPx()
                        for (col in 0..1) for (rw in 0..2) {
                            drawCircle(
                                dot,
                                r,
                                Offset(size.width * (0.2f + 0.6f * col), size.height * (0.1f + 0.4f * rw)),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HomeHeader(onDarkModeClick: () -> Unit, onRemindersClick: () -> Unit) {
    val colors = GoalTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(BrandLight, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_goals),
                    contentDescription = null,
                    tint = OnBrandLight,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleIconButton(R.drawable.ic_dark_mode, stringResource(R.string.home_dark_mode), onDarkModeClick)
        }
    }
}

@Composable
private fun CircleIconButton(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            // Dark mode: a clearly lighter disc than the page, so the icon does not sink into it.
            .background(CardLight)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = InkLight,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TabSwitch(state: HomeUiState, onTabSelect: (HomeTab) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(GoalTheme.colors.card)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabPill(
            label = stringResource(R.string.home_tab_active, state.activeCount),
            selected = state.tab == HomeTab.Active,
            onClick = { onTabSelect(HomeTab.Active) },
        )
        TabPill(
            label = stringResource(R.string.home_tab_completed, state.completedCount),
            selected = state.tab == HomeTab.Completed,
            onClick = { onTabSelect(HomeTab.Completed) },
        )
        if (state.archivedCount > 0 || state.tab == HomeTab.Archived) {
            TabPill(
                label = stringResource(R.string.home_tab_archived, state.archivedCount),
                selected = state.tab == HomeTab.Archived,
                onClick = { onTabSelect(HomeTab.Archived) },
            )
        }
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent
    val content = if (selected) MaterialTheme.colorScheme.background else GoalTheme.colors.mute
    Box(
        Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(background)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

/** Dashed box with an empty jar, shown when the list has no goals. */
@Composable
private fun EmptyBox(tab: HomeTab) {
    val dashColor = GoalTheme.colors.line
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
            .height(360.dp)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawRoundRect(
                    color = dashColor,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(30.dp.toPx(), 30.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())),
                    ),
                )
            }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Jar(fill = 0f, tint = JarTintKey.Sand, width = 96.dp, bodyHeight = 118.dp)
        Spacer(Modifier.height(22.dp))
        Text(
            text = stringResource(
                when (tab) {
                    HomeTab.Active -> R.string.home_empty_active
                    HomeTab.Completed -> R.string.home_empty_completed
                    HomeTab.Archived -> R.string.home_empty_archived
                },
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val PreviewState = HomeUiState(
    isLoading = false,
    activeCount = 3,
    completedCount = 1,
    rows = PreviewRows,
)

@Composable
private fun PreviewHome(state: HomeUiState) {
    HomeContent(state, {}, {}, {}, {})
}

@Preview(name = "Light", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun HomeLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewHome(PreviewState) }
}

@Preview(name = "Dark", showBackground = true, widthDp = 390, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { PreviewHome(PreviewState) }
}

@Preview(name = "Empty light", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun HomeEmptyLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewHome(HomeUiState(isLoading = false)) }
}

@Preview(name = "Empty dark", showBackground = true, widthDp = 390, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeEmptyDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { PreviewHome(HomeUiState(isLoading = false)) }
}
