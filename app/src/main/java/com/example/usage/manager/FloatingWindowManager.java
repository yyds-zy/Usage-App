package com.example.usage.manager;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.example.usage.R;

public class FloatingWindowManager {

    private Context context;
    private WindowManager windowManager;
    private View floatingView;
    private TextView packageNameText;
    private WindowManager.LayoutParams params;

    // 悬浮窗的宽高
    private static final int WIDTH = 300;
    private static final int HEIGHT = 100;

    public FloatingWindowManager(Context context) {
        this.context = context;
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        initFloatingView();
        initLayoutParams();
    }

    /**
     * 初始化悬浮窗视图
     */
    private void initFloatingView() {
        floatingView = LayoutInflater.from(context).inflate(R.layout.floating_window, null);
        packageNameText = floatingView.findViewById(R.id.package_name_text);

        // 添加触摸事件，实现悬浮窗拖拽
        floatingView.setOnTouchListener(new View.OnTouchListener() {
            private int lastX, lastY;
            private int paramX, paramY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lastX = (int) event.getRawX();
                        lastY = (int) event.getRawY();
                        paramX = params.x;
                        paramY = params.y;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) event.getRawX() - lastX;
                        int dy = (int) event.getRawY() - lastY;
                        params.x = paramX + dx;
                        params.y = paramY + dy;
                        windowManager.updateViewLayout(floatingView, params);
                        break;
                }
                return false;
            }
        });
    }

    /**
     * 初始化悬浮窗布局参数
     */
    private void initLayoutParams() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            params = new WindowManager.LayoutParams(
                    WIDTH,
                    HEIGHT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                            WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION,
                    PixelFormat.TRANSLUCENT);
        } else {
            params = new WindowManager.LayoutParams(
                    WIDTH,
                    HEIGHT,
                    WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                            WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION,
                    PixelFormat.TRANSLUCENT);
        }

        // 设置悬浮窗初始位置在屏幕右上角
        params.gravity = Gravity.TOP | Gravity.RIGHT;
        params.x = 50;
        params.y = 150;
    }

    /**
     * 显示悬浮窗
     */
    public void showFloatingWindow() {
        if (!isFloatingWindowShown() && hasOverlayPermission()) {
            try {
                windowManager.addView(floatingView, params);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 移除悬浮窗
     */
    public void removeFloatingWindow() {
        if (isFloatingWindowShown()) {
            try {
                windowManager.removeView(floatingView);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 更新悬浮窗显示的包名
     */
    public void updatePackageName(String packageName) {
        if (packageNameText != null) {
            packageNameText.setText(packageName);
        }
    }

    /**
     * 检查悬浮窗是否已显示
     */
    public boolean isFloatingWindowShown() {
        return floatingView != null && floatingView.isAttachedToWindow();
    }

    /**
     * 检查是否有悬浮窗权限
     */
    public boolean hasOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return android.provider.Settings.canDrawOverlays(context);
        }
        return true;
    }
}