package com.example.usage.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.usage.dao.AppUsageDao;
import com.example.usage.entity.AppUsage;

/**
 * 应用使用记录数据库类
 */
@Database(entities = {AppUsage.class}, version = 1)
public abstract class AppUsageDatabase extends RoomDatabase {
    
    public abstract AppUsageDao appUsageDao();
}