package com.hyperlicham.app;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

/** Persisted periodic jobs renew the alarm horizon and weather independently of opening the app. */
public final class BackgroundJobs {
    private BackgroundJobs(){}
    static void schedule(Context ctx){
        JobScheduler scheduler=(JobScheduler)ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(scheduler==null)return;
        JobInfo alarms=new JobInfo.Builder(4101,new ComponentName(ctx,ReminderJobService.class))
            .setPersisted(true).setPeriodic(24L*60*60*1000).build();
        JobInfo weather=new JobInfo.Builder(4102,new ComponentName(ctx,WeatherJobService.class))
            .setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(4L*60*60*1000).build();
        // A JobScheduler failure must NEVER prevent the main UI from opening.
        // Android 14+ requires ACCESS_NETWORK_STATE for NETWORK_TYPE_ANY.
        try {
            if(scheduler.schedule(alarms)!=JobScheduler.RESULT_SUCCESS){
                Log.w("HyperLichAm", "Periodic reminder job was not accepted");
            }
        }catch(RuntimeException ex){
            Log.e("HyperLichAm", "Reminder job registration failed", ex);
        }
        try {
            if(scheduler.schedule(weather)!=JobScheduler.RESULT_SUCCESS){
                Log.w("HyperLichAm", "Periodic weather job was not accepted");
            }
        }catch(RuntimeException ex){
            Log.e("HyperLichAm", "Weather job registration failed", ex);
        }
    }
}
