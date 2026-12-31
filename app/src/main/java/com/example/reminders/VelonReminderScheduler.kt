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
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.RoutineEntity
import com.example.data.SoloActivityEntity
import com.example.data.VelonDatabase
import com.example.data.WorkoutEntity
import com.example.data.parseDaysList
import com.example.util.VelonDateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

object VelonReminderScheduler {
    private const val TAG = "VelonReminderScheduler"
    private const val CHANNEL_ID = "velon_reminders"
    private const val REQUEST_CODE_NEXT = 4401

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun todayIso(): String = VelonDateUtils.todayIso()

    fun formatCalendarIso(cal: Calendar): String = VelonDateUtils.formatCalendarIso(cal)

    fun parseIsoToCalendar(iso: String): Calendar? = VelonDateUtils.parseIsoToCalendar(iso)

    fun formatIsoShort(iso: String): String = VelonDateUtils.formatIsoShort(iso)

    fun formatIsoDisplay(iso: String): String = VelonDateUtils.formatIsoDisplay(iso)

    fun isFutureDate(iso: String): Boolean = VelonDateUtils.isFutureDate(iso)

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
            val hour = (tParts.getOrNull(0)?.toIntOrNull() ?: 7).coerceIn(0, 23)
            val minute = (tParts.getOrNull(1)?.toIntOrNull() ?: 30).coerceIn(0, 59)

            val startIso = startIsoRaw.ifBlank { todayIso() }
            val endIso = endIsoRaw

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

        val workoutsByRoutine = workouts.groupBy { it.routineId }
        val solosByRoutine = solos.groupBy { it.routineId }

        activeRoutines.forEach { routine ->
            val routineEndIso = if (routine.endDateEnabled) routine.endDateIso else ""
            workoutsByRoutine[routine.id].orEmpty().forEach { w ->
                considerCandidate(
                    startIsoRaw = routine.startDateIso,
                    endIsoRaw = routineEndIso,
                    daysCsv = w.assignedDaysCsv,
                    reminderTime = w.reminderTime,
                    title = w.title,
                    body = "${routine.name} · Scheduled workout",
                )
            }
            solosByRoutine[routine.id].orEmpty().forEach { s ->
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
        solosByRoutine[0L].orEmpty().forEach { s ->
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
            try {
                alarmManager.cancel(existingPi)
            } catch (e: RuntimeException) {
                Log.w(TAG, "Failed cancelling pending reminder alarm", e)
            }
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
        try {
            alarmManager.set(AlarmManager.RTC_WAKEUP, bestMillis, pi)
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to schedule reminder alarm due to permission restriction", e)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Unable to schedule reminder alarm", e)
        }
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

        val appCtx = context.applicationContext
        val pendingResult = goAsync()
        receiverScope.launch {
            try {
                val dao = VelonDatabase.getInstance(appCtx).velonDao()
                VelonReminderScheduler.scheduleNext(
                    context = appCtx,
                    routines = dao.getAllRoutines(),
                    workouts = dao.getAllWorkouts(),
                    solos = dao.getAllSoloActivities(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed rescheduling next reminder after alarm fired", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "ReminderReceiver"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
