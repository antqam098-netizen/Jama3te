package com.abdullah.jamia

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import java.util.*

class NotificationReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "jamia_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "جامعتي", NotificationManager.IMPORTANCE_HIGH)
            nm.createNotificationChannel(ch)
        }

        val type = intent.getStringExtra("type")
        if (type == "lecture") {
            val title = intent.getStringExtra("title") ?: "محاضرة"
            val lectureType = intent.getStringExtra("lectureType") ?: ""
            val prof = intent.getStringExtra("professor") ?: ""
            val location = intent.getStringExtra("location") ?: ""
            val time = intent.getStringExtra("time") ?: ""

            val content = "$title — $time\n$lectureType ${if(prof.isNotEmpty()) "— $prof" else ""}\n$location"
            val notif = NotificationCompat.Builder(context, channelId)
                .setContentTitle("تذكير: $title")
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setAutoCancel(true)
                .build()
            nm.notify(title.hashCode() + time.hashCode(), notif)
        } else if (type == "dailySummary") {
            val prefs = context.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
            val s = prefs.getString("lectures", "[]") ?: "[]"
            val arr = JSONArray(s)
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            var count = 0
            val listItems = mutableListOf<String>()
            for(i in 0 until arr.length()){
                val it = arr.getJSONObject(i)
                val dayD = it.getInt("day")
                val androidDay = when(dayD){
                    1->Calendar.MONDAY;2->Calendar.TUESDAY;3->Calendar.WEDNESDAY;4->Calendar.THURSDAY;5->Calendar.FRIDAY;6->Calendar.SATURDAY;7->Calendar.SUNDAY;else->Calendar.MONDAY
                }
                if (androidDay == today){
                    count++
                    listItems.add(it.getString("title") + " — " + it.getString("time"))
                }
            }
            val content = if(count==0) "لا توجد محاضرات اليوم" else ("لديك $count محاضرة اليوم:\n" + listItems.joinToString("\n"))
            val notif = NotificationCompat.Builder(context, channelId)
                .setContentTitle("ملخص اليوم")
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setAutoCancel(true)
                .build()
            nm.notify(0xabcdef, notif)
        }
    }
}
