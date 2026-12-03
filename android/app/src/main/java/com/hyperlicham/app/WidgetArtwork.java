package com.hyperlicham.app;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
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
 * Eleven distinct native widget compositions.
 * A single bounded bitmap (no huge photo backgrounds) keeps Android 17 RemoteViews
 * below the enforced bitmap memory limit. Calendar facts come from Rust via JNI.
 */
final class WidgetArtwork {
    private static final Map<String,Bitmap> LUXE_ICON_CACHE = new HashMap<>();
    // Vietnamese Earthly Branches: Mão is mèo (cat), not rabbit.
    private static final String[] ZODIAC_CHI={"Tý","Sửu","Dần","Mão","Thìn","Tỵ","Ngọ","Mùi","Thân","Dậu","Tuất","Hợi"};
    private static final String[] ZODIAC_IMG={"ty","suu","dan","mao","thin","tysnake","ngo","mui","than","dau","tuat","hoi"};
    private static final Map<String,Bitmap> ZODIAC_CACHE=new HashMap<>();

    static final String[] STYLES = {"hero","month","agenda","lunar","minimal",
            "weather","classic","neon","week","month_pro","forecast"};
    static final int MAX_PIXELS = 520_000; // 2.08 MB ARGB_8888 per update, well below a phone screen budget.
    static final String[] WEEK = {"T2","T3","T4","T5","T6","T7","CN"};
    final Context context;
    final JSONObject cfg, today, weather;
    final int solarY, solarM, solarD, year, month, widgetId;
    final String style;
    final boolean isMonth;
    final Map<Integer,Integer> eventCounts = new HashMap<>();
    final Map<Integer,String> eventTitles = new HashMap<>();
    // One instance can draw four sizes: do not repeat JNI calendar queries.
    final Map<String,JSONObject> cachedDays = new HashMap<>();
    JSONArray cachedMonth;
    int accent, foreground, secondary, muted, gold, red, blue;
    int backgroundOpacity;
    final boolean liquidGlass, lightGlass;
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
        liquidGlass="liquid".equals(this.cfg.optString("widgetTheme","jade"));
        String themePref=this.cfg.optString("theme","dark");
        boolean nightMode=(context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES;
        lightGlass=liquidGlass && ("light".equals(themePref) || ("auto".equals(themePref) && !nightMode));
        // The launcher wallpaper is unknown when alpha < 100. Choose foreground
        // using WCAG contrast on both light and dark wallpaper composites,
        // and add an outline for all translucent variants.
        int lightInk=Color.WHITE,darkInk=Color.rgb(11,35,32);
        int top=blend(accent,Color.rgb(0,18,25),.38f);
        int bottom=blend(accent,Color.rgb(0,13,20),.68f);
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
        // Liquid glass has an explicit contrasting frosted substrate. Choose ink
        // against its real light/dark composite, not the emerald base palette.
        // For ultra-low alpha, the text outline remains mandatory.
        if(liquidGlass && backgroundOpacity>0)dark=!lightGlass;
        // On a translucent widget no single ink guarantees contrast against all
        // wallpapers. Prefer bright ink for the gemstone surface, then provide
        // a dark keyline and adaptive scrims where required.
        if(!liquidGlass && backgroundOpacity>=75 && contrastRatio(blend(top,bottom,.5f),lightInk)>=4.5d)
            dark=true;
        String textMode=this.cfg.optString("widgetText","auto");
        if("light".equals(textMode))dark=true;
        if("dark".equals(textMode))dark=false;
        foreground=dark?lightInk:darkInk;
        secondary=dark?Color.rgb(244,255,251):Color.rgb(21,53,48);
        muted=dark?Color.rgb(225,241,235):Color.rgb(39,76,69);
        gold=dark?Color.rgb(255,215,128):Color.rgb(164,107,20);
        red=dark?Color.rgb(255,164,154):Color.rgb(173,50,62);
        blue=dark?Color.rgb(137,220,255):Color.rgb(31,110,161);
        if(liquidGlass && !dark){
            secondary=Color.rgb(19,55,65);muted=Color.rgb(32,67,77);
            gold=Color.rgb(126,76,13);red=Color.rgb(155,49,60);blue=Color.rgb(22,80,134);
        }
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
        c.drawText("LỊCH ÂM VIỆT",18,48,p);p.setTextSize(13);c.drawText("Chạm để mở ứng dụng",18,76,p);return b;
    }
    /**
     * The launcher controls the widget aspect ratio. Render in a 400-unit-wide
     * virtual coordinate system with ONE uniform scale, never separate X/Y
     * scales: circular seals, dates and glyphs must remain undistorted.
     * Narrow/short and tall widget sizes have genuinely reflowed layouts.
     */
    Bitmap draw(int requestedW,int requestedH){
        return draw(requestedW,requestedH,0f,0f);
    }
    Bitmap draw(int requestedW,int requestedH,float widthDp,float heightDp){
        int w=Math.max(160,Math.min(1200,requestedW));
        int h=Math.max(80,Math.min(1200,requestedH));
        if((long)w*h>MAX_PIXELS){
            double scale=Math.sqrt(MAX_PIXELS/((double)w*h));
            w=Math.max(160,(int)(w*scale));h=Math.max(80,(int)(h*scale));
        }
        Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        canvas=new Canvas(bitmap);
        W=400f;
        H=400f*((float)h/w);
        // Single scale keeps text, seals, icons and stroke widths proportional.
        canvas.scale(w/W,w/W);
        canvas.save();
        Path clip=new Path();
        clip.addRoundRect(new RectF(1f,1f,W-1f,H-1f),27f,27f,Path.Direction.CW);
        canvas.clipPath(clip);
        paintBase();
        if("forecast".equals(style)){
            forecastCard(widthDp);
        }else if("hero".equals(style) && H>=164f && H<=276f &&
                (widthDp<=0f || widthDp>=208f)){
            // This wide lunar/weather design has its OWN responsive geometry.
            // A fixed 170-unit scene centred inside a taller launcher box used
            // to leave broad dead space above and below the actual content.
            heroCard();
        }else if(isMonth){
            if(widthDp>0f && widthDp<225f && H>420f)stackedWeekCard(true);
            else if(H<260f || (widthDp>0f && widthDp<225f))compactMonthCard();
            else monthGrid(false,false);
        }else if(style.equals("week")){
            if(widthDp>0f && widthDp<210f && H>295f)stackedWeekCard(false);
            else if(H<145f || (widthDp>0f && widthDp<210f))compactWeekCard();
            else if(H>375f)stackedWeekCard(false); // Portrait-like tall resize: seven full-width rows.
            else weekCard(); // Layout directly in actual H; never centre a fixed 170px canvas.
        }else{
            final float normal=style.equals("hero")?170f:
                    (style.equals("agenda")||style.equals("month_pro")?390f:245f);
            if(H>normal+72f)tallDailyCard();
            else if(H<(style.equals("hero")?173f:normal*.77f) ||
                    (widthDp>0f && widthDp<208f))compactDailyCard();
            else drawNormalAtHeight(normal);
        }
        canvas.restore();
        drawCardFrame();
        return bitmap;
    }
    /** Rightmost visible ink of the centred lunar number after fitting it
     * between the two captions. Used to keep the mascot physically OUTSIDE
     * the important date, not merely behind it. */
    private float lunarNumberInkRight(float cx,String heading,float titleBaseline,float titleSize,
                                      float monthBaseline,float monthSize,
                                      float preferredSize,float maxWidth){
        Rect top=inkBounds(heading,titleSize,true,false);
        Rect bottom=inkBounds(lunarMonthText(),monthSize,true,false);
        float upper=titleBaseline+top.bottom;
        float lower=monthBaseline+bottom.top;
        Rect num=inkBounds(lunarDayText(),preferredSize,true,true);
        float scale=Math.min(1f,Math.min(Math.max(1f,lower-upper-16f)/Math.max(1,num.height()),
                    Math.max(1f,maxWidth-14f)/Math.max(1,num.width())));
        return cx+num.width()*scale*.5f;
    }
    /** Centre complete compositions without stretching their fonts. */
    private void drawNormalAtHeight(float normalHeight){
        final float originalH=H;
        float factor=Math.min(1f,Math.max(.4f,(H-8f)/normalHeight));
        canvas.save();
        canvas.translate((W-W*factor)/2f,(H-normalHeight*factor)/2f);
        canvas.scale(factor,factor);
        // Month cells must be computed in the SAME virtual height that is
        // uniformly scaled; otherwise a short resize creates overlapping rows.
        if("month".equals(style))H=normalHeight;
        switch(style){
            case "agenda":agendaCard();break;
            case "month_pro":proCard();break;
            case "lunar":lunarCard();break;
            case "minimal":minimalCard();break;
            case "weather":weatherCard();break;
            case "classic":classicCard();break;
            case "neon":neonCard();break;
            case "week":weekCard();break;
            case "month":monthGrid(false,false);break;
            default:heroCard();
        }
        H=originalH;
        canvas.restore();
    }
    /**
     * Short or narrow daily widgets show the essential information in two
     * columns. Details that cannot remain readable are omitted, not overlaid.
     */
    private void compactDailyCard(){
        float top=9f,bottom=H-10f;
        float leftRight=H<118f?174f:191f;
        jewelPlate(10f,top,leftRight,bottom,Math.min(17f,H*.14f));
        float cx=(10f+leftRight)/2f;
        float headingY=H<112f?25f:32f;
        float monthY=H-21f;
        float captionSize=H<108f?11.3f:13.5f;
        final String lunarHeading=style.equals("hero")?lunarYearStem():"ÂM LỊCH";
        fittedCenter(lunarHeading,cx,headingY,leftRight-33f,11.7f,9f,gold,true);
        lunarNumberBetween(cx,lunarHeading,headingY,11.7f,lunarMonthText(),monthY,
                captionSize,Math.min(105f,H*.58f),leftRight-18f);
        txtCenter(lunarMonthText(),cx,monthY,captionSize,gold,true);
        float rx=leftRight+16f,rw=W-rx-14f;
        if(H>=147f){
            if(style.equals("hero")){
                // Narrow-resize version of the SAME two-column weather design:
                // pictogram and degrees above, condition and city on ONE row.
                final float tinyRule=Math.max(66f,Math.min(77f,H*.46f));
                final float tinyIconX=rx+rw*.34f;
                final float tinyTempX=rx+rw*.67f;
                final float tinyIconY=tinyRule-41f;
                weatherIcon(tinyIconX,tinyIconY,.66f);
                fittedCenter(temp(),tinyTempX,tinyRule-29f,rw*.36f,
                        22.8f,17f,foreground,true);
                fittedCenter(weatherLabel(),tinyIconX,tinyRule-8f,rw*.34f,
                        10.7f,8f,secondary,true);
                fittedCenter(city(),tinyTempX,tinyRule-8f,rw*.34f,
                        10.8f,8f,gold,true);
                line(rx,tinyRule,W-15f,tinyRule,withAlpha(gold,123),1f);
                final float infoCenter=rx+rw*.5f;
                final float free=Math.max(65f,H-8f-tinyRule);
                fittedCenter("DƯƠNG LỊCH",infoCenter,tinyRule+free*.16f,rw,
                        10.4f,9f,gold,true);
                fittedCenter(solarDateShort(),infoCenter,tinyRule+free*.42f,rw,
                        17f,14.5f,foreground,true);
                fittedCenter("Ngày: "+stemOrDash(dayStem()),infoCenter,tinyRule+free*.61f,
                        rw,11.2f,9f,secondary,true);
                if(H>=155f)fittedCenter("Tháng: "+stemOrDash(monthStem()),
                        infoCenter,tinyRule+free*.79f,rw,10.6f,8.8f,secondary,true);
                if(H>=169f)fittedCenter(stemOrDash(today.optString("label",""))+" | Trực "+
                        stemOrDash(today.optString("truc","")),infoCenter,
                        tinyRule+free*.96f,rw,9.5f,8f,blue,true);
            }else{
                weatherIcon(rx+16f,31f,.65f);
                truncate(temp()+" "+city(),rx+38f,35f,rw-42f,14f,foreground,true);
                line(rx,48f,W-15f,48f,withAlpha(gold,123),1f);
                txt("DƯƠNG LỊCH",rx,66f,11f,gold,true);
                truncate(solarDateShort(),rx,89f,rw,19f,foreground,true);
                truncate(lunarYearText(),rx,109f,rw,12.5f,gold,true);
                if(H>173f)truncate("Ngày "+dayStem(),rx,129f,rw,11.2f,secondary,false);
                if(H>193f)truncate("Tháng "+monthStem(),rx,146f,rw,11f,secondary,false);
            }
        }else{
            truncate(solarDateShort(),rx,32f,rw,17.5f,foreground,true);
            truncate(style.equals("hero")?"Ngày: "+stemOrDash(dayStem()):lunarYearText(),
                    rx,52f,rw,11.8f,gold,true);
            weatherIcon(rx+10f,H-28f,.5f);
            truncate(temp()+" "+city(),rx+26f,H-23f,rw-29f,11.5f,secondary,true);
        }
            // Anchor the RIGHT edge at the inner plate; grow LEFT as space allows.
        // The lunar number and month caption stay exactly where they were.
        float desired=Math.min(78f,Math.max(36f,H*.40f));
        float rightEdge=leftRight+13f;
        float numberRight=lunarNumberInkRight(cx,lunarHeading,headingY,11.7f,
            monthY,captionSize,Math.min(105f,H*.58f),leftRight-18f);
        float monthRight=cx+inkBounds(lunarMonthText(),captionSize,true,false).width()*.5f;
        float maxSafeSize=rightEdge-Math.max(numberRight+3f,monthRight+5f);
        float size=Math.min(desired,Math.max(0f,maxSafeSize));
        if(size>=24f)mascotBadge(rightEdge-size*.5f,H-6f-size*.5f,size);
    }
    /** Portrait and tall resized widgets gain a vertically stacked layout. */
    private void tallDailyCard(){
        float top=14f;
        float lunarBottom=Math.min(H*.55f,H-155f);
        lunarDayPlate(22f,top,378f,lunarBottom,true,
                style.equals("hero")?lunarYearStem():"ÂM LỊCH");
        line(23,lunarBottom+14f,377f,lunarBottom+14f,withAlpha(gold,106),1f);
        float y=lunarBottom+35f;
        weatherIcon(59,y+6f,.81f);
        if(style.equals("hero")){
            truncate(temp(),93,y+11f,273,22,foreground,true);
            truncate(weatherLabel(),93,y+30f,270,13f,secondary,true);
            truncate(city(),93,y+47f,270,12f,gold,false);
            y+=72f;
        }else{
            truncate(temp()+"  "+city(),93,y+13f,273,23,foreground,true);
            truncate(weatherLabel(),93,y+33f,270,12.5f,secondary,false);
            y+=59f;
        }
        line(25,y-9f,375f,y-9f,withAlpha(gold,102),1f);
        txt("DƯƠNG LỊCH",27,y+8f,12,gold,true);
        truncate(solarDateShort(),27,y+34f,345,23,foreground,true);
        if(style.equals("hero")){
            truncate("Ngày: "+stemOrDash(dayStem()),27,y+56f,345,16,gold,true);
            if(H-y>93f)truncate("Tháng: "+stemOrDash(monthStem()),27,y+76f,348,12.5f,secondary,true);
            if(H-y>122f)truncate(stemOrDash(today.optString("label",""))+" | Trực "+
                    stemOrDash(today.optString("truc","")),27,y+99f,346,12.5f,blue,true);
        }else{
            truncate(lunarYearText(),27,y+56f,345,16,gold,true);
            if(H-y>93f)truncate("Ngày "+dayStem()+" · Tháng "+monthStem(),27,y+76f,348,12.5f,secondary,true);
            if(H-y>122f)truncate(goodDay(),27,y+99f,346,12.5f,blue,true);
        }
        if(H-y>147f)truncate("Sao "+today.optString("star",""),27,y+122f,345,12,gold,false);
            // The tall plate has a large empty lower-right corner; use it.
        float tallSize=Math.min(80f,Math.max(48f,(lunarBottom-top)*.36f));
        mascotBadge(378f-tallSize*.52f,lunarBottom-tallSize*.53f,tallSize);
    }
    /** At a very short calendar height, show an accurate seven-day strip. */
    private void compactMonthCard(){
        txt(String.format(Locale.ROOT,"%02d / %04d",month,year),16,28,22,foreground,true);
        final float left=14f,cw=372f/7f;
        Calendar date=(Calendar)now.clone();date.clear();
        int visibleDay=year==solarY&&month==solarM?solarD:1;
        date.set(year,month-1,visibleDay,12,0,0);
        date.add(Calendar.DAY_OF_YEAR,-(date.get(Calendar.DAY_OF_WEEK)+5)%7);
        float labelsY=Math.max(67f,H*.43f);
        float numberY=Math.max(labelsY+17f,H*.69f);
        float lunarY=Math.min(H-13f,numberY+16f);
        for(int i=0;i<7;i++){
            Calendar d=(Calendar)date.clone();d.add(Calendar.DAY_OF_YEAR,i);
            int yy=d.get(Calendar.YEAR),mm=d.get(Calendar.MONTH)+1,dd=d.get(Calendar.DAY_OF_MONTH);
            JSONObject data=readDay(yy,mm,dd),moon=data.optJSONObject("lunar");
            float x=left+(i+.5f)*cw;
            if(yy==solarY&&mm==solarM&&dd==solarD)
                todayHighlight(x,numberY-21f,Math.min(H-5f,lunarY+7f),cw-7f);
            txtCenter(WEEK[i],x,labelsY,11,i==6?red:secondary,true);
            txtCenter(String.valueOf(dd),x,numberY,20,i==6?red:foreground,true);
            if(moon!=null && H>136f)
                txtCenter(moon.optInt("day")==1?"1/"+moon.optInt("month"):String.valueOf(moon.optInt("day")),
                    x,lunarY,9.5f,secondary,false);
        }
    }
    private void compactWeekCard(){
        txt("TUẦN NÀY",16,23,14,foreground,true);
        if(H>115f)compactWeatherPill(258,5,382,30);
        Calendar start=(Calendar)now.clone();
        start.add(Calendar.DAY_OF_YEAR,-(start.get(Calendar.DAY_OF_WEEK)+5)%7);
        final float colW=372f/7f,weekY=Math.max(43f,H*.39f);
        final float dateY=Math.max(weekY+20f,H*.71f),lunarY=Math.min(H-12f,dateY+15f);
        for(int i=0;i<7;i++){
            Calendar day=(Calendar)start.clone();day.add(Calendar.DAY_OF_YEAR,i);
            int yy=day.get(Calendar.YEAR),mm=day.get(Calendar.MONTH)+1,dd=day.get(Calendar.DAY_OF_MONTH);
            JSONObject data=readDay(yy,mm,dd),moon=data.optJSONObject("lunar");
            float cx=14f+(i+.5f)*colW;
            if(yy==solarY&&mm==solarM&&dd==solarD)
                todayHighlight(cx,weekY-14f,Math.min(H-4f,lunarY+7f),colW-8f);
            txtCenter(WEEK[i],cx,weekY,10.5f,i==6?red:secondary,true);
            txtCenter(String.valueOf(dd),cx,dateY,20,i==6?red:foreground,true);
            if(moon!=null && H>105f)
                txtCenter(String.valueOf(moon.optInt("day")),cx,lunarY,9.5f,secondary,false);
        }
    }
    /** Narrow, tall resize: a readable vertical week instead of microscopic columns. */
    private void stackedWeekCard(boolean monthMode){
        txt(monthMode?"LỊCH THÁNG":"TUẦN NÀY",20,27,14,gold,true);
        if(monthMode)txt(String.format(Locale.ROOT,"%02d / %04d",month,year),200,27,16,foreground,true);
        else compactWeatherPill(259,6,382,36);
        Calendar start=(Calendar)now.clone();
        if(monthMode){
            int selected=year==solarY&&month==solarM?solarD:1;
            start.clear();start.set(year,month-1,selected,12,0,0);
        }
        start.add(Calendar.DAY_OF_YEAR,-(start.get(Calendar.DAY_OF_WEEK)+5)%7);
        float rowHeight=(H-(H>330f?101f:71f))/7f;
        for(int i=0;i<7;i++){
            Calendar c=(Calendar)start.clone();c.add(Calendar.DAY_OF_YEAR,i);
            int yy=c.get(Calendar.YEAR),mm=c.get(Calendar.MONTH)+1,dd=c.get(Calendar.DAY_OF_MONTH);
            JSONObject info=readDay(yy,mm,dd),ld=info.optJSONObject("lunar");
            float y=55f+i*rowHeight;
            if(yy==solarY&&mm==solarM&&dd==solarD)
                todayHighlight(200f,y,Math.min(H-7f,y+rowHeight-3f),354f);
            txt(WEEK[i],32,y+rowHeight*.58f,15,i==6?red:secondary,true);
            txt(String.valueOf(dd),94,y+rowHeight*.65f,Math.min(26f,rowHeight*.55f),
                i==6?red:i==5?blue:foreground,true);
            if(ld!=null){
                String monthDay="Âm "+ld.optInt("day")+"/"+ld.optInt("month");
                truncate(monthDay,183,y+rowHeight*.62f,178,15,gold,true);
            }
            if(i<6)line(24,y+rowHeight-2f,376,y+rowHeight-2f,withAlpha(foreground,38),.8f);
        }
        // In portrait mode keep the calendar rows uncluttered; no header mascot.
        if(H>330f){
            line(22f,H-36f,378f,H-36f,withAlpha(foreground,55),.8f);
            fittedCenter(monthMode?monthCanChiFooter():weekCanChiFooter(),200f,H-15f,
                    356f,12.3f,9.4f,foreground,true);
        }
    }
    /** Kept as a compatibility entrypoint, without the old fixed-height translate. */
    private void tallWeekCard(){
        weekCard();
    }
    /** Material is independent of the ten widget compositions and their resize rules. */
    private void paintBase(){
        if(backgroundOpacity<=0)return;
        if(liquidGlass){paintLiquidBase();return;}
        int alpha=(int)(backgroundOpacity*2.55f);
        int top=blend(accent,Color.rgb(0,18,25),.38f);
        int bottom=blend(accent,Color.rgb(0,13,20),.68f);
        p.reset();p.setAntiAlias(true);
        p.setShader(new LinearGradient(0,0,W,H,withAlpha(top,alpha),withAlpha(bottom,alpha),Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,W,H,p);p.setShader(null);
        p.setColor(withAlpha(Color.rgb(88,245,209),Math.min(45,alpha/5)));
        canvas.drawCircle(W+13,7,128,p);
        p.setShader(new LinearGradient(14,0,W*.73f,H*.78f,
            withAlpha(Color.rgb(99,255,214),Math.min(32,alpha/6)),
            withAlpha(Color.rgb(0,68,59),0),Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,W,H,p);p.setShader(null);
    }
    /**
     * Android RemoteViews cannot sample / blur the wallpaper behind the widget.
     * Use an alpha-frosted, contrast-controlled glass material with wide soft
     * reflection lobes. No cyan halo and no square reflections outside clipping.
     */
    private void paintLiquidBase(){
        int a=Math.max(0,Math.min(229,Math.round(backgroundOpacity*2.20f)));
        int top=lightGlass?Color.rgb(233,247,248):Color.rgb(23,63,79);
        int bottom=lightGlass?Color.rgb(191,218,227):Color.rgb(8,33,49);
        p.reset();p.setAntiAlias(true);
        p.setShader(new LinearGradient(0,0,W,H,withAlpha(top,a),withAlpha(bottom,a),Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,W,H,p);p.setShader(null);
        // Layered broad highlights simulate a smoothly curved liquid surface.
        p.setShader(new RadialGradient(W*.05f,-H*.42f,Math.max(150f,W*.82f),
            new int[]{withAlpha(Color.WHITE,lightGlass?115:83),withAlpha(Color.WHITE,23),Color.TRANSPARENT},
            new float[]{0f,.43f,1f},Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,W,H,p);p.setShader(null);
        p.setShader(new RadialGradient(W*.98f,H*1.20f,Math.max(155f,W*.76f),
            new int[]{withAlpha(lightGlass?Color.rgb(103,173,195):Color.rgb(76,147,174),lightGlass?64:79),
                      withAlpha(Color.rgb(64,113,139),13),Color.TRANSPARENT},
            new float[]{0f,.5f,1f},Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,W,H,p);p.setShader(null);
        p.setShader(new LinearGradient(0,0,W*.87f,H*.66f,
            withAlpha(Color.WHITE,lightGlass?48:31),Color.TRANSPARENT,Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,W,H,p);p.setShader(null);
        // Fine curved reflections, inset so the material never forms a fixed rim.
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f);
        p.setColor(withAlpha(Color.WHITE,lightGlass?54:59));
        canvas.drawArc(new RectF(16,11,W*.91f,H*.55f),200,111,false,p);
        p.setStrokeWidth(.85f);p.setColor(withAlpha(Color.WHITE,lightGlass?22:28));
        canvas.drawArc(new RectF(W*.44f,H*.14f,W+35,H*1.33f),-70,135,false,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void drawCardFrame(){
        if(backgroundOpacity<=0)return;
        // No permanent neon cyan frame on any style. Neutral specular highlights
        // outline the top glass edge, and the lower edge dissolves into wallpaper.
        p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.STROKE);
        if(liquidGlass){
            p.setStrokeWidth(1.2f);
            p.setShader(new LinearGradient(0,0,W,H,
                withAlpha(Color.WHITE,lightGlass?178:174),
                withAlpha(Color.WHITE,lightGlass?32:43),Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new RectF(2.1f,2.1f,W-2.1f,H-2.1f),25.5f,25.5f,p);
            p.setShader(null);
            p.setStrokeWidth(.8f);p.setColor(withAlpha(Color.WHITE,lightGlass?56:36));
            canvas.drawRoundRect(new RectF(5f,5f,W-5f,H-5f),23f,23f,p);
        }else{
            p.setStrokeWidth(1.05f);
            p.setShader(new LinearGradient(0,0,W,H,
                withAlpha(Color.WHITE,111),withAlpha(Color.WHITE,25),Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new RectF(2.2f,2.2f,W-2.2f,H-2.2f),25f,25f,p);
            p.setShader(null);
        }
        p.setStyle(Paint.Style.FILL);
        // Delicate top glint is not a border and does not tint the whole rim.
        line(40,3.8f,W*.56f,3.8f,withAlpha(Color.WHITE,liquidGlass?115:75),.85f);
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
        if(liquidGlass || backgroundOpacity<98 || contrastRatio(accent,foreground)<4.5d){
            // Legibility on an arbitrary light/dark wallpaper is not guaranteed
            // by text colour alone; outline both centred and left-aligned text.
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(backgroundOpacity<35?3.2f:backgroundOpacity<75?2.3f:liquidGlass?1.45f:1.15f);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(luminance(color)>.42d?Color.argb(196,1,19,25):Color.argb(205,255,255,255));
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
        if(p.measureText(v)>maxWidth){
            String dots="…";
            while(v.length()>0&&p.measureText(v+dots)>maxWidth)
                v=v.substring(0,v.length()-1);
            v=v.isEmpty()?"":v+dots;
        }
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
    /** Week/month footer is lunar almanac data returned by Rust (not solar dates). */
    private String lunarYearStem(){
        String name=lunar().optString("yearName","").trim();
        return name.isEmpty()?"—":name;
    }
    private String stemOrDash(String value){
        return value==null||value.trim().isEmpty()?"—":value.trim();
    }
    private String weekCanChiFooter(){
        return "Ngày: "+stemOrDash(dayStem())+"  ·  Năm: "+lunarYearStem();
    }
    private String monthCanChiFooter(){
        return "Ngày: "+stemOrDash(dayStem())+"  ·  Tháng: "+
                stemOrDash(monthStem())+"  ·  Năm: "+lunarYearStem();
    }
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
    /** Compact live weather measures. Daily rainfall is a depth in millimetres,
     * not millilitres; we only show the DAILY value for today's Vietnamese date.
     * The current relative humidity is sampled at the latest weather update.
     * Missing/stale fields show an em dash, never made-up numbers. */
    private String todayWeatherMeasures(){
        if(!hasWeather())return "—°/—°  ·  —%  ·  —mm";
        String dateKey=String.format(Locale.US,"%04d-%02d-%02d",solarY,solarM,solarD);
        JSONObject todayForecast=null;
        JSONArray forecast=weather.optJSONArray("daily");
        if(forecast!=null)for(int i=0;i<forecast.length();i++){
            JSONObject record=forecast.optJSONObject(i);
            if(record!=null && dateKey.equals(record.optString("date",""))){
                todayForecast=record;break;
            }
        }
        // Older cached data may only have root-level max/min. Accept it if
        // the API's forecastDate confirms the SAME calendar date.
        boolean datedRoot=dateKey.equals(weather.optString("forecastDate",""));
        double max=todayForecast!=null?todayForecast.optDouble("max",Double.NaN):
                (datedRoot?weather.optDouble("max",Double.NaN):Double.NaN);
        double min=todayForecast!=null?todayForecast.optDouble("min",Double.NaN):
                (datedRoot?weather.optDouble("min",Double.NaN):Double.NaN);
        String high=Double.isFinite(max)&&max>=-90d&&max<=65d?Math.round(max)+"°":"—°";
        String low=Double.isFinite(min)&&min>=-90d&&min<=65d?Math.round(min)+"°":"—°";
        int humidity=weather.optInt("humidity",-1);
        String humidityText=humidity>=0&&humidity<=100?humidity+"%":"—%";
        double rain=todayForecast==null?Double.NaN:todayForecast.optDouble("rain",Double.NaN);
        String rainText=Double.isFinite(rain)&&rain>=0d&&rain<=1000d?
                String.format(Locale.US,"%.1fmm",rain):"—mm";
        return high+"/"+low+"  ·  "+humidityText+"  ·  "+rainText;
    }

    private void weatherIcon(float x,float y,float scale){
        weatherIconCode(x,y,scale,hasWeather()?weather.optInt("code",-1):-1,
                weather.optInt("isDay",1));
    }
    private void weatherIconCode(float x,float y,float scale,int code,int daylight){
        canvas.save();canvas.translate(x,y);canvas.scale(scale,scale);
        // Draw using vector shapes, avoiding unbounded icon bitmaps in RemoteViews.
        boolean sun=code<=2 && code>=0;
        if(sun && daylight==0){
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
    /** Visible ink bounds, rather than just font ascent/descent, keep a two-digit
     * lunar date optically centred on devices with different Android fonts. */
    private Rect inkBounds(String text,float size,boolean bold,boolean heavy){
        p.reset();p.setAntiAlias(true);p.setSubpixelText(true);p.setTextSize(size);
        p.setTypeface(Typeface.create(heavy?"sans-serif-black":"sans-serif",
                bold?Typeface.BOLD:Typeface.NORMAL));
        Rect result=new Rect();
        if(text!=null&&!text.isEmpty())p.getTextBounds(text,0,text.length(),result);
        return result;
    }
    /** Baseline for a number whose visible pixels are centred at targetY. */
    private float centredInkBaseline(String text,float centerY,float size,boolean heavy){
        Rect bounds=inkBounds(text,size,true,heavy);
        if(bounds.isEmpty()){
            Paint.FontMetrics fm=p.getFontMetrics();
            return centerY-(fm.ascent+fm.descent)/2f;
        }
        return centerY-(bounds.top+bounds.bottom)/2f;
    }
    private void centerTextInBox(String text,float centerX,float centerY,float size,int color,boolean bold){
        float baseline=centredInkBaseline(text,centerY,size,false);
        textAt(text,centerX,baseline,size,color,bold,Paint.Align.CENTER);
    }
    /** Place the BIG date precisely midway between the visible bottom of its
     * heading and the visible top of its month caption. Also fit the actual
     * numeral width and height within the frame (29 and 30 may be wider). */
    private void lunarNumberBetween(float centerX,String heading,float headingBaseline,
            float headingSize,String monthCaption,float monthBaseline,float monthSize,
            float preferredNumberSize,float availableWidth){
        Rect header=inkBounds(heading,headingSize,true,false);
        Rect footer=inkBounds(monthCaption,monthSize,true,false);
        float gapTop=headingBaseline+header.bottom;
        float gapBottom=monthBaseline+footer.top;
        float centerY=(gapTop+gapBottom)/2f;
        Rect numeral=inkBounds(lunarDayText(),preferredNumberSize,true,true);
        float fitHeight=Math.max(1f,gapBottom-gapTop-16f);
        float fitWidth=Math.max(1f,availableWidth-14f);
        float scale=Math.min(1f,Math.min(fitHeight/Math.max(1,numeral.height()),
                fitWidth/Math.max(1,numeral.width())));
        premiumLunarNumber(centerX,centerY,preferredNumberSize*scale);
    }
    /** Circular/medallion variants use a visible upper boundary rather than a
     * title outside the medallion; their date/month pair stays centred as one. */
    private void lunarNumberBelow(float centerX,float inkTop,float monthBaseline,
            float monthSize,float preferredNumberSize,float availableWidth){
        Rect monthBounds=inkBounds(lunarMonthText(),monthSize,true,false);
        float gapBottom=monthBaseline+monthBounds.top;
        float cy=(inkTop+gapBottom)/2f;
        Rect numberBounds=inkBounds(lunarDayText(),preferredNumberSize,true,true);
        float factor=Math.min(1f,Math.min(Math.max(1f,gapBottom-inkTop-14f)/Math.max(1,numberBounds.height()),
                Math.max(1f,availableWidth-12f)/Math.max(1,numberBounds.width())));
        premiumLunarNumber(centerX,cy,preferredNumberSize*factor);
    }
    private void goldOutline(float l,float t,float r,float b,float radius){
        if(backgroundOpacity<=0)return;
        p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5.4f);p.setColor(withAlpha(Color.rgb(255,192,83),49));
        canvas.drawRoundRect(new RectF(l+1.3f,t+1.3f,r-1.3f,b-1.3f),radius,radius,p);
        p.setStrokeWidth(2.5f);p.setColor(withAlpha(Color.rgb(255,217,130),107));
        canvas.drawRoundRect(new RectF(l+.8f,t+.8f,r-.8f,b-.8f),radius,radius,p);
        p.setStrokeWidth(1.25f);
        p.setShader(new LinearGradient(l,t,r,b,withAlpha(Color.rgb(255,246,187),238),
            withAlpha(Color.rgb(231,167,69),201),Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(l,t,r,b),radius,radius,p);
        p.setShader(null);p.setStyle(Paint.Style.FILL);
    }
    /** Draw glossy numerals at the optical midpoint of their visible ink. */
    private void premiumLunarNumber(float cx,float cy,float size){
        // Canvas.drawText accepts a baseline, not a visual centre. FontMetrics
        // centres unused ascenders too; ink bounds centre the actual glyphs.
        float baseline=centredInkBaseline(lunarDayText(),cy,size,true);
        p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));
        p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);
        // Ivory-to-gold date numerals, with a subtle keyline like the reference.
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2f);
        p.setColor(withAlpha(Color.rgb(211,153,53),165));
        canvas.drawText(lunarDayText(),cx,baseline+1.3f,p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx,cy-size*.50f,cx,cy+size*.50f,
                Color.rgb(255,255,252),Color.rgb(255,221,144),Shader.TileMode.CLAMP));
        p.setShadowLayer(3.3f,0f,2f,withAlpha(Color.BLACK,194));
        canvas.drawText(lunarDayText(),cx,baseline,p);
        p.clearShadowLayer();p.setShader(null);
    }
    private void glossyHeroNumber(float cx){
        // Compute the midpoint from the ACTUAL glyph bounds of both captions.
        // The old fixed y=85 placed "20" below the visual centre on Xiaomi.
        lunarNumberBetween(cx,lunarYearStem(),22.5f,13f,
                lunarMonthText(),140f,16f,91f,184f);
    }
    /** Emerald-gold inner plates are shared by all seven supplementary designs. */
    private void jewelPlate(float l,float t,float r,float b,float radius){
        panel(l,t,r,b,radius,withAlpha(Color.rgb(4,63,53),
            Math.round(176f*backgroundOpacity/100f)));
        // Jewel plate is opaque enough to keep the oversized lunar numeral
        // legible on the busy wallpaper seen in the user screenshot.
        goldOutline(l+.7f,t+.7f,r-.7f,b-.7f,radius);
    }
    private void lunarDayPlate(float left,float top,float right,float bottom,boolean huge){
        lunarDayPlate(left,top,right,bottom,huge,"ÂM LỊCH");
    }
    private void lunarDayPlate(float left,float top,float right,float bottom,boolean huge,String heading){
        panel(left,top,right,bottom,21,withAlpha(Color.rgb(4,71,56),
            Math.round(189f*backgroundOpacity/100f)));
        goldOutline(left+1,top+1,right-1,bottom-1,20);
        // Quiet radial seal behind the day, independent of fonts/emoji.
        if(backgroundOpacity>0){
            float cy=(top+bottom)/2f;
            float dial=Math.min(right-left,bottom-top)*.39f;
            ring((left+right)/2f,cy,dial,withAlpha(gold,28),.8f);
            ring((left+right)/2f,cy,dial*.83f,withAlpha(gold,23),.7f);
        }
        float cx=(left+right)/2f;
        fittedCenter(heading,cx,top+24,right-left-35f,12f,9f,gold,true);
        lunarNumberBetween(cx,heading,top+24,12,
                lunarMonthText(),bottom-14,huge?15:12,huge?Math.max(88f,Math.min(156f,(bottom-top)*.63f)):69f,right-left);
        txtCenter(lunarMonthText(),cx,bottom-14,huge?15:12,gold,true);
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
    /** Static mascot art for RemoteViews; HTML's gentle motion is kept in WebView.
     * The branch comes ONLY from the Rust-returned dayCanChi string. */
    private void mascotBadge(float cx,float cy,float size){
        final String dayStem=today.optString("dayCanChi","").trim();
        int index=-1;
        for(int i=0;i<ZODIAC_CHI.length;i++){
            if(dayStem.equals(ZODIAC_CHI[i]) || dayStem.endsWith(" "+ZODIAC_CHI[i])){index=i;break;}
        }
        if(index<0)return; // unknown date: no misleading zodiac image
        final String name=ZODIAC_IMG[index];
        Bitmap image;
        synchronized(ZODIAC_CACHE){
            image=ZODIAC_CACHE.get(name);
            if(image==null){
                try(InputStream stream=context.getAssets().open("zodiac/"+name+".webp")){
                    BitmapFactory.Options options=new BitmapFactory.Options();
                    options.inPreferredConfig=Bitmap.Config.ARGB_8888;
                    image=BitmapFactory.decodeStream(stream,null,options);
                    if(image!=null)ZODIAC_CACHE.put(name,image);
                }catch(Exception ex){
                    android.util.Log.w("HyperLichAmWidget","Mascot unavailable: "+name,ex);
                }
            }
        }
        if(image==null)return;
        // Transparent mascot art only: no opaque badge disc, label or border.
        // The renderer already uses a uniform coordinate scale for resizing.
        // Limit the mascot on very short widgets; never grow it over text.
        // Uniform-coordinate scaling follows widget resize without stretching art.
        // Upper cap is large enough for modern 4x2, 4x3 widgets, while a
        // short widget naturally reduces the mascot to protect the date text.
        float wanted=(style.equals("hero")?size:size*1.16f);
        // The caller of the hero card measures collisions in both X and Y;
        // do not cap a tall widget's mascot at the old, fixed 90-unit size.
        float renderSize=Math.min(wanted,Math.max(18f,Math.min(122f,H*.55f)));
        if(H<105f || renderSize<19f)return;
        p.reset();p.setAntiAlias(true);p.setFilterBitmap(true);
        float actualAspect=(float)image.getWidth()/Math.max(1,image.getHeight());
        float halfWidth=renderSize*.5f;
        float halfHeight=renderSize/Math.max(.8f,actualAspect)*.5f;
        canvas.drawBitmap(image,new Rect(0,0,image.getWidth(),image.getHeight()),
            new RectF(cx-halfWidth,cy-halfHeight,cx+halfWidth,cy+halfHeight),p);
    }
    /** Responsive two-column lunar/weather composition.
     *
     * Both sections use the actual launcher height.  Text and mascot stay
     * uniformly scaled by draw(), but their *positions* reflow into the
     * available space instead of drawing a fixed-height panel in its centre.
     * The weather pictogram owns the left half of the weather region and the
     * condition sits directly BELOW it. Temperature and city form the right
     * half; the detailed Gregorian/almanac group is centred under its rule.
     */
    private void heroCard(){
        final float inset=Math.max(9f,Math.min(14f,H*.052f));
        final float plateTop=inset,plateBottom=H-inset;
        final float plateLeft=17f,plateRight=201f,plateCenter=109f;
        panel(plateLeft,plateTop,plateRight,plateBottom,21f,
                withAlpha(Color.rgb(4,80,58),Math.round(198f*backgroundOpacity/100f)));
        goldOutline(plateLeft,plateTop,plateRight,plateBottom,21f);
        if(backgroundOpacity>0){
            final float dialY=(plateTop+plateBottom)*.5f;
            final float dialRadius=Math.min(65f,(plateBottom-plateTop)*.37f);
            ring(plateCenter,dialY,dialRadius*.87f,withAlpha(gold,25),.8f);
            ring(plateCenter,dialY,dialRadius,withAlpha(gold,18),.8f);
        }
        // The header, month and date all belong to the LEFT plate.
        final float headingY=plateTop+16.5f;
        final float monthY=plateBottom-16.5f;
        panel(65f,headingY-10.5f,153f,headingY+3.5f,6f,
                withAlpha(Color.rgb(0,57,50),Math.round(239f*backgroundOpacity/100f)));
        fittedCenter(lunarYearStem(),plateCenter,headingY,83f,13.5f,10f,gold,true);
        lunarNumberBetween(plateCenter,lunarYearStem(),headingY,13.5f,
                lunarMonthText(),monthY,16f,
                Math.min(116f,(plateBottom-plateTop)*.60f),184f);
        txtCenter(lunarMonthText(),plateCenter,monthY,16f,gold,true);

        line(214f,inset+1f,214f,H-inset-1f,withAlpha(gold,192),1.45f);
        // The horizontal rule is a real layout boundary, not a fixed y=65.
        // Up to 276 virtual-height units the complete two-column design
        // expands vertically; beyond that draw() switches to the tall layout.
        // Three distinct, centre-aligned rows above the rule:
        // (1) large weather glyph + temperature, (2) condition + city,
        // (3) CURRENT humidity, today's high/low and today's rain depth.
        // Positions derive from the divider so even a short resize retains
        // proper glyph/label separation without nonuniform bitmap scaling.
        final float weatherRuleY=Math.max(83f,Math.min(118f,H*.46f));
        final float iconX=277f,degreeX=337f;
        final float normalIconScale=Math.max(.85f,Math.min(1.08f,.85f+(H-164f)*.002f));
        // Thunder has a longer lightning glyph: reduce just that pictogram
        // so it cannot touch the condition label at the smallest widget size.
        final int weatherCode=hasWeather()?weather.optInt("code",-1):-1;
        final float iconScale=weatherCode>=95?Math.min(.78f,normalIconScale):normalIconScale;
        final float iconY=weatherRuleY-67f;
        final float degreeY=weatherRuleY-49f;
        final float captionY=weatherRuleY-25f;
        final float measuresY=weatherRuleY-9f;
        weatherIcon(iconX,iconY,iconScale);
        fittedCenter(temp(),degreeX,degreeY,67f,
                Math.min(33f,28f+(H-164f)*.040f),22f,foreground,true);
        fittedCenter(weatherLabel(),iconX,captionY,58f,
                11.8f,9f,secondary,true);
        fittedCenter(city(),degreeX,captionY,58f,12.0f,7.5f,gold,true);
        fittedCenter(todayWeatherMeasures(),307f,measuresY,145f,
                10.0f,8.0f,secondary,true);
        line(230f,weatherRuleY,382f,weatherRuleY,withAlpha(gold,148),1.15f);

        // Five independent baseline bands. This centres the whole lower
        // column on the rule (not left-biased as in the old fixed layout).
        final float contentX=311f,contentWidth=136f;
        final float freeHeight=Math.max(73f,H-11f-weatherRuleY);
        final float labelY=weatherRuleY+freeHeight*.16f;
        final float dateY=weatherRuleY+freeHeight*.42f;
        final float dayY=weatherRuleY+freeHeight*.61f;
        final float monthInfoY=weatherRuleY+freeHeight*.79f;
        final float statusY=weatherRuleY+freeHeight*.965f;
        fittedCenter("DƯƠNG LỊCH",contentX,labelY,contentWidth,11.5f,10f,gold,true);
        fittedCenter(solarDateShort(),contentX,dateY,contentWidth,
                Math.min(21.5f,18.5f+(H-164f)*.036f),16.2f,foreground,true);
        fittedCenter("Ngày: "+stemOrDash(dayStem()),contentX,dayY,contentWidth,
                Math.min(13.4f,11.7f+(H-164f)*.017f),10f,secondary,true);
        fittedCenter("Tháng: "+stemOrDash(monthStem()),contentX,monthInfoY,contentWidth,
                Math.min(12.7f,11.2f+(H-164f)*.015f),9.8f,secondary,true);
        fittedCenter(stemOrDash(today.optString("label",""))+" | Trực "+
                stemOrDash(today.optString("truc","")),contentX,statusY,
                contentWidth,11.7f,9.4f,blue,true);

        // The former X-only clearance pinned the animal to ~40px even when
        // resizing vertically. Measure the ACTUAL number ink rectangle: the
        // animal may grow below the number (Y-separated) OR to its right
        // (X-separated). Month caption always needs right-side clearance.
        final float mascotRight=237f; // facts start at 243: six-unit safety gap
        final float mascotBottom=plateBottom+1f;
        final float numberFont=Math.min(116f,(plateBottom-plateTop)*.60f);
        final Rect headingInk=inkBounds(lunarYearStem(),13.5f,true,false);
        final Rect monthInk=inkBounds(lunarMonthText(),16f,true,false);
        final Rect digitInk=inkBounds(lunarDayText(),numberFont,true,true);
        final float gapTop=headingY+headingInk.bottom;
        final float gapBottom=monthY+monthInk.top;
        final float numberScale=Math.min(1f,Math.min(
                Math.max(1f,gapBottom-gapTop-16f)/Math.max(1f,digitInk.height()),
                170f/Math.max(1f,digitInk.width())));
        final float numeralBottom=(gapTop+gapBottom)*.5f+digitInk.height()*numberScale*.5f;
        final float numeralRight=plateCenter+digitInk.width()*numberScale*.5f;
        final float monthRight=plateCenter+monthInk.width()*.5f;
        // Image assets are all 320x300, drawn with uniform aspect ratio.
        final float maxBelowNumber=Math.max(0f,
                (mascotBottom-numeralBottom-5f)*(320f/300f));
        final float maxRightOfNumber=Math.max(0f,mascotRight-numeralRight-5f);
        final float maxRightOfMonth=Math.max(0f,mascotRight-monthRight-6f);
        final float preferredMascot=Math.min(116f,H*.55f);
        final float mascotSize=Math.max(0f,Math.min(preferredMascot,
                Math.min(maxRightOfMonth,Math.max(maxBelowNumber,maxRightOfNumber))));
        if(mascotSize>=24f){
            final float mascotHeight=mascotSize*300f/320f;
            mascotBadge(mascotRight-mascotSize*.5f,
                    mascotBottom-mascotHeight*.5f,mascotSize);
        }
    }
    private void minimalCard(){
        // Editorial composition: oversized centered numeral, slim vertical divider,
        // generous whitespace and two information rows. No clock or lotus.
        // Decorative header removed: use the full widget height for the lunar date.
        jewelPlate(17,12,173,183,18);
        txtCenter("NGÀY ÂM",95,35,11,gold,true);
        lunarNumberBetween(95,"NGÀY ÂM",35,11,lunarMonthText(),173,13,92,156);
        txtCenter(lunarMonthText(),95,173,13,gold,true);
        line(187,14,187,183,withAlpha(gold,154),1.2f);
        truncate(lunarMonthText(),202,91,177,23,gold,true);
        truncate(lunarYearText(),202,122,174,17,foreground,true);
        truncate("Ngày "+dayStem(),202,148,176,13,secondary,true);
        truncate("Tháng "+monthStem(),202,170,173,12,secondary,false);
        line(19,193,381,193,withAlpha(foreground,82),1);
        truncate(solarLine(),23,214,352,14,foreground,true);
        truncate(goodDay(),23,229,350,11,gold,false);
            mascotBadge(172f,169f,38f);
    }
    private void lunarCard(){
        // Celestial dial: one strong lunar day in a luminous circular medallion.
        // Lunar centrepiece needs no duplicate banner.
        ring(200,100,73,withAlpha(gold,179),1.75f);
        ring(200,100,80,withAlpha(gold,49),1f);
        p.reset();p.setAntiAlias(true);p.setColor(withAlpha(Color.rgb(118,204,166),18));
        canvas.drawCircle(200,100,70,p);
        if(lunar().optInt("day")==15)moonMarker(200,42,7.3f,true);
        else if(lunar().optInt("day")==1)moonMarker(200,42,7.3f,false);
        lunarNumberBelow(200,22f,151f,16f,102f,146f);
        txtCenter(lunarMonthText(),200,151,16,gold,true);
        txtCenter(lunarYearText(),200,184,13,foreground,true);
        panel(18,197,382,235,13,withAlpha(Color.rgb(103,178,156),40));
        txtCenter(solarDateShort()+"  ·  Ngày "+dayStem(),200,213,12.5f,foreground,true);
        txtCenter("Tháng "+monthStem()+"  ·  Trực "+today.optString("truc",""),200,228,10.8f,gold,false);
            mascotBadge(306f,169f,47f);
    }
    private void weatherCard(){
        // A proper weather-and-almanac pair: both columns have bounded content,
        // the right-hand lunar day is emphatically larger than metadata.
        // Current weather and lunar date already identify this composition.
        panel(16,15,191,179,18,withAlpha(Color.rgb(99,174,154),31));
        weatherIcon(50,94,1.00f);
        txt(temp(),91,101,38,foreground,true);
        truncate(city(),29,126,155,14,gold,true);
        truncate(weatherLabel(),29,145,155,12,secondary,false);
        if(hasWeather() && weather.has("max") && weather.has("min"))
            truncate("Cao "+Math.round(weather.optDouble("max"))+"°  ·  Thấp "+
                Math.round(weather.optDouble("min"))+"°",29,163,155,10.5f,secondary,false);
        else truncate("Thời tiết hiện tại",29,163,155,10.5f,muted,false);
        lunarDayPlate(202,15,384,179,false);
        line(18,187,382,187,withAlpha(gold,108),1);
        truncate(lunarYearText()+"  ·  "+solarDateShort(),22,204,354,12,foreground,true);
        truncate("Ngày "+dayStem()+"  ·  "+today.optString("label",""),22,221,354,11.8f,gold,true);
        if(hasWeather()){
            String humidity=weather.has("humidity")?weather.optInt("humidity")+"%":"—";
            String wind=weather.has("wind")?Math.round(weather.optDouble("wind"))+" km/h":"—";
            truncate("Độ ẩm "+humidity+"   ·   Gió "+wind+"   ·   Trực "+today.optString("truc",""),
                22,233,355,10.5f,secondary,false);
        }else truncate("Chưa có dữ liệu thời tiết   ·   Trực "+today.optString("truc",""),
                22,233,355,10.5f,secondary,false);
            mascotBadge(372f,158f,38f);
    }
    private void classicCard(){
        // Vietnamese traditional almanac ornaments, with the SAME jade/glow
        // surface as the reference instead of the former brown background.
        jewelPlate(13,8,387,232,22);
        // Ornate card, without redundant upper caption.
        jewelPlate(25,19,211,186,15);
        txtCenter("NGÀY ÂM",118,78,11.5f,gold,true);
        lunarNumberBetween(118,"NGÀY ÂM",78,11.5f,lunarMonthText(),174,14,85,186);
        txtCenter(lunarMonthText(),118,174,14,gold,true);
        line(226,22,226,186,withAlpha(gold,139),1.2f);
        txt("DƯƠNG LỊCH",242,78,11,gold,true);
        truncate(solarDateShort(),241,107,139,19,foreground,true);
        truncate(lunarYearText(),242,133,136,15,gold,true);
        truncate("Ngày "+dayStem(),242,157,135,12.5f,secondary,true);
        truncate("Tháng "+monthStem(),242,177,135,11.5f,secondary,false);
        line(27,194,374,194,withAlpha(gold,138),1);
        truncate(today.optString("label","")+"  ·  Trực "+today.optString("truc",""),27,212,345,12.5f,foreground,true);
        truncate("Sao "+today.optString("star","")+"  ·  "+goodDay(),27,225,344,10.7f,gold,false);
            mascotBadge(213f,171f,40f);
    }
    private void neonCard(){
        // Moon orbit has a turquoise light ring, ivory-gold date and the same
        // emerald gemstone substrate. It remains visually distinct from classic.
        // Moon-orbit component is self-describing.
        ring(99,104,58,withAlpha(blue,166),2.2f);
        ring(99,104,66,withAlpha(gold,92),1.1f);
        p.reset();p.setAntiAlias(true);p.setColor(withAlpha(blue,20));
        canvas.drawCircle(99,104,55,p);
        lunarNumberBelow(99,57f,165f,13f,77f,140f);
        txtCenter(lunarMonthText(),99,165,13,gold,true);
        jewelPlate(181,18,381,179,17);
        truncate(lunarYearText(),196,84,171,16,gold,true);
        truncate(solarDateShort(),196,109,171,21,foreground,true);
        truncate("Ngày "+dayStem(),197,136,168,12.5f,secondary,true);
        truncate("Tháng "+monthStem(),197,154,168,11.8f,secondary,false);
        truncate(today.optString("label",""),197,171,168,11.2f,blue,true);
        line(20,190,380,190,withAlpha(gold,95),1);
        truncate("TRỰC "+today.optString("truc","")+"    ·    SAO "+today.optString("star",""),22,212,355,12,gold,true);
        truncate(solarLine(),22,229,355,11.5f,foreground,false);
            mascotBadge(177f,174f,34f);
    }
    private void agendaCard(){
        // Event ledger with a framed lunar date and secondary facts above it.
        // The date frame and event ledger start directly at the top.
        lunarDayPlate(18,12,193,212,true);
        line(204,15,204,211,withAlpha(gold,148),1.3f);
        txt("DƯƠNG LỊCH",219,75,11,gold,true);
        truncate(solarDateShort(),219,102,161,21,foreground,true);
        truncate(lunarYearText(),219,126,161,14.5f,gold,true);
        truncate("Ngày "+dayStem(),219,150,162,12,secondary,true);
        truncate("Tháng "+monthStem(),219,170,162,12,secondary,false);
        truncate(today.optString("label","")+" · Trực "+today.optString("truc",""),219,194,161,11,blue,true);
        jewelPlate(17,227,383,354,19);
        txt("SỰ KIỆN TRONG THÁNG",31,250,13,gold,true);
        line(30,258,369,258,withAlpha(gold,77),.8f);
        int shown=0;
        for(int d=1;d<=31 && shown<3;d++)if(eventTitles.containsKey(d)){
            float y=281+shown*26;
            pill(String.valueOf(d),31,y,withAlpha(gold,44),foreground,11);
            truncate(eventTitles.get(d),78,y-1,283,12.5f,foreground,true);
            shown++;
        }
        if(shown==0){
            truncate(today.optString("label","Bình thường"),31,283,333,14,foreground,true);
            truncate(goodDay(),31,309,333,13,gold,true);
            truncate("Sao "+today.optString("star",""),31,335,333,12,secondary,false);
        }
        line(20,367,380,367,withAlpha(foreground,66),1);
        truncate(solarLine(),23,380,352,12,secondary,true);
            mascotBadge(194f,194f,41f);
    }
    private void proCard(){
        // Tall encyclopedia panel; the 20th lunar day remains the primary item.
        // Remove decorative banner; keep functional date labels inside the plate.
        lunarDayPlate(17,12,196,250,true);
        line(206,16,206,250,withAlpha(gold,151),1.3f);
        txt("DƯƠNG LỊCH",220,76,12,gold,true);
        truncate(solarDateShort(),220,104,161,21,foreground,true);
        truncate(lunarYearText(),220,130,163,15,gold,true);
        truncate("Ngày "+dayStem(),220,155,161,13,foreground,true);
        truncate("Tháng "+monthStem(),220,177,161,12.5f,secondary,false);
        truncate(today.optString("label",""),220,204,159,13,blue,true);
        truncate("Trực "+today.optString("truc",""),220,228,160,12,gold,true);
        jewelPlate(18,263,382,348,16);
        truncate(goodDay(),30,286,341,13.3f,foreground,true);
        truncate("Sao "+today.optString("star",""),30,312,340,13,gold,true);
        truncate(today.optString("holiday","").isEmpty()?"Âm lịch Việt Nam":today.optString("holiday",""),
            30,337,340,12,secondary,false);
        line(20,362,380,362,withAlpha(foreground,70),1);
        truncate(solarLine(),22,379,355,12,foreground,true);
            mascotBadge(199f,229f,42f);
    }
    /** Seven LOCAL dates from Open-Meteo, with Rust lunar date above the forecast.
     * Rainfall is in mm (1 mm = 1 L/m2), not mL. No fabricated values offline.
     * 7 columns on a wide launcher; 4 + 3 rows on narrow/tall widgets.
     */
    /** Seven-day weather card with measured vertical bands, not fixed baselines.
     * Each band responds to the exact launcher size and never spills into another.
     * For a narrow tall widget, reflow seven dates into 4+3 or 2+2+2+1.
     * An impossibly short widget suppresses secondary facts instead of overlap.
     */
    private void forecastCard(float widthDp){
        final boolean portrait=widthDp>0f && widthDp<225f && H>205f;
        final int columns=portrait?(H>680f?2:4):7;
        final int rows=(7+columns-1)/columns;
        final float headerBottom=portrait?Math.min(196f,Math.max(102f,H*.29f)):
                Math.min(178f,Math.max(94f,Math.min(H*.45f,H-77f)));
        final float headerHeight=Math.max(88f,headerBottom);
        final float divider=headerHeight+2f;
        jewelPlate(13f,11f,195f,headerHeight-7f,18f);
        // Left: the lunar date stays the dominant calendar figure.  At taller
        // sizes the lunar year also belongs to this half, NOT the weather.
        final boolean detailed=headerHeight>=118f;
        final float headingY=Math.max(22f,headerHeight*.17f);
        final float monthY=headerHeight-(detailed?35f:17f);
        final String yearHeading=lunarYearStem();
        // A small inset plaque interrupts the top plate border, as on the
        // large lunar widget. The Can Chi year remains legible on both themes.
        panel(60f,Math.max(6f,headingY-14f),144f,headingY+4f,7f,
                withAlpha(Color.rgb(3,64,54),Math.round(225f*backgroundOpacity/100f)));
        fittedCenter(yearHeading,102f,headingY,154f,13.2f,9.8f,gold,true);
        lunarNumberBetween(102f,yearHeading,headingY,13.2f,
            lunarMonthText(),monthY,13f,Math.min(82f,headerHeight*.53f),172f);
        txtCenter(lunarMonthText(),102f,monthY,13f,gold,true);
        if(detailed)fittedCenter("Ngày: "+stemOrDash(dayStem()),102f,headerHeight-14f,
                158f,11.2f,9f,secondary,true);
        line(209f,15f,209f,headerHeight-10f,withAlpha(gold,148),1.2f);

        // Right: the weather condition ICON is the hero. Its own vertical
        // band is centred, then condition, temperature and location occupy
        // three non-overlapping caption bands BELOW the icon.
        final float wx=297f;
        final float iconScale=headerHeight>=146f?Math.min(1.55f,headerHeight/104f):
                              Math.max(.67f,Math.min(1.08f,headerHeight/118f));
        final float iconY=headerHeight>=146f?headerHeight*.23f:headerHeight*.24f;
        weatherIcon(wx,iconY,iconScale);
        if(headerHeight>=115f){
            fittedCenter(weatherLabel(),wx,headerHeight*.62f,174f,12.8f,10f,secondary,true);
            fittedCenter(temp(),wx,headerHeight*.81f,174f,30f,19f,foreground,true);
            fittedCenter(city(),wx,headerHeight-12f,174f,12.5f,9f,gold,true);
        }else{
            // The launcher may make this header only 88dp tall: never stack
            // four baseline rows into too little height.
            fittedCenter(weatherLabel(),wx,headerHeight*.64f,174f,11.8f,9f,secondary,true);
            fittedCenter(temp(),wx,headerHeight*.86f,174f,21f,15f,foreground,true);
            // The city is still accessible in the app and larger resize modes.
        }
        line(17f,divider,383f,divider,withAlpha(gold,127),1f);

        final JSONArray daily=weather.optJSONArray("daily");
        final long updated=weather.optLong("updated",0);
        final boolean fresh=updated>0 && System.currentTimeMillis()-updated<18L*3600000L
                && city().equals(weather.optString("city",""));
        final float left=15f,cw=370f/columns;
        final float bottom=H-9f;
        final float rowHeight=Math.max(1f,(bottom-divider)/rows);
        final Calendar local=(Calendar)now.clone();
        local.set(Calendar.HOUR_OF_DAY,12);
        final String[] days={"CN","T2","T3","T4","T5","T6","T7"};
        for(int i=0;i<7;i++){
            final Calendar date=(Calendar)local.clone();date.add(Calendar.DAY_OF_YEAR,i);
            final int col=i%columns,row=i/columns;
            final float boxLeft=left+col*cw, cx=boxLeft+cw*.5f;
            final float y=divider+row*rowHeight;
            final float inset=Math.min(5f,rowHeight*.065f);
            if(i==0)panel(boxLeft+1f,y+inset,boxLeft+cw-1f,y+rowHeight-inset,
                    11f,withAlpha(gold,lightGlass?25:34));
            String iso=String.format(Locale.ROOT,"%04d-%02d-%02d",date.get(Calendar.YEAR),
                    date.get(Calendar.MONTH)+1,date.get(Calendar.DAY_OF_MONTH));
            JSONObject d=null;
            if(fresh && daily!=null){
                for(int j=0;j<daily.length();j++){
                    JSONObject candidate=daily.optJSONObject(j);
                    if(candidate!=null && iso.equals(candidate.optString("date"))){d=candidate;break;}
                }
            }
            int code=d==null?-1:d.optInt("code",-1);
            float scale=Math.min(1.15f,Math.max(.66f,rowHeight/126f));
            // Allocate rows from the actual card height; avoid the previous fixed
            // +79/+97 baselines that overlapped when short and left a big blank when tall.
            float dayY=y+rowHeight*.14f;
            final float dayIconY=y+rowHeight*(rowHeight<118f?.38f:.31f);
            float tempValueY=y+rowHeight*(rowHeight<118f?.66f:.52f);
            float humidityY=y+rowHeight*(rowHeight<118f?.84f:.71f);
            float rainY=y+rowHeight*.87f;
            fittedCenter(days[date.get(Calendar.DAY_OF_WEEK)-1],cx,dayY,cw-8f,
                11.6f*scale,8.5f,i==0?gold:secondary,true);
            if(rowHeight>=76f){
                if(code>=0)weatherIconCode(cx,dayIconY,.46f*scale,code,1);
                else fittedCenter("—",cx,dayIconY+4f,cw-7f,16f*scale,10f,muted,true);
            }
            String hi=d!=null&&d.has("max")?Math.round(d.optDouble("max"))+"°":"—";
            String lo=d!=null&&d.has("min")?Math.round(d.optDouble("min"))+"°":"—";
            if(rowHeight>=46f)fittedCenter(hi+"/"+lo,cx,tempValueY,cw-5f,11.5f*scale,8.5f,foreground,true);
            if(rowHeight>=87f){
                String hum=d!=null&&d.has("humidity")?Math.round(d.optDouble("humidity"))+"%":"—";
                fittedCenter(hum,cx,humidityY,cw-5f,10f*scale,8f,secondary,false);
            }
            if(rowHeight>=118f){
                // Precipitation depth is mm, not mL. No redundant labels.
                String rain=d!=null&&d.has("rain")?String.format(Locale.ROOT,"%.1fmm",d.optDouble("rain")):"—";
                fittedCenter(rain,cx,rainY,cw-5f,9.8f*scale,8f,blue,true);
            }
        }
        // Expand the mascot INTO the empty right edge of the lunar plate.
        // The ink starts beyond the date/day caption, and ends before the
        // weather facts begin. Its feet remain ABOVE the forecast divider.
        // As the header shrinks, the mascot shrinks too (never distort image).
        if(headerHeight>=120f){
            float mascotSize=Math.min(69f,headerHeight*.42f);
            mascotBadge(194f,headerHeight-43f,mascotSize);
        }
    }
    /** Fit forecast values to a single column without cropping adjacent dates. */
    private void fittedCenter(String value,float cx,float baseline,float width,
                              float wanted,float minimum,int color,boolean bold){
        p.reset();p.setAntiAlias(true);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        p.setTextSize(wanted);
        float textWidth=p.measureText(value);
        float size=Math.min(wanted,wanted*width/Math.max(1f,textWidth));
        // On extreme launcher sizes a dash is preferable to illegible text.
        if(size<minimum){
            if(textWidth*minimum/wanted>width){value="—";size=minimum;}
            else size=minimum;
        }
        txtCenter(value,cx,baseline,size,color,bold);
    }
    /** Seven columns fill the *actual* launcher height, not a centred 170px scene.
     * Header, calendar and Can Chi footer each own independent proportional bands;
     * all text uses the original uniform canvas scale (never stretched separately).
     */
    private void weekCard(){
        // Keep the title and weather at the top edge, also on very tall resizes.
        final float headerRuleY=Math.max(42f,Math.min(53f,H*.17f));
        // Centre the VISIBLE title ink between the inside upper edge and the
        // dividing line. A drawText baseline is not a visual centre: this
        // recalculation stays correct when HyperOS changes widget height.
        final float titleSize=Math.min(17f,15.3f+Math.max(0f,H-180f)*.006f);
        final float titleCenterY=(9f+headerRuleY)*.5f;
        txt("TUẦN NÀY",18f,
                centredInkBaseline("TUẦN NÀY",titleCenterY,titleSize,false),
                titleSize,foreground,true);
        compactWeatherPill(259f,Math.max(7f,headerRuleY-33f),382f,headerRuleY-6f);
        line(18f,headerRuleY,382f,headerRuleY,withAlpha(gold,118),.8f);
        // Footer must reach toward the lower edge as the widget grows.
        final float footerRuleY=H-Math.max(37f,Math.min(63f,H*.20f));
        final float gridTop=headerRuleY+7f;
        final float gridBottom=footerRuleY-7f;
        final float gridHeight=Math.max(1f,gridBottom-gridTop);
        final float weekdayY=gridTop+gridHeight*.15f;
        final float numberY=gridTop+gridHeight*.54f;
        final float lunarY=gridTop+gridHeight*.78f;
        final float markerY=gridTop+gridHeight*.91f;
        final float daySize=Math.min(35f,Math.max(20f,gridHeight*.32f));
        final float lunarSize=Math.min(13f,Math.max(9.5f,gridHeight*.11f));
        final float weekdaySize=Math.min(14f,Math.max(10.5f,gridHeight*.105f));
        Calendar start=(Calendar)now.clone();
        start.add(Calendar.DAY_OF_YEAR,-(start.get(Calendar.DAY_OF_WEEK)+5)%7);
        final float gridLeft=18f,gridRight=382f,colWidth=(gridRight-gridLeft)/7f;
        for(int i=0;i<7;i++){
            float centerX=gridLeft+(i+.5f)*colWidth;
            Calendar c=(Calendar)start.clone();c.add(Calendar.DAY_OF_YEAR,i);
            int yy=c.get(Calendar.YEAR),mm=c.get(Calendar.MONTH)+1,dd=c.get(Calendar.DAY_OF_MONTH);
            JSONObject o=readDay(yy,mm,dd),l=o.optJSONObject("lunar");
            boolean todayDate=yy==solarY&&mm==solarM&&dd==solarD;
            if(todayDate)todayHighlight(centerX,gridTop-2f,gridBottom+3f,colWidth-9f);
            int ink=i==6?red:i==5?blue:foreground;
            txtCenter(WEEK[i],centerX,weekdayY,weekdaySize,i==6?red:i==5?blue:secondary,true);
            txtCenter(String.valueOf(dd),centerX,numberY,daySize,ink,true);
            if(l!=null){
                fittedCenter(l.optInt("day")+"/"+l.optInt("month"),centerX,lunarY,
                        colWidth-7f,lunarSize,8.8f,secondary,false);
                if(l.optInt("day")==15)moonMarker(centerX-5f,markerY,4.5f,true);
                if(l.optInt("day")==1)moonMarker(centerX-5f,markerY,4.5f,false);
            }
            if(o.optString("holiday","").length()>0 ||
                (yy==year&&mm==month&&eventCounts.containsKey(dd)))
                dot(centerX+7f,markerY,3.2f,red);
        }
        line(18f,footerRuleY,382f,footerRuleY,withAlpha(foreground,65),1f);
        final float footerTextY=footerRuleY+(H-footerRuleY)*.61f;
        fittedCenter(weekCanChiFooter(),200f,footerTextY,362f,
                Math.min(16f,13.4f+Math.max(0f,H-180f)*.009f),10.6f,foreground,true);
    }
    /** A fixed-width weather pill; icon, temperature and city share one baseline. */
    private void compactWeatherPill(float l,float t,float r,float b){
        panel(l,t,r,b,14,withAlpha(Color.rgb(51,109,97),135));
        weatherIcon(l+19,(t+b)/2f-1,.63f);
        truncate(temp()+" "+city(),l+39,t+18.5f,r-l-44,10.8f,foreground,true);
    }
    private void statusPill(float l,float t,float r,float b){
        panel(l,t,r,b,10,withAlpha(gold,42));
        String text=today.optString("holiday","").isEmpty()?today.optString("label","Bình thường"):
            today.optString("holiday","");
        truncate(text,l+8,b-5,Math.max(20,r-l-16),10.4f,gold,true);
    }
    private JSONObject readDay(int y,int m,int d){
        String key=y+"-"+m+"-"+d;
        JSONObject cached=cachedDays.get(key);
        if(cached!=null)return cached;
        JSONObject result;
        try{result=new JSONObject(NativeCalendar.dayJson(y,m,d));}
        catch(Exception | LinkageError ex){result=new JSONObject();}
        cachedDays.put(key,result);
        return result;
    }
    /** A lightly filled and outlined cell, matching the WebView widget preview. */
    private void todayHighlight(float centerX,float top,float bottom,float width){
        RectF bounds=new RectF(centerX-width/2f,top,centerX+width/2f,bottom);
        p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.FILL);
        p.setColor(withAlpha(Color.rgb(25,124,97),175));canvas.drawRoundRect(bounds,10,10,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.1f);
        p.setColor(withAlpha(Color.rgb(255,201,96),92));canvas.drawRoundRect(bounds,10,10,p);
        p.setStrokeWidth(1.7f);
        p.setColor(withAlpha(Color.rgb(255,232,154),250));canvas.drawRoundRect(bounds,10,10,p);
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
        // Layout from actual number of visible weeks (4, 5 or 6). The weekday
        // separator sits BELOW the weekday labels, NEVER across the first dates.
        txt(String.format(Locale.ROOT,"%02d / %04d",month,year),18f,35f,26f,foreground,true);
        final float gridLeft=17f, gridRight=383f;
        final float columnWidth=(gridRight-gridLeft)/7f;
        final float weekdayBaseline=62f, separatorY=72f, gridStart=80f;
        for(int i=0;i<7;i++){
            int cc=i==6?red:i==5?blue:secondary;
            txtCenter(WEEK[i],gridLeft+(i+.5f)*columnWidth,weekdayBaseline,12f,cc,true);
        }
        line(18f,separatorY,382f,separatorY,withAlpha(foreground,85),.9f);
        JSONArray days=cachedMonth;
        if(days==null){
            try{days=new JSONArray(NativeCalendar.monthJson(year,month));}
            catch(Exception | LinkageError ex){days=new JSONArray();}
            cachedMonth=days;
        }
        Calendar first=(Calendar)now.clone();
        first.clear();first.set(year,month-1,1,12,0,0);
        int offset=(first.get(Calendar.DAY_OF_WEEK)+5)%7;
        // Use all of the available vertical room, without pushing a six-week
        // month into the lunar Can Chi footer. This eliminates the empty band
        // after a four- or five-week month.
        final int weeks=Math.max(1,Math.min(6,(offset+days.length()+6)/7));
        final float footerDivider=H-32f;
        final float gridEnd=footerDivider-4f;
        final float rowH=Math.max(1f,(gridEnd-gridStart)/weeks);
        for(int day=1;day<=days.length();day++){
            JSONObject item=days.optJSONObject(day-1);if(item==null)continue;
            JSONObject moon=item.optJSONObject("lunar");if(moon==null)continue;
            int index=offset+day-1,col=index%7,row=index/7;
            float centerX=gridLeft+(col+.5f)*columnWidth;
            float rowTop=gridStart+row*rowH;
            final float solarBase=rowTop+rowH*.50f;
            final float lunarBase=solarBase+Math.min(16f,rowH*.38f);
            boolean current=solarY==year&&solarM==month&&solarD==day;
            if(current)todayHighlight(centerX,rowTop+1.2f,rowTop+rowH-1.2f,columnWidth-7f);
            int ink=col==6?red:col==5?blue:foreground;
            // Keep both baselines legible in a short six-week resize, without
            // compressing the entire 400-unit canvas into a smaller width.
            float dateSize=Math.min(current?17f:16f,rowH*.48f);
            float lunarSize=Math.min(9.8f,rowH*.34f);
            centerTextInBox(String.valueOf(day),centerX,solarBase,dateSize,ink,true);
            String small=moon.optInt("day")==1?"1/"+moon.optInt("month"):
                    String.valueOf(moon.optInt("day"));
            txtCenter(small,centerX,lunarBase,lunarSize,current?foreground:muted,current);
            if(moon.optInt("day")==15)moonMarker(centerX+columnWidth*.31f,solarBase-10f,4.6f,true);
            else if(moon.optInt("day")==1)moonMarker(centerX+columnWidth*.31f,solarBase-10f,4.6f,false);
            if(eventCounts.containsKey(day)||!item.optString("holiday","").isEmpty())
                dot(centerX+columnWidth*.30f,rowTop+rowH-5f,2.6f,red);
        }
        // One compact information line replaces the event/full/new-moon legend.
        // Fit the entire day/month/year Can Chi text into the full widget width.
        line(18f,footerDivider,382f,footerDivider,withAlpha(foreground,75),.9f);
        fittedCenter(monthCanChiFooter(),200f,H-12f,362f,12.6f,9.3f,foreground,true);
    }
    
}
