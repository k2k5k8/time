package com.cch.momentmark.ui.moment.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import com.cch.momentmark.data.repository.Group
import com.cch.momentmark.data.repository.GroupCatalog
import com.cch.momentmark.domain.model.HomeCardItem
import androidx.compose.ui.semantics.semantics
import com.cch.momentmark.domain.model.MomentCardState
import com.cch.momentmark.domain.time.EventTimeStatus
import com.cch.momentmark.ui.components.PixelButton
import com.cch.momentmark.ui.components.PixelButtonLayout
import com.cch.momentmark.ui.components.PixelButtonVariant
import com.cch.momentmark.ui.components.pixelClickable
import com.cch.momentmark.ui.components.pixelGroupEmoji
import com.cch.momentmark.ui.components.PixelPanel
import com.cch.momentmark.ui.components.motionInput
import com.cch.momentmark.ui.theme.LocalMotionPolicy
import com.cch.momentmark.ui.theme.MotionPolicy
import com.cch.momentmark.ui.theme.LocalMmExtendedColors
import com.cch.momentmark.ui.theme.MomentMarkTokens

/**
 * 大事件首页（J ① · 昼间任务板）：置顶全宽 → 过去成就左列 → 未来 Moment/Task 右列。
 * 数据来自 MomentHomeViewModel 的只读投影；本页不读写 Room/DataStore。
 *
 * 第⑧屏分类抽屉（MAP FILTER）叠加在本页：右滑或点击分组入口呼出，遮罩 / 关闭键 / 返回键关闭；
 * 分组点击只筛选当前展示；记录归属保持不变。
 */
@Composable
fun MomentHomeScreen(
    uiState: MomentHomeUiState,
    onMomentSelected: (String) -> Unit,
    onPinnedMove: (String, Int) -> Unit,
    onDrawerOpen: () -> Unit = {},
    onDrawerButtonOpen: () -> Unit = onDrawerOpen,
    onDrawerClose: () -> Unit = {},
    onOpenGroupManagement: () -> Unit = {},
    onGroupSelected: (String) -> Unit = {},
    onClearGroupFilter: () -> Unit = {},
    modifier: Modifier = Modifier,
    /** 允许测试传入固定行，正式界面从最新分组与计数派生。 */
    partyRows: List<MapFilterPartyRow> = emptyList(),
    /** 仅 DEBUG 视觉回归：design.html 第⑧屏冻结帧；生产恒为 null。 */
    drawerFixture: MapFilterDrawerFixture? = null,
) {
    val drawerOpen = drawerFixture != null || uiState.drawerOpen
    val visibility = remember { SeekableTransitionState(drawerOpen) }
    val transition = rememberTransition(visibility, label = "home-filter")
    val motion = LocalMotionPolicy.current
    val drawerShowing = drawerOpen || visibility.currentState || visibility.targetState
    val distance = with(LocalDensity.current) { MomentMarkTokens.MotionEnterDistance.roundToPx() }
    val scrimProgress by transition.animateFloat(
        transitionSpec = { tween(MomentMarkTokens.MotionPageEnterMs, easing = MomentMarkTokens.MotionStandardEasing) },
        label = "home-filter-scrim",
    ) { if (it) 1f else 0f }
    LaunchedEffect(drawerOpen, motion) {
        if (motion == MotionPolicy.Full) visibility.animateTo(drawerOpen) else visibility.snapTo(drawerOpen)
    }
    // 抽屉的返回键关闭统一由 MomentMarkApp 的应用层 BackHandler 处理（需读 ViewModel 当前值
    // 以消化「左缘右滑 vs 系统返回手势」的竞争事件）；本页负责遮罩与关闭按钮。
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        HomeStatusHud(
            total = uiState.filterTotal,
            showing = drawerShowing,
            open = drawerOpen,
            onOpen = onDrawerButtonOpen,
            onClose = onDrawerClose,
        )
        if (drawerFixture != null) {
            MapFilterSearchBar(onClose = onDrawerClose, modifier = Modifier.fillMaxWidth())
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .excludeDrawerEdgeSystemGesture(enabled = !drawerShowing)
                .mapFilterEdgeSwipeToOpen(enabled = !drawerShowing, onOpen = onDrawerOpen)
        ) {
            // 保持同一棵真实卡片树和滚动位置。抽屉进入、退出时只改变遮罩与面板。
            if (drawerFixture == null) {
                Box(Modifier.fillMaxSize().motionInput(!drawerShowing)) {
                    HomeCardContent(
                        uiState = uiState,
                        onMomentSelected = onMomentSelected,
                        onPinnedMove = onPinnedMove,
                        onClearGroupFilter = onClearGroupFilter,
                    )
                }
            } else {
                MapFilterBackdropList(cards = drawerFixture.backdrop)
            }
            if (drawerShowing) {
                val rows = remember(partyRows, uiState.groups, uiState.filterCounts) {
                    partyRows.ifEmpty { buildMapFilterPartyRows(uiState.groups, uiState.filterCounts) }
                }
                MapFilterScrim(onClose = onDrawerClose, modifier = Modifier.matchParentSize()
                    .graphicsLayer { alpha = scrimProgress }.motionInput(drawerOpen))
                Box(
                    Modifier
                        .matchParentSize()
                        .padding(
                            start = MomentMarkTokens.MapFilterDrawerOffsetStart,
                            top = MomentMarkTokens.MapFilterDrawerOffsetTop,
                            bottom = MomentMarkTokens.MapFilterDrawerOffsetBottom,
                        )
                ) {
                    transition.AnimatedVisibility(
                        visible = { it },
                        enter = slideInHorizontally(tween(MomentMarkTokens.MotionPageEnterMs, easing = MomentMarkTokens.MotionEnterEasing)) { -distance } +
                            fadeIn(tween(MomentMarkTokens.MotionPageEnterMs, easing = MomentMarkTokens.MotionEnterEasing), initialAlpha = 0.96f),
                        exit = slideOutHorizontally(tween(MomentMarkTokens.MotionPageEnterMs, easing = MomentMarkTokens.MotionExitEasing)) { -distance } +
                            fadeOut(tween(MomentMarkTokens.MotionPageEnterMs, easing = MomentMarkTokens.MotionExitEasing), targetAlpha = 0.96f),
                        modifier = Modifier.testTag("home-filter-motion").motionInput(drawerOpen),
                    ) {
                        MapFilterDrawerPanel(
                            state = drawerFixture?.drawerState ?: MapFilterDrawerState(
                                totalCount = uiState.filterTotal,
                                partyRows = rows,
                                selectedPartyRowId = uiState.selectedGroupId,
                            ),
                            onManageGroups = onOpenGroupManagement,
                            onGroupSelected = onGroupSelected,
                            onClearGroupFilter = onClearGroupFilter,
                            modifier = Modifier
                                .width(MomentMarkTokens.MapFilterDrawerWidth)
                                .fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCardContent(
    uiState: MomentHomeUiState,
    onMomentSelected: (String) -> Unit,
    onPinnedMove: (String, Int) -> Unit,
    onClearGroupFilter: () -> Unit,
) {
    val groups = remember(uiState.groups) { GroupCatalog.availableGroups(uiState.groups) }
    val selectedGroup = GroupCatalog.resolve(uiState.selectedGroupId, groups)
    val allScroll = rememberScrollState()
    // 首次进入某分组从头浏览，清除筛选则回到原来的全量列表位置。
    val scroll = if (selectedGroup == null) allScroll else key(selectedGroup.id) { rememberScrollState() }
    Column(
        Modifier
            .fillMaxSize()
            .testTag("home-cards")
            .verticalScroll(scroll)
            // 对应 HTML `.home-scroll{padding:0 12px 12px}`：顶部不留白，
            // 首卡紧接 HUD（状态栏），左右 12dp，底部 12dp。
            .padding(
                start = MomentMarkTokens.HomePagePaddingHorizontal,
                end = MomentMarkTokens.HomePagePaddingHorizontal,
                bottom = MomentMarkTokens.HomeScrollPaddingBottom,
            ),
    ) {
        if (selectedGroup != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = MomentMarkTokens.SpaceCompact),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCompact)) {
                Text("${pixelGroupEmoji(selectedGroup.iconKey)} ${selectedGroup.name}",
                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                PixelButton(label = "全部分组", onClick = onClearGroupFilter,
                    layout = PixelButtonLayout.Compact, variant = PixelButtonVariant.Ghost)
            }
        }
        when {
            uiState.isLoading -> Text(
                text = "▸ LOADING…",
                style = MaterialTheme.typography.labelSmall,
                color = LocalMmExtendedColors.current.labelTertiary,
            )

            uiState.isEmpty -> EmptyMomentHomePanel(selectedGroup?.name)

            else -> Column(
                verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard),
            ) {
                val projection = uiState.projection
                projection.pinned.forEachIndexed { index, card ->
                    key(card.id) {
                        val group = GroupCatalog.resolve(card.groupId, groups)
                        val actions: (@Composable () -> Unit)? = if (projection.pinned.size <= 1) null else {
                            {
                                PinnedOrderControls(
                                    card = card,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < projection.pinned.lastIndex,
                                    onMove = onPinnedMove,
                                )
                            }
                        }
                        if (card.status == EventTimeStatus.FUTURE ||
                            (card.status == EventTimeStatus.TODAY && card.creationDirection == com.cch.momentmark.domain.model.MomentDirection.FUTURE_COUNTDOWN)
                        ) {
                            HomeMainQuestCard(
                                title = card.title,
                                days = card.days,
                                anchorDate = card.anchorDate,
                                semanticDescription = card.accessibilityDescription(group),
                                iconKey = group?.iconKey ?: "default",
                                actions = actions,
                                onClick = { onMomentSelected(card.id) },
                            )
                        } else {
                            MomentPinnedCard(
                                card = card, group = group, actions = actions,
                                onClick = { onMomentSelected(card.id) },
                            )
                        }
                    }
                }
                val pastCards: @Composable () -> Unit = {
                    projection.past.forEach { card ->
                        key(card.id) {
                            MomentAchievementCard(
                                card = card, group = GroupCatalog.resolve(card.groupId, groups),
                                onClick = { onMomentSelected(card.id) },
                            )
                        }
                    }
                }
                val upcomingCards: @Composable () -> Unit = {
                    projection.rightItems.forEach { item ->
                        key(item is HomeCardItem.HomeTask, item.id) {
                            when (item) {
                                is HomeCardItem.FutureMoment -> MomentQuestCard(
                                    card = item.card,
                                    group = GroupCatalog.resolve(item.card.groupId, groups),
                                    onClick = { onMomentSelected(item.card.id) },
                                )
                                is HomeCardItem.HomeTask -> HomeTaskCard(
                                    card = item.card, group = GroupCatalog.resolve(item.card.groupId, groups),
                                )
                            }
                        }
                    }
                }
                if (LocalDensity.current.fontScale > 1.3f) {
                    // 大字号保留完整的日期与天数，按原左列、右列的顺序连续排布。
                    pastCards()
                    upcomingCards()
                } else if (projection.past.isNotEmpty() || projection.rightItems.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard)) {
                            pastCards()
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCard)) {
                            upcomingCards()
                        }
                    }
                }
            }
        }
        uiState.errorMessage?.let { message ->
            Text(
                text = "⚠ $message",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** 置顶之间只允许相邻移动，避免把旧自由拖拽布局重新带回 P0 首页。 */
@Composable
private fun PinnedOrderControls(
    card: MomentCardState,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.End,
    ) {
        if (canMoveUp) {
            PinnedMoveButton(
                label = "↑",
                contentDescription = "上移 ${card.title}",
                onClick = { onMove(card.id, -1) },
            )
        }
        if (canMoveDown) {
            PinnedMoveButton(
                label = "↓",
                contentDescription = "下移 ${card.title}",
                onClick = { onMove(card.id, 1) },
            )
        }
    }
}

@Composable
private fun PinnedMoveButton(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(homeTouchTarget())
            .semantics { this.contentDescription = contentDescription }
            .pixelClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(MomentMarkTokens.CompactIconSize)
                .border(MomentMarkTokens.PxThinBorderWidth, MaterialTheme.colorScheme.outline),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun homeTouchTarget() = with(LocalDensity.current) {
    (MomentMarkTokens.ButtonTouchTargetMin.value * LocalView.current.resources.displayMetrics.density).toDp()
}

@Composable
private fun HomeStatusHud(
    total: Int,
    showing: Boolean,
    open: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = MomentMarkTokens.HomePagePaddingHorizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceCompact),
    ) {
        Text(
            text = if (showing) "MAP FILTER" else "◆ 大事件 ×$total",
            modifier = Modifier.weight(1f),
            style = MomentMarkTokens.HomeStatusHudStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier.heightIn(min = homeTouchTarget())
                .motionInput(!showing || open)
                .pixelClickable(onClick = if (showing) onClose else onOpen)
                .semantics { contentDescription = if (showing) "退出筛选" else "分组筛选" }
                .padding(horizontal = MomentMarkTokens.SpaceUnit),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (showing) "关闭 ×" else "分组筛选 ▸",
                style = MomentMarkTokens.HomeStatusHudStyle,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun EmptyMomentHomePanel(groupName: String? = null) {
    val extended = LocalMmExtendedColors.current
    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        shadowOffset = MomentMarkTokens.PxShadowOffsetLarge,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(MomentMarkTokens.SpaceInner),
            verticalArrangement = Arrangement.spacedBy(MomentMarkTokens.SpaceUnit * 2),
        ) {
            Text(
                text = "▸ BIG EVENTS",
                style = MaterialTheme.typography.labelSmall,
                color = extended.labelTertiary,
            )
            Text(
                text = if (groupName == null) "还没有铭刻的时刻" else "这个分组还没有时刻",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (groupName == null) "点按底部「＋ 新时刻」，记下一个值得期待或回望的日子。"
                    else "点击「＋ 新时刻」，在分组线路中选择「$groupName」。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "▸ 置顶主线全宽 · 过去成就居左 · 未来任务/待办居右",
                style = MaterialTheme.typography.labelSmall,
                color = extended.labelTertiary,
            )
        }
    }
}
