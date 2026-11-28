package com.hyperlicham.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.HashMap;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 * Ten actually different native widget compositions.
 * A single bounded bitmap (no huge photo backgrounds) keeps Android 17 RemoteViews
 * below the enforced bitmap memory limit. Calendar facts come from Rust via JNI.
 */
final class WidgetArtwork {
    private static final Map<String,Bitmap> LUXE_ICON_CACHE = new HashMap<>();
    static final String[] STYLES = {"hero","month","agenda","lunar","minimal",
            "weather","classic","neon","week","month_pro"};
    static final int MAX_PIXELS = 520_000; // 2.08 MB ARGB_8888 per update, well below a phone screen budget.
    static final String[] WEEK = {"T2","T3","T4","T5","T6","T7","CN"};
    final Context context;
    final JSONObject cfg, today, weather;
    final int solarY, solarM, solarD, year, month, widgetId;
    final String style;
    final boolean isMonth;
    final Map<Integer,Integer> eventCounts = new HashMap<>();
    final Map<Integer,String> eventTitles = new HashMap<>();
    int accent, foreground, secondary, muted, gold, red, blue;
    int backgroundOpacity;
    Canvas canvas;
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    float W=400f,H=245f;
    final Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"),new Locale("vi","VN"));

    WidgetArtwork(Context context, JSONObject cfg, JSONObject today, JSONObject weather,
                  JSONObject state, int widgetId, int year, int month){
        this.context=context;
        this.cfg=cfg==null?new JSONObject():cfg;
        this.today=today==null?new JSONObject():today;
        this.weather=weather==null?new JSONObject():weather;
        this.widgetId=widgetId;
        this.solarY=now.get(Calendar.YEAR);this.solarM=now.get(Calendar.MONTH)+1;this.solarD=now.get(Calendar.DAY_OF_MONTH);
        this.year=year;this.month=month;
        String s=this.cfg.optString("widgetStyle","hero");
        boolean valid=false;for(String x:STYLES){if(x.equals(s))valid=true;}
        style=valid?s:"hero";
        isMonth=style.equals("month");
        int col;try{col=Color.parseColor(this.cfg.optString("widgetColor","#126F60"));}
        catch(Exception ex){col=Color.rgb(18,111,96);}
        accent=Color.rgb(Color.red(col),Color.green(col),Color.blue(col));
        backgroundOpacity=Math.max(0,Math.min(100,this.cfg.optInt("widgetOpacity",94)));
        if(this.cfg.optBoolean("widgetTransparent",false))backgroundOpacity=0;
        // The launcher wallpaper is unknown when alpha < 100. Choose foreground
        // using WCAG contrast on both light and dark wallpaper composites,
        // and add an outline for all translucent variants.
        int lightInk=Color.WHITE,darkInk=Color.rgb(11,35,32);
        int top=accent,bottom=blend(accent,Color.BLACK,style.equals("classic")?.24f:.34f);
        if(style.equals("classic")){top=blend(accent,Color.rgb(244,204,144),.34f);bottom=blend(accent,Color.rgb(89,49,24),.55f);}
        if(style.equals("neon")){top=blend(accent,Color.rgb(12,15,40),.67f);bottom=blend(accent,Color.rgb(3,12,26),.75f);}
        int[] candidates={top,bottom};
        double worstWhite=Double.POSITIVE_INFINITY,worstDark=Double.POSITIVE_INFINITY;
        for(int bg:candidates){
            int[] backdrops=backgroundOpacity>=100?new int[]{bg}:
                new int[]{composite(bg,Color.WHITE,backgroundOpacity),composite(bg,Color.BLACK,backgroundOpacity)};
            for(int sample:backdrops){
                worstWhite=Math.min(worstWhite,contrastRatio(sample,lightInk));
                worstDark=Math.min(worstDark,contrastRatio(sample,darkInk));
            }
        }
        boolean dark=backgroundOpacity==0 || worstWhite>=worstDark;
        String textMode=this.cfg.optString("widgetText","auto");
        if("light".equals(textMode))dark=true;
        if("dark".equals(textMode))dark=false;
        foreground=dark?lightInk:darkInk;
        secondary=dark?Color.rgb(244,255,251):Color.rgb(21,53,48);
        muted=dark?Color.rgb(225,241,235):Color.rgb(39,76,69);
        gold=dark?Color.rgb(255,215,128):Color.rgb(164,107,20);
        red=dark?Color.rgb(255,164,154):Color.rgb(173,50,62);
        blue=dark?Color.rgb(137,220,255):Color.rgb(31,110,161);
        loadEvents(state);
    }
    static double linear(int value){double x=value/255d;return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4);}
    static double luminance(int color){return .2126*linear(Color.red(color))+.7152*linear(Color.green(color))+.0722*linear(Color.blue(color));}
    static double contrastRatio(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    static int composite(int fg,int bg,int opacity){double a=Math.max(0,Math.min(100,opacity))/100d;
        return Color.rgb((int)Math.round(Color.red(fg)*a+Color.red(bg)*(1-a)),
          (int)Math.round(Color.green(fg)*a+Color.green(bg)*(1-a)),
          (int)Math.round(Color.blue(fg)*a+Color.blue(bg)*(1-a)));}
    boolean isMonth(){return isMonth;}
    int textColor(){return foreground;}
    // Prefer Rust's own recurrence logic to a duplicate Java calendar implementation.
    private void loadEvents(JSONObject state){
        if(state==null)return;
        try{
            Calendar begin=(Calendar)now.clone();begin.clear();begin.set(year,month-1,1,12,0,0);
            begin.add(Calendar.DAY_OF_YEAR,-30);
            JSONObject plan=new JSONObject(NativeCalendar.scheduleJson(state.toString(),
                    begin.get(Calendar.YEAR),begin.get(Calendar.MONTH)+1,begin.get(Calendar.DAY_OF_MONTH),95));
            JSONArray items=plan.optJSONArray("items");if(items==null)return;
            for(int i=0;i<items.length();i++){
                JSONObject item=items.optJSONObject(i);if(item==null)continue;
                JSONObject d=item.optJSONObject("actual");if(d==null)continue;
                if(d.optInt("year")!=year||d.optInt("month")!=month)continue;
                String title=item.optString("title","");
                if(title.equals("Mùng 1 âm lịch")||title.equals("Ngày rằm (15 âm lịch)"))continue;
                int day=d.optInt("day");if(day<1||day>31)continue;
                eventCounts.put(day,eventCounts.containsKey(day)?eventCounts.get(day)+1:1);
                if(!eventTitles.containsKey(day)) eventTitles.put(day,title);
            }
        } catch (Exception | LinkageError ex) {
            // org.json.JSONException is a CHECKED exception on Android.
            // Do not let malformed event JSON or a native bridge error hide the widget.
            android.util.Log.w("HyperLichAmWidget", "Could not load widget event markers", ex);
        }
    }
    private int withAlpha(int color,int opacity){return Color.argb(Math.max(0,Math.min(255,opacity)),Color.red(color),Color.green(color),Color.blue(color));}
    static int blend(int c1,int c2,float t){t=Math.max(0,Math.min(1,t));
        return Color.rgb((int)(Color.red(c1)*(1-t)+Color.red(c2)*t),
                (int)(Color.green(c1)*(1-t)+Color.green(c2)*t),(int)(Color.blue(c1)*(1-t)+Color.blue(c2)*t));}
    static Bitmap drawFallback(){Bitmap b=Bitmap.createBitmap(280,110,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);Paint p=new Paint(3);p.setColor(Color.rgb(23,94,77));c.drawRoundRect(new RectF(0,0,280,110),20,20,p);
        p.setColor(Color.WHITE);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(20);
        c.drawText("Hyper Lịch Âm",18,48,p);p.setTextSize(13);c.drawText("Chạm để mở ứng dụng",18,76,p);return b;
    }
    Bitmap draw(int requestedW,int requestedH){
        int w=Math.max(260,Math.min(980,requestedW));int h=Math.max(130,Math.min(920,requestedH));
        if((long)w*h>MAX_PIXELS){double s=Math.sqrt(MAX_PIXELS/((double)w*h));w=Math.max(260,(int)(w*s));h=Math.max(130,(int)(h*s));}
        Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);canvas=new Canvas(bitmap);
        H=isMonth?390:(style.equals("agenda")||style.equals("month_pro")?390:245);
        canvas.scale(w/W,h/H);
        paintBase();
        switch(style){
            case "month":monthGrid(false,false);break;
            case "agenda":agendaCard();break;
            case "month_pro":proCard();break;
            case "lunar":lunarCard();break;
            case "minimal":minimalCard();break;
            case "weather":weatherCard();break;
            case "classic":classicCard();break;
            case "neon":neonCard();break;
            case "week":weekCard();break;
            default:heroCard();
        }
        return bitmap;
    }
    private void paintBase(){
        if(backgroundOpacity<=0)return;
        int alpha=(int)(backgroundOpacity*2.55);
        int top=accent,bottom=blend(accent,Color.BLACK,style.equals("classic")?.24f:.34f);
        if(style.equals("classic")){top=blend(accent,Color.rgb(244,204,144),.34f);bottom=blend(accent,Color.rgb(89,49,24),.55f);}
        if(style.equals("neon")){top=blend(accent,Color.rgb(12,15,40),.67f);bottom=blend(accent,Color.rgb(3,12,26),.75f);}
        if(style.equals("minimal")){top=accent;bottom=blend(accent,Color.BLACK,.08f);}
        p.reset();p.setAntiAlias(true);p.setShader(new LinearGradient(0,0,W,H,withAlpha(top,alpha),withAlpha(bottom,alpha),Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0,0,W,H),29,29,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);p.setColor(withAlpha(foreground,Math.min(140,alpha)));
        canvas.drawRoundRect(new RectF(1.5f,1.5f,W-1.5f,H-1.5f),28,28,p);p.setStyle(Paint.Style.FILL);
        p.setColor(withAlpha(foreground,Math.min(16,alpha/6)));
        canvas.drawCircle(W-15,12,115,p);
        canvas.drawCircle(W-15,12,72,p);
    }
    /** All date cells use the same column centre as the weekday heading. */
    private void txt(String value,float x,float y,float size,int color,boolean bold){
        textAt(value,x,y,size,color,bold,Paint.Align.LEFT);
    }
    private void txtCenter(String value,float centerX,float y,float size,int color,boolean bold){
        textAt(value,centerX,y,size,color,bold,Paint.Align.CENTER);
    }
    private void textAt(String value,float x,float y,float size,int color,boolean bold,Paint.Align align){
        p.reset();p.setAntiAlias(true);p.setSubpixelText(true);p.setColor(color);p.setTextSize(size);
        p.setTextAlign(align);
        p.setTypeface(bold?Typeface.create("sans-serif",Typeface.BOLD):Typeface.create("sans-serif",Typeface.NORMAL));
        final String content=value==null?"":value;
        if(backgroundOpacity<83){
            // Legibility on an arbitrary light/dark wallpaper is not guaranteed
            // by text colour alone; outline both centred and left-aligned text.
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(backgroundOpacity<35?3.3f:2.5f);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(foreground==Color.WHITE?Color.argb(240,2,15,19):Color.argb(235,255,255,255));
            canvas.drawText(content,x,y,p);
            p.setStyle(Paint.Style.FILL);p.setColor(color);
        }
        canvas.drawText(content,x,y,p);
    }
    private void truncate(String value,float x,float y,float maxWidth,float size,int color,boolean bold){
        if(value==null)value="";
        p.reset();p.setAntiAlias(true);p.setTextSize(size);
        p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        String v=value;
        while(v.length()>1&&p.measureText(v)>maxWidth) v=v.substring(0,v.length()-2)+"…";
        txt(v,x,y,size,color,bold);
    }
    /** Native vector decorations: no emoji fonts or large bitmap assets required. */
    private void panel(float left,float top,float right,float bottom,float radius,int color){
        p.reset();p.setAntiAlias(true);p.setColor(color);
        canvas.drawRoundRect(new RectF(left,top,right,bottom),radius,radius,p);
    }
    private void ring(float x,float y,float radius,int color,float stroke){
        p.reset();p.setAntiAlias(true);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);
        canvas.drawCircle(x,y,radius,p);p.setStyle(Paint.Style.FILL);
    }
    private void pill(String text,float x,float y,int bg,int color,float size){
        p.reset();p.setAntiAlias(true);p.setColor(bg);
        p.setTextSize(size);p.setTypeface(Typeface.DEFAULT_BOLD);
        float width=p.measureText(text)+18;
        canvas.drawRoundRect(new RectF(x,y-17,x+width,y+5),11,11,p);
        txt(text,x+9,y-1,size,color,true);
    }
    private void line(float x,float y,float xx,float yy,int color,float weight){
        p.setColor(color);p.setStrokeWidth(weight);p.setStyle(Paint.Style.STROKE);
        canvas.drawLine(x,y,xx,yy,p);p.setStyle(Paint.Style.FILL);
    }
    private void dot(float x,float y,float radius,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);canvas.drawCircle(x,y,radius,p);}
    private JSONObject lunar(){return today.optJSONObject("lunar")==null?new JSONObject():today.optJSONObject("lunar");}
    private String lunarLine(){JSONObject l=lunar();return "Âm lịch "+l.optInt("day")+"/"+l.optInt("month")+
            (l.optBoolean("leap")?" nhuận":"")+"  ·  "+l.optString("yearName","");}
    private String solarLine(){JSONObject s=today.optJSONObject("solar");return (s==null?"Hôm nay":s.optString("weekday","Hôm nay"))+
            ", "+String.format(Locale.ROOT,"%02d/%02d/%04d",solarD,solarM,solarY);}
    private String city(){return cfg.optString("city","Hà Nội");}
    private boolean hasWeather(){return weather.optString("city").equals(city()) && weather.has("temperature") &&
        System.currentTimeMillis()-weather.optLong("updated",0)<6L*3600_000;}
    private String temp(){return hasWeather()?Math.round(weather.optDouble("temperature"))+"°":"—°";}
    private String weatherLabel(){if(!hasWeather())return "Chưa cập nhật";
        int code=weather.optInt("code",-1);
        if(code==0)return "Trời quang";if(code<=2)return "Ít mây";if(code==3)return "Nhiều mây";
        if(code==45||code==48)return "Sương mù";if(code>=51&&code<=57)return "Mưa phùn";
        if(code>=61&&code<=67||code>=80&&code<=82)return "Có mưa";
        if(code>=71&&code<=77||code>=85&&code<=86)return "Có tuyết";
        if(code>=95&&code<=99)return "Mưa dông";return "Thời tiết";
    }
    private void weatherIcon(float x,float y,float scale){
        canvas.save();canvas.translate(x,y);canvas.scale(scale,scale);
        int code=hasWeather()?weather.optInt("code",-1):-1;
        // Draw using vector shapes, avoiding unbounded icon bitmaps in RemoteViews.
        boolean sun=code<=2 && code>=0;
        if(sun && weather.optInt("isDay",1)==0){
            Path crescent=new Path();crescent.addCircle(0,0,12,Path.Direction.CW);
            Path cutout=new Path();cutout.addCircle(6,-6,12,Path.Direction.CW);
            crescent.op(cutout,Path.Op.DIFFERENCE);
            p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(255,229,159));
            canvas.drawPath(crescent,p);
        }else if(sun){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.8f);p.setColor(Color.rgb(255,211,110));
            for(int i=0;i<8;i++){double a=i*Math.PI/4;canvas.drawLine((float)(Math.cos(a)*15),(float)(Math.sin(a)*15),(float)(Math.cos(a)*19),(float)(Math.sin(a)*19),p);}
            p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(255,207,96));canvas.drawCircle(0,0,10,p);
        }
        if(code==0){canvas.restore();return;}
        if(code==3||code==45||code==48||code<0||code>=51||code>=1){
            if(code==1||code==2){canvas.translate(8,4);}
            p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(236,247,249));
            canvas.drawCircle(-9,6,8,p);canvas.drawCircle(0,0,11,p);canvas.drawCircle(11,6,9,p);
            canvas.drawRoundRect(new RectF(-16,5,19,15),6,6,p);
            if(code==45||code==48){p.setColor(Color.rgb(175,214,229));canvas.drawRoundRect(new RectF(-15,21,14,23),2,2,p);}
            if(code>=51&&code<=82){p.setColor(Color.rgb(101,202,255));p.setStrokeWidth(2.8f);
                canvas.drawLine(-8,19,-11,26,p);canvas.drawLine(2,19,-1,26,p);canvas.drawLine(12,19,9,26,p);}
            if(code>=71&&code<=77||code>=85&&code<=86){p.setColor(Color.rgb(223,252,255));canvas.drawCircle(0,23,3,p);canvas.drawCircle(12,23,3,p);}
            if(code>=95&&code<=99){p.setColor(Color.rgb(255,203,86));Path path=new Path();
                path.moveTo(0,17);path.lineTo(-5,27);path.lineTo(2,26);path.lineTo(-1,35);path.lineTo(11,21);path.lineTo(3,21);path.close();canvas.drawPath(path,p);}
        }
        canvas.restore();
    }
    private void weatherRow(float x,float y,boolean big){
        float scale=big?1.75f:1.0f;
        weatherIcon(x+19,y-7,scale);
        txt(temp(),x+58*scale,y+5,(big?40:20),foreground,true);
        truncate(city(),x+58*scale,y+24,180,big?14:11,secondary,false);
        if(big)truncate(weatherLabel(),x+58*scale,y+43,190,12,muted,false);
    }
    /* All eight daily widgets intentionally exclude clock time. Calendar facts come
     * from dayJson() (Rust), not from invented or hard-coded almanac values. */
    private String lunarMonthText(){
        JSONObject l=lunar();return "TH\u00c1NG " + l.optInt("month") +
            (l.optBoolean("leap")?" NHU\u1eacN":"");
    }
    private String lunarYearText(){return "N\u0103m " + lunar().optString("yearName","");}
    private String lunarDayText(){return String.format(Locale.ROOT,"%02d",lunar().optInt("day"));}
    private String solarDateShort(){return String.format(Locale.ROOT,"%02d/%02d/%04d",solarD,solarM,solarY);}
    private String dayStem(){return today.optString("dayCanChi","");}
    private String monthStem(){return today.optString("monthCanChi","");}
    private String goodDay(){return (today.optBoolean("hoangDao",false)?"\u2605 Ho\u00e0ng \u0111\u1ea1o":"\u25c6 H\u1eafc \u0111\u1ea1o")+
        "  \u00b7  Tr\u1ef1c "+today.optString("truc","");}
    private void accentBar(float x,float y,float w,int color){panel(x,y,x+w,y+3,1.5f,color);}
    private void smallWeather(float x,float y){
        weatherIcon(x,y,.56f);
        txt(temp(),x+18,y+5,13,foreground,true);
    }
    private void lunarDayPlate(float left,float top,float right,float bottom,boolean huge){
        panel(left,top,right,bottom,22,withAlpha(gold,32));
        p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.STROKE);
        p.setColor(withAlpha(gold,147));p.setStrokeWidth(1.5f);
        canvas.drawRoundRect(new RectF(left+1,top+1,right-1,bottom-1),21,21,p);
        p.setStyle(Paint.Style.FILL);
        float cx=(left+right)/2f;
        txtCenter("\u00c2M L\u1ecaCH",cx,top+25,12,gold,true);
        txtCenter(lunarDayText(),cx,top+(huge?105:92),huge?79:64,foreground,true);
        txtCenter(lunarMonthText(),cx,bottom-19,12,gold,true);
    }
    private void premiumIcon(String name,float centerX,float centerY,float size){
        Bitmap icon;
        synchronized(LUXE_ICON_CACHE){
            icon=LUXE_ICON_CACHE.get(name);
            if(icon==null){
                try(InputStream in=context.getAssets().open("luxe-icons/"+name+".webp")){
                    BitmapFactory.Options opt=new BitmapFactory.Options();opt.inPreferredConfig=Bitmap.Config.RGB_565;
                    icon=BitmapFactory.decodeStream(in,null,opt);
                    if(icon!=null)LUXE_ICON_CACHE.put(name,icon);
                }catch(Exception ex){android.util.Log.w("HyperLichAmWidget","Premium icon unavailable: "+name,ex);}
            }
        }
        if(icon==null)return;
        p.reset();p.setAntiAlias(true);p.setFilterBitmap(true);
        canvas.drawBitmap(icon,new Rect(0,0,icon.getWidth(),icon.getHeight()),
            new RectF(centerX-size/2f,centerY-size/2f,centerX+size/2f,centerY+size/2f),p);
    }
    private void heroCard(){
        // 01: portrait-date medallion, followed by a vertical almanac fact sheet.
        txt("\u2726  NG\u00c0Y \u00c2M TINH HOA",20,32,13,gold,true);
        premiumIcon("lotus",307,29,29);
        smallWeather(344,30);
        lunarDayPlate(17,50,191,229,true);
        accentBar(211,56,160,gold);
        txt("\u2600  D\u01af\u01a0NG L\u1ecaCH",212,78,12,secondary,true);
        truncate(solarDateShort(),212,104,165,24,foreground,true);
        truncate(lunarYearText(),212,134,167,14,gold,true);
        truncate("\u2605 Ng\u00e0y "+dayStem(),212,160,168,13,foreground,true);
        truncate("\u2726 Th\u00e1ng "+monthStem(),212,184,170,12,secondary,false);
        truncate(today.optString("label",""),212,209,165,12,blue,true);
        truncate("Tr\u1ef1c "+today.optString("truc",""),212,228,166,11,secondary,false);
    }
    private void minimalCard(){
        // 05: deliberately quiet editorial layout; lunar numerals dominate.
        accentBar(24,24,48,gold);
        txt("\u00c2M L\u1ecaCH  /  H\u00d4M NAY",84,31,11,secondary,true);
        premiumIcon("month",353,29,28);
        txt(lunarDayText(),19,149,121,foreground,true);
        line(184,58,184,159,withAlpha(foreground,62),1.3f);
        txt(lunarMonthText(),205,94,25,gold,true);
        truncate(lunarYearText(),206,123,177,18,foreground,true);
        truncate("Ng\u00e0y "+dayStem(),207,151,173,13,secondary,false);
        line(20,174,379,174,withAlpha(foreground,65),1.3f);
        truncate(solarLine(),24,197,355,15,foreground,true);
        truncate(goodDay(),24,222,351,12,gold,false);
    }
    private void lunarCard(){
        // 04: lunar date centred in concentric moons, distinct from the split hero.
        ring(199,105,79,withAlpha(gold,105),2.2f);
        ring(199,105,87,withAlpha(gold,37),1f);
        if(lunar().optInt("day")==15)moonMarker(199,31,9f,true);
        else if(lunar().optInt("day")==1)moonMarker(199,31,9f,false);
        else dot(199,31,4.5f,gold);
        premiumIcon("new-moon",356,29,30);
        txtCenter("L\u1ecaCH \u00c2M VI\u1ec6T NAM",200,54,12,gold,true);
        txtCenter(lunarDayText(),200,145,106,foreground,true);
        txtCenter(lunarMonthText()+"  \u00b7  "+lunarYearText(),200,170,16,gold,true);
        panel(18,183,382,232,16,withAlpha(foreground,24));
        txtCenter(solarDateShort()+"  \u2022  "+dayStem(),200,202,13,foreground,true);
        txtCenter("\u2726 "+today.optString("label","")+"   \u00b7   Tr\u1ef1c "+today.optString("truc",""),200,221,12,secondary,false);
    }
    private void weatherCard(){
        // 06: large actual weather icon and temperature, plus a bold lunar-date tile.
        txt("\u2601  TH\u1edcI TI\u1ebeT   /   "+city().toUpperCase(new Locale("vi","VN")),18,30,12,secondary,true);
        int code=hasWeather()?weather.optInt("code",-1):-1;
        premiumIcon(code<0?"cloud":code>=95?"storm":code>=51?"rain":code>=1?"cloud":"sun",360,25,28);
        panel(16,46,218,173,19,withAlpha(foreground,20));
        weatherIcon(66,99,1.77f);
        txt(temp(),107,102,46,foreground,true);
        truncate(weatherLabel(),105,127,105,14,secondary,true);
        if(hasWeather()){
            truncate("\u25ce \u1ea8m "+weather.optInt("humidity")+"%",24,156,90,12,blue,false);
            truncate("\u2248 "+Math.round(weather.optDouble("wind"))+" km/h",115,156,97,11,secondary,false);
        }else txt("D\u1eef li\u1ec7u ch\u01b0a c\u1eadp nh\u1eadt",25,158,11,secondary,false);
        lunarDayPlate(228,47,384,177,false);
        truncate(lunarYearText(),230,194,150,11,gold,true);
        line(18,205,382,205,withAlpha(foreground,58),1);
        truncate(solarLine(),20,222,220,13,foreground,true);
        truncate("Ng\u00e0y "+dayStem(),250,222,130,12,secondary,false);
    }
    private void classicCard(){
        // 07: embossed two-panel Vietnamese wall almanac, lunar first.
        panel(12,13,388,232,18,withAlpha(gold,17));
        ring(32,30,7,withAlpha(gold,172),2);
        ring(368,30,7,withAlpha(gold,172),2);
        txtCenter("\u2740  L\u1ecaCH VI\u1ec6T C\u1ed4 \u0110I\u1ec2N  \u2740",200,36,12,gold,true);
        line(26,50,374,50,withAlpha(gold,111),1.3f);
        panel(24,60,220,182,11,withAlpha(gold,33));
        txtCenter("NG\u00c0Y \u00c2M",122,78,12,gold,true);
        txtCenter(lunarDayText(),122,148,79,foreground,true);
        txtCenter(lunarMonthText(),122,172,13,gold,true);
        line(238,70,238,180,withAlpha(gold,89),1.4f);
        txt("D\u01af\u01a0NG L\u1ecaCH",252,80,11,secondary,true);
        txt(String.format(Locale.ROOT,"%02d/%02d",solarD,solarM),251,120,32,foreground,true);
        truncate(String.valueOf(solarY),253,144,123,17,secondary,false);
        truncate(lunarYearText(),251,169,125,12,gold,true);
        line(25,192,375,192,withAlpha(gold,101),1.2f);
        truncate("\u2605 "+dayStem()+"  \u00b7  "+today.optString("label",""),27,211,350,13,foreground,true);
        truncate(goodDay(),27,228,349,11,gold,false);
    }
    private void neonCard(){
        // 08: futuristic moon orbit, bright lunar numeral and segmented metadata.
        txt("\u2726 HYPER  /  LUNAR",21,30,12,blue,true);
        premiumIcon("auspicious-star",352,27,28);
        accentBar(21,40,355,blue);
        ring(92,111,57,withAlpha(blue,119),2.1f);
        ring(92,111,65,withAlpha(blue,47),1.3f);
        if(lunar().optInt("day")==15)moonMarker(94,59,11f,true);
        else if(lunar().optInt("day")==1)moonMarker(94,59,11f,false);
        else dot(94,59,4f,blue);
        txtCenter(lunarDayText(),91,133,75,foreground,true);
        txtCenter(lunarMonthText(),92,161,12,blue,true);
        panel(181,58,379,176,16,withAlpha(blue,27));
        truncate(lunarYearText(),196,85,168,16,foreground,true);
        truncate(solarDateShort(),195,111,166,19,blue,true);
        truncate("\u2726 Ng\u00e0y "+dayStem(),195,139,165,13,foreground,true);
        truncate("\u25c6 "+today.optString("label",""),195,160,169,12,gold,true);
        line(20,185,380,185,withAlpha(blue,93),1);
        truncate("CAN CHI TH\u00c1NG  "+monthStem(),24,206,345,12,secondary,true);
        truncate("TR\u1ef0C  "+today.optString("truc","")+"   \u00b7   "+solarLine(),24,227,345,11,gold,false);
    }
    private void agendaCard(){
        // 03: vertical events almanac, designed for the taller launcher slot.
        txt("\u2726  NG\u00c0Y \u00c2M & S\u1ef0 KI\u1ec6N",22,34,14,gold,true);
        premiumIcon("event",361,29,29);
        line(20,47,380,47,withAlpha(foreground,63),1.2f);
        txt(lunarDayText(),20,164,116,foreground,true);
        line(182,69,182,180,withAlpha(gold,87),1.4f);
        txt(lunarMonthText(),204,90,24,gold,true);
        truncate(lunarYearText(),204,120,172,18,foreground,true);
        truncate(solarDateShort(),205,149,170,16,secondary,true);
        truncate("Ng\u00e0y "+dayStem(),205,171,175,13,secondary,false);
        panel(17,192,383,347,19,withAlpha(foreground,22));
        txt("\u2726 S\u1ef0 KI\u1ec6N TRONG TH\u00c1NG",31,218,13,gold,true);
        int shown=0;
        for(int d=1;d<=31 && shown<3;d++)if(eventTitles.containsKey(d)){
            float y=251+shown*32;
            pill(String.valueOf(d),31,y,withAlpha(gold,60),foreground,12);
            truncate(eventTitles.get(d),81,y,276,13,foreground,false);
            shown++;
        }
        if(shown==0){
            txt("\u2605 "+today.optString("label",""),31,262,16,foreground,true);
            truncate(goodDay(),31,293,335,14,secondary,false);
            truncate("Sao "+today.optString("star",""),31,320,333,13,gold,false);
        }
        line(23,363,377,363,withAlpha(foreground,62),1);
        truncate(solarLine()+"  \u00b7  "+today.optString("holiday",""),26,383,349,12,secondary,false);
    }
    private void proCard(){
        // 10: encyclopedia-like lunar almanac, no second month-grid clone.
        txt("\u2726  V\u1ea0N NI\u00caN  /  NG\u00c0Y \u00c2M",22,31,13,gold,true);
        premiumIcon("compass",355,29,28);
        lunarDayPlate(18,49,195,249,true);
        txt("\u2600 D\u01af\u01a0NG L\u1ecaCH",212,67,12,secondary,true);
        truncate(solarDateShort(),212,91,166,21,foreground,true);
        truncate(lunarYearText(),213,121,164,15,gold,true);
        truncate("Ng\u00e0y "+dayStem(),212,150,163,13,foreground,true);
        truncate("Th\u00e1ng "+monthStem(),212,174,164,12,secondary,false);
        truncate(today.optString("label",""),213,199,164,14,blue,true);
        truncate("Tr\u1ef1c "+today.optString("truc",""),213,225,164,12,gold,false);
        panel(18,264,382,348,17,withAlpha(foreground,25));
        truncate("\u2605 "+goodDay(),28,289,343,14,foreground,true);
        truncate("\u2726 Sao "+today.optString("star",""),28,318,342,14,gold,true);
        truncate(today.optString("holiday","").isEmpty()?"\u00c2m l\u1ecbch Vi\u1ec7t Nam":today.optString("holiday",""),28,338,342,12,secondary,false);
        line(22,361,378,361,withAlpha(foreground,58),1);
        truncate(solarLine(),24,382,355,12,secondary,true);
    }
    private void weekCard(){
        txt("TUẦN NÀY",18,31,15,foreground,true);
        weatherIcon(336,25,.40f);truncate(temp()+" "+city(),352,31,45,10,secondary,true);
        line(18,43,382,43,withAlpha(foreground,47),1f);
        Calendar start=(Calendar)now.clone();int weekday=(start.get(Calendar.DAY_OF_WEEK)+5)%7;
        start.add(Calendar.DAY_OF_YEAR,-weekday);
        final float gridLeft=18f,gridRight=382f,colWidth=(gridRight-gridLeft)/7f;
        for(int i=0;i<7;i++){
            float centerX=gridLeft+(i+.5f)*colWidth;
            Calendar c=(Calendar)start.clone();c.add(Calendar.DAY_OF_YEAR,i);
            int yy=c.get(Calendar.YEAR),mm=c.get(Calendar.MONTH)+1,dd=c.get(Calendar.DAY_OF_MONTH);
            JSONObject o=readDay(yy,mm,dd),l=o.optJSONObject("lunar");
            boolean todayDate=yy==solarY&&mm==solarM&&dd==solarD;
            if(todayDate)todayHighlight(centerX,57,166,colWidth-9);
            txtCenter(WEEK[i],centerX,76,11,i==6?red:i==5?blue:secondary,true);
            txtCenter(String.valueOf(dd),centerX,110,22,i==6?red:i==5?blue:foreground,true);
            if(l!=null){
                txtCenter(l.optInt("day")+"/"+l.optInt("month"),centerX,132,10,secondary,false);
                if(l.optInt("day")==15)moonMarker(centerX-6,151,4.5f,true);
                if(l.optInt("day")==1)moonMarker(centerX-6,151,4.5f,false);
            }
            if(o.optString("holiday","").length()>0 ||
                (yy==year&&mm==month&&eventCounts.containsKey(dd)))dot(centerX+8,151,3.4f,red);
        }
        line(18,176,382,176,withAlpha(foreground,48),1f);
        truncate("Hôm nay: "+solarLine(),18,199,365,14,foreground,true);
        truncate(today.optString("holiday","").isEmpty()?today.optString("label",""):today.optString("holiday"),18,224,350,12,gold,false);
    }
    private JSONObject readDay(int y,int m,int d){
        try{return new JSONObject(NativeCalendar.dayJson(y,m,d));}catch(Exception | LinkageError ex){return new JSONObject();}
    }
    /** A lightly filled and outlined cell, matching the WebView widget preview. */
    private void todayHighlight(float centerX,float top,float bottom,float width){
        RectF bounds=new RectF(centerX-width/2f,top,centerX+width/2f,bottom);
        p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.FILL);
        p.setColor(withAlpha(gold,59));canvas.drawRoundRect(bounds,11,11,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);
        p.setColor(withAlpha(gold,175));canvas.drawRoundRect(bounds,11,11,p);
        p.setStyle(Paint.Style.FILL);
    }
    /** Vector moon markers: full moon for the fifteenth, crescent for the first. */
    private void moonMarker(float cx,float cy,float radius,boolean full){
        p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.FILL);
        if(full){
            p.setColor(gold);canvas.drawCircle(cx,cy,radius,p);
            p.setColor(withAlpha(Color.WHITE,100));
            canvas.drawCircle(cx-radius*.24f,cy-radius*.24f,radius*.36f,p);
            p.setColor(withAlpha(Color.rgb(143,89,31),80));
            canvas.drawCircle(cx+radius*.39f,cy+radius*.24f,radius*.23f,p);
        }else{
            Path outer=new Path();outer.addCircle(cx,cy,radius,Path.Direction.CW);
            Path cutout=new Path();cutout.addCircle(cx+radius*.59f,cy-radius*.29f,
                    radius*.87f,Path.Direction.CW);
            outer.op(cutout,Path.Op.DIFFERENCE);
            p.setColor(blue);canvas.drawPath(outer,p);
        }
    }
    private void monthGrid(boolean agenda,boolean pro){
        // Navigation controls are real RemoteViews overlaid at the top-right.
        // Each day, weekday and lunar sublabel shares EXACTLY one x-centre.
        txt(agenda?"LỊCH & SỰ KIỆN":pro?"LỊCH VẠN NIÊN":"LỊCH THÁNG",17,29,12,secondary,true);
        txt(String.format(Locale.ROOT,"%02d / %04d",month,year),18,58,25,foreground,true);
        if(pro)truncate(city()+"  "+temp(),18,78,230,11,gold,false);
        weatherIcon(333,65,.36f);txt(temp(),354,70,12,foreground,true);
        final float gridLeft=17f,gridRight=383f;
        final float columnWidth=(gridRight-gridLeft)/7f;
        final float top=pro?91f:80f;
        final float rowH=agenda?36.2f:pro?39.2f:41.3f;
        for(int i=0;i<7;i++){
            int cc=i==6?red:i==5?blue:secondary;
            float centerX=gridLeft+(i+.5f)*columnWidth;
            txtCenter(WEEK[i],centerX,top,13,cc,true);
        }
        JSONArray days;
        try{days=new JSONArray(NativeCalendar.monthJson(year,month));}
        catch(Exception | LinkageError ex){days=new JSONArray();}
        Calendar first=(Calendar)now.clone();first.clear();first.set(year,month-1,1,12,0,0);
        int offset=(first.get(Calendar.DAY_OF_WEEK)+5)%7;
        final float gridStart=top+14f;
        int lastWeek=Math.min(5,(offset+days.length()-1)/7);
        for(int day=1;day<=days.length();day++){
            JSONObject item=days.optJSONObject(day-1);if(item==null)continue;
            JSONObject lunar=item.optJSONObject("lunar");if(lunar==null)continue;
            int index=offset+day-1,col=index%7,row=index/7;
            float centerX=gridLeft+(col+.5f)*columnWidth;
            float y=gridStart+row*rowH;
            boolean current=solarY==year&&solarM==month&&solarD==day;
            if(current)todayHighlight(centerX,y-2,y+rowH-3,columnWidth-8f);
            int color=col==6?red:col==5?blue:foreground;
            txtCenter(String.valueOf(day),centerX,y+17,current?18:16,color,true);
            String small=lunar.optInt("day")==1?"1/"+lunar.optInt("month"):
                    String.valueOf(lunar.optInt("day"));
            txtCenter(small,centerX,y+30,10,muted,false);
            if(lunar.optInt("day")==15)moonMarker(centerX+columnWidth*.31f,y+10,4.7f,true);
            else if(lunar.optInt("day")==1)moonMarker(centerX+columnWidth*.31f,y+10,4.7f,false);
            if(eventCounts.containsKey(day)||!item.optString("holiday","").isEmpty())
                dot(centerX+columnWidth*.30f,y+rowH-7,3.2f,red);
        }
        float foot=agenda?gridStart+(lastWeek+1)*rowH+12:354;
        if(agenda){
            p.setColor(withAlpha(foreground,30));canvas.drawRoundRect(new RectF(12,foot-3,388,383),12,12,p);
            String event="";int c=0;
            for(int d=1;d<=31;d++)if(eventTitles.containsKey(d)){
                event=d+"/"+month+" "+eventTitles.get(d);c++;break;
            }
            if(c==0)event="Không có sự kiện đã lưu trong tháng";
            truncate("● "+event,20,foot+17,360,12,foreground,false);
            dot(26,375,4,red);txt("Sự kiện",36,380,10,muted,false);
            moonMarker(157,375,4.4f,true);txt("Rằm",167,380,10,muted,false);
            moonMarker(261,375,4.4f,false);txt("Mùng 1",271,380,10,muted,false);
        }else{
            line(18,foot-9,382,foot-9,withAlpha(foreground,55),1);
            dot(26,foot+3,4,red);txt("Sự kiện",36,foot+8,11,red,false);
            moonMarker(145,foot+3,5,true);txt("Rằm 15",156,foot+8,11,gold,false);
            moonMarker(260,foot+3,5,false);txt("Mùng 1",272,foot+8,11,blue,false);
            if(pro)truncate(today.optString("dayCanChi","")+"   •   "+weatherLabel(),18,382,370,10,secondary,false);
        }
    }
}
