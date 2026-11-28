package com.hyperlicham.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Platform-only alarm dispatcher: calendar recurrence and aggregation are Rust-owned. */
public final class ReminderScheduler {
    private ReminderScheduler() {}
    private static final TimeZone VN=TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
    private static Calendar now(){return Calendar.getInstance(VN,new Locale("vi","VN"));}
    static PendingIntent pending(Context ctx,int id,String text,String heading,String subtitle){
        Intent intent=new Intent(ctx,ReminderReceiver.class);
        intent.setAction("com.hyperlicham.app.REMIND");
        intent.setData(android.net.Uri.parse("hyperlicham://remind/"+id));
        intent.putExtra("notificationId",id);
        intent.putExtra("text",text);
        intent.putExtra("heading",heading);
        intent.putExtra("subtitle",subtitle);
        return PendingIntent.getBroadcast(ctx,id,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static boolean preciseAvailable(Context ctx) {
        AlarmManager am=(AlarmManager)ctx.getSystemService(Context.ALARM_SERVICE);
        return am!=null && (Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms());
    }
    static void reschedule(Context ctx){
        SharedPreferences pref=ctx.getSharedPreferences("hyper",Context.MODE_PRIVATE);
        AlarmManager am=(AlarmManager)ctx.getSystemService(Context.ALARM_SERVICE);
        if(am==null)return;
        Calendar today=now();
        // Do not cancel working alarms unless Rust successfully builds a new plan.
        JSONObject plan;
        try {
            plan=new JSONObject(NativeCalendar.scheduleJson(
                pref.getString("state","{\"events\":[],\"cfg\":{}}"),
                today.get(Calendar.YEAR),today.get(Calendar.MONTH)+1,
                today.get(Calendar.DAY_OF_MONTH),100));
            if(!plan.optBoolean("ok",false))return;
        }catch(Exception | LinkageError ex){
            android.util.Log.e("HyperLichAm", "Rust reminder planning failed", ex);
            return;
        }
        JSONArray alarms=plan.optJSONArray("alarms");
        if(alarms==null)return;
        try {
            JSONArray previous=new JSONArray(pref.getString("scheduledIds","[]"));
            for(int i=0;i<previous.length();i++){
                int id=previous.getInt(i);
                am.cancel(pending(ctx,id,"","",""));
            }
        }catch(Exception ignored){}
        JSONArray ids=new JSONArray();
        long currentTime=System.currentTimeMillis();
        for(int i=0;i<alarms.length();i++){
            JSONObject a=alarms.optJSONObject(i);if(a==null)continue;
            int id=a.optInt("id",0);
            String text=a.optString("text","");
            String heading=a.optString("heading","🌙 Hyper Lịch Âm");
            String subtitle=a.optString("subtitle","");
            int hour=a.optInt("hour",8),minute=a.optInt("minute",0);
            if(hour<0||hour>23||minute<0||minute>59)continue;
            if(id==0||text.isEmpty())continue;
            Calendar day=now();day.clear();day.setTimeZone(VN);
            day.set(a.optInt("year"),a.optInt("month")-1,a.optInt("day"),hour,minute,0);
            long at=day.getTimeInMillis();
            if(at<=currentTime)continue;
            PendingIntent pi=pending(ctx,id,text,heading,subtitle);
            try{
                if(preciseAvailable(ctx)){
                    try {am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
                    catch(SecurityException ex){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
                }else{am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
                ids.put(id);
            }catch(RuntimeException ignored){/* Leave remaining alarms schedulable. */}
        }
        pref.edit().putString("scheduledIds",ids.toString()).apply();
        TodayWidgetProvider.updateAll(ctx);
    }
}
