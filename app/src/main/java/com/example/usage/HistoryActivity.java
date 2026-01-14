package com.example.usage;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.example.usage.adapter.AppUsageAdapter;
import com.example.usage.database.AppUsageDatabase;
import com.example.usage.entity.AppUsage;
import com.example.usage.manager.DatabaseManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class HistoryActivity extends AppCompatActivity {

    // 需要过滤掉的应用包名集合
    private static final Set<String> LAUNCHERS = new HashSet<>(Arrays.asList(
            "com.android.launcher",
            "com.android.launcher3",
            "com.android.systemui",
            "com.zui.launcher",
            "com.example.usage"
    ));

    private RecyclerView recyclerView;
    private Button btnRefresh;
    private AppUsageAdapter adapter;
    private List<AppUsage> appUsageList;
    private AppUsageDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // 初始化视图
        recyclerView = findViewById(R.id.recycler_view);
        btnRefresh = findViewById(R.id.btn_refresh);

        // 初始化数据库
        database = DatabaseManager.getInstance(this);

        // 初始化数据列表
        appUsageList = new ArrayList<>();

        // 设置RecyclerView适配器
        adapter = new AppUsageAdapter(this, appUsageList);
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // 设置刷新按钮点击事件
        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadAppUsageData();
                Toast.makeText(HistoryActivity.this, "数据已刷新", Toast.LENGTH_SHORT).show();
            }
        });

        // 第一次加载数据
        loadAppUsageData();
    }

    /**
     * 加载应用使用记录数据
     */
    private void loadAppUsageData() {
        // 清空当前列表
        appUsageList.clear();
        
        // 从数据库获取所有应用使用记录
        List<AppUsage> data = database.appUsageDao().getAllAppUsages();
        
        // 获取今天的起始时间戳（毫秒）
        long todayStart = getTodayStartTimestamp();
        long todayEnd = todayStart + 24 * 60 * 60 * 1000; // 今天结束时间
        
        // 过滤和排序数据
        for (AppUsage appUsage : data) {
            // 过滤条件：使用时长大于0且最后使用时间是今日且不在需要过滤的包名集合中
            if (appUsage.getTotalTimeInForeground() > 0 && 
                appUsage.getLastTimeUsed() >= todayStart && 
                appUsage.getLastTimeUsed() < todayEnd &&
                !LAUNCHERS.contains(appUsage.getPackageName())) {
                appUsageList.add(appUsage);
            }
        }
        
        // 按照使用时长降序排序（最长的排在前面）
        Collections.sort(appUsageList, new Comparator<AppUsage>() {
            @Override
            public int compare(AppUsage o1, AppUsage o2) {
                return Long.compare(o2.getTotalTimeInForeground(), o1.getTotalTimeInForeground());
            }
        });
        
        // 通知适配器更新
        adapter.notifyDataSetChanged();
    }
    
    /**
     * 获取今天的起始时间戳（毫秒）
     */
    private long getTodayStartTimestamp() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}