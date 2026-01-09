package com.example.usage.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.usage.entity.AppUsage;

import java.util.List;

/**
 * 应用使用记录数据访问对象，定义数据库操作方法
 */
@Dao
public interface AppUsageDao {
    
    /**
     * 根据包名获取应用使用记录
     * @param packageName 应用包名
     * @return 应用使用记录，如果不存在则返回null
     */
    @Query("SELECT * FROM app_usage WHERE packageName = :packageName")
    AppUsage getAppUsageByPackageName(String packageName);
    
    /**
     * 获取所有应用使用记录
     * @return 应用使用记录列表
     */
    @Query("SELECT * FROM app_usage")
    List<AppUsage> getAllAppUsages();
    
    /**
     * 插入应用使用记录，如果包名已存在则替换
     * @param appUsage 应用使用记录
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(AppUsage appUsage);
    
    /**
     * 更新应用使用记录
     * @param appUsage 应用使用记录
     * @return 更新的行数
     */
    @Update
    int update(AppUsage appUsage);
    
    /**
     * 删除应用使用记录
     * @param packageName 应用包名
     * @return 删除的行数
     */
    @Query("DELETE FROM app_usage WHERE packageName = :packageName")
    int deleteByPackageName(String packageName);
    
    /**
     * 清空所有应用使用记录
     */
    @Query("DELETE FROM app_usage")
    void deleteAll();
}