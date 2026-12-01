package com.hyperlicham.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.util.Log;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * User-pinned mutable launcher shortcut, NOT the immutable icon declared by the APK manifest.
 * Android exposes no API for assigning arbitrary per-day bitmaps to the installed app icon.
 * The shortcut icon uses Rust's lunar year, day, leap month and Can Chi.
 * OEM launchers may cache the old artwork: treat updates as best effort.
 */
public final class LunarDynamicIcon {
    private LunarDynamicIcon() {}
    static final String SHORTCUT_ID = "lunar_calendar_daily_v1";
    private static final String PREFS = "hyper-lunar-icon";
    private static final String LAST_SIGNATURE = "signature";
    private static final String TAG = "HyperLunarIcon";
    private static final String[] ANIMALS = {
        "ty","suu","dan","mao","thin","tysnake","ngo","mui","than","dau","tuat","hoi"
    };
    private static final String[] CHI = {
        "Tý","Sửu","Dần","Mão","Thìn","Tỵ","Ngọ","Mùi","Thân","Dậu","Tuất","Hợi"
    };
    private static final TimeZone VIETNAM = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    static String style(Context context){
        String current=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString("style","jade");
        return "ivory".equals(current)?"ivory":"jade";
    }

    static void setStyle(Context context, String requested){
        String next="ivory".equals(requested)?"ivory":"jade";
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString("style",next)
                .remove(LAST_SIGNATURE).apply();
        refreshIfNeeded(context);
    }

    static boolean supported(Context context){
        if(Build.VERSION.SDK_INT<26)return false;
        ShortcutManager manager=context.getSystemService(ShortcutManager.class);
        return manager!=null && manager.isRequestPinShortcutSupported();
    }

    static boolean pinned(Context context){
        if(Build.VERSION.SDK_INT<26)return false;
        ShortcutManager manager=context.getSystemService(ShortcutManager.class);
        return manager!=null && hasId(manager.getPinnedShortcuts());
    }

    private static boolean hasId(List<ShortcutInfo> items){
        for(ShortcutInfo info:items)if(SHORTCUT_ID.equals(info.getId()))return true;
        return false;
    }

    /** Pin request is initiated only by the user pressing a button inside the app. */
    static String requestPin(Context context){
        if(!supported(context))return "Launcher chưa hỗ trợ ghim biểu tượng động. Hãy dùng widget lịch âm.";
        try {
            ShortcutManager manager=context.getSystemService(ShortcutManager.class);
            if(manager==null)return "Không mở được quản lý lối tắt Android.";
            ShortcutInfo info=makeShortcut(context);
            if(hasId(manager.getPinnedShortcuts())){
                manager.updateShortcuts(Collections.singletonList(info));
                return "Biểu tượng lịch âm đã được ghim. Đã yêu cầu cập nhật hình.";
            }
            // Publish first: the same ID remains a mutable shortcut when pinned by launcher.
            if(!hasId(manager.getDynamicShortcuts())){
                if(!manager.addDynamicShortcuts(Collections.singletonList(info)))
                    return "Hệ thống đang giới hạn tạo lối tắt, hãy thử lại.";
            }else manager.updateShortcuts(Collections.singletonList(info));

            Intent callback=new Intent(context,LunarIconPinReceiver.class);
            callback.setAction("com.hyperlicham.app.LUNAR_ICON_PINNED");
            int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pending=PendingIntent.getBroadcast(context,73021,callback,flags);
            boolean requested=manager.requestPinShortcut(info,pending.getIntentSender());
            if(requested)scheduleNext(context);
            return requested?"Hãy xác nhận tạo biểu tượng lịch âm trên màn hình chính.":
                "Launcher từ chối thêm lối tắt. Có thể thử widget lịch âm.";
        }catch(Exception | LinkageError e){
            Log.w(TAG,"Cannot pin dynamic lunar icon",e);
            return "Chưa thể thêm biểu tượng động trên launcher này.";
        }
    }

    /** Refresh only when a pinned/dynamic shortcut exists, and only when lunar date changed. */
    static void refreshIfNeeded(Context context){
        if(Build.VERSION.SDK_INT<26)return;
        try {
            ShortcutManager manager=context.getSystemService(ShortcutManager.class);
            if(manager==null)return;
            if(!hasId(manager.getPinnedShortcuts())&&!hasId(manager.getDynamicShortcuts()))return;
            Calendar day=Calendar.getInstance(VIETNAM,new Locale("vi","VN"));
            String today=String.format(Locale.US,"%04d-%02d-%02d/%s",
                day.get(Calendar.YEAR),day.get(Calendar.MONTH)+1,day.get(Calendar.DAY_OF_MONTH),style(context));
            SharedPreferences prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
            if(today.equals(prefs.getString(LAST_SIGNATURE,"")))return;
            ShortcutInfo info=makeShortcut(context);
            boolean success=manager.updateShortcuts(Collections.singletonList(info));
            if(success)prefs.edit().putString(LAST_SIGNATURE,today).apply();
            else Log.w(TAG,"Shortcut update rate-limited or rejected");
        }catch(Exception | LinkageError e){
            Log.w(TAG,"Cannot refresh dynamic lunar icon",e);
        }
    }

    /** Explicit daily alarm survives Android 8+ manifest broadcast restrictions.
     * This is intentionally inexact: OEM battery savers may delay execution.
     * Opening the app immediately repairs any missed date update.
     */
    static void scheduleNext(Context context){
        if(Build.VERSION.SDK_INT<26)return;
        try{
            ShortcutManager sm=context.getSystemService(ShortcutManager.class);
            if(sm==null)return; // The inexact alarm also refreshes the real app icon at lunar New Year.
            AlarmManager alarms=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
            if(alarms==null)return;
            Calendar date=Calendar.getInstance(VIETNAM,new Locale("vi","VN"));
            date.add(Calendar.DAY_OF_MONTH,1);
            date.set(Calendar.HOUR_OF_DAY,0);date.set(Calendar.MINUTE,5);
            date.set(Calendar.SECOND,0);date.set(Calendar.MILLISECOND,0);
            Intent intent=new Intent(context,LunarIconRefreshReceiver.class);
            intent.setAction("com.hyperlicham.app.DAILY_LUNAR_ICON_REFRESH");
            PendingIntent pending=PendingIntent.getBroadcast(context,73022,intent,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            if(Build.VERSION.SDK_INT>=23)
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,date.getTimeInMillis(),pending);
            else alarms.set(AlarmManager.RTC_WAKEUP,date.getTimeInMillis(),pending);
        }catch(RuntimeException e){Log.w(TAG,"Could not schedule daily icon refresh",e);}
    }

    private static JSONObject todayLunar() throws Exception {
        Calendar calendar=Calendar.getInstance(VIETNAM,new Locale("vi","VN"));
        String json=NativeCalendar.dayJson(calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH)+1,calendar.get(Calendar.DAY_OF_MONTH));
        return new JSONObject(json).getJSONObject("lunar");
    }

    private static ShortcutInfo makeShortcut(Context context) throws Exception {
        JSONObject lunar=todayLunar();
        int year=lunar.getInt("year");
        String yearName=lunar.optString("yearName","");
        int lunarMonth=lunar.getInt("month");
        int lunarDay=lunar.getInt("day");
        ShortcutManager shortcutManager=context.getSystemService(ShortcutManager.class);
        int max=shortcutManager==null?512:Math.min(shortcutManager.getIconMaxWidth(),shortcutManager.getIconMaxHeight());
        int bitmapSize=max>0?Math.min(512,Math.max(128,max)):512;
        Bitmap bitmap=render(context,lunar,bitmapSize,style(context));
        Intent launch=new Intent(context,MainActivity.class);
        launch.setAction(Intent.ACTION_VIEW);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return new ShortcutInfo.Builder(context,SHORTCUT_ID)
            .setShortLabel("Lịch âm Việt")
            .setLongLabel("Ngày "+lunarDay+" tháng "+lunarMonth+" · "+yearName+" "+year)
            .setIcon(Icon.createWithBitmap(bitmap))
            .setIntent(launch)
            .build();
    }

    /** Get drawable bitmap, no calendar math is duplicated outside the Rust engine. */
    static Bitmap render(Context context,JSONObject lunar,int pixels,String style){
        final int side=Math.max(128,Math.min(768,pixels));
        Bitmap result=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(result);c.scale(side/512f,side/512f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        boolean ivory="ivory".equals(style);
        int ink=ivory?Color.rgb(204,44,41):Color.rgb(250,221,161);
        int digit=ivory?Color.rgb(182,118,18):Color.rgb(255,229,150);
        int monthInk=ivory?Color.rgb(198,41,41):Color.rgb(255,231,169);
        RectF tile=new RectF(26,26,486,486);
        p.setColor(0x55000000);p.setShadowLayer(16,0,10,0x47000000);
        c.drawRoundRect(tile,103,103,p);p.clearShadowLayer();
        p.setShader(new LinearGradient(35,25,465,490,
                ivory?new int[]{0xFFFFFFFF,0xFFFFF9E8,0xFFFFE6B8}:new int[]{0xFF178779,0xFF064E48,0xFF032E32},
                null,Shader.TileMode.CLAMP));
        c.drawRoundRect(tile,103,103,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7f);p.setColor(ivory?0xFF442B1E:0xFFE7C982);
        c.drawRoundRect(new RectF(32,32,480,480),99,99,p);
        p.setStrokeWidth(2f);p.setColor(ivory?0x77FFCC75:0x99FFFFFF);
        c.drawRoundRect(new RectF(44,44,468,468),92,92,p);
        p.setStyle(Paint.Style.FILL);
        if(!ivory){
            p.setShader(new LinearGradient(52,42,424,300,new int[]{0x55FFFFFF,0x00FFFFFF},null,Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(47,48,458,244),94,94,p);p.setShader(null);
        }
        String yearName=lunar.optString("yearName","ÂM LỊCH").toUpperCase(new Locale("vi","VN"));
        int lunarYear=lunar.optInt("year",2026);
        String yearDigits=String.valueOf(lunarYear);
        label(c,p,yearName,256,124,57,352,ink,true);
        label(c,p,yearDigits,256,155,27,210,ivory?0xFF7E5E4A:0xFFE8DFC4,false);
        String date=String.valueOf(Math.max(1,lunar.optInt("day",1)));
        // Reserve a clear zone to the right for the year mascot.
        label(c,p,date,208,351,237,246,digit,true);
        p.setColor(ivory?0x88CEAE64:0xB3F9DFA6);p.setStrokeWidth(2);
        c.drawLine(101,372,308,372,p);
        String month="THÁNG "+lunar.optInt("month",1)
                +(lunar.optBoolean("leap",false)?" NHUẬN":"");
        label(c,p,month,213,430,lunar.optBoolean("leap",false)?36:45,249,monthInk,true);
        String animal=animalAsset(yearName);
        if(animal!=null){
            try(InputStream stream=context.getAssets().open("zodiac/"+animal+".webp")){
                Bitmap bitmap=BitmapFactory.decodeStream(stream);
                if(bitmap!=null){
                    p.setAlpha(255);
                    c.drawBitmap(bitmap,new Rect(0,0,bitmap.getWidth(),bitmap.getHeight()),
                        new RectF(323,284,466,425),p);
                    bitmap.recycle();
                }
            }catch(Exception e){Log.w(TAG,"No mascot image for "+yearName,e);}
        }
        return result;
    }

    private static void label(Canvas c,Paint p,String text,float x,float baseline,float maxSize,
                              float maxWidth,int ink,boolean bold){
        p.reset();p.setAntiAlias(true);p.setFilterBitmap(true);
        p.setTypeface(bold?Typeface.create("sans-serif-black",Typeface.BOLD):
                Typeface.create("sans-serif",Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);p.setColor(ink);p.setTextSize(maxSize);
        if(p.measureText(text)>maxWidth)p.setTextSize(Math.max(18,maxSize*maxWidth/p.measureText(text)));
        if(bold){
            p.setShadowLayer(2f,0,2,0x39000000);
            c.drawText(text,x,baseline,p);p.clearShadowLayer();
        }else c.drawText(text,x,baseline,p);
    }

    /** Lunar year's Địa Chi from Rust; Mão is the Vietnamese cat, never a rabbit. */
    static String animalAsset(String yearName){
        String[] parts=yearName.trim().split("\\s+");
        if(parts.length<2)return null;
        String last=parts[parts.length-1];
        for(int i=0;i<CHI.length;i++)if(CHI[i].equals(last))return ANIMALS[i];
        return null;
    }
}
