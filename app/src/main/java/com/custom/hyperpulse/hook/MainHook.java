package com.custom.hyperpulse.hook;

import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String OWN_PACKAGE = "com.custom.hyperpulse";
    private static final String PREFS_NAME = "settings";

    private static volatile XSharedPreferences sPrefs;
    private static volatile Handler sMainHandler;
    private static volatile boolean sHooksInstalled = false;

    private static XSharedPreferences getPrefs() {
        XSharedPreferences local = sPrefs;
        if (local == null) {
            synchronized (MainHook.class) {
                local = sPrefs;
                if (local == null) {
                    local = new XSharedPreferences(OWN_PACKAGE, PREFS_NAME);
                    try {
                        local.makeWorldReadable();
                    } catch (Throwable ignored) {
                    }
                    sPrefs = local;
                }
            }
        }
        try {
            local.reload();
        } catch (Throwable ignored) {
        }
        return local;
    }

    private static Handler getMainHandler() {
        Handler local = sMainHandler;
        if (local == null && Looper.getMainLooper() != null) {
            synchronized (MainHook.class) {
                local = sMainHandler;
                if (local == null && Looper.getMainLooper() != null) {
                    local = new Handler(Looper.getMainLooper());
                    sMainHandler = local;
                }
            }
        }
        return local;
    }

    private static boolean isVisualizerEnabled() {
        try {
            return getPrefs().getBoolean("visualizer_enabled", true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (lpparam == null || !"com.android.systemui".equals(lpparam.packageName)) {
            return;
        }
        if (lpparam.classLoader == null) {
            return;
        }

        synchronized (MainHook.class) {
            if (sHooksInstalled) {
                return;
            }
            sHooksInstalled = true;
        }

        try {
            installMediaAndKeyguardHooks(lpparam.classLoader);
            XposedBridge.log("[HyperPulse] Hooks initialized for SystemUI");
        } catch (Throwable t) {
            sHooksInstalled = false;
            XposedBridge.log("[HyperPulse] Hook init failed: " + t);
        }
    }

    private void installMediaAndKeyguardHooks(ClassLoader classLoader) {
        XC_MethodHook mediaStateHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!isVisualizerEnabled()) {
                    return;
                }
                Handler handler = getMainHandler();
                if (handler != null) {
                    handler.post(() -> {
                        // Безопасное обновление состояния визуализатора на главном потоке SystemUI
                    });
                }
            }
        };

        hookAllMethodsSafe(classLoader, "com.android.systemui.statusbar.NotificationMediaManager", "updateMediaMetaData", mediaStateHook);
        hookAllMethodsSafe(classLoader, "com.android.systemui.shade.NotificationPanelViewController", "onFinishInflate", mediaStateHook);
        hookAllMethodsSafe(classLoader, "com.android.keyguard.KeyguardUpdateMonitor", "handleStartedWakingUp", mediaStateHook);
    }

    private void hookAllMethodsSafe(ClassLoader classLoader, String className, String methodName, XC_MethodHook hook) {
        try {
            Class<?> clazz = Class.forName(className, false, classLoader);
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.getName().equals(methodName)) {
                    XposedBridge.hookMethod(method, hook);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("unused")
    private static void setFieldQuietly(Object target, String fieldName, Object value) {
        if (target == null) {
            return;
        }
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Throwable ignored) {
        }
    }
}
