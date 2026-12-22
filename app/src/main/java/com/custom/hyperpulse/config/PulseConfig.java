package com.custom.hyperpulse.config;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

public final class PulseConfig {

    public static final String PREFS_NAME = "hyperpulse_prefs";

    // Main toggles
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_LOCKSCREEN_ENABLED = "lockscreen_enabled";
    public static final String KEY_AOD_ENABLED = "aod_enabled";
    public static final String KEY_AOD_HEIGHT_SCALE = "aod_height_scale";
    public static final String KEY_LAYER_ALPHA = "layer_alpha";

    // Appearance (from plugin)
    public static final String KEY_SHAPE_MODE = "shape_mode";
    public static final String KEY_RADIAL_MIRROR = "radial_mirror";
    public static final String KEY_RENDER_DIRECTION = "render_direction";
    public static final String KEY_COLOR_MODE = "color_mode";
    public static final String KEY_CUSTOM_HEX = "custom_hex";
    public static final String KEY_GRADIENT_ORIENTATION = "gradient_orientation";
    public static final String KEY_MAX_HEIGHT_DP = "max_height_dp";
    public static final String KEY_ANIMATED_GRADIENT = "animated_gradient";
    public static final String KEY_GRADIENT_ANIM_TYPE = "gradient_anim_type";
    public static final String KEY_GRADIENT_SPEED = "gradient_speed";

    // Live-blur inside visualizer
    public static final String KEY_LIVE_BLUR = "live_blur";
    public static final String KEY_LIVE_BLUR_RADIUS = "live_blur_radius";

    // Pulse
    public static final String KEY_BEAT_PULSE = "beat_pulse";
    public static final String KEY_BEAT_SOURCE = "beat_source";
    public static final String KEY_BEAT_STRENGTH = "beat_strength";

    // Peak hold
    public static final String KEY_PEAK_HOLD = "peak_hold";
    public static final String KEY_PEAK_DROP_SPEED = "peak_drop_speed";

    // Bloom
    public static final String KEY_BLOOM_ENABLED = "bloom_enabled";
    public static final String KEY_BLOOM_COLOR_MODE = "bloom_color_mode";
    public static final String KEY_BLOOM_RADIUS_DP = "bloom_radius_dp";
    public static final String KEY_BLOOM_ALPHA = "bloom_alpha";

    // DSP / processing
    public static final String KEY_NUM_BARS = "num_bars";
    public static final String KEY_FPS = "fps";
    public static final String KEY_SENSITIVITY = "sensitivity";
    public static final String KEY_PREEMPHASIS = "preemphasis";
    public static final String KEY_TILT_MAX = "tilt_max";

    // Behavior
    public static final String KEY_IDLE_MODE = "idle_mode";
    public static final String KEY_MUSIC_ONLY = "music_only";
    public static final String KEY_DEBUG_LOG = "debug_log";

    public boolean enabled = true;
    public boolean lockscreenEnabled = true;
    public boolean aodEnabled = true;
    public float aodHeightScale = 0.55f;
    public float layerAlpha = 0.90f;

    public int shapeMode = 1; // 0: square, 1: rounded, 2: lasers, 3: filled wave, 4: wave, 5: radial, 6: floating circles
    public boolean radialMirror = false;
    public int renderDirection = 0; // 0..4
    public int colorMode = 0; // 0..7 (6 = custom HEX/gradient, 7 = album cover)
    public String customHex = "#00E5FF,#9900FF,#FF007F";
    public int gradientOrientation = 0; // 0: horizontal, 1: vertical, 2: by level
    public float maxHeightDp = 32f;
    public boolean animatedGradient = false;
    public int gradientAnimType = 0; // 0: scroll, 1: ping-pong, 2: rotate
    public float gradientSpeed = 10f;

    public boolean liveBlur = true;
    public float liveBlurRadius = 18f;

    public boolean beatPulse = false;
    public int beatSource = 0;
    public float beatStrength = 1.0f;

    public boolean peakHold = false;
    public float peakDropSpeed = 0.015f;

    public boolean bloomEnabled = true;
    public int bloomColorMode = 0; // 0: bar color, 1: white
    public float bloomRadiusDp = 8f;
    public int bloomAlpha = 120;

    public int numBars = 40;
    public int fps = 60;
    public float sensitivity = 1.1f;
    public float preemphasis = 0.85f;
    public float tiltMax = 10.0f;

    public int idleMode = 0;
    public boolean musicOnly = false;
    public boolean debugLog = false;

    public static PulseConfig load(Context ctx) {
        SharedPreferences prefs = null;
        try {
            prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (Throwable ignored) {
        }
        if (prefs == null) {
            prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
        PulseConfig c = new PulseConfig();
        c.enabled = prefs.getBoolean(KEY_ENABLED, true);
        c.lockscreenEnabled = prefs.getBoolean(KEY_LOCKSCREEN_ENABLED, true);
        c.aodEnabled = prefs.getBoolean(KEY_AOD_ENABLED, true);
        c.aodHeightScale = clamp(parseFloat(prefs.getString(KEY_AOD_HEIGHT_SCALE, "0.55"), 0.55f), 0.15f, 1.0f);
        c.layerAlpha = clamp(prefs.getInt(KEY_LAYER_ALPHA, 90) / 100f, 0.05f, 1.0f);

        c.shapeMode = prefs.getInt(KEY_SHAPE_MODE, 1);
        c.radialMirror = prefs.getBoolean(KEY_RADIAL_MIRROR, false);
        c.renderDirection = prefs.getInt(KEY_RENDER_DIRECTION, 0);
        c.colorMode = prefs.getInt(KEY_COLOR_MODE, 0);
        c.customHex = prefs.getString(KEY_CUSTOM_HEX, "#00E5FF,#9900FF,#FF007F");
        c.gradientOrientation = prefs.getInt(KEY_GRADIENT_ORIENTATION, 0);
        c.maxHeightDp = clamp(parseFloat(prefs.getString(KEY_MAX_HEIGHT_DP, "32"), 32f), 4f, 300f);
        c.animatedGradient = prefs.getBoolean(KEY_ANIMATED_GRADIENT, false);
        c.gradientAnimType = prefs.getInt(KEY_GRADIENT_ANIM_TYPE, 0);
        c.gradientSpeed = clamp(parseFloat(prefs.getString(KEY_GRADIENT_SPEED, "10"), 10f), 0.5f, 120f);

        c.liveBlur = prefs.getBoolean(KEY_LIVE_BLUR, true);
        c.liveBlurRadius = clamp(parseFloat(prefs.getString(KEY_LIVE_BLUR_RADIUS, "18"), 18f), 1f, 80f);

        c.beatPulse = prefs.getBoolean(KEY_BEAT_PULSE, false);
        c.beatSource = prefs.getInt(KEY_BEAT_SOURCE, 0);
        c.beatStrength = clamp(parseFloat(prefs.getString(KEY_BEAT_STRENGTH, "1.0"), 1.0f), 0f, 5f);

        c.peakHold = prefs.getBoolean(KEY_PEAK_HOLD, false);
        c.peakDropSpeed = clamp(parseFloat(prefs.getString(KEY_PEAK_DROP_SPEED, "0.015"), 0.015f), 0.001f, 0.25f);

        c.bloomEnabled = prefs.getBoolean(KEY_BLOOM_ENABLED, true);
        c.bloomColorMode = prefs.getInt(KEY_BLOOM_COLOR_MODE, 0);
        c.bloomRadiusDp = clamp(parseFloat(prefs.getString(KEY_BLOOM_RADIUS_DP, "8.0"), 8f), 0f, 40f);
        c.bloomAlpha = clamp(parseInt(prefs.getString(KEY_BLOOM_ALPHA, "120"), 120), 0, 255);

        c.numBars = clamp(parseInt(prefs.getString(KEY_NUM_BARS, "40"), 40), 8, 128);
        c.fps = clamp(parseInt(prefs.getString(KEY_FPS, "60"), 60), 15, 120);
        c.sensitivity = clamp(parseFloat(prefs.getString(KEY_SENSITIVITY, "1.1"), 1.1f), 0.1f, 5f);
        c.preemphasis = clamp(parseFloat(prefs.getString(KEY_PREEMPHASIS, "0.85"), 0.85f), 0f, 1f);
        c.tiltMax = clamp(parseFloat(prefs.getString(KEY_TILT_MAX, "10.0"), 10f), 1f, 30f);

        c.idleMode = prefs.getInt(KEY_IDLE_MODE, 0);
        c.musicOnly = prefs.getBoolean(KEY_MUSIC_ONLY, false);
        c.debugLog = prefs.getBoolean(KEY_DEBUG_LOG, false);
        return c;
    }

    public int[] resolvePalette(Integer coverColor) {
        switch (colorMode) {
            case 1: return new int[]{0xFFFF3B30, 0xFFFFCC00}; // Lava
            case 2: return new int[]{0xFFFF2D78, 0xFFFF9500}; // Sunset
            case 3: return new int[]{0xFF00E676, 0xFF00E5FF}; // Emerald
            case 4: return new int[]{0xFFFFFFFF, 0xFFE5E5EA}; // White
            case 5: return new int[]{0xFF0A84FF, 0xFF5E5CE6}; // Accent fallback
            case 6: {
                int[] parsed = parseHexList(customHex);
                if (parsed.length > 0) return parsed;
                return new int[]{0xFF94A9E3, 0xFFFF007F};
            }
            case 7: {
                if (coverColor != null) {
                    return new int[]{coverColor, brighten(coverColor, 1.35f)};
                }
                return new int[]{0xFF00E5FF, 0xFF9900FF};
            }
            case 0:
            default:
                return new int[]{0xFF00E5FF, 0xFF9900FF, 0xFFFF007F};
        }
    }

    public static int[] parseHexList(String raw) {
        if (raw == null || raw.trim().isEmpty()) return new int[0];
        String[] parts = raw.split(",");
        List<Integer> out = new ArrayList<>();
        for (String p : parts) {
            String s = p.trim();
            if (s.isEmpty()) continue;
            if (!s.startsWith("#")) s = "#" + s;
            try {
                out.add(Color.parseColor(s));
            } catch (IllegalArgumentException ignored) {
            }
        }
        int[] res = new int[out.size()];
        for (int i = 0; i < out.size(); i++) res[i] = out.get(i);
        return res;
    }

    private static int brighten(int color, float factor) {
        int a = Color.alpha(color);
        int r = clamp((int) (Color.red(color) * factor), 0, 255);
        int g = clamp((int) (Color.green(color) * factor), 0, 255);
        int b = clamp((int) (Color.blue(color) * factor), 0, 255);
        return Color.argb(a, r, g, b);
    }

    private static float parseFloat(String s, float def) {
        if (s == null) return def;
        try {
            return Float.parseFloat(s.trim().replace(',', '.'));
        } catch (Exception e) {
            return def;
        }
    }

    private static int parseInt(String s, int def) {
        if (s == null) return def;
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
