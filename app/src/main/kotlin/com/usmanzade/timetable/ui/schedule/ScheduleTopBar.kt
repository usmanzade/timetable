package com.usmanzade.timetable.ui.schedule

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usmanzade.timetable.ui.LocalTr
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ScheduleTopBar(
    showToday: Boolean,
    refreshing: Boolean,
    actions: List<DropdownItem>,
    onToday: () -> Unit,
    onRefresh: () -> Unit,
) {
    val tr = LocalTr.current
    val colors = MiuixTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp),
    ) {
        Box(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) {
            AnimatedVisibility(
                visible = showToday,
                enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), initialScale = 0.6f) + expandHorizontally(),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.6f) + shrinkHorizontally(),
            ) {
                TodayButton(onToday)
            }
        }
        Text(
            text = tr("Расписание", "Timetable"),
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center),
        )
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
            RefreshButton(refreshing, onRefresh)
            if (actions.isNotEmpty()) {
                OverlayIconDropdownMenu(entry = DropdownEntry(actions)) {
                    Icon(MiuixIcons.More, contentDescription = tr("Ещё", "More"), tint = colors.onSurface)
                }
            }
        }
    }
}

@Composable
fun PreviewTopBar(
    title: String,
    subtitle: String,
    isFavorite: Boolean,
    showToday: Boolean,
    refreshing: Boolean,
    onBack: () -> Unit,
    onToday: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRefresh: () -> Unit,
) {
    val tr = LocalTr.current
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(MiuixIcons.Back, contentDescription = tr("Назад", "Back"), tint = colors.onSurface)
        }
        Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
        }
        AnimatedVisibility(
            visible = showToday,
            enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), initialScale = 0.6f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.6f),
        ) {
            TodayButton(onToday)
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                contentDescription = if (isFavorite) tr("Убрать из избранного", "Remove from favorites") else tr("В избранное", "Add to favorites"),
                tint = if (isFavorite) colors.primary else colors.onSurface,
            )
        }
        RefreshButton(refreshing, onRefresh)
    }
}

@Composable
private fun TodayButton(onClick: () -> Unit) {
    val primary = MiuixTheme.colorScheme.primary
    Text(
        text = LocalTr.current("Сегодня", "Today"),
        color = primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(primary.copy(alpha = 0.14f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun RefreshButton(refreshing: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = !refreshing) {
        if (refreshing) {
            InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
        } else {
            Icon(
                MiuixIcons.Refresh,
                contentDescription = LocalTr.current("Обновить", "Refresh"),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}
