package com.hyperlicham.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Android calls this pending intent after the user approves a pinned lunar shortcut. */
public final class LunarIconPinReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        final PendingResult result=goAsync();
        new Thread(()->{
            try {LunarDynamicIcon.refreshIfNeeded(context.getApplicationContext());
                LunarDynamicIcon.scheduleNext(context.getApplicationContext());}
            finally {result.finish();}
        },"hyper-lunar-pin").start();
    }
}
