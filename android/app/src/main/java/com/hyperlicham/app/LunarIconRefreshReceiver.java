package com.hyperlicham.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Explicit inexact daily alarm: update the pinned calendar shortcut, rearm tomorrow. */
public final class LunarIconRefreshReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        final PendingResult result=goAsync();
        new Thread(()->{
            try {
                LauncherAppIcon.refreshIfNeeded(context.getApplicationContext());
                LunarDynamicIcon.refreshIfNeeded(context.getApplicationContext());
                LunarDynamicIcon.scheduleNext(context.getApplicationContext());
            }catch(RuntimeException | LinkageError e){Log.w("HyperLunarIcon","Alarm refresh unavailable",e);}
            finally{result.finish();}
        },"hyper-lunar-icon-alarm").start();
    }
}
