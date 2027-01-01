package com.usmanzade.timetable

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.ui.MainActivity

object Shortcuts {
    private const val MAX_SHORTCUTS = 4

    fun update(context: Context, favorites: List<Subject>) {
        val limit = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context).coerceAtMost(MAX_SHORTCUTS)
        val shortcuts = favorites.take(limit).mapIndexed { rank, subject -> shortcut(context, subject, rank) }
        ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
    }

    private fun shortcut(context: Context, subject: Subject, rank: Int): ShortcutInfoCompat {
        val icon = when (subject.kind) {
            Subject.Kind.GROUP -> R.drawable.ic_shortcut_group
            Subject.Kind.EDUCATOR -> R.drawable.ic_shortcut_educator
        }
        val open = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .putExtra(MainActivity.EXTRA_SUBJECT, subject.key)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return ShortcutInfoCompat.Builder(context, subject.key)
            .setShortLabel(subject.displayName)
            .setIcon(IconCompat.createWithResource(context, icon))
            .setRank(rank)
            .setIntent(open)
            .build()
    }
}
