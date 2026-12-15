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
import com.hari.assistant.data.NotesSyncRepository
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.WIDGET_ACTIVITY_OPTIONS
import java.time.LocalDateTime
import java.time.LocalTime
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
                    val updated = current.copy(currentWidgetActivity = selected)
                    val nextMeta = NotesSyncRepository.recordLocalChanges(current, updated, repo.loadSyncMeta())
                    repo.save(updated)
                    repo.saveSyncMeta(nextMeta)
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
            val subjectMap = data.subjects.associateBy { it.id }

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

            // Gather upcoming slots for the 4x4 schedule panel (excluding current and immediate next)
            val nowTime = now.toLocalTime()
            val upcomingToday = if (status.todaySchedule.status == DayScheduleStatus.ACTIVE) {
                status.todaySchedule.periods
                    .filter { period ->
                        runCatching { LocalTime.parse(period.startTime).isAfter(nowTime) }.getOrDefault(false)
                    }
                    .drop(if (status.nextClass?.date == now.toLocalDate()) 1 else 0)
                    .take(3)
                    .map { period ->
                        val name = subjectMap[period.subjectId]?.name ?: period.subjectId
                        "${period.startTime}–${period.endTime}  •  $name"
                    }
            } else {
                emptyList()
            }

            val todayIso = now.toLocalDate().toString()
            val pendingHabits = data.dailyHabits.count {
                it.completedDateIso != todayIso &&
                    (it.location == data.activeLocation || it.location == TaskLocation.ANYWHERE)
            }
            val pendingZoneTasks = data.todos.count {
                !it.isCompleted && (it.location == data.activeLocation || it.location == TaskLocation.ANYWHERE)
            } + pendingHabits
            val tasksLabel = "${data.activeLocation.label} • $pendingZoneTasks task${if (pendingZoneTasks == 1) "" else "s"}"
            val doneHabits = data.dailyHabits.count { it.completedDateIso == todayIso }
            val totalHabits = data.dailyHabits.size

            val nextExam = DayOrderEngine.resolveNextExam(data, now)
            val examLabel = if (nextExam != null) {
                val subjShort = nextExam.exam.customSubjectName.ifBlank {
                    nextExam.subject?.shortName ?: nextExam.exam.subjectId
                }
                val daysLeft = nextExam.remainingSeconds / 86400L
                val whenText = when {
                    nextExam.isOngoing -> "Now"
                    daysLeft > 0 -> "in ${daysLeft}d"
                    else -> "Today"
                }
                "${nextExam.exam.examType.label} $subjShort $whenText"
            } else {
                "No upcoming exams"
            }

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_class_status)
                views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                views.setTextViewText(R.id.widget_day_badge, dayBadge)

                val current = status.currentClass
                if (current != null) {
                    views.setTextViewText(R.id.widget_status_label, "Current class • Day ${current.dayOrder}")
                    views.setTextViewText(R.id.widget_current_title, current.subject.name)
                    views.setTextViewText(
                        R.id.widget_current_meta,
                        "${current.period.startTime}–${current.period.endTime} • Period ${current.period.periodNumber}",
                    )
                    views.setViewVisibility(R.id.widget_activity_bar, View.GONE)
                    views.setViewVisibility(R.id.widget_timer_chronometer, View.VISIBLE)
                    val baseElapsed = SystemClock.elapsedRealtime() +
                        (status.remainingSecondsInCurrent * 1000L)
                    views.setChronometerCountDown(R.id.widget_timer_chronometer, true)
                    views.setChronometer(R.id.widget_timer_chronometer, baseElapsed, "%s left", true)

                    val classPct = (status.currentProgressFraction * 100f).toInt().coerceIn(0, 100)
                    views.setTextViewText(R.id.widget_progress_label, "Class progress • Period ${current.period.periodNumber}")
                    views.setTextViewText(R.id.widget_progress_pct, "$classPct%")
                    views.setProgressBar(R.id.widget_progress_bar, 100, classPct, false)
                } else {
                    views.setTextViewText(R.id.widget_status_label, status.statusHeadline)
                    views.setTextViewText(
                        R.id.widget_current_title,
                        "${activeOpt.emoji} ${activeOpt.label}",
                    )
                    views.setTextViewText(
                        R.id.widget_current_meta,
                        status.statusSubtext,
                    )
                    views.setViewVisibility(R.id.widget_activity_bar, View.VISIBLE)

                    val activityButtons = listOf(
                        Triple(R.id.widget_act_sleep, 201, TimeCategory.SLEEP),
                        Triple(R.id.widget_act_study, 202, TimeCategory.STUDY),
                        Triple(R.id.widget_act_code, 203, TimeCategory.PROJECT),
                        Triple(R.id.widget_act_break, 204, TimeCategory.LEISURE),
                    )
                    activityButtons.forEach { (viewId, reqCode, cat) ->
                        views.setOnClickPendingIntent(viewId, activityPendingIntent(context, reqCode, cat))
                        views.setInt(
                            viewId,
                            "setBackgroundResource",
                            if (data.currentWidgetActivity == cat) {
                                R.drawable.widget_pill_active_bg
                            } else {
                                R.drawable.widget_pill_bg
                            },
                        )
                    }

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

                    val habitPct = if (totalHabits == 0) 0 else (doneHabits * 100) / totalHabits
                    views.setTextViewText(R.id.widget_progress_label, "Daily habits • $doneHabits/$totalHabits done")
                    views.setTextViewText(R.id.widget_progress_pct, "$habitPct%")
                    views.setProgressBar(R.id.widget_progress_bar, 100, habitPct, false)
                }

                val next = status.nextClass
                val nextText = if (next != null) {
                    val dayPrefix = if (next.date == now.toLocalDate()) {
                        ""
                    } else {
                        "${next.date.dayOfWeek.name.take(3)} D${next.dayOrder} • "
                    }
                    "$dayPrefix${next.subject.name} • ${next.period.startTime}–${next.period.endTime}"
                } else {
                    "No upcoming classes scheduled"
                }
                views.setTextViewText(R.id.widget_next_class, nextText)
                views.setTextViewText(
                    R.id.widget_schedule_hint,
                    if (next?.date == now.toLocalDate()) "Today" else "Next Day",
                )

                val slotViewIds = listOf(
                    R.id.widget_upcoming_slot_1,
                    R.id.widget_upcoming_slot_2,
                    R.id.widget_upcoming_slot_3,
                )
                slotViewIds.forEachIndexed { idx, viewId ->
                    val slotLine = upcomingToday.getOrNull(idx)
                    if (slotLine != null) {
                        views.setViewVisibility(viewId, View.VISIBLE)
                        views.setTextViewText(viewId, slotLine)
                    } else {
                        views.setViewVisibility(viewId, View.GONE)
                    }
                }

                views.setTextViewText(R.id.widget_footer_tasks, tasksLabel)
                views.setTextViewText(R.id.widget_footer_exam, examLabel)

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
