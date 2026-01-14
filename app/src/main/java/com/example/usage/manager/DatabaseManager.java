package com.example.usage.manager;

import android.content.Context;

import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.usage.database.AppUsageDatabase;

/**
 * 数据库管理类，用于初始化和获取数据库实例
 */
public class DatabaseManager {
    
    private static final String DATABASE_NAME = "app_usage.db";
    private static AppUsageDatabase database;
    
    /**
     * 获取数据库实例（单例模式）
     * @param context 上下文
     * @return 数据库实例
     */
    public static synchronized AppUsageDatabase getInstance(Context context) {
        if (database == null) {
            database = Room.databaseBuilder(
                    context.getApplicationContext(),
                    AppUsageDatabase.class,
                    DATABASE_NAME
            )
            .allowMainThreadQueries() // 允许在主线程执行数据库操作（仅用于示例，实际开发中应避免）
            .fallbackToDestructiveMigration() // 版本不匹配时自动重建数据库
            .build();
        }
        return database;
    }
}