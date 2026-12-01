package com.hyperlicham.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import java.util.TreeSet;

/** Each launcher choice has its own manifest receiver and widget metadata. */
public final class WidgetCatalog {
    private WidgetCatalog() {}
    public static final String[] STYLES = {"hero","month","agenda","lunar","minimal","weather","classic","neon","week","month_pro","forecast"};
    @SuppressWarnings("unchecked")
    public static final Class<? extends TodayWidgetProvider>[] PROVIDERS = new Class[]{TodayWidgetProvider.class,MonthWidgetProvider.class,AgendaWidgetProvider.class,LunarWidgetProvider.class,MinimalWidgetProvider.class,WeatherWidgetProvider.class,ClassicWidgetProvider.class,NeonWidgetProvider.class,WeekWidgetProvider.class,MonthProWidgetProvider.class,ForecastWidgetProvider.class};

    public static int indexOfStyle(String style){
        for(int i=0;i<STYLES.length;i++)if(STYLES[i].equals(style))return i;
        return 0;
    }
    public static Class<? extends TodayWidgetProvider> classForStyle(String style){
        return PROVIDERS[indexOfStyle(style)];
    }
    public static Class<? extends TodayWidgetProvider> classForId(AppWidgetManager manager,int id){
        AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
        if(info!=null && info.provider!=null){
            String name=info.provider.getClassName();
            for(Class<? extends TodayWidgetProvider> provider:PROVIDERS){
                if(name.equals(provider.getName()))return provider;
            }
        }
        return null;
    }
    public static String styleForId(AppWidgetManager manager,int id){
        Class<? extends TodayWidgetProvider> provider=classForId(manager,id);
        if(provider==null)return null;
        for(int i=0;i<PROVIDERS.length;i++)if(PROVIDERS[i].equals(provider))return STYLES[i];
        return null;
    }
    public static int[] allWidgetIds(Context context,AppWidgetManager manager){
        TreeSet<Integer> ids=new TreeSet<>();
        for(Class<? extends TodayWidgetProvider> provider:PROVIDERS){
            int[] found=manager.getAppWidgetIds(new ComponentName(context,provider));
            if(found!=null)for(int id:found)ids.add(id);
        }
        int[] result=new int[ids.size()];int i=0;
        for(Integer id:ids)result[i++]=id;
        return result;
    }
}
