package com.practice.goaltracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.MainActivity
import com.practice.goaltracker.R
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalProgress
import com.practice.goaltracker.domain.MoneyFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Home-screen widget: the first goal of the list with a progress line. Tap opens the app. */
class GoalWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val container = (context.applicationContext as GoalTrackerApp).container
                val goal = container.goalRepository.observeActiveGoals().first().firstOrNull()
                val currency = container.settingsRepository.settings.first().currencyCode
                appWidgetIds.forEach { manager.updateAppWidget(it, build(context, goal, currency)) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Redraws every placed widget. Called whenever the goals change. */
        fun refresh(context: Context, goal: Goal?, currency: String) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, GoalWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = build(context, goal, currency)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun build(context: Context, goal: Goal?, currency: String): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_goal)
            if (goal == null) {
                views.setTextViewText(R.id.widget_name, context.getString(R.string.widget_empty))
                views.setTextViewText(R.id.widget_amount, context.getString(R.string.widget_empty_hint))
                views.setProgressBar(R.id.widget_progress, 100, 0, false)
                views.setTextViewText(R.id.widget_hint, "")
            } else {
                val progress = GoalProgress.of(goal, LocalDate.now())
                views.setTextViewText(R.id.widget_name, goal.name)
                views.setTextViewText(
                    R.id.widget_amount,
                    MoneyFormat.format(goal.savedMinor, currency) + " / " + MoneyFormat.format(goal.targetMinor, currency),
                )
                views.setProgressBar(R.id.widget_progress, 100, (progress.fraction * 100).toInt().coerceIn(0, 100), false)
                views.setTextViewText(
                    R.id.widget_hint,
                    if (progress.hasDeadline) {
                        context.resources.getQuantityString(R.plurals.home_days_left, progress.daysLeft.coerceAtLeast(0), progress.daysLeft.coerceAtLeast(0))
                    } else {
                        ""
                    },
                )
            }
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            return views
        }
    }
}
