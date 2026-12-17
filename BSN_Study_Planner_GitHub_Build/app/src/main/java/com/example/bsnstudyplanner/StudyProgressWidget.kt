package com.example.bsnstudyplanner

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class StudyProgressWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("bsn_planner", Context.MODE_PRIVATE)
        val defaults = listOf(2, 2, 2, 2, 2, 1)
        val total = defaults.indices.sumOf { prefs.getInt("subject_$it", defaults[it]) }
        val views = RemoteViews(context.packageName, R.layout.study_progress_widget)
        views.setTextViewText(R.id.widget_count, "$total chapters marked complete")
        val intent = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_root, intent)
        manager.updateAppWidget(ComponentName(context, StudyProgressWidget::class.java), views)
    }
}
