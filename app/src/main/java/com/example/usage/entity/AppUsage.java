package com.example.usage.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * 应用使用记录实体类，对应数据库中的app_usage表
 */
@Entity(tableName = "app_usage")
public class AppUsage {
    
    @PrimaryKey
    @NonNull
    private String packageName;
    
    private long totalTimeInForeground;
    
    private long lastTimeUsed;
    
    // 构造函数
    public AppUsage(@NonNull String packageName, long totalTimeInForeground, long lastTimeUsed) {
        this.packageName = packageName;
        this.totalTimeInForeground = totalTimeInForeground;
        this.lastTimeUsed = lastTimeUsed;
    }
    
    // Getter和Setter方法
    public String getPackageName() {
        return packageName;
    }
    
    public void setPackageName(@NonNull String packageName) {
        this.packageName = packageName;
    }
    
    public long getTotalTimeInForeground() {
        return totalTimeInForeground;
    }
    
    public void setTotalTimeInForeground(long totalTimeInForeground) {
        this.totalTimeInForeground = totalTimeInForeground;
    }
    
    public long getLastTimeUsed() {
        return lastTimeUsed;
    }
    
    public void setLastTimeUsed(long lastTimeUsed) {
        this.lastTimeUsed = lastTimeUsed;
    }
}