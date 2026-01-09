package com.example.usage;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.app.ActivityManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.usage.service.MonitoringService;

import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFICATION_PERMISSION = 1;
    private static final int REQUEST_OVERLAY_PERMISSION = 2;
    
    private Button btnStartService;
    private Button btnStopService;
    private Button btnViewHistory;
    private TextView tvCurrentApp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        checkPermissions();
        updateCurrentApp();
    }

    private void initViews() {
        btnStartService = findViewById(R.id.btn_start_service);
        btnStopService = findViewById(R.id.btn_stop_service);
        btnViewHistory = findViewById(R.id.btn_view_history);
        tvCurrentApp = findViewById(R.id.tv_current_app);

        btnStartService.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (checkAllPermissions()) {
                    startMonitoringService();
                } else {
                    Toast.makeText(MainActivity.this, "请先授予所有必要权限", Toast.LENGTH_SHORT).show();
                    checkPermissions();
                }
            }
        });

        btnStopService.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopMonitoringService();
            }
        });

        btnViewHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * 检查并请求所有必要权限
     */
    private void checkPermissions() {
        checkUsageStatsPermission();
        checkOverlayPermission();
        checkNotificationPermission();
    }

    /**
     * 检查所有权限是否已授予
     */
    private boolean checkAllPermissions() {
        return hasUsageStatsPermission() && hasOverlayPermission() && hasNotificationPermission();
    }

    /**
     * 检查并请求应用使用情况访问权限
     */
    private void checkUsageStatsPermission() {
        if (!hasUsageStatsPermission()) {
            new AlertDialog.Builder(this)
                    .setTitle("权限请求")
                    .setMessage(R.string.permission_usage_stats)
                    .setPositiveButton("去设置", (dialog, which) -> {
                        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
                        startActivity(intent);
                    })
                    .setNegativeButton("取消", null)
                    .show();
        }
    }

    /**
     * 检查应用使用情况访问权限
     */
    private boolean hasUsageStatsPermission() {
        UsageStatsManager usageStatsManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        List<UsageStats> stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, now - 1000 * 10, now);
        return stats != null && !stats.isEmpty();
    }

    /**
     * 检查并请求悬浮窗权限
     */
    private void checkOverlayPermission() {
        if (!hasOverlayPermission()) {
            new AlertDialog.Builder(this)
                    .setTitle("权限请求")
                    .setMessage(R.string.permission_overlay)
                    .setPositiveButton("去设置", (dialog, which) -> {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intent, REQUEST_OVERLAY_PERMISSION);
                    })
                    .setNegativeButton("取消", null)
                    .show();
        }
    }

    /**
     * 检查悬浮窗权限
     */
    private boolean hasOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    /**
     * 检查并请求通知权限
     */
    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_NOTIFICATION_PERMISSION);
            }
        }
    }

    /**
     * 检查通知权限
     */
    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    /**
     * 启动监测服务
     */
    private void startMonitoringService() {
        if (!isServiceRunning(MonitoringService.class)) {
            Intent serviceIntent = new Intent(this, MonitoringService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            Toast.makeText(this, "监测服务已启动", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "监测服务已在运行", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 停止监测服务
     */
    private void stopMonitoringService() {
        if (isServiceRunning(MonitoringService.class)) {
            Intent serviceIntent = new Intent(this, MonitoringService.class);
            stopService(serviceIntent);
            Toast.makeText(this, "监测服务已停止", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "监测服务未在运行", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 检查服务是否正在运行
     */
    private boolean isServiceRunning(Class<?> serviceClass) {
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (serviceClass.getName().equals(service.service.getClassName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 更新当前应用显示
     */
    private void updateCurrentApp() {
        String topPackage = getTopPackage();
        if (topPackage != null) {
            tvCurrentApp.setText("当前前台应用：" + topPackage);
        } else {
            tvCurrentApp.setText("当前前台应用：未知");
        }
    }

    /**
     * 获取当前前台应用包名
     */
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
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
        if (!tasks.isEmpty()) {
            return tasks.get(0).topActivity.getPackageName();
        }
        return null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCurrentApp();
        checkPermissions();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "通知权限已授予", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OVERLAY_PERMISSION) {
            if (hasOverlayPermission()) {
                Toast.makeText(this, "悬浮窗权限已授予", Toast.LENGTH_SHORT).show();
            }
        }
    }
}