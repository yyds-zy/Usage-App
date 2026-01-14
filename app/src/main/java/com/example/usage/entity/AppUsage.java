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
    
    // 应用状态：true表示前台，false表示后台
    private boolean isForeground;
    
    // 每日启动次数
    private int dailyLaunchCount;
    
    // 构造函数
    public AppUsage(@NonNull String packageName, long totalTimeInForeground, long lastTimeUsed) {
        this.packageName = packageName;
        this.totalTimeInForeground = totalTimeInForeground;
        this.lastTimeUsed = lastTimeUsed;
        this.isForeground = false;
        this.dailyLaunchCount = 0;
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
    
    public boolean isForeground() {
        return isForeground;
    }
    
    public void setForeground(boolean foreground) {
        isForeground = foreground;
    }
    
    public int getDailyLaunchCount() {
        return dailyLaunchCount;
    }
    
    public void setDailyLaunchCount(int dailyLaunchCount) {
        this.dailyLaunchCount = dailyLaunchCount;
    }
    
    // 增加启动次数
    public void incrementLaunchCount() {
        this.dailyLaunchCount++;
    }
}