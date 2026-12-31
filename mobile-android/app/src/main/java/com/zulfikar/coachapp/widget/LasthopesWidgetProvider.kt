package com.zulfikar.coachapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.zulfikar.coachapp.MainActivity
import com.zulfikar.coachapp.R

class LasthopesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val readinessText = prefs.getString(KEY_READINESS, "Readiness --/100") ?: "Readiness --/100"
        val missionText = prefs.getString(KEY_MISSION, "Misi: Belum dijadwalkan") ?: "Misi: Belum dijadwalkan"
        val goalText = prefs.getString(KEY_GOAL, "Goal: -") ?: "Goal: -"

        val openToday = buildTabIntent(context, 100, "today")
        val openGuide = buildTabIntent(context, 101, "guide")
        val openCoach = buildTabIntent(context, 102, "coach")

        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_lasthopes).apply {
                setTextViewText(R.id.widget_readiness, readinessText)
                setTextViewText(R.id.widget_mission, missionText)
                setTextViewText(R.id.widget_goal, goalText)
                setOnClickPendingIntent(R.id.widget_brand, openToday)
                setOnClickPendingIntent(R.id.widget_readiness, openToday)
                setOnClickPendingIntent(R.id.widget_mission, openCoach)
                setOnClickPendingIntent(R.id.widget_goal, openGuide)
                setOnClickPendingIntent(R.id.widget_btn_guide, openGuide)
                setOnClickPendingIntent(R.id.widget_btn_coach, openCoach)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun buildTabIntent(context: Context, requestCode: Int, tab: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TAB, tab)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
        private const val PREFS_NAME = "lasthopes_widget_prefs"
        private const val KEY_READINESS = "readiness_text"
        private const val KEY_MISSION = "mission_text"
        private const val KEY_GOAL = "goal_text"

        fun updateSnapshot(context: Context, readiness: String, mission: String, goal: String) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_READINESS, readiness)
                .putString(KEY_MISSION, mission)
                .putString(KEY_GOAL, goal)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LasthopesWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, LasthopesWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

