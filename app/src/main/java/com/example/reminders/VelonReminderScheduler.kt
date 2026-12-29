package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.RoutineEntity
import com.example.data.SoloActivityEntity
import com.example.data.VelonDatabase
import com.example.data.WorkoutEntity
import com.example.data.WorkoutFlowEntity
import com.example.data.orderedWorkoutIds
import com.example.data.parseDaysList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object VelonReminderScheduler {
    private const val CHANNEL_ID = "velon_reminders"
    private const val REQUEST_CODE_NEXT = 4401

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun todayIso(): String = formatCalendarIso(Calendar.getInstance())

    fun formatCalendarIso(cal: Calendar): String =
        "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )

    fun parseIsoToCalendar(iso: String): Calendar? {
        val parts = iso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, d.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun formatIsoShort(iso: String): String {
        val cal = parseIsoToCalendar(iso) ?: return iso
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)
    }

    fun formatIsoDisplay(iso: String): String {
        val cal = parseIsoToCalendar(iso) ?: return iso
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(cal.time)
    }

    fun isFutureDate(iso: String): Boolean {
        if (iso.isBlank()) return false
        return iso > todayIso()
    }

    private fun weekdayKey(cal: Calendar): String = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Mon"
        Calendar.TUESDAY -> "Tue"
        Calendar.WEDNESDAY -> "Wed"
        Calendar.THURSDAY -> "Thu"
        Calendar.FRIDAY -> "Fri"
        Calendar.SATURDAY -> "Sat"
        Calendar.SUNDAY -> "Sun"
        else -> "Mon"
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Velon Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Scheduled workout and solo activity reminders"
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleNext(
        context: Context,
        routines: List<RoutineEntity>,
        workouts: List<WorkoutEntity>,
        solos: List<SoloActivityEntity>,
        flows: List<WorkoutFlowEntity> = emptyList(),
    ) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        ensureChannel(appCtx)

        val now = System.currentTimeMillis()
        val activeRoutines = routines.filter { !it.isCompleted }

        var bestMillis: Long = Long.MAX_VALUE
        var bestTitle = ""
        var bestBody = ""

        fun considerCandidate(
            startIsoRaw: String,
            endIsoRaw: String,
            daysCsv: String,
            reminderTime: String,
            title: String,
            body: String,
        ) {
            val daysSet = daysCsv.parseDaysList().toSet()
            if (daysSet.isEmpty()) return

            val tParts = reminderTime.split(":")
            val hour = tParts.getOrNull(0)?.toIntOrNull() ?: 7
            val minute = tParts.getOrNull(1)?.toIntOrNull() ?: 30

            val startIso = startIsoRaw.ifBlank { todayIso() }
            val endIso = endIsoRaw

            // Search up to 366 days ahead starting from max(today, startDateIso)
            val baseCal = Calendar.getInstance().apply {
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startCal = parseIsoToCalendar(startIso)
            if (startCal != null && startCal.timeInMillis > baseCal.timeInMillis) {
                baseCal.set(Calendar.YEAR, startCal.get(Calendar.YEAR))
                baseCal.set(Calendar.MONTH, startCal.get(Calendar.MONTH))
                baseCal.set(Calendar.DAY_OF_MONTH, startCal.get(Calendar.DAY_OF_MONTH))
            }

            for (offset in 0..366) {
                val cand = (baseCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, offset)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val candIso = formatCalendarIso(cand)
                if (endIso.isNotBlank() && candIso > endIso) return
                if (candIso < startIso) continue
                if (cand.timeInMillis <= now + 5_000L) continue
                if (weekdayKey(cand) !in daysSet) continue

                if (cand.timeInMillis < bestMillis) {
                    bestMillis = cand.timeInMillis
                    bestTitle = title
                    bestBody = body
                }
                return
            }
        }

        activeRoutines.forEach { routine ->
            val routineEndIso = if (routine.endDateEnabled) routine.endDateIso else ""
            val routineWorkouts = workouts.filter { it.routineId == routine.id }
            val routineWorkoutIds = routineWorkouts.map { it.id }.toSet()
            flows.filter { f ->
                f.routineId == routine.id && f.orderedWorkoutIds().any { it in routineWorkoutIds }
            }.forEach { f ->
                val count = f.orderedWorkoutIds().count { it in routineWorkoutIds }
                considerCandidate(
                    startIsoRaw = routine.startDateIso,
                    endIsoRaw = routineEndIso,
                    daysCsv = f.assignedDaysCsv,
                    reminderTime = f.reminderTime,
                    title = f.name,
                    body = "${routine.name} · $count-workout flow",
                )
            }
            routineWorkouts.forEach { w ->
                considerCandidate(
                    startIsoRaw = routine.startDateIso,
                    endIsoRaw = routineEndIso,
                    daysCsv = w.assignedDaysCsv,
                    reminderTime = w.reminderTime,
                    title = w.title,
                    body = "${routine.name} · Scheduled workout",
                )
            }
            solos.filter { it.routineId == routine.id }.forEach { s ->
                considerCandidate(
                    startIsoRaw = routine.startDateIso,
                    endIsoRaw = routineEndIso,
                    daysCsv = s.assignedDaysCsv,
                    reminderTime = s.reminderTime,
                    title = s.name,
                    body = "${routine.name} · ${s.durationMin} min solo activity",
                )
            }
        }

        // Also schedule standalone solo activities (not attached to any routine)
        solos.filter { it.routineId == 0L }.forEach { s ->
            considerCandidate(
                startIsoRaw = todayIso(),
                endIsoRaw = "",
                daysCsv = s.assignedDaysCsv,
                reminderTime = s.reminderTime,
                title = s.name,
                body = "Solo activity · ${s.durationMin} min",
            )
        }

        val cancelIntent = Intent(appCtx, ReminderReceiver::class.java)
        val existingPi = PendingIntent.getBroadcast(
            appCtx,
            REQUEST_CODE_NEXT,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (bestMillis == Long.MAX_VALUE) {
            alarmManager.cancel(existingPi)
            return
        }

        val intent = Intent(appCtx, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, bestTitle)
            putExtra(EXTRA_BODY, bestBody)
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQUEST_CODE_NEXT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.set(AlarmManager.RTC_WAKEUP, bestMillis, pi)
    }

    fun showNotification(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_velon_logo)
            .setContentTitle(title.ifBlank { "Velon Workout Reminder" })
            .setContentText(body.ifBlank { "Time for your scheduled session" })
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify((System.currentTimeMillis() and 0x7FFF).toInt(), notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(VelonReminderScheduler.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(VelonReminderScheduler.EXTRA_BODY).orEmpty()
        VelonReminderScheduler.showNotification(context, title, body)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = VelonDatabase.getInstance(context.applicationContext).velonDao()
                VelonReminderScheduler.scheduleNext(
                    context = context.applicationContext,
                    routines = dao.getAllRoutines(),
                    workouts = dao.getAllWorkouts(),
                    solos = dao.getAllSoloActivities(),
                    flows = dao.getAllFlows(),
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
