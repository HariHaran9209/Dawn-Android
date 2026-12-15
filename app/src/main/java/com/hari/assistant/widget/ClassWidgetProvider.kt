package com.hari.assistant.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.hari.assistant.MainActivity
import com.hari.assistant.R
import com.hari.assistant.data.FollowUpRepository
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.WIDGET_ACTIVITY_OPTIONS
import java.time.LocalDateTime
import java.time.ZoneId

class ClassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET -> updateAllWidgets(context)
            ACTION_SET_ACTIVITY -> {
                val categoryName = intent.getStringExtra(EXTRA_ACTIVITY)
                val selected = runCatching { TimeCategory.valueOf(categoryName.orEmpty()) }.getOrNull()
                if (selected != null) {
                    val repo = FollowUpRepository(context)
                    val current = repo.load()
                    repo.save(current.copy(currentWidgetActivity = selected))
                }
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.hari.assistant.ACTION_REFRESH_WIDGET"
        const val ACTION_SET_ACTIVITY = "com.hari.assistant.ACTION_SET_ACTIVITY"
        const val EXTRA_ACTIVITY = "extra_activity"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, ClassWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                updateWidgets(appContext, manager, ids)
            }
        }

        private fun activityPendingIntent(
            context: Context,
            requestCode: Int,
            category: TimeCategory,
        ): PendingIntent {
            val intent = Intent(context, ClassWidgetProvider::class.java).apply {
                action = ACTION_SET_ACTIVITY
                putExtra(EXTRA_ACTIVITY, category.name)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val data = FollowUpRepository(context).load()
            val now = LocalDateTime.now()
            val status = DayOrderEngine.resolveClassStatusNow(data, now)

            val dayBadge = when (status.todaySchedule.status) {
                DayScheduleStatus.ACTIVE -> "DAY ${status.todaySchedule.dayOrder}"
                DayScheduleStatus.EXAM_PAUSED -> "PAUSED"
                DayScheduleStatus.COLLEGE_LEAVE -> "LEAVE"
                DayScheduleStatus.WEEKEND -> "OFF"
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_NAVIGATE_DESTINATION, MainActivity.DEST_TODAY_TIMETABLE)
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                101,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val refreshIntent = Intent(context, ClassWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                102,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val activeOpt = WIDGET_ACTIVITY_OPTIONS.firstOrNull { it.category == data.currentWidgetActivity }
                ?: WIDGET_ACTIVITY_OPTIONS[1]

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_class_status)
                views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                views.setTextViewText(R.id.widget_day_badge, dayBadge)

                val current = status.currentClass
                if (current != null) {
                    views.setTextViewText(R.id.widget_status_label, "Current class • Tap for Day ${current.dayOrder}")
                    views.setTextViewText(R.id.widget_current_title, current.subject.name)
                    views.setTextViewText(
                        R.id.widget_current_meta,
                        "${current.period.startTime}–${current.period.endTime}",
                    )
                    views.setViewVisibility(R.id.widget_activity_bar, View.GONE)
                    views.setViewVisibility(R.id.widget_timer_chronometer, View.VISIBLE)
                    val baseElapsed = SystemClock.elapsedRealtime() +
                        (status.remainingSecondsInCurrent * 1000L)
                    views.setChronometerCountDown(R.id.widget_timer_chronometer, true)
                    views.setChronometer(R.id.widget_timer_chronometer, baseElapsed, "%s left", true)
                } else {
                    views.setTextViewText(R.id.widget_status_label, status.statusHeadline)
                    views.setTextViewText(
                        R.id.widget_current_title,
                        "${activeOpt.emoji} Currently: ${activeOpt.label}",
                    )
                    views.setTextViewText(
                        R.id.widget_current_meta,
                        status.statusSubtext,
                    )
                    views.setViewVisibility(R.id.widget_activity_bar, View.VISIBLE)
                    views.setOnClickPendingIntent(
                        R.id.widget_act_sleep,
                        activityPendingIntent(context, 201, TimeCategory.SLEEP),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_act_study,
                        activityPendingIntent(context, 202, TimeCategory.STUDY),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_act_code,
                        activityPendingIntent(context, 203, TimeCategory.PROJECT),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_act_break,
                        activityPendingIntent(context, 204, TimeCategory.LEISURE),
                    )

                    if (status.nextClass != null &&
                        status.nextClass.date == now.toLocalDate() &&
                        status.secondsUntilNext > 0
                    ) {
                        views.setViewVisibility(R.id.widget_timer_chronometer, View.VISIBLE)
                        val baseElapsed = SystemClock.elapsedRealtime() +
                            (status.secondsUntilNext * 1000L)
                        views.setChronometerCountDown(R.id.widget_timer_chronometer, true)
                        views.setChronometer(R.id.widget_timer_chronometer, baseElapsed, "In %s", true)
                    } else {
                        views.setViewVisibility(R.id.widget_timer_chronometer, View.GONE)
                    }
                }

                val next = status.nextClass
                val nextText = if (next != null) {
                    val dayPrefix = if (next.date == now.toLocalDate()) {
                        ""
                    } else {
                        "${next.date.dayOfWeek.name.take(3)} D${next.dayOrder} • "
                    }
                    "$dayPrefix${next.subject.shortName} • ${next.period.startTime}"
                } else {
                    "No upcoming classes scheduled"
                }
                views.setTextViewText(R.id.widget_next_class, nextText)

                appWidgetManager.updateAppWidget(widgetId, views)
            }

            scheduleNextBoundaryRefresh(context, status.currentClass?.endDateTime ?: status.nextClass?.startDateTime)
        }

        private fun scheduleNextBoundaryRefresh(
            context: Context,
            boundaryDateTime: LocalDateTime?,
        ) {
            if (boundaryDateTime == null) return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val triggerAtMillis = boundaryDateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
                .plus(1500L)

            if (triggerAtMillis <= System.currentTimeMillis()) return

            val refreshIntent = Intent(context, ClassWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val pending = PendingIntent.getBroadcast(
                context,
                103,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            runCatching {
                alarmManager.set(AlarmManager.RTC, triggerAtMillis, pending)
            }
        }
    }
}
