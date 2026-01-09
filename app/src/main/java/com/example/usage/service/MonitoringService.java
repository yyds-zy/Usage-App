package com.example.usage.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.usage.R;
import com.example.usage.database.AppUsageDatabase;
import com.example.usage.entity.AppUsage;
import com.example.usage.manager.DatabaseManager;
import com.example.usage.manager.FloatingWindowManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

public class MonitoringService extends Service {

    private static final String CHANNEL_ID = "monitoring_service_channel";
    private static final int NOTIFICATION_ID = 1;
    private static final long CHECK_INTERVAL = 1000; // 1秒检测一次
    private static final int PRINT_INTERVAL_COUNT = 30; // 每30次检测执行一次打印（即30秒）
    private Timer timer;
    private String currentTopPackage = null;
    private Handler handler;
    private FloatingWindowManager floatingWindowManager;
    private int checkCount = 0; // 检测计数器
    private AppUsageDatabase database;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        floatingWindowManager = new FloatingWindowManager(this);
        createNotificationChannel();
        
        // 初始化数据库
        database = DatabaseManager.getInstance(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // 启动前台服务
        startForeground(NOTIFICATION_ID, createNotification());
        
        // 开始检测前台应用
        startMonitoring();
        
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopMonitoring();
        if (floatingWindowManager != null) {
            floatingWindowManager.removeFloatingWindow();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startMonitoring() {
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                checkTopPackage();
            }
        }, 0, CHECK_INTERVAL);
    }

    private void stopMonitoring() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    private void checkTopPackage() {
        String topPackage = getTopPackage();
        if (topPackage != null && !topPackage.equals(currentTopPackage)) {
            currentTopPackage = topPackage;
            // 更新悬浮窗
            updateFloatingWindow(topPackage);
            Log.d("MonitoringService", "当前前台应用: " + topPackage);
        }
        
        // 每30秒执行一次打印应用使用记录
        checkCount++;
        if (checkCount >= PRINT_INTERVAL_COUNT) {
            // 打印所有非系统应用的使用记录
            printNonSystemAppUsageStats();
            checkCount = 0; // 重置计数器
        }
    }

    private String getTopPackage() {
        // Android 9+ 推荐 UsageStatsManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            List<UsageStats> list = usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, now - 1000, now);
            if (list != null && !list.isEmpty()) {
                // 按最后使用时间排序
                Collections.sort(list, (a, b) -> Long.compare(b.getLastTimeUsed(), a.getLastTimeUsed()));
                return list.get(0).getPackageName();
            }
        }
        // 9 以下 fallback 到 ActivityManager
        android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        List<android.app.ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
        if (!tasks.isEmpty()) {
            return tasks.get(0).topActivity.getPackageName();
        }
        return null;
    }

    private void updateFloatingWindow(final String packageName) {
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (!floatingWindowManager.isFloatingWindowShown()) {
                    floatingWindowManager.showFloatingWindow();
                }
                floatingWindowManager.updatePackageName(packageName);
            }
        });
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = getString(R.string.channel_name);
            String description = getString(R.string.channel_description);
            int importance = NotificationManager.IMPORTANCE_LOW;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private Notification createNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(getString(R.string.notification_text))
                .setPriority(NotificationCompat.PRIORITY_LOW);

        return builder.build();
    }

    /**
     * 打印所有非系统应用的使用记录
     */
    private void printNonSystemAppUsageStats() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        PackageManager pm = getPackageManager();
        
        if (usm == null || pm == null) {
            Log.d("MonitoringService", "无法获取UsageStatsManager或PackageManager");
            return;
        }

        long now = System.currentTimeMillis();
        // 计算今天0点的时间戳
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(now);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long todayZeroMillis = calendar.getTimeInMillis();
        
        // 获取从今天0点到现在的应用使用记录
        List<UsageStats> usageStatsList = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                todayZeroMillis,  // 今天0点
                now
        );

        if (usageStatsList == null || usageStatsList.isEmpty()) {
            Log.d("MonitoringService", "没有应用使用记录");
            return;
        }

        // 过滤出非系统应用并去重（只保留每个应用的最新记录）
        Map<String, UsageStats> appUsageMap = new HashMap<>();
        for (UsageStats usageStats : usageStatsList) {
            String packageName = usageStats.getPackageName();
            if (!isSystemApp(packageName, pm)) {
                if (appUsageMap.containsKey(packageName)) {
                    // 如果已有该应用的记录，保留最后使用时间更新的记录
                    UsageStats existingStats = appUsageMap.get(packageName);
                    if (usageStats.getLastTimeUsed() > existingStats.getLastTimeUsed()) {
                        appUsageMap.put(packageName, usageStats);
                    }
                } else {
                    // 如果没有该应用的记录，直接添加
                    appUsageMap.put(packageName, usageStats);
                }
            }
        }

        // 将Map转换为List以便排序
        List<UsageStats> nonSystemAppStats = new ArrayList<>(appUsageMap.values());
        
        // 按使用时间排序（从多到少）
        Collections.sort(nonSystemAppStats, (a, b) -> Long.compare(
                b.getTotalTimeInForeground(), a.getTotalTimeInForeground()));

        // 打印非系统应用使用记录
        Log.d("MonitoringService", "===== 非系统应用使用记录 =====");
        for (UsageStats stats : nonSystemAppStats) {
            String packageName = stats.getPackageName();
            long totalTimeInForeground = stats.getTotalTimeInForeground();
            long lastTimeUsed = stats.getLastTimeUsed();
            
            // 转换使用时间为更易读的格式
            String timeString = formatTime(totalTimeInForeground);
            String lastUsedString = new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    .format(new Date(lastTimeUsed));
            
            Log.d("MonitoringService", String.format(
                    "应用: %s | 使用时长: %s | 最后使用: %s",
                    packageName, timeString, lastUsedString
            ));
            
            // 将应用使用记录保存到数据库
            // 如果包名已存在则更新，不存在则插入
            AppUsage appUsage = new AppUsage(packageName, totalTimeInForeground, lastTimeUsed);
            database.appUsageDao().insert(appUsage);
        }
        Log.d("MonitoringService", "=============================");
    }

    /**
     * 判断应用是否为系统应用
     */
    private boolean isSystemApp(String packageName, PackageManager pm) {
        try {
            ApplicationInfo appInfo = pm.getApplicationInfo(packageName, 0);
            return (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 格式化时间（毫秒转换为时分秒）
     */
    private String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        
        if (hours > 0) {
            return String.format("%d小时%d分钟%d秒", hours, minutes % 60, seconds % 60);
        } else if (minutes > 0) {
            return String.format("%d分钟%d秒", minutes, seconds % 60);
        } else {
            return String.format("%d秒", seconds);
        }
    }
}