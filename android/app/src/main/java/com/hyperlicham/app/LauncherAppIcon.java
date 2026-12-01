package com.hyperlicham.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Changes the INSTALLED application's launcher entry (not a pinned shortcut).
 * Android's standard launcher only accepts icons shipped as drawable resources;
 * a freely generated daily lunar date bitmap CANNOT be assigned to the app icon.
 * We ship 2 x 12 real launcher icons and switch the visible activity-alias.
 * Launchers may remove/reorder a home-screen entry when its alias changes.
 */
public final class LauncherAppIcon {
    private static final String TAG="HyperLauncherIcon";
    private static final String[] ANIMALS={
        "ty","suu","dan","mao","thin","tysnake","ngo","mui","than","dau","tuat","hoi"
    };
    private static final TimeZone VN=TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
    private LauncherAppIcon() {}

    private static String yearAnimal(){
        Calendar date=Calendar.getInstance(VN,Locale.forLanguageTag("vi-VN"));
        try {
            JSONObject lunar=new JSONObject(NativeCalendar.dayJson(
                date.get(Calendar.YEAR),date.get(Calendar.MONTH)+1,date.get(Calendar.DAY_OF_MONTH)))
                .getJSONObject("lunar");
            String name=lunar.optString("yearName","").trim().toLowerCase(new Locale("vi","VN"));
            // Vietnamese Mão is cat. Tý (rat) and Tỵ (snake) have distinct keys.
            if(name.endsWith("tý")) return "ty";
            if(name.endsWith("sửu")) return "suu";
            if(name.endsWith("dần")) return "dan";
            if(name.endsWith("mão")) return "mao";
            if(name.endsWith("thìn")) return "thin";
            if(name.endsWith("tỵ")) return "tysnake";
            if(name.endsWith("ngọ")) return "ngo";
            if(name.endsWith("mùi")) return "mui";
            if(name.endsWith("thân")) return "than";
            if(name.endsWith("dậu")) return "dau";
            if(name.endsWith("tuất")) return "tuat";
            if(name.endsWith("hợi")) return "hoi";
            Log.w(TAG,"Unexpected lunar year name, using stable default: "+name);
        } catch(Exception | LinkageError error){
            Log.w(TAG,"Rust calendar is temporarily unavailable",error);
        }
        return null; // Keep existing icon rather than display the wrong zodiac.
    }

    private static String currentActive(Context ctx){
        PackageManager pm=ctx.getPackageManager();
        for(String theme:new String[]{"jade","ivory"})for(String name:ANIMALS){
            String value=theme+"_"+name;
            ComponentName component=new ComponentName(ctx,ctx.getPackageName()+".Launcher_"+value);
            int state=pm.getComponentEnabledSetting(component);
            if(state==PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (state==PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && "jade_ngo".equals(value)))return value;
        }
        return null;
    }

    private static void setAlias(Context ctx,String wanted){
        if(wanted.equals(currentActive(ctx)))return;
        PackageManager pm=ctx.getPackageManager();
        if(Build.VERSION.SDK_INT>=33){
            List<PackageManager.ComponentEnabledSetting> changes=new ArrayList<>();
            for(String theme:new String[]{"jade","ivory"})for(String name:ANIMALS){
                String key=theme+"_"+name;
                changes.add(new PackageManager.ComponentEnabledSetting(
                    new ComponentName(ctx,ctx.getPackageName()+".Launcher_"+key),
                    wanted.equals(key)?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP));
            }
            pm.setComponentEnabledSettings(changes); // Atomic on Android 13+
        }else{
            // Enable first; never leave the package with no launcher activity.
            ComponentName next=new ComponentName(ctx,ctx.getPackageName()+".Launcher_"+wanted);
            pm.setComponentEnabledSetting(next,PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
            for(String theme:new String[]{"jade","ivory"})for(String name:ANIMALS){
                String key=theme+"_"+name;
                if(key.equals(wanted))continue;
                ComponentName old=new ComponentName(ctx,ctx.getPackageName()+".Launcher_"+key);
                pm.setComponentEnabledSetting(old,PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
            }
        }
    }

    /** The user presses "Apply", not "Pin shortcut". A selected style is not auto-applied. */
    public static String apply(Context ctx,String selectedStyle){
        String style="ivory".equals(selectedStyle)?"ivory":"jade";
        String animal=yearAnimal();
        if(animal==null)return "Không đọc được năm âm lịch từ Rust; chưa đổi biểu tượng.";
        try {
            setAlias(ctx,style+"_"+animal);
            LunarDynamicIcon.setStyle(ctx,style); // Preserve preference and old pinned icon if any.
            return "Đã áp dụng icon ứng dụng. HyperOS có thể cần tải lại biểu tượng.";
        } catch(Exception | LinkageError error){
            Log.e(TAG,"Failed to change launcher activity alias",error);
            return "Không thể đổi icon trên launcher này; biểu tượng cũ được giữ lại.";
        }
    }

    /** Refresh the animal only when the Vietnamese LUNAR year changes. */
    public static void refreshIfNeeded(Context ctx){
        String animal=yearAnimal();
        if(animal==null)return;
        try {setAlias(ctx,LunarDynamicIcon.style(ctx)+"_"+animal);}
        catch(Exception | LinkageError error){Log.w(TAG,"Launcher may be caching icon",error);}
    }

    public static String status(Context ctx){
        String active=currentActive(ctx);
        try {
            JSONObject object=new JSONObject();
            object.put("applied",active!=null);
            object.put("launcherIcon",active==null?"":active);
            object.put("style",active!=null&&active.startsWith("ivory")?"ivory":"jade");
            object.put("animal",active==null?"":active.substring(active.indexOf('_')+1));
            return object.toString();
        }catch(Exception error){return "{\"applied\":false}";}
    }
}
