package com.example.usage;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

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
        adapter = new AppUsageAdapter(appUsageList);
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
        
        // 添加到列表并通知适配器更新
        appUsageList.addAll(data);
        adapter.notifyDataSetChanged();
    }
}