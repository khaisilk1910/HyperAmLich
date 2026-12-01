package com.hyperlicham.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent){
        String action=intent.getAction();
        if(action==null)return;
        if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
           ||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)
           ||Intent.ACTION_DATE_CHANGED.equals(action)
           ||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)){
            if(Intent.ACTION_DATE_CHANGED.equals(action)){
                final PendingResult datePending=goAsync();
                new Thread(()->{try{LauncherAppIcon.refreshIfNeeded(ctx.getApplicationContext());
                        LunarDynamicIcon.refreshIfNeeded(ctx.getApplicationContext());
                        LunarDynamicIcon.scheduleNext(ctx.getApplicationContext());}
                    finally{datePending.finish();}},"hyper-icon-midnight").start();
                return;
            }
            BackgroundJobs.schedule(ctx);
            PendingResult pending=goAsync();
            new Thread(()->{try{ReminderScheduler.reschedule(ctx.getApplicationContext());
                LauncherAppIcon.refreshIfNeeded(ctx.getApplicationContext());
                LunarDynamicIcon.refreshIfNeeded(ctx.getApplicationContext());
                LunarDynamicIcon.scheduleNext(ctx.getApplicationContext());}finally{pending.finish();}},"hyper-boot").start();
        }
    }
}
