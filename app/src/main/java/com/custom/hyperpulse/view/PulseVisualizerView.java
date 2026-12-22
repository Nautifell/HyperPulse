package com.custom.hyperpulse.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.palette.graphics.Palette;

import com.custom.hyperpulse.config.PulseConfig;

public final class PulseVisualizerView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bloomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint peakPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path wavePath = new Path();

    private PulseConfig config = new PulseConfig();
    private boolean playing = false;
    private boolean isVoiceOrNote = false;
    private boolean aodMode = false;
    private Integer coverColor = null;

    private float[] levels = new float[40];
    private float[] peaks = new float[40];
    private float phase = 0f;
    private long lastFrameMs = 0L;

    private final Runnable frameRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow()) return;
            long now = SystemClock.uptimeMillis();
            float dt = lastFrameMs == 0L ? 0.016f : Math.min(0.05f, (now - lastFrameMs) / 1000f);
            lastFrameMs = now;

            updateSimulation(dt, now);
            invalidate();

            long delay = Math.max(8L, 1000L / Math.max(15, config.fps));
            postDelayed(this, delay);
        }
    };

    public PulseVisualizerView(Context context) {
        super(context);
        setWillNotDraw(false);
        barPaint.setStyle(Paint.Style.FILL);
        bloomPaint.setStyle(Paint.Style.FILL);
        peakPaint.setStyle(Paint.Style.FILL);
        peakPaint.setColor(0xFFFFFFFF);
    }

    public void updateConfig(PulseConfig newConfig) {
        if (newConfig == null) return;
        this.config = newConfig;
        if (levels.length != config.numBars) {
            levels = new float[config.numBars];
            peaks = new float[config.numBars];
        }
        applyBlurEffect();
        setAlpha(config.enabled ? config.layerAlpha : 0f);
        invalidate();
    }

    public void setPlayingState(boolean playing, boolean isVoiceOrNote) {
        this.playing = playing;
        this.isVoiceOrNote = isVoiceOrNote;
    }

    public void setAodMode(boolean aodMode) {
        this.aodMode = aodMode;
        applyBlurEffect();
    }

    public void setCoverArtwork(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            coverColor = null;
            return;
        }
        try {
            Palette p = Palette.from(bitmap).generate();
            int swatchColor = p.getVibrantColor(
                    p.getDominantColor(Color.CYAN)
            );
            coverColor = swatchColor;
        } catch (Throwable ignored) {
            coverColor = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastFrameMs = SystemClock.uptimeMillis();
        removeCallbacks(frameRunnable);
        post(frameRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(frameRunnable);
        super.onDetachedFromWindow();
    }

    private void applyBlurEffect() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        try {
            if (config.liveBlur && !aodMode) {
                float r = Math.max(1f, config.liveBlurRadius * 0.35f);
                RenderEffect effect = RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP);
                setRenderEffect(effect);
            } else {
                setRenderEffect(null);
            }
        } catch (Throwable ignored) {
            setRenderEffect(null);
        }
    }

    private void updateSimulation(float dt, long nowMs) {
        int n = levels.length;
        boolean activeAudio = playing && !(config.musicOnly && isVoiceOrNote);
        float t = nowMs * 0.001f;

        if (config.animatedGradient) {
            float speed = Math.max(0.5f, config.gradientSpeed);
            phase += dt / speed;
        } else {
            phase = 0f;
        }

        float bassEnv = 0f;
        for (int i = 0; i < n; i++) {
            float norm = (float) i / Math.max(1, n - 1);
            float tilt = (float) Math.pow(1.0f + norm * (config.tiltMax / 10f), config.preemphasis);
            float target = 0f;

            if (activeAudio) {
                float wave1 = 0.5f + 0.5f * (float) Math.sin(t * 5.2f - i * 0.32f);
                float wave2 = 0.5f + 0.5f * (float) Math.cos(t * 9.7f + i * 0.19f);
                float lowBoost = (float) Math.exp(-norm * 3.0f) * (0.5f + 0.5f * (float) Math.sin(t * 3.1f));
                target = Math.min(1f, (wave1 * 0.45f + wave2 * 0.35f + lowBoost * 0.5f) * tilt * 0.65f * config.sensitivity);
                if (i < Math.max(2, n / 6)) {
                    bassEnv = Math.max(bassEnv, target);
                }
            } else {
                switch (config.idleMode) {
                    case 1: // Sine
                        target = 0.14f + 0.10f * (float) Math.sin(t * 2.4f + i * 0.35f);
                        break;
                    case 2: // Ping-pong
                        float pos = 0.5f + 0.5f * (float) Math.sin(t * 2.0f);
                        target = 0.25f * (float) Math.exp(-Math.pow((norm - pos) * 6f, 2));
                        break;
                    case 3: // Underlines
                        target = 0.06f;
                        break;
                    default:
                        target = 0f;
                        break;
                }
            }

            float speed = target > levels[i] ? 16f : 7f;
            levels[i] += (target - levels[i]) * Math.min(1f, dt * speed);

            if (config.peakHold) {
                if (levels[i] >= peaks[i]) {
                    peaks[i] = levels[i];
                } else {
                    peaks[i] = Math.max(0f, peaks[i] - config.peakDropSpeed * (dt * 60f));
                }
            }
        }

        if (config.beatPulse && activeAudio) {
            float scale = 1f + bassEnv * 0.06f * config.beatStrength;
            setScaleX(scale);
            setScaleY(scale);
        } else {
            setScaleX(1f);
            setScaleY(1f);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!config.enabled) return;
        if (aodMode && !config.aodEnabled) return;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float maxHeightPx = config.maxHeightDp * density;
        if (aodMode) {
            maxHeightPx *= config.aodHeightScale;
        }

        int[] palette = config.resolvePalette(coverColor);
        Shader shader = buildShader(w, h, palette);
        barPaint.setShader(shader);

        if (config.bloomEnabled && !aodMode) {
            float radiusPx = Math.max(1f, config.bloomRadiusDp * density);
            bloomPaint.setMaskFilter(new BlurMaskFilter(radiusPx, BlurMaskFilter.Blur.NORMAL));
            int bloomBase = config.bloomColorMode == 1 ? 0xFFFFFFFF : palette[0];
            bloomPaint.setColor(Color.argb(
                    Math.min(255, Math.max(0, config.bloomAlpha)),
                    Color.red(bloomBase),
                    Color.green(bloomBase),
                    Color.blue(bloomBase)
            ));
        } else {
            bloomPaint.setMaskFilter(null);
        }

        float baseY = resolveBaseY(h, maxHeightPx);

        switch (config.shapeMode) {
            case 5: // Radial
                drawRadial(canvas, w / 2f, h / 2f, Math.min(w, h) * 0.16f, maxHeightPx);
                break;
            case 3: // Filled wave
            case 4: // Wave
                drawWave(canvas, w, baseY, maxHeightPx, config.shapeMode == 3);
                break;
            case 6: // Floating circles
                drawCircles(canvas, w, baseY, maxHeightPx);
                break;
            case 2: // Lasers
                drawBars(canvas, w, baseY, maxHeightPx, 0f, true);
                break;
            case 0: // Square bars
                drawBars(canvas, w, baseY, maxHeightPx, 0f, false);
                break;
            case 1: // Rounded bars
            default:
                drawBars(canvas, w, baseY, maxHeightPx, 6f * density, false);
                break;
        }
    }

    private float resolveBaseY(int h, float maxHeightPx) {
        switch (config.renderDirection) {
            case 1: return maxHeightPx + 12f;          // top inside
            case 2: return h * 0.5f;                   // center
            case 3: return h - 4f;                     // bottom outside
            case 4: return maxHeightPx + 4f;           // top outside
            case 0:
            default: return h - 16f;                   // bottom inside
        }
    }

    private Shader buildShader(int w, int h, int[] colors) {
        if (colors.length == 1) {
            int c = colors[0];
            colors = new int[]{c, c};
        }
        float shift = config.animatedGradient ? phase : 0f;
        if (config.gradientAnimType == 2) {
            return new SweepGradient(w * 0.5f, h * 0.5f, colors, null);
        }
        float offset = (shift % 1f) * w;
        if (config.gradientOrientation == 1) {
            return new LinearGradient(0f, h, 0f, 0f, colors, null, Shader.TileMode.MIRROR);
        }
        return new LinearGradient(offset - w, 0f, offset + w, 0f, colors, null, Shader.TileMode.MIRROR);
    }

    private void drawBars(Canvas canvas, int w, float baseY, float maxH, float radius, boolean laser) {
        int n = levels.length;
        float gap = Math.max(2f, w * 0.004f);
        float barW = Math.max(2f, (w - gap * (n - 1)) / n);

        for (int i = 0; i < n; i++) {
            float barH = Math.max(2f, levels[i] * maxH);
            float left = i * (barW + gap);
            float top = baseY - barH;
            rect.set(left, top, left + barW, baseY);

            if (config.bloomEnabled && !aodMode) {
                canvas.drawRoundRect(rect, radius, radius, bloomPaint);
            }
            if (laser) {
                float coreW = Math.max(1.5f, barW * 0.35f);
                float cx = left + (barW - coreW) * 0.5f;
                rect.set(cx, top, cx + coreW, baseY);
            }
            canvas.drawRoundRect(rect, radius, radius, barPaint);

            if (config.peakHold) {
                float py = baseY - peaks[i] * maxH - 4f;
                canvas.drawCircle(left + barW * 0.5f, py, Math.max(2f, barW * 0.25f), peakPaint);
            }
        }
    }

    private void drawWave(Canvas canvas, int w, float baseY, float maxH, boolean filled) {
        wavePath.reset();
        int n = levels.length;
        float step = (float) w / Math.max(1, n - 1);
        for (int i = 0; i < n; i++) {
            float x = i * step;
            float y = baseY - levels[i] * maxH;
            if (i == 0) wavePath.moveTo(x, y);
            else wavePath.lineTo(x, y);
        }
        if (filled) {
            wavePath.lineTo(w, baseY);
            wavePath.lineTo(0f, baseY);
            wavePath.close();
            barPaint.setStyle(Paint.Style.FILL);
        } else {
            barPaint.setStyle(Paint.Style.STROKE);
            barPaint.setStrokeWidth(4f);
        }
        canvas.drawPath(wavePath, barPaint);
        barPaint.setStyle(Paint.Style.FILL);
    }

    private void drawRadial(Canvas canvas, float cx, float cy, float baseR, float maxH) {
        int n = levels.length;
        for (int i = 0; i < n; i++) {
            double angle = (2.0 * Math.PI * i) / n;
            float r2 = baseR + levels[i] * maxH * 0.7f;
            float x1 = cx + (float) Math.cos(angle) * baseR;
            float y1 = cy + (float) Math.sin(angle) * baseR;
            float x2 = cx + (float) Math.cos(angle) * r2;
            float y2 = cy + (float) Math.sin(angle) * r2;
            barPaint.setStrokeWidth(5f);
            canvas.drawLine(x1, y1, x2, y2, barPaint);
        }
    }

    private void drawCircles(Canvas canvas, int w, float baseY, float maxH) {
        int n = levels.length;
        float step = (float) w / Math.max(1, n);
        for (int i = 0; i < n; i++) {
            float cx = (i + 0.5f) * step;
            float cy = baseY - levels[i] * maxH;
            float r = Math.max(3f, levels[i] * 14f);
            canvas.drawCircle(cx, cy, r, barPaint);
        }
    }
}
