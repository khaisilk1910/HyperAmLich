package com.hyperlicham.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** A 1x1 lunar-date widget using Rust data. It never changes the app icon. */
public final class LunarIconTileProvider extends AppWidgetProvider {
    private static final String TAG="HyperLunarTile";
    static void updateAll(Context context){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        int[] ids=manager.getAppWidgetIds(new ComponentName(context,LunarIconTileProvider.class));
        if(ids.length>0)update(context,manager,ids);
    }
    private static void update(Context ctx,AppWidgetManager manager,int[] ids){
        Calendar day=Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"),Locale.forLanguageTag("vi-VN"));
        JSONObject lunar;
        try{lunar=new JSONObject(NativeCalendar.dayJson(day.get(Calendar.YEAR),day.get(Calendar.MONTH)+1,day.get(Calendar.DAY_OF_MONTH))).getJSONObject("lunar");}
        catch(Exception | LinkageError e){Log.e(TAG,"Cannot get lunar date from Rust",e);return;}
        Bitmap bitmap=null;
        try{
            // A small bitmap is sufficient for a launcher grid cell and avoids Android 17
            // system_server bitmap accumulation issues. Full update replaces the old one.
            bitmap=LunarIconTileArtwork.render(ctx,lunar,256,LunarIconTileArtwork.style(ctx));
            for(int id:ids){
                RemoteViews views=new RemoteViews(ctx.getPackageName(),R.layout.widget_canvas);
                views.setImageViewBitmap(R.id.widget_art,bitmap);
                views.setViewVisibility(R.id.widget_clock,View.GONE);
                views.setViewVisibility(R.id.widget_nav,View.GONE);
                Intent open=new Intent(ctx,MainActivity.class);
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                PendingIntent pending=PendingIntent.getActivity(ctx,120000+id,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                views.setOnClickPendingIntent(R.id.widget_art,pending);
                manager.updateAppWidget(id,views);
            }
        }catch(RuntimeException | LinkageError e){Log.w(TAG,"Tile refresh failed",e);}
        // Bitmap must remain valid until Android has marshalled all full RemoteViews updates.
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){update(c,m,ids);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle opts){update(c,m,new int[]{id});}
    @Override public void onEnabled(Context c){updateAll(c);}
    @Override public void onReceive(Context c,Intent i){
        super.onReceive(c,i);
        String action=i.getAction();
        if(Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action))updateAll(c);
    }
}
