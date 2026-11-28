package com.hyperlicham.app;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;

/** Delivers only user-scheduled calendar reminders, never opens UI in background. */
public class ReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL="hyper_lich_reminder_v2";
    @Override public void onReceive(Context context,Intent intent) {
        if(!"com.hyperlicham.app.REMIND".equals(intent.getAction()))return;
        if(Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        NotificationManager mgr=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        if(mgr==null)return;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(CHANNEL,"🌙 Nhắc sự kiện & lịch âm",NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Sự kiện cá nhân, mùng 1 và ngày rằm");
            mgr.createNotificationChannel(channel);
        }
        Intent open=new Intent(context,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String text=intent.getStringExtra("text");if(text==null||text.trim().isEmpty())return;
        String heading=intent.getStringExtra("heading");
        String subtitle=intent.getStringExtra("subtitle");
        if(heading==null||heading.isEmpty())heading="🌙 Hyper Lịch Âm · Nhắc lịch";
        if(subtitle==null)subtitle="";
        Bitmap large=BitmapFactory.decodeResource(context.getResources(),R.mipmap.ic_launcher);
        NotificationCompat.Builder builder=new NotificationCompat.Builder(context,CHANNEL)
            .setSmallIcon(R.drawable.ic_notification).setLargeIcon(large)
            .setColor(Color.rgb(18,111,96)).setColorized(false)
            .setContentTitle(heading).setSubText(subtitle)
            .setContentText(text.replace('\n',' '))
            .setStyle(new NotificationCompat.BigTextStyle().bigText(text).setSummaryText(subtitle))
            .setCategory(NotificationCompat.CATEGORY_REMINDER).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(pi).setAutoCancel(true).setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        mgr.notify(intent.getIntExtra("notificationId",1),builder.build());
    }
}
