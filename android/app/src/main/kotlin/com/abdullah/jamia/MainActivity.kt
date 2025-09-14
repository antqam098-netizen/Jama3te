package com.abdullah.jamia

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.NonNull
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import org.json.JSONArray

class MainActivity: FlutterActivity() {
    private val CHANNEL = "com.abdullah.jamia/notifications"

    override fun configureFlutterEngine(@NonNull flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when(call.method) {
                "scheduleLecture" -> {
                    val id = call.argument<String>("id") ?: ""
                    val day = call.argument<Int>("day") ?: 1
                    val hour = call.argument<Int>("hour") ?: 0
                    val minute = call.argument<Int>("minute") ?: 0
                    val title = call.argument<String>("title") ?: ""
                    val type = call.argument<String>("type") ?: ""
                    val professor = call.argument<String>("professor") ?: ""
                    val location = call.argument<String>("location") ?: ""
                    scheduleLectureAlarm(id, day, hour, minute, title, type, professor, location)
                    result.success(null)
                }
                "cancelLecture" -> {
                    val id = call.argument<String>("id") ?: ""
                    cancelLectureAlarm(id)
                    result.success(null)
                }
                "scheduleDailySummary" -> {
                    val hour = call.argument<Int>("hour") ?: 6
                    val minute = call.argument<Int>("minute") ?: 0
                    scheduleDailySummaryAlarm(hour, minute)
                    result.success(null)
                }
                "cancelDailySummary" -> {
                    cancelDailySummaryAlarm()
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
    }

    private fun scheduleLectureAlarm(id: String, day:Int, hour:Int, minute:Int, title:String, type:String, professor:String, location:String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
        cal.set(java.util.Calendar.MINUTE, minute)
        cal.set(java.util.Calendar.SECOND, 0)
        val targetDay = when(day){
            7 -> java.util.Calendar.SUNDAY
            1 -> java.util.Calendar.MONDAY
            2 -> java.util.Calendar.TUESDAY
            3 -> java.util.Calendar.WEDNESDAY
            4 -> java.util.Calendar.THURSDAY
            5 -> java.util.Calendar.FRIDAY
            6 -> java.util.Calendar.SATURDAY
            else -> java.util.Calendar.MONDAY
        }
        while(cal.get(java.util.Calendar.DAY_OF_WEEK) != targetDay) {
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        cal.add(java.util.Calendar.MINUTE, -30)

        val intent = Intent(this, NotificationReceiver::class.java)
        intent.putExtra("type","lecture")
        intent.putExtra("id", id)
        intent.putExtra("title", title)
        intent.putExtra("lectureType", type)
        intent.putExtra("professor", professor)
        intent.putExtra("location", location)
        intent.putExtra("time", String.format("%02d:%02d", hour, minute))

        val pending = PendingIntent.getBroadcast(this, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0)

        val intervalWeek = 7L * 24L * 60L * 60L * 1000L
        if (Build.VERSION.SDK_INT >= 23) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis + intervalWeek, intervalWeek, pending)
        } else {
            alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, intervalWeek, pending)
        }
    }

    private fun cancelLectureAlarm(id:String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, NotificationReceiver::class.java)
        val pending = PendingIntent.getBroadcast(this, id.hashCode(), intent, PendingIntent.FLAG_NO_CREATE or if (Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0)
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun scheduleDailySummaryAlarm(hour:Int, minute:Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
        cal.set(java.util.Calendar.MINUTE, minute)
        cal.set(java.util.Calendar.SECOND, 0)
        if (cal.timeInMillis < System.currentTimeMillis()) cal.add(java.util.Calendar.DAY_OF_MONTH, 1)

        val intent = Intent(this, NotificationReceiver::class.java)
        intent.putExtra("type","dailySummary")

        val pending = PendingIntent.getBroadcast(this, 0xdeadbeef.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0)

        val intervalDay = 24L * 60L * 60L * 1000L
        if (Build.VERSION.SDK_INT>=23) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis + intervalDay, intervalDay, pending)
        } else {
            alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, intervalDay, pending)
        }
    }

    private fun cancelDailySummaryAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, NotificationReceiver::class.java)
        val pending = PendingIntent.getBroadcast(this, 0xdeadbeef.toInt(), intent, PendingIntent.FLAG_NO_CREATE or if (Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0)
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}
