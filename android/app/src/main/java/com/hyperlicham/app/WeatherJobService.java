package com.hyperlicham.app;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Open-Meteo current temperature for a user-selected city, no GPS permission. */
public class WeatherJobService extends JobService {
    static void fetch(Context ctx){
        SharedPreferences p=ctx.getSharedPreferences("hyper",Context.MODE_PRIVATE);
        try {
            JSONObject state=new JSONObject(p.getString("state","{}"));
            JSONObject cfg=state.optJSONObject("cfg");String city=cfg==null?"Hà Nội":cfg.optString("city","Hà Nội");
            String coords;
            switch(city){
                case "TP. Hồ Chí Minh":coords="10.8231,106.6297";break;
                case "Đà Nẵng":coords="16.0544,108.2022";break;
                case "Huế":coords="16.4637,107.5909";break;
                case "Cần Thơ":coords="10.0452,105.7469";break;
                case "Trà Vinh":coords="9.9347,106.3453";break;
                case "Nha Trang":coords="12.2388,109.1967";break;
                case "Hà Nội":default:city="Hà Nội";coords="21.0278,105.8342";
            }
            String[] points=coords.split(",");
            String endpoint="https://api.open-meteo.com/v1/forecast?latitude="+points[0]
               +"&longitude="+points[1]+"&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=Asia%2FHo_Chi_Minh";
            HttpURLConnection conn=(HttpURLConnection)new URL(endpoint).openConnection();
            try {
                conn.setConnectTimeout(8000);conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept","application/json");
                if(conn.getResponseCode()!=200)return;
                try(InputStream input=conn.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] bytes=new byte[2048];int read;while((read=input.read(bytes))!=-1){
                        if(out.size()+read>262144)return;
                        out.write(bytes,0,read);
                    }
                    JSONObject payload=new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
                    JSONObject current=payload.getJSONObject("current");
                    JSONObject daily=payload.optJSONObject("daily");
                    JSONObject w=new JSONObject();w.put("city",city);
                    w.put("temperature",current.getDouble("temperature_2m"));
                    w.put("code",current.optInt("weather_code",-1));
                    w.put("isDay",current.optInt("is_day",1));
                    w.put("humidity",current.optInt("relative_humidity_2m",-1));
                    w.put("wind",current.optDouble("wind_speed_10m",-1));
                    if(daily!=null){
                        if(daily.optJSONArray("time")!=null)
                            w.put("forecastDate",daily.optJSONArray("time").optString(0,""));
                        if(daily.optJSONArray("temperature_2m_max")!=null)
                            w.put("max",daily.optJSONArray("temperature_2m_max").optDouble(0));
                        if(daily.optJSONArray("temperature_2m_min")!=null)
                            w.put("min",daily.optJSONArray("temperature_2m_min").optDouble(0));
                    }
                    w.put("updated",System.currentTimeMillis());
                    p.edit().putString("weather",w.toString()).apply();
                    TodayWidgetProvider.updateAll(ctx);
                }
            }finally{conn.disconnect();}
        }catch(Exception ignored){/* Offline data stays cached; app is fully usable without network. */}
    }
    static void fetchAsync(Context ctx){
        Context app=ctx.getApplicationContext();new Thread(()->fetch(app),"hyper-weather").start();
    }
    @Override public boolean onStartJob(JobParameters p){
        new Thread(()->{try{fetch(getApplicationContext());}finally{jobFinished(p,false);}},"hyper-weather-job").start();return true;
    }
    @Override public boolean onStopJob(JobParameters p){return true;}
}
