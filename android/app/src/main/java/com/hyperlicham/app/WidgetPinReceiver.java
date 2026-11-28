package com.hyperlicham.app;

import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Pin-success callback. Some HyperOS launchers do not support this request. */
public final class WidgetPinReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(intent==null||!"com.hyperlicham.app.WIDGET_PIN_SUCCESS".equals(intent.getAction()))return;
        int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        if(id!=AppWidgetManager.INVALID_APPWIDGET_ID){
            TodayWidgetProvider.applyCurrentStyle(context,id);
            Log.i("HyperWidget","Widget pinned successfully: "+id);
        }
    }
}
