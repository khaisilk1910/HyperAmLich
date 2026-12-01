package com.hyperlicham.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.SizeF;
import android.content.res.Configuration;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.TimeZone;

/** Android RemoteViews host. All lunar/solar data and recurrence originate in Rust. */
public class TodayWidgetProvider extends AppWidgetProvider {
    private static final String TAG="HyperWidget";
    private static final String ACTION_NAV="com.hyperlicham.app.WIDGET_NAV";
    private static final String EXTRA_ID="widget_id", EXTRA_STEP="step";
    private static final String PREFS="hyper-widget-months";
    private static final String[] NAV_KEYS={"prev_year","prev_month","today","next_month","next_year"};
    private static final int[] NAV_VIEWS={R.id.widget_prev_year,R.id.widget_prev_month,
        R.id.widget_today_btn,R.id.widget_next_month,R.id.widget_next_year};
    private static final int[] NAV_STEPS={-12,-1,0,1,12};

    static void updateAll(Context ctx){
        AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
        int[] ids=WidgetCatalog.allWidgetIds(ctx,manager);
        if(ids!=null&&ids.length>0)updateWidgets(ctx,manager,ids);
    }
    private static Calendar now(){return Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"),new Locale("vi","VN"));}
    private static void updateWidgets(Context ctx, AppWidgetManager manager, int[] ids){
        SharedPreferences p=ctx.getSharedPreferences("hyper",Context.MODE_PRIVATE);
        JSONObject state,cfg,weather,today;
        try{
            state=new JSONObject(p.getString("state","{}"));
            cfg=state.optJSONObject("cfg");if(cfg==null)cfg=new JSONObject();
            weather=new JSONObject(p.getString("weather","{}"));
            Calendar now=now();
            today=new JSONObject(NativeCalendar.dayJson(now.get(Calendar.YEAR),now.get(Calendar.MONTH)+1,
                    now.get(Calendar.DAY_OF_MONTH)));
        }catch(Exception | LinkageError ex){Log.e(TAG,"Widget initialization failed",ex);return;}
        Calendar now=now();
        SharedPreferences dates=ctx.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        for(int id:ids){
            String fixedStyle=WidgetCatalog.styleForId(manager,id);
            if(fixedStyle==null)continue; // Do not handle foreign widget IDs.
            int year=dates.getInt("year-"+id,now.get(Calendar.YEAR));
            int month=dates.getInt("month-"+id,now.get(Calendar.MONTH)+1);
            if(year<1900||year>2100||month<1||month>12){year=now.get(Calendar.YEAR);month=now.get(Calendar.MONTH)+1;}
            try{
                JSONObject widgetCfg=individualConfig(cfg,dates,id,fixedStyle);
                WidgetArtwork art=new WidgetArtwork(ctx,widgetCfg,today,weather,state,id,year,month);
                RemoteViews views=responsiveViews(ctx,manager,id,art);
                try{manager.updateAppWidget(id,views);}
                catch(IllegalArgumentException tooLarge){
                    // Some OEM launchers apply a stricter RemoteViews bitmap budget.
                    // Deliver a single, lower-memory version rather than a blank widget.
                    Log.e(TAG,"Widget size variants rejected; using safe fallback",tooLarge);
                    int[] dimensions=widgetBitmapDimensions(ctx,manager,id);
                    float shrink=Math.min(1f,(float)Math.sqrt(90_000d/((long)dimensions[0]*dimensions[1])));
                    float[] fallbackDp=fallbackDpDimensions(ctx,manager,id);
                    Bitmap small=art.draw(Math.max(160,Math.round(dimensions[0]*shrink)),
                            Math.max(80,Math.round(dimensions[1]*shrink)),fallbackDp[0],fallbackDp[1]);
                    RemoteViews fallback=buildViews(ctx,id,art,small,false);
                    try{manager.updateAppWidget(id,fallback);}
                    catch(IllegalArgumentException stillTooLarge){
                        Log.e(TAG,"Widget bitmap rejected; using text fallback",stillTooLarge);
                        RemoteViews minimal=new RemoteViews(ctx.getPackageName(),R.layout.widget_canvas);
                        minimal.setImageViewBitmap(R.id.widget_art,WidgetArtwork.drawFallback());
                        minimal.setOnClickPendingIntent(R.id.widget_art,openApp(ctx,id));
                        minimal.setViewVisibility(R.id.widget_clock,View.GONE);
                        minimal.setViewVisibility(R.id.widget_nav,View.GONE);
                        manager.updateAppWidget(id,minimal);
                    }
                }
            }catch(Exception | LinkageError ex){Log.e(TAG,"Widget update failed for "+id,ex);}
        }
    }
    /** Android 12+ can tell us each exact size supported by the launcher. */
    @SuppressWarnings("deprecation")
    private static RemoteViews responsiveViews(Context ctx,AppWidgetManager manager,int id,WidgetArtwork art){
        Bundle options=manager.getAppWidgetOptions(id);
        ArrayList<SizeF> sizes=null;
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.S && options!=null){
            try{sizes=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);}
            catch(RuntimeException ex){Log.w(TAG,"Launcher has no valid widget size list",ex);}
        }
        if(sizes!=null&&!sizes.isEmpty()){
            // Different designs for portrait/landscape/resize sizes. Limit entries
            // and total bitmap pixels so Android's RemoteViews parcel stays small.
            ArrayList<SizeF> valid=new ArrayList<>();
            for(SizeF size:sizes){
                if(size!=null&&size.getWidth()>=60&&size.getHeight()>=60&&
                    size.getWidth()<=1400&&size.getHeight()<=1400&&!valid.contains(size))valid.add(size);
            }
            if(!valid.isEmpty()){
                Collections.sort(valid,Comparator.comparingDouble(a->a.getWidth()*a.getHeight()));
                if(valid.size()>4){
                    ArrayList<SizeF> sampled=new ArrayList<>();
                    for(int i=0;i<4;i++){
                        SizeF item=valid.get(Math.round(i*(valid.size()-1)/3f));
                        if(!sampled.contains(item))sampled.add(item);
                    }
                    valid=sampled;
                }
                int eachPixelBudget=Math.max(90_000,Math.min(210_000,
                        WidgetArtwork.MAX_PIXELS/valid.size()));
                Map<SizeF,RemoteViews> variants=new LinkedHashMap<>();
                for(SizeF size:valid){
                    int[] px=bitmapPixels(ctx,size.getWidth(),size.getHeight(),eachPixelBudget);
                    Bitmap image=art.draw(px[0],px[1],size.getWidth(),size.getHeight());
                    boolean nav=art.isMonth()&&size.getWidth()>=285f&&size.getHeight()>=190f;
                    variants.put(size,buildViews(ctx,id,art,image,nav));
                }
                return new RemoteViews(variants);
            }
        }
        // HyperOS and older launchers sometimes omit OPTION_APPWIDGET_SIZES.
        // MIN/MAX dimensions still change on resize via onAppWidgetOptionsChanged.
        float[] dp=fallbackDpDimensions(ctx,manager,id);
        int[] px=bitmapPixels(ctx,dp[0],dp[1],WidgetArtwork.MAX_PIXELS);
        boolean nav=art.isMonth()&&dp[0]>=285f&&dp[1]>=190f;
        return buildViews(ctx,id,art,art.draw(px[0],px[1],dp[0],dp[1]),nav);
    }
    private static RemoteViews buildViews(Context ctx,int id,WidgetArtwork art,Bitmap bitmap,boolean navigationVisible){
        RemoteViews views=new RemoteViews(ctx.getPackageName(),R.layout.widget_canvas);
        views.setImageViewBitmap(R.id.widget_art,bitmap);
        views.setOnClickPendingIntent(R.id.widget_art,openApp(ctx,id));
        views.setOnClickPendingIntent(R.id.widget_clock,openApp(ctx,id));
        views.setViewVisibility(R.id.widget_clock,View.GONE);
        views.setViewVisibility(R.id.widget_nav,navigationVisible?View.VISIBLE:View.GONE);
        for(int i=0;i<NAV_KEYS.length;i++){
            views.setOnClickPendingIntent(NAV_VIEWS[i],navigation(ctx,id,NAV_KEYS[i],NAV_STEPS[i]));
            views.setInt(NAV_VIEWS[i],"setTextColor",art.textColor());
        }
        return views;
    }
    /** Preserve aspect ratio after raster downsampling to avoid date distortion. */
    private static int[] bitmapPixels(Context context,float widthDp,float heightDp,int pixelsBudget){
        DisplayMetrics dm=context.getResources().getDisplayMetrics();
        int w=Math.max(160,Math.round(widthDp*dm.density));
        int h=Math.max(80,Math.round(heightDp*dm.density));
        float s=Math.min(1f,(float)Math.sqrt(pixelsBudget/(double)((long)w*h)));
        return new int[]{Math.max(160,Math.round(w*s)),Math.max(80,Math.round(h*s))};
    }
    private static int[] widgetBitmapDimensions(Context ctx,AppWidgetManager manager,int id){
        float[] dp=fallbackDpDimensions(ctx,manager,id);
        return bitmapPixels(ctx,dp[0],dp[1],WidgetArtwork.MAX_PIXELS);
    }
    private static float[] fallbackDpDimensions(Context ctx,AppWidgetManager manager,int id){
        Bundle options=manager.getAppWidgetOptions(id);
        int minW=options==null?330:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,330);
        int minH=options==null?170:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,170);
        int maxW=options==null?minW:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,minW);
        int maxH=options==null?minH:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,minH);
        boolean landscape=ctx.getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        int widthDp=landscape?Math.max(minW,maxW):minW;
        int heightDp=landscape?minH:Math.max(minH,maxH);
        if(widthDp<=0)widthDp=330;if(heightDp<=0)heightDp=170;
        return new float[]{widthDp,heightDp};
    }
    private static PendingIntent openApp(Context context,int id){
        Intent intent=new Intent(context,MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.setData(Uri.parse("hyperlicham://widget/open/"+id));
        return PendingIntent.getActivity(context,id,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent navigation(Context context,int id,String key,int step){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        Class<? extends TodayWidgetProvider> cls=WidgetCatalog.classForId(manager,id);
        Intent intent=new Intent(context,cls==null?TodayWidgetProvider.class:cls);
        intent.setAction(ACTION_NAV);
        intent.setData(Uri.parse("hyperlicham://widget/"+id+"/"+key));
        intent.putExtra(EXTRA_ID,id);intent.putExtra(EXTRA_STEP,step);
        return PendingIntent.getBroadcast(context,id*31+step,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static void navigate(Context context,Intent intent){
        int id=intent.getIntExtra(EXTRA_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID)return;
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        if(WidgetCatalog.classForId(manager,id)==null)return;
        int step=intent.getIntExtra(EXTRA_STEP,0);
        if(step!=0&&step!=-12&&step!=-1&&step!=1&&step!=12)return;
        SharedPreferences p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        Calendar c=now();
        if(step!=0){
            int y=p.getInt("year-"+id,c.get(Calendar.YEAR));
            int m=p.getInt("month-"+id,c.get(Calendar.MONTH)+1);
            if(y<1900||y>2100||m<1||m>12){y=c.get(Calendar.YEAR);m=c.get(Calendar.MONTH)+1;}
            c.clear();c.set(y,m-1,1,12,0,0);c.add(Calendar.MONTH,step);
        }
        int year=c.get(Calendar.YEAR);
        if(year<1900||year>2100)return;
        p.edit().putInt("year-"+id,year).putInt("month-"+id,c.get(Calendar.MONTH)+1).apply();
        updateWidgets(context,manager,new int[]{id});
    }
    /** Snapshot style per widget so ten different designs may coexist on the same home screen. */
    private static JSONObject individualConfig(JSONObject cfg,SharedPreferences p,int id,String providerStyle){
        JSONObject copy;
        try{copy=new JSONObject(cfg.toString());}catch(Exception ex){copy=new JSONObject();}
        if(!p.contains("style-"+id)){
            p.edit().putString("style-"+id,providerStyle)
                .putString("material-"+id,cfg.optString("widgetTheme","jade"))
                .putString("color-"+id,cfg.optString("widgetColor","#126F60"))
                .putInt("opacity-"+id,cfg.optInt("widgetOpacity",94))
                .putBoolean("transparent-"+id,cfg.optBoolean("widgetTransparent",false))
                .putString("text-"+id,cfg.optString("widgetText","auto")).apply();
        }
        try{
            // Preserve previously installed legacy widgets, but new launcher entries
            // always render the design that the user selected in Xiaomi's picker.
            String saved=p.getString("style-"+id,providerStyle);
            copy.put("widgetStyle","hero".equals(providerStyle)?saved:providerStyle);
            copy.put("widgetTheme",p.getString("material-"+id,cfg.optString("widgetTheme","jade")));
            copy.put("widgetColor",p.getString("color-"+id,"#126F60"));
            copy.put("widgetOpacity",p.getInt("opacity-"+id,94));
            copy.put("widgetTransparent",p.getBoolean("transparent-"+id,false));
            copy.put("widgetText",p.getString("text-"+id,"auto"));
        }catch(Exception ex){Log.w(TAG,"Widget preference fallback",ex);}
        return copy;
    }
    /** The selected design is captured for the new widget after pin approval. */
    static void applyCurrentStyle(Context ctx,int id){
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID)return;
        try{
            JSONObject state=new JSONObject(ctx.getSharedPreferences("hyper",Context.MODE_PRIVATE).getString("state","{}"));
            JSONObject cfg=state.optJSONObject("cfg");if(cfg==null)return;
            String providerStyle=WidgetCatalog.styleForId(AppWidgetManager.getInstance(ctx),id);
            if(providerStyle==null)return;
            SharedPreferences.Editor e=ctx.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit();
            e.putString("style-"+id,providerStyle)
             .putString("material-"+id,cfg.optString("widgetTheme","jade"))
             .putString("color-"+id,cfg.optString("widgetColor","#126F60"))
             .putInt("opacity-"+id,cfg.optInt("widgetOpacity",94))
             .putBoolean("transparent-"+id,cfg.optBoolean("widgetTransparent",false))
             .putString("text-"+id,cfg.optString("widgetText","auto")).apply();
            updateWidgets(ctx,AppWidgetManager.getInstance(ctx),new int[]{id});
        }catch(Exception | LinkageError ex){Log.e(TAG,"Pinned widget setup failed",ex);}
    }
    /** Explicit edit button: refresh existing widget designs without affecting dates or events. */
    static void applySettingsToAll(Context ctx){
        AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
        int[] ids=WidgetCatalog.allWidgetIds(ctx,manager);
        if(ids==null||ids.length==0)return;
        JSONObject cfg;
        try{JSONObject state=new JSONObject(ctx.getSharedPreferences("hyper",Context.MODE_PRIVATE).getString("state","{}"));
            cfg=state.optJSONObject("cfg");if(cfg==null)return;
        }catch(Exception ex){return;}
        SharedPreferences.Editor e=ctx.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit();
        for(int id:ids){
            // "Apply" updates color/opacity without silently changing a widget
            // chosen from Xiaomi's picker into a different design.
            e.putString("color-"+id,cfg.optString("widgetColor","#126F60"));
            e.putInt("opacity-"+id,cfg.optInt("widgetOpacity",94));
            e.putString("material-"+id,cfg.optString("widgetTheme","jade"));
            e.putBoolean("transparent-"+id,cfg.optBoolean("widgetTransparent",false));
            e.putString("text-"+id,cfg.optString("widgetText","auto"));
        }
        e.apply();updateWidgets(ctx,manager,ids);
    }
    @Override public void onReceive(Context c,Intent i){
        if(ACTION_NAV.equals(i.getAction())){navigate(c,i);return;}
        super.onReceive(c,i);
        if(Intent.ACTION_DATE_CHANGED.equals(i.getAction())||Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction())
            ||Intent.ACTION_TIME_CHANGED.equals(i.getAction()))updateAll(c);
    }
    @Override public void onUpdate(Context ctx,AppWidgetManager manager,int[] ids){
        updateWidgets(ctx,manager,ids);BackgroundJobs.schedule(ctx);
    }
    @Override public void onAppWidgetOptionsChanged(Context ctx,AppWidgetManager manager,int id,Bundle options){
        updateWidgets(ctx,manager,new int[]{id});
    }
    @Override public void onDeleted(Context ctx,int[] ids){
        SharedPreferences.Editor edit=ctx.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit();
        for(int id:ids){
            edit.remove("year-"+id).remove("month-"+id).remove("style-"+id)
              .remove("color-"+id).remove("opacity-"+id)
              .remove("transparent-"+id).remove("text-"+id).remove("material-"+id);
        }edit.apply();
    }
    @Override public void onEnabled(Context ctx){BackgroundJobs.schedule(ctx);updateAll(ctx);}
}
