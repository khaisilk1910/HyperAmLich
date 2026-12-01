package com.hyperlicham.app;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.appwidget.AppWidgetManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.widget.FrameLayout;
import android.view.ViewGroup;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.Toast;
import android.view.Gravity;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.View;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** WebView UI is a tightly sandboxed local surface. Calendar math runs in native Rust. */
public final class MainActivity extends Activity {
    static final int IMPORT=4103, EXPORT=4104, NOTIF=4105;
    private WebView view;
    private FrameLayout rootLayout;
    private static final String HOST="appassets.androidplatform.net";
    private static final String START="https://"+HOST+"/assets/index.html";
    private String pendingExport="";

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(Build.VERSION.SDK_INT>=35){
            // Transparent system bars are enforced in recent Android. Use white
            // status icons over the root's dark safe-area background.
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
            getWindow().getDecorView().setSystemUiVisibility(0);
        }else{
            getWindow().setStatusBarColor(Color.rgb(4,19,22));
            getWindow().setNavigationBarColor(Color.rgb(4,19,22));
            getWindow().getDecorView().setSystemUiVisibility(0);
        }
        // Check the Rust/JNI libraries before creating a screen that calls the bridge.
        // An absent ABI or a loader error must show a useful diagnostic, not a blank UI.
        try {
            String probe=NativeCalendar.dayJson(2024,2,10);
            if(probe==null || !probe.contains("\"lunar\"")){
                throw new IllegalStateException("Rust calendar probe returned invalid data");
            }
        }catch(RuntimeException | LinkageError ex){
            Log.e("HyperLichAm", "Native startup preflight failed", ex);
            showStartupError(ex);
            return;
        }
        try {
            view=new WebView(this);
        }catch(RuntimeException | LinkageError ex){
            Log.e("HyperLichAm", "Android WebView creation failed", ex);
            showStartupError(ex);
            return;
        }
        view.setBackgroundColor(Color.rgb(4,19,22));
        // FrameLayout *margins*, not WebView padding: Android 15+ / HyperOS
        // edge-to-edge may render the HTML viewport into WebView's padding area.
        // Insets are applied once to all tabs, modals and the bottom navigation.
        rootLayout=new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.rgb(13,26,25));
        rootLayout.addView(view,new FrameLayout.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=30){
            rootLayout.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets status=insets.getInsets(WindowInsets.Type.statusBars()|WindowInsets.Type.displayCutout());
                android.graphics.Insets nav=insets.getInsets(WindowInsets.Type.navigationBars());
                FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)view.getLayoutParams();
                int top=Math.max(status.top,0),bottom=Math.max(nav.bottom,0);
                if(lp.topMargin!=top||lp.bottomMargin!=bottom||lp.leftMargin!=status.left||lp.rightMargin!=status.right){
                    lp.setMargins(status.left,top,status.right,bottom);
                    view.setLayoutParams(lp);
                }
                return WindowInsets.CONSUMED;
            });
        }
        WebSettings s=view.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);
        view.setWebChromeClient(new WebChromeClient());
        view.setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
                Uri u=req.getUrl();if(!"https".equals(u.getScheme())||!HOST.equals(u.getHost()))return blocked();
                String path=u.getPath();
                if(path==null||!path.startsWith("/assets/")||path.contains(".."))return blocked();
                try{
                    String local=path.substring(8);InputStream in=getAssets().open(local);
                    String mime=local.endsWith(".css")?"text/css":local.endsWith(".js")?"text/javascript":
                               local.endsWith(".svg")?"image/svg+xml":local.endsWith(".png")?"image/png":"text/html";
                    return new WebResourceResponse(mime,"UTF-8",in);
                }catch(Exception ignored){return blocked();}
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                Uri u=req.getUrl();return !("https".equals(u.getScheme())&&HOST.equals(u.getHost())&&u.getPath().startsWith("/assets/"));
            }
            private WebResourceResponse blocked(){return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));}
        });
        view.addJavascriptInterface(new JsApi(),"AndroidApp");
        setContentView(rootLayout);
        if(Build.VERSION.SDK_INT>=30)rootLayout.requestApplyInsets();
        view.loadUrl(START);
        // Never run Android scheduling services on the first UI frame. Some
        // OEM firmwares reject JobScheduler calls; logging is better than a crash.
        Context app=getApplicationContext();
        new Thread(()->{
            try {BackgroundJobs.schedule(app);}
            catch(RuntimeException | LinkageError ex){Log.e("HyperLichAm", "Background startup jobs failed", ex);}
            try {ReminderScheduler.reschedule(app);}
            catch(RuntimeException | LinkageError ex){Log.e("HyperLichAm", "Reminders startup failed", ex);}
        },"hyper-startup").start();
        WeatherJobService.fetchAsync(app);
    }

    /** Diagnostic is readable on-device without requiring adb or a PC. */
    private void showStartupError(Throwable error){
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        int inset=(int)(24*getResources().getDisplayMetrics().density);
        layout.setPadding(inset,inset,inset,inset);
        layout.setBackgroundColor(Color.rgb(246,249,247));
        TextView title=new TextView(this);
        title.setText("Hyper Lịch Âm chưa thể khởi động");
        title.setTextSize(22);title.setTextColor(Color.rgb(22,75,64));
        title.setGravity(Gravity.CENTER);
        layout.addView(title);
        TextView summary=new TextView(this);
        summary.setText("Không nạp được lõi Rust/JNI. Bấm Sao chép lỗi để gửi thông báo chi tiết.");
        summary.setTextSize(15);summary.setTextColor(Color.rgb(65,82,77));
        summary.setGravity(Gravity.CENTER);
        summary.setPadding(0,inset/2,0,inset/2);
        layout.addView(summary);

        final String details=startupErrorDetails(error);
        TextView diagnostics=new TextView(this);
        diagnostics.setText(details);
        diagnostics.setTextSize(12);
        diagnostics.setTextColor(Color.rgb(52,65,62));
        diagnostics.setTextIsSelectable(true);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(diagnostics);
        layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));

        Button copy=new Button(this);
        copy.setText("Sao chép chi tiết lỗi");
        copy.setOnClickListener(v->{
            ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(cm!=null){
                cm.setPrimaryClip(ClipData.newPlainText("Hyper Lịch Âm startup",details));
                Toast.makeText(this,"Đã sao chép lỗi",Toast.LENGTH_SHORT).show();
            }
        });
        layout.addView(copy);
        setContentView(layout);
    }

    private String startupErrorDetails(Throwable error){
        StringBuilder out=new StringBuilder();
        out.append("Hyper Lịch Âm 0.6.0\n");
        out.append("Android API ").append(Build.VERSION.SDK_INT)
            .append(" (Android ").append(Build.VERSION.RELEASE).append(")\n");
        out.append("ABI: ").append(java.util.Arrays.toString(Build.SUPPORTED_ABIS)).append("\n");
        // Show the native library directory rather than guessing which ABI is used.
        out.append("nativeLibraryDir: ").append(getApplicationInfo().nativeLibraryDir).append("\n");
        Throwable current=error;
        for(int i=0;i<5 && current!=null;i++,current=current.getCause()){
            out.append("\n").append(current.getClass().getName()).append(": ")
                .append(String.valueOf(current.getMessage())).append("\n");
        }
        return out.toString();
    }

    @Override public void onResume(){super.onResume();
        if(view!=null)view.evaluateJavascript("window.hyperAppResumed&&window.hyperAppResumed()",null);}
    @Override public void onBackPressed(){
        if(view!=null){view.evaluateJavascript("window.hyperBack&&window.hyperBack()",null);}
        else super.onBackPressed();
    }
    @Override public void onDestroy(){if(view!=null){view.removeJavascriptInterface("AndroidApp");view.destroy();view=null;}super.onDestroy();}
    private void js(String call){runOnUiThread(()->{if(view!=null)view.evaluateJavascript(call,null);});}
    private static String readFully(InputStream in) throws Exception{
        ByteArrayOutputStream output=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
        while((n=in.read(b))!=-1){if(output.size()+n>524288)throw new IllegalArgumentException("Tệp quá lớn");output.write(b,0,n);}
        return output.toString(StandardCharsets.UTF_8.name());
    }
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(code!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try {
            if(request==EXPORT){try(OutputStream out=getContentResolver().openOutputStream(uri)){
                if(out==null)throw new IllegalStateException("Không mở được tệp");
                out.write(pendingExport.getBytes(StandardCharsets.UTF_8));
            }js("window.hyperNativeMessage&&window.hyperNativeMessage('Đã xuất dữ liệu thành công')");}
            else if(request==IMPORT){try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null)throw new IllegalStateException("Không đọc được tệp");
                String json=readFully(in);
                JSONObject candidate=new JSONObject(json);
                if(candidate.optJSONArray("events")==null && candidate.optJSONArray("ev")==null)throw new IllegalArgumentException("Không đúng định dạng sao lưu");
                js("window.hyperImportData&&window.hyperImportData("+JSONObject.quote(json)+")");
            }}
        }catch(Exception e){js("window.hyperNativeMessage&&window.hyperNativeMessage('Không thể xử lý tệp')");}
    }
    private final class JsApi {
        @JavascriptInterface public String day(int y,int m,int d){return NativeCalendar.dayJson(y,m,d);}
        @JavascriptInterface public String month(int y,int m){return NativeCalendar.monthJson(y,m);}
        @JavascriptInterface public String convert(int d,int m,int y,int leap){return NativeCalendar.convertJson(d,m,y,leap);}
        @JavascriptInterface public String range(int y,int m,int d,int count){return NativeCalendar.rangeJson(y,m,d,count);}
        @JavascriptInterface public String loadState(){return getSharedPreferences("hyper",MODE_PRIVATE).getString("state","{\"version\":2,\"events\":[],\"cfg\":{}}");}
        @JavascriptInterface public String normalizeState(String json){
            if(json==null || json.getBytes(StandardCharsets.UTF_8).length>262144)
                return "{\"ok\":false,\"error\":\"Dữ liệu quá lớn\"}";
            return NativeCalendar.normalizeStateJson(json);
        }
        @JavascriptInterface public String schedulePreview(String json,int y,int m,int d,int days){
            if(json==null || json.getBytes(StandardCharsets.UTF_8).length>262144)
                return "{\"ok\":false,\"error\":\"Dữ liệu quá lớn\"}";
            return NativeCalendar.scheduleJson(json,y,m,d,days);
        }
        @JavascriptInterface public String saveState(String json){
            if(json==null||json.getBytes(StandardCharsets.UTF_8).length>262144)return "Dữ liệu quá lớn";
            try{
                JSONObject response=new JSONObject(NativeCalendar.normalizeStateJson(json));
                if(!response.optBoolean("ok"))return response.optString("error","Dữ liệu không hợp lệ");
                JSONObject canonical=response.getJSONObject("state");
                getSharedPreferences("hyper",MODE_PRIVATE).edit().putString("state",canonical.toString()).apply();
                new Thread(()->ReminderScheduler.reschedule(getApplicationContext()),"hyper-save").start();
                TodayWidgetProvider.updateAll(getApplicationContext());
                return "ok";
            }catch(Exception ex){return "Dữ liệu không hợp lệ";}
        }
        @JavascriptInterface public String permissions(){
            boolean notifications=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
            return "{\"notifications\":"+notifications+",\"exact\":"+ReminderScheduler.preciseAvailable(MainActivity.this)+"}";
        }
        @JavascriptInterface public void requestNotifications(){
            if(Build.VERSION.SDK_INT>=33){runOnUiThread(()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIF));}
            else js("window.hyperAppResumed&&window.hyperAppResumed()");
        }
        @JavascriptInterface public void requestExactAlarm(){
            if(Build.VERSION.SDK_INT>=31&&!ReminderScheduler.preciseAvailable(MainActivity.this)){
                runOnUiThread(()->{
                    try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}
                    catch(Exception ignored){openAppSettings();}
                });
            }
        }
        @JavascriptInterface public void openAppSettings(){runOnUiThread(()->MainActivity.this.openAppSettings());}
        @JavascriptInterface public void pinWidget(){runOnUiThread(()->{
            try{
                if(Build.VERSION.SDK_INT<26){showWidgetGuide();return;}
                AppWidgetManager manager=AppWidgetManager.getInstance(MainActivity.this);
                if(manager==null || !manager.isRequestPinAppWidgetSupported()){
                    showWidgetGuide();return;
                }
                String selected="hero";
                try {
                    JSONObject state=new JSONObject(getSharedPreferences("hyper",MODE_PRIVATE).getString("state","{}"));
                    JSONObject cfg=state.optJSONObject("cfg");
                    if(cfg!=null)selected=cfg.optString("widgetStyle","hero");
                }catch(Exception ex){Log.w("HyperLichAm","Widget style unavailable; using hero",ex);}
                ComponentName provider=new ComponentName(MainActivity.this,WidgetCatalog.classForStyle(selected));
                Intent callback=new Intent(MainActivity.this,WidgetPinReceiver.class);
                callback.setAction("com.hyperlicham.app.WIDGET_PIN_SUCCESS");
                int flags=PendingIntent.FLAG_UPDATE_CURRENT;
                if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
                PendingIntent success=PendingIntent.getBroadcast(MainActivity.this,
                    54011+WidgetCatalog.indexOfStyle(selected),callback,flags);
                boolean accepted=manager.requestPinAppWidget(provider,null,success);
                if(accepted)js("window.hyperNativeMessage&&window.hyperNativeMessage('Đã gửi mẫu widget đã chọn tới màn hình chính. Hãy xác nhận trong HyperOS nếu được hỏi.')");
                else showWidgetGuide();
            }catch(RuntimeException ex){
                Log.w("HyperLichAm","Launcher cannot pin widget",ex);
                showWidgetGuide();
            }
        });}
        @JavascriptInterface public void applyWidgetStyles(){
            Context app=getApplicationContext();
            new Thread(()->TodayWidgetProvider.applySettingsToAll(app),"hyper-widget-style").start();
        }
        @JavascriptInterface public void setAppTheme(boolean light){
            // Only affects decoration/system bars; all app content stays in WebView.
            runOnUiThread(()->{
                int bg=light?Color.rgb(190,228,216):Color.rgb(6,31,38);
                if(rootLayout!=null)rootLayout.setBackgroundColor(bg);
                if(view!=null)view.setBackgroundColor(bg);
                if(Build.VERSION.SDK_INT<35){
                    getWindow().setStatusBarColor(bg);
                    getWindow().setNavigationBarColor(bg);
                }
                if(Build.VERSION.SDK_INT>=30){
                    WindowInsetsController controller=getWindow().getInsetsController();
                    if(controller!=null){
                        int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                |WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                        controller.setSystemBarsAppearance(light?flags:0,flags);
                    }
                }else{
                    int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    getWindow().getDecorView().setSystemUiVisibility(light?flags:0);
                }
            });
        }
        /** Preview is rendered by the exact same Canvas painter as home-screen widgets.
         * Size is bounded; no WebView CSS approximation or untrusted image input.
         */
        @JavascriptInterface public String widgetPreview(String style,int widthDp,int heightDp,int year,int month){
            if(!"hero".equals(style) && !"month".equals(style) &&
               !"agenda".equals(style) && !"lunar".equals(style) &&
               !"minimal".equals(style) && !"weather".equals(style) &&
               !"classic".equals(style) && !"neon".equals(style) &&
               !"week".equals(style) && !"month_pro".equals(style) &&
               !"forecast".equals(style))return "";
            if(widthDp<150||widthDp>480||heightDp<110||heightDp>530 ||
               year<1900||year>2100||month<1||month>12)return "";
            try{
                Context ctx=getApplicationContext();
                JSONObject state=new JSONObject(getSharedPreferences("hyper",MODE_PRIVATE).getString("state","{}"));
                JSONObject cfg=state.optJSONObject("cfg");
                if(cfg==null)cfg=new JSONObject();
                JSONObject adjusted=new JSONObject(cfg.toString());
                adjusted.put("widgetStyle",style);
                JSONObject weather=new JSONObject(getSharedPreferences("hyper",MODE_PRIVATE).getString("weather","{}"));
                java.util.Calendar n=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                JSONObject today=new JSONObject(NativeCalendar.dayJson(n.get(java.util.Calendar.YEAR),
                    n.get(java.util.Calendar.MONTH)+1,n.get(java.util.Calendar.DAY_OF_MONTH)));
                WidgetArtwork art=new WidgetArtwork(ctx,adjusted,today,weather,state,-1,year,month);
                int width=Math.min(520,widthDp);
                int height=Math.round(width*(heightDp/(float)widthDp));
                Bitmap bitmap=art.draw(width,height,widthDp,heightDp);
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream(102400);
                try{
                    if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))return "";
                    if(out.size()>650000)return "";
                    return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
                }finally{bitmap.recycle();}
            }catch(Exception | LinkageError ex){Log.w("HyperLichAm","Native widget preview failed",ex);return "";}
        }
        @JavascriptInterface public String weather(){return getSharedPreferences("hyper",MODE_PRIVATE).getString("weather","{}");}
        @JavascriptInterface public void refreshWeather(){WeatherJobService.fetchAsync(MainActivity.this);}
        @JavascriptInterface public void exportData(String json){
            if(json==null||json.length()>262144)return;
            pendingExport=json;
            runOnUiThread(()->{
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.setType("application/json");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.putExtra(Intent.EXTRA_TITLE,"hyper-lich-am-backup.json");startActivityForResult(intent,EXPORT);
            });
        }
        @JavascriptInterface public void importData(){runOnUiThread(()->{
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("application/json");
            intent.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(intent,IMPORT);
        });}
    }
    private void showWidgetGuide(){
        if(isFinishing() || isDestroyed())return;
        new AlertDialog.Builder(this)
          .setTitle("Thêm widget vào màn hình chính")
          .setMessage("Launcher Xiaomi/HyperOS hiện không nhận yêu cầu thêm widget tự động. " +
              "Hãy về màn hình chính, chạm giữ vùng trống → Widget (Tiện ích) → " +
              "ứng dụng Hyper Lịch Âm → kéo widget vào vị trí muốn đặt. " +
              "Danh sách sẽ có 11 mẫu widget riêng biệt, mỗi mẫu có ảnh xem trước. " +
              "Bạn cũng có thể thay đổi màu trong ứng dụng và nhấn ‘Áp dụng màu cho các widget đã cài’.")
          .setPositiveButton("Về màn hình chính",(dialog,which)->{
              try{Intent home=new Intent(Intent.ACTION_MAIN);
                  home.addCategory(Intent.CATEGORY_HOME);home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                  startActivity(home);}catch(RuntimeException ignored){}
          }).setNegativeButton("Đóng",null).show();
    }
    private void openAppSettings(){
        try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
        catch(Exception ignored){}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(request,permissions,grants);
        if(request==NOTIF){new Thread(()->ReminderScheduler.reschedule(getApplicationContext()),"hyper-permission").start();
           js("window.hyperAppResumed&&window.hyperAppResumed()");}
    }
}
