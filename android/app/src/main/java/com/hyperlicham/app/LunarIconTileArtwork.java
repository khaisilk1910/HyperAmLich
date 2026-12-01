package com.hyperlicham.app;

import android.content.Context;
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
import android.util.Log;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.Locale;

/** A normal 1x1 Android WIDGET bitmap renderer, not an app icon or shortcut. */
public final class LunarIconTileArtwork {
    private static final String TAG="HyperLunarTile";
    private static final String[] ANIMALS={"ty","suu","dan","mao","thin","tysnake","ngo","mui","than","dau","tuat","hoi"};
    private static final String[] CHI={"Tý","Sửu","Dần","Mão","Thìn","Tỵ","Ngọ","Mùi","Thân","Dậu","Tuất","Hợi"};
    private LunarIconTileArtwork() {}
    static String style(Context ctx){
        // Preserve appearance of previously pinned 1x1 widgets.
        String value=ctx.getSharedPreferences("hyper-lunar-icon",Context.MODE_PRIVATE).getString("style","jade");
        return "ivory".equals(value)?"ivory":"jade";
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
