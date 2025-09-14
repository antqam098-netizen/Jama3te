package com.abdullah.jamia

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.json.JSONArray

class BootReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val prefs = context.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
            val s = prefs.getString("lectures", "[]") ?: "[]"
            val arr = JSONArray(s)
            val alarmManagerHelper = AlarmScheduler(context)
            for(i in 0 until arr.length()){
                val it = arr.getJSONObject(i)
                val id = it.getString("id")
                val title = it.getString("title")
                val type = it.getString("type")
                val prof = it.getString("professor")
                val loc = it.getString("location")
                val day = it.getInt("day")
                val time = it.getString("time")
                val parts = time.split(":")
                val hour = parts[0].toInt()
                val minute = parts[1].toInt()
                alarmManagerHelper.scheduleLecture(id, day, hour, minute, title, type, prof, loc)
            }

            val dr = prefs.getString("daily_reminder", null)
            if (dr != null) {
                val p = dr.split(":")
                val h = p[0].toInt(); val m = p[1].toInt()
                val alarmHelper = AlarmScheduler(context)
                alarmHelper.scheduleDailySummary(h, m)
            }
        }
    }
}

class AlarmScheduler(private val context: Context){
    fun scheduleLecture(id:String, day:Int, hour:Int, minute:Int, title:String, type:String, professor:String, location:String){
        val intent = android.content.Intent(context, NotificationReceiver::class.java)
        intent.putExtra("type","lecture")
        intent.putExtra("id", id)
        intent.putExtra("title", title)
        intent.putExtra("lectureType", type)
        intent.putExtra("professor", professor)
        intent.putExtra("location", location)
        intent.putExtra("time", String.format("%02d:%02d", hour, minute))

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
        while(cal.get(java.util.Calendar.DAY_OF_WEEK) != targetDay) cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        cal.add(java.util.Calendar.MINUTE, -30)

        val pending = android.app.PendingIntent.getBroadcast(context, id.hashCode(), intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or if (android.os.Build.VERSION.SDK_INT>=23) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intervalWeek = 7L * 24L * 60L * 60L * 1000L
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            alarmManager.setInexactRepeating(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis + intervalWeek, intervalWeek, pending)
        } else {
            alarmManager.setRepeating(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, intervalWeek, pending)
        }
    }

    fun scheduleDailySummary(hour:Int, minute:Int){
        val intent = android.content.Intent(context, NotificationReceiver::class.java)
        intent.putExtra("type","dailySummary")
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
        cal.set(java.util.Calendar.MINUTE, minute)
        cal.set(java.util.Calendar.SECOND, 0)
        if (cal.timeInMillis < System.currentTimeMillis()) cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        val pending = android.app.PendingIntent.getBroadcast(context, 0xdeadbeef.toInt(), intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or if (android.os.Build.VERSION.SDK_INT>=23) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intervalDay = 24L * 60L * 60L * 1000L
        if (android.os.Build.VERSION.SDK_INT>=23) {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            alarmManager.setInexactRepeating(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis + intervalDay, intervalDay, pending)
        } else {
            alarmManager.setRepeating(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, intervalDay, pending)
        }
    }
}
