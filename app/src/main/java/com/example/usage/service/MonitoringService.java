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
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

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
    
    // 定时任务相关
    private Runnable printUsageStatsRunnable;
    private Handler checkTopPackageHandler;
    private Runnable checkTopPackageRunnable;
    private Handler appStatusHandler;
    private Runnable appStatusRunnable;
    
    // 存储上一次应用使用状态的Map，key为包名，value为该应用是否在前台
    private Map<String, Boolean> previousAppStatusMap;
    // UsageStatsManager实例
    private UsageStatsManager usageStatsManager;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        floatingWindowManager = new FloatingWindowManager(this);
        createNotificationChannel();
        
        // 初始化数据库
        database = DatabaseManager.getInstance(this);
        
        // 初始化UsageStatsManager
        usageStatsManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        
        // 初始化应用状态映射表
        previousAppStatusMap = new HashMap<>();
        
        // 初始化应用状态监听的Handler和Runnable
        appStatusHandler = new Handler(Looper.getMainLooper());
        
        // 定期检查应用状态变化（每1.5秒）
        appStatusRunnable = new Runnable() {
            @Override
            public void run() {
                checkAppStatus();
                appStatusHandler.postDelayed(this, 1500);
            }
        };
        appStatusHandler.post(appStatusRunnable);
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
        
        // 启动应用状态监听的定时任务，每1.5秒执行一次
        appStatusHandler.post(appStatusRunnable);
    }

    private void stopMonitoring() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        
        // 停止应用状态监听的定时任务
        if (appStatusRunnable != null) {
            appStatusHandler.removeCallbacks(appStatusRunnable);
            appStatusRunnable = null;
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
     * 检查应用状态变化并更新数据库
     */
    private void checkAppStatus() {
        // 在后台线程中执行应用状态检查
        new Thread(() -> {
            long ts = System.currentTimeMillis();
            // 获取最近5秒的应用使用统计数据
            List<UsageStats> usageStatsList = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_BEST, ts - 5000, ts);

            // 创建当前应用状态的映射表
            Map<String, Boolean> currentAppStatusMap = new HashMap<>();

            // 判断每个应用是否在前台（基于最近5秒的使用情况）
            for (UsageStats usageStats : usageStatsList) {
                // 检查应用在最近5秒内是否有活动（getLastTimeUsed表示最后使用时间）
                long currentTime = System.currentTimeMillis();
                long lastTimeUsed = usageStats.getLastTimeUsed();
                // 如果最后使用时间在5秒内，认为该应用当前可能在前台
                boolean isForeground = (currentTime - lastTimeUsed) < 5000;
                currentAppStatusMap.put(usageStats.getPackageName(), isForeground);
            }

            // 使用同步块确保对previousAppStatusMap的访问是线程安全的
            synchronized (previousAppStatusMap) {
                // 与上一次的状态进行比较，找出状态变化的应用
                for (Map.Entry<String, Boolean> entry : currentAppStatusMap.entrySet()) {
                    String packageName = entry.getKey();
                    boolean currentForeground = entry.getValue();
                    Boolean previousForeground = previousAppStatusMap.get(packageName);

                    // 如果是新应用或者状态发生了变化
                    if (previousForeground == null || previousForeground != currentForeground) {
                        Log.d("MonitoringService", "应用状态变化: 包名=" + packageName + ", 新状态=" + (currentForeground ? "前台" : "后台"));

                        // 判断是否需要增加启动次数：当应用从后台切换到前台时
                        boolean shouldIncrementLaunchCount = currentForeground && (previousForeground == null || !previousForeground);

                        // 更新数据库中的应用状态
                        updateAppStatusInDatabase(packageName, currentForeground, shouldIncrementLaunchCount);
                    }
                }

                // 检查上一次有记录但本次没有的应用，这些应用可能已退出后台
                for (String packageName : new ArrayList<>(previousAppStatusMap.keySet())) {
                    if (!currentAppStatusMap.containsKey(packageName)) {
                        Log.d("MonitoringService", "应用状态变化: 包名=" + packageName + ", 新状态=后台");
                        updateAppStatusInDatabase(packageName, false, false);
                    }
                }

                // 更新上一次的应用状态映射表
                previousAppStatusMap.clear();
                previousAppStatusMap.putAll(currentAppStatusMap);
            }
        }).start();
    }
    
    /**
     * 更新数据库中的应用状态
     * @param packageName 应用包名
     * @param isForeground 是否在前台
     * @param shouldIncrementLaunchCount 是否增加启动次数
     */
    private void updateAppStatusInDatabase(String packageName, boolean isForeground, boolean shouldIncrementLaunchCount) {
        // 检查数据库中是否已存在该应用记录
        AppUsage appUsage = database.appUsageDao().getAppUsageByPackageName(packageName);
        
        if (appUsage != null) {
            // 检查是否需要重置每日启动次数（跨天）
            long currentTime = System.currentTimeMillis();
            long lastTimeUsed = appUsage.getLastTimeUsed();
            
            // 获取当前日期的开始时间（0点）
            Calendar currentCal = Calendar.getInstance();
            currentCal.setTimeInMillis(currentTime);
            currentCal.set(Calendar.HOUR_OF_DAY, 0);
            currentCal.set(Calendar.MINUTE, 0);
            currentCal.set(Calendar.SECOND, 0);
            currentCal.set(Calendar.MILLISECOND, 0);
            long todayStart = currentCal.getTimeInMillis();
            
            // 获取上次使用时间的日期开始时间
            Calendar lastCal = Calendar.getInstance();
            lastCal.setTimeInMillis(lastTimeUsed);
            lastCal.set(Calendar.HOUR_OF_DAY, 0);
            lastCal.set(Calendar.MINUTE, 0);
            lastCal.set(Calendar.SECOND, 0);
            lastCal.set(Calendar.MILLISECOND, 0);
            long lastDayStart = lastCal.getTimeInMillis();
            
            // 如果是新的一天，重置启动次数
            if (lastDayStart != todayStart) {
                appUsage.setDailyLaunchCount(0);
            }
            
            // 更新现有记录
            appUsage.setForeground(isForeground);
            appUsage.setLastTimeUsed(currentTime);
            
            // 如果需要增加启动次数
            if (shouldIncrementLaunchCount) {
                appUsage.incrementLaunchCount();
                Log.d("MonitoringService", "增加启动次数: " + packageName + " 当前次数: " + appUsage.getDailyLaunchCount());
            }
            
            database.appUsageDao().update(appUsage);
            Log.d("MonitoringService", "更新应用状态: " + packageName + " -> " + (isForeground ? "前台" : "后台"));
        } else {
            // 创建新记录
            AppUsage newAppUsage = new AppUsage(packageName, 0, System.currentTimeMillis());
            newAppUsage.setForeground(isForeground);
            
            // 如果是新应用且在前台，启动次数设为1
            if (shouldIncrementLaunchCount) {
                newAppUsage.setDailyLaunchCount(1);
                Log.d("MonitoringService", "新应用首次启动: " + packageName);
            }
            
            database.appUsageDao().insert(newAppUsage);
            Log.d("MonitoringService", "创建应用状态记录: " + packageName + " -> " + (isForeground ? "前台" : "后台"));
        }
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
            // 先查询是否已有记录
            AppUsage existingAppUsage = database.appUsageDao().getAppUsageByPackageName(packageName);
            if (existingAppUsage != null) {
                // 如果记录存在，保留启动次数，只更新使用时长和最后使用时间
                existingAppUsage.setTotalTimeInForeground(totalTimeInForeground);
                existingAppUsage.setLastTimeUsed(lastTimeUsed);
                database.appUsageDao().update(existingAppUsage);
            } else {
                // 如果记录不存在，创建新记录
                AppUsage newAppUsage = new AppUsage(packageName, totalTimeInForeground, lastTimeUsed);
                database.appUsageDao().insert(newAppUsage);
            }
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