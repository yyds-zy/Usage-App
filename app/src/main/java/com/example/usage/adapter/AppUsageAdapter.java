package com.example.usage.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.usage.R;
import com.example.usage.entity.AppUsage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AppUsageAdapter extends RecyclerView.Adapter<AppUsageAdapter.ViewHolder> {

    private List<AppUsage> appUsageList;
    private SimpleDateFormat dateFormat;

    public AppUsageAdapter(List<AppUsage> appUsageList) {
        this.appUsageList = appUsageList;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app_usage, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppUsage appUsage = appUsageList.get(position);
        
        // 设置包名
        holder.packageName.setText(appUsage.getPackageName());
        
        // 设置使用时长（转换为小时分钟秒格式）
        String usageTime = formatDuration(appUsage.getTotalTimeInForeground());
        holder.usageTime.setText(usageTime);
        
        // 设置最后使用时间
        String lastUsed = dateFormat.format(new Date(appUsage.getLastTimeUsed()));
        holder.lastUsed.setText(lastUsed);
    }

    @Override
    public int getItemCount() {
        return appUsageList != null ? appUsageList.size() : 0;
    }

    /**
     * 将毫秒转换为小时:分钟:秒格式
     */
    private String formatDuration(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        
        seconds %= 60;
        minutes %= 60;
        
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView packageName;
        TextView usageTime;
        TextView lastUsed;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            packageName = itemView.findViewById(R.id.tv_package_name);
            usageTime = itemView.findViewById(R.id.tv_usage_time);
            lastUsed = itemView.findViewById(R.id.tv_last_used);
        }
    }
}