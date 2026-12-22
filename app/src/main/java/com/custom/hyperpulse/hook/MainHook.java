package com.custom.hyperpulse.hook;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.custom.hyperpulse.config.PulseConfig;
import com.custom.hyperpulse.view.PulseVisualizerView;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.WeakHashMap;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MainHook implements IXposedHookLoadPackage {

    private static final String TAG = "HyperPulse";
    private static final String PKG_SYSTEMUI = "com.android.systemui";

    private static final WeakHashMap<ViewGroup, PulseVisualizerView> ATTACHED_VIEWS = new WeakHashMap<>();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static volatile PulseConfig currentConfig = new PulseConfig();
    private static volatile boolean isPlaying = false;
    private static volatile boolean isVoiceOrNote = false;
    private static volatile boolean isFullAod = false;
    private static volatile Bitmap currentCover = null;
    private static volatile Object fullAodManagerRef = null;
    private static volatile Object fullAodListenerProxy = null;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!PKG_SYSTEMUI.equals(lpparam.packageName)) return;

        hookKeyguardPanel(lpparam.classLoader);
        hookMediaManager(lpparam.classLoader);
        startConfigPoller();
    }

    private void hookKeyguardPanel(ClassLoader cl) {
        try {
            Class<?> panelCls = XposedHelpers.findClass(
                    "com.android.keyguard.panel.KeyguardPanelViewController", cl
            );
            XposedHelpers.findAndHookMethod(
                    panelCls,
                    "onViewAttachedToWindow",
                    View.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object controller = param.thisObject;
                            ViewGroup target = resolveContainer(controller);
                            if (target == null) {
                                log("target container is null");
                                return;
                            }
                            attachVisualizer(target);
                            registerFullAodListener(controller, cl);
                        }
                    }
            );
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hookKeyguardPanel failed: " + t);
        }
    }

    private void hookMediaManager(ClassLoader cl) {
        try {
            Class<?> mediaCls = XposedHelpers.findClass(
                    "com.android.systemui.media.NotificationMediaManager", cl
            );
            XposedBridge.hookAllMethods(mediaCls, "dispatchUpdateMediaMetaData", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    syncFromMediaManager(param.thisObject);
                }
            });
            XposedBridge.hookAllMethods(mediaCls, "findAndUpdateMediaNotifications", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    syncFromMediaManager(param.thisObject);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hookMediaManager failed: " + t);
        }
    }

    private static void syncFromMediaManager(Object manager) {
        if (manager == null) return;
        try {
            MediaController mc = (MediaController) getFieldQuietly(manager, "mMediaController");
            MediaMetadata meta = (MediaMetadata) getFieldQuietly(manager, "mMediaMetadata");

            boolean playingNow = false;
            if (mc != null) {
                PlaybackState ps = mc.getPlaybackState();
                if (ps != null) {
                    int state = ps.getState();
                    playingNow = (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING);
                }
                if (meta == null) {
                    meta = mc.getMetadata();
                }
            }

            boolean voice = false;
            Bitmap art = null;
            if (meta != null) {
                String mime = meta.getString("android.media.metadata.MEDIA_URI");
                String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
                if (mime != null && (mime.contains("voice") || mime.contains("note"))) {
                    voice = true;
                }
                if (title != null && (title.startsWith("Voice") || title.startsWith("Голосовое"))) {
                    voice = true;
                }
                art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                if (art == null) {
                    art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
                }
            }

            isPlaying = playingNow;
            isVoiceOrNote = voice;
            currentCover = art;

            MAIN_HANDLER.post(() -> {
                for (PulseVisualizerView v : ATTACHED_VIEWS.values()) {
                    if (v == null) continue;
                    v.setPlayingState(isPlaying, isVoiceOrNote);
                    v.setCoverArtwork(currentCover);
                }
            });
        } catch (Throwable t) {
            log("syncFromMediaManager error: " + t);
        }
    }

    private static ViewGroup resolveContainer(Object controller) {
        String[] candidates = {"keyguardRootView", "keyguardBackgroundLayer", "keyguardPanelView"};
        for (String name : candidates) {
            Object val = getFieldQuietly(controller, name);
            if (val instanceof ViewGroup) {
                return (ViewGroup) val;
            }
        }
        return null;
    }

    private static void attachVisualizer(ViewGroup parent) {
        Context ctx = parent.getContext();
        currentConfig = PulseConfig.load(ctx);

        PulseVisualizerView existing = ATTACHED_VIEWS.get(parent);
        if (existing != null && existing.getParent() == parent) {
            existing.updateConfig(currentConfig);
            existing.setAodMode(isFullAod);
            return;
        }

        PulseVisualizerView view = new PulseVisualizerView(ctx);
        view.updateConfig(currentConfig);
        view.setAodMode(isFullAod);
        view.setPlayingState(isPlaying, isVoiceOrNote);
        view.setCoverArtwork(currentCover);

        ViewGroup.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        parent.addView(view, 0, lp);
        view.setElevation(0f);
        ATTACHED_VIEWS.put(parent, view);
        log("attached to " + parent.getClass().getSimpleName());
    }

    private static void registerFullAodListener(Object controller, ClassLoader cl) {
        try {
            Object manager = getFieldQuietly(controller, "miuiFullAodManager");
            if (manager == null) return;

            if (manager != fullAodManagerRef && fullAodManagerRef != null && fullAodListenerProxy != null) {
                try {
                    XposedHelpers.callMethod(fullAodManagerRef, "removeFullAodStateListener", fullAodListenerProxy);
                } catch (Throwable ignored) {
                }
            }

            Class<?> listenerCls = XposedHelpers.findClass(
                    "com.miui.interfaces.keyguard.FullAodStateListener", cl
            );

            Object proxy = Proxy.newProxyInstance(
                    listenerCls.getClassLoader(),
                    new Class<?>[]{listenerCls},
                    (p, method, args) -> {
                        String m = method.getName();
                        if ("onFullAodEnableChanged".equals(m) && args != null && args.length > 0 && args[0] instanceof Boolean) {
                            isFullAod = (Boolean) args[0];
                            MAIN_HANDLER.post(() -> {
                                for (PulseVisualizerView v : ATTACHED_VIEWS.values()) {
                                    if (v != null) v.setAodMode(isFullAod);
                                }
                            });
                        } else if ("onDozeChanged".equals(m)) {
                            MAIN_HANDLER.post(() -> {
                                for (PulseVisualizerView v : ATTACHED_VIEWS.values()) {
                                    if (v != null) v.invalidate();
                                }
                            });
                        }
                        return null;
                    }
            );

            XposedHelpers.callMethod(manager, "addFullAodStateListener", proxy);
            fullAodManagerRef = manager;
            fullAodListenerProxy = proxy;

            Object enabled = XposedHelpers.callMethod(manager, "fullAodEnable");
            if (enabled instanceof Boolean) {
                isFullAod = (Boolean) enabled;
            }
        } catch (Throwable t) {
            log("registerFullAodListener error: " + t);
        }
    }

    private static void startConfigPoller() {
        MAIN_HANDLER.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    for (PulseVisualizerView v : ATTACHED_VIEWS.values()) {
                        if (v != null && v.isAttachedToWindow()) {
                            PulseConfig cfg = PulseConfig.load(v.getContext());
                            currentConfig = cfg;
                            v.updateConfig(cfg);
                            v.setAodMode(isFullAod);
                        }
                    }
                } catch (Throwable ignored) {
                }
                MAIN_HANDLER.postDelayed(this, 1000L);
            }
        }, 1000L);
    }

    private static Object getFieldQuietly(Object target, String name) {
        if (target == null) return null;
        try {
            Field f = XposedHelpers.findFieldIfExists(target.getClass(), name);
            if (f != null) {
                f.setAccessible(true);
                return f.get(target);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void log(String msg) {
        if (currentConfig != null && currentConfig.debugLog) {
            XposedBridge.log(TAG + ": " + msg);
        }
    }
}
