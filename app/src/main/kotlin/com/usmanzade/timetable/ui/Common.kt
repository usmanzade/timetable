package com.usmanzade.timetable.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.LessonCategory
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

val LocalTr = staticCompositionLocalOf { Tr(true) }

class EducatorNav(val open: (name: String, lesson: Lesson?) -> Unit)

val LocalEducatorNav = staticCompositionLocalOf<EducatorNav?> { null }

fun Tr.locale(): Locale = if (ru) Locale.forLanguageTag("ru") else Locale.ENGLISH

private const val DARK_LUMINANCE = 0.5f
private const val DARK_CHIP_LIGHTENING = 0.25f
private const val LIGHT_CHIP_DARKENING = 0.4f

fun Tr.classCount(count: Int): String = when (count) {
    0 -> this("Занятий нет", "No classes")
    1 -> this("Занятий: 1", "1 class")
    else -> this("Занятий: $count", "$count classes")
}

@Composable
fun Chip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        val darkTheme = MiuixTheme.colorScheme.surface.luminance() < DARK_LUMINANCE
        Text(
            text = text,
            color = if (darkTheme) lerp(color, Color.White, DARK_CHIP_LIGHTENING) else lerp(color, Color.Black, LIGHT_CHIP_DARKENING),
            fontSize = 11.sp,
        )
    }
}

val Green = Color(0xFF2DB86A)
val Orange = Color(0xFFF59E0B)
val Red = Color(0xFFE94634)
val Purple = Color(0xFF8B5CF6)

@Composable
fun categoryColor(c: LessonCategory): Color {
    val map by Graph.settings.typeColors.collectAsState()
    val custom by Graph.settings.customColors.collectAsState()
    return Color(if (custom) map[c] ?: c.defaultColor.toInt() else c.defaultColor.toInt())
}

private val TABLET_MIN_WIDTH = 600.dp
private val TABLET_MIN_HEIGHT = 480.dp

@Composable
private fun windowSize(): DpSize {
    val pixels = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(pixels.width.toDp(), pixels.height.toDp()) }
}

private fun DpSize.isTablet(): Boolean = width >= TABLET_MIN_WIDTH && height >= TABLET_MIN_HEIGHT

@Composable
fun isTablet(): Boolean = windowSize().isTablet()

@Composable
fun isTwoPane(): Boolean = windowSize().run { width >= TABLET_MIN_WIDTH && width > height }
