package com.custom.hyperpulse.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.custom.hyperpulse.config.PulseConfig;
import com.google.android.material.materialswitch.MaterialSwitch;

public final class MainActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private ValueAnimator gradientAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getPrefsSafe();

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(0xFF0B0D12);
        root.setPadding(dp(16), dp(24), dp(16), dp(32));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col);

        // Hero card with animated HyperOS 3 gradient
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1E3C72, 0xFF2A5298, 0xFF6A11CB}
        );
        heroBg.setCornerRadius(dp(24));
        hero.setBackground(heroBg);
        col.addView(hero);

        TextView title = new TextView(this);
        title.setText("HyperPulse");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26f);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        hero.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Lockscreen & Fullscreen AOD Visualizer • HyperOS 3");
        subtitle.setTextColor(0xDDFFFFFF);
        subtitle.setTextSize(13f);
        subtitle.setPadding(0, dp(4), 0, dp(16));
        hero.addView(subtitle);

        MaterialSwitch swEnabled = makeSwitch("Enable HyperPulse", PulseConfig.KEY_ENABLED, true);
        swEnabled.setTextColor(Color.WHITE);
        hero.addView(swEnabled);

        startHeroGradientAnimation(heroBg);

        // Section: Layers & AOD
        col.addView(sectionHeader("Layers & Fullscreen AOD"));
        LinearLayout cardLayers = makeCard();
        cardLayers.addView(makeSwitch("Lockscreen Visualizer", PulseConfig.KEY_LOCKSCREEN_ENABLED, true));
        cardLayers.addView(makeSwitch("Fullscreen AOD Visualizer", PulseConfig.KEY_AOD_ENABLED, true));
        EditText etAodScale = makeInput("AOD Height Scale (0.15 - 1.0)", PulseConfig.KEY_AOD_HEIGHT_SCALE, "0.55");
        cardLayers.addView(etAodScale);
        EditText etAlpha = makeInput("Layer Alpha (5 - 100)", PulseConfig.KEY_LAYER_ALPHA, "90");
        cardLayers.addView(etAlpha);
        col.addView(cardLayers);

        // Section: Shape & Colors
        col.addView(sectionHeader("Appearance & Gradients"));
        LinearLayout cardStyle = makeCard();
        Spinner spShape = makeSpinner(
                new String[]{"Square Bars", "Rounded Bars", "Lasers", "Filled Wave", "Wave", "Radial", "Floating Circles"},
                PulseConfig.KEY_SHAPE_MODE, 1
        );
        cardStyle.addView(labeled("Shape", spShape));

        Spinner spColorMode = makeSpinner(
                new String[]{"Spectrum", "Lava", "Sunset", "Emerald", "White", "Accent", "Custom HEX", "Album Cover"},
                PulseConfig.KEY_COLOR_MODE, 0
        );
        cardStyle.addView(labeled("Color Mode", spColorMode));

        EditText etHex = makeInput("Custom HEX (comma separated)", PulseConfig.KEY_CUSTOM_HEX, "#00E5FF,#9900FF,#FF007F");
        cardStyle.addView(etHex);

        cardStyle.addView(makeSwitch("Animated Gradient", PulseConfig.KEY_ANIMATED_GRADIENT, false));
        EditText etGradSpeed = makeInput("Gradient Speed", PulseConfig.KEY_GRADIENT_SPEED, "10");
        cardStyle.addView(etGradSpeed);
        EditText etMaxHeight = makeInput("Max Height (dp)", PulseConfig.KEY_MAX_HEIGHT_DP, "32");
        cardStyle.addView(etMaxHeight);
        col.addView(cardStyle);

        // Section: Blur, Bloom & Peak
        col.addView(sectionHeader("Effects"));
        LinearLayout cardFx = makeCard();
        cardFx.addView(makeSwitch("Live Blur (RenderEffect)", PulseConfig.KEY_LIVE_BLUR, true));
        EditText etBlurRadius = makeInput("Live Blur Radius", PulseConfig.KEY_LIVE_BLUR_RADIUS, "18");
        cardFx.addView(etBlurRadius);

        cardFx.addView(makeSwitch("Bloom", PulseConfig.KEY_BLOOM_ENABLED, true));
        EditText etBloomRadius = makeInput("Bloom Radius (dp)", PulseConfig.KEY_BLOOM_RADIUS_DP, "8.0");
        cardFx.addView(etBloomRadius);
        EditText etBloomAlpha = makeInput("Bloom Alpha (0 - 255)", PulseConfig.KEY_BLOOM_ALPHA, "120");
        cardFx.addView(etBloomAlpha);

        cardFx.addView(makeSwitch("Peak Hold", PulseConfig.KEY_PEAK_HOLD, false));
        cardFx.addView(makeSwitch("Beat Pulse", PulseConfig.KEY_BEAT_PULSE, false));
        cardFx.addView(makeSwitch("Music Only (skip voice/notes)", PulseConfig.KEY_MUSIC_ONLY, false));
        cardFx.addView(makeSwitch("Debug Log", PulseConfig.KEY_DEBUG_LOG, false));
        col.addView(cardFx);

        // Save button
        Button btnSave = new Button(this);
        btnSave.setText("Save & Apply");
        btnSave.setAllCaps(false);
        btnSave.setTextColor(Color.WHITE);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(0xFF0A84FF);
        btnBg.setCornerRadius(dp(16));
        btnSave.setBackground(btnBg);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        );
        btnLp.topMargin = dp(16);
        col.addView(btnSave, btnLp);

        btnSave.setOnClickListener(v -> {
            prefs.edit()
                    .putString(PulseConfig.KEY_AOD_HEIGHT_SCALE, etAodScale.getText().toString().trim())
                    .putInt(PulseConfig.KEY_LAYER_ALPHA, parseIntSafe(etAlpha.getText().toString(), 90))
                    .putInt(PulseConfig.KEY_SHAPE_MODE, spShape.getSelectedItemPosition())
                    .putInt(PulseConfig.KEY_COLOR_MODE, spColorMode.getSelectedItemPosition())
                    .putString(PulseConfig.KEY_CUSTOM_HEX, etHex.getText().toString().trim())
                    .putString(PulseConfig.KEY_GRADIENT_SPEED, etGradSpeed.getText().toString().trim())
                    .putString(PulseConfig.KEY_MAX_HEIGHT_DP, etMaxHeight.getText().toString().trim())
                    .putString(PulseConfig.KEY_LIVE_BLUR_RADIUS, etBlurRadius.getText().toString().trim())
                    .putString(PulseConfig.KEY_BLOOM_RADIUS_DP, etBloomRadius.getText().toString().trim())
                    .putString(PulseConfig.KEY_BLOOM_ALPHA, etBloomAlpha.getText().toString().trim())
                    .apply();
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        });

        // Section: Credits
        col.addView(sectionHeader("Credits"));
        LinearLayout cardCredits = makeCard();
        TextView credits = new TextView(this);
        credits.setText(
                "Author: Nautifell\n" +
                "Architecture & Code: Gemini\n" +
                "CI/CD: GitHub Actions\n" +
                "Safe mode: JamesDSP compatible (no AudioEffect hijack)"
        );
        credits.setTextColor(0xCCFFFFFF);
        credits.setTextSize(13f);
        cardCredits.addView(credits);
        col.addView(cardCredits);

        setContentView(root);
    }

    private void startHeroGradientAnimation(GradientDrawable bg) {
        gradientAnimator = ValueAnimator.ofFloat(0f, 1f);
        gradientAnimator.setDuration(7000L);
        gradientAnimator.setRepeatCount(ValueAnimator.INFINITE);
        gradientAnimator.setRepeatMode(ValueAnimator.REVERSE);
        gradientAnimator.setInterpolator(new LinearInterpolator());
        gradientAnimator.addUpdateListener(anim -> {
            float f = (float) anim.getAnimatedValue();
            int c1 = blend(0xFF1E3C72, 0xFF6A11CB, f);
            int c2 = blend(0xFF2A5298, 0xFF00B4DB, f);
            int c3 = blend(0xFF6A11CB, 0xFFFF2D78, f);
            bg.setColors(new int[]{c1, c2, c3});
        });
        gradientAnimator.start();
    }

    @Override
    protected void onDestroy() {
        if (gradientAnimator != null) gradientAnimator.cancel();
        super.onDestroy();
    }

    private SharedPreferences getPrefsSafe() {
        try {
            return getSharedPreferences(PulseConfig.PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (Throwable ignored) {
            return getSharedPreferences(PulseConfig.PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    private TextView sectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF9AA4B2);
        tv.setTextSize(12f);
        tv.setPadding(dp(4), dp(18), 0, dp(8));
        return tv;
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF141822);
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        return card;
    }

    private MaterialSwitch makeSwitch(String label, String key, boolean def) {
        MaterialSwitch sw = new MaterialSwitch(this);
        sw.setText(label);
        sw.setTextColor(0xFFF2F5F9);
        sw.setChecked(prefs.getBoolean(key, def));
        sw.setPadding(0, dp(6), 0, dp(6));
        sw.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean(key, isChecked).apply()
        );
        return sw;
    }

    private EditText makeInput(String hint, String key, String def) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(0xFF6B7280);
        et.setTextColor(Color.WHITE);
        et.setTextSize(14f);
        et.setText(prefs.getString(key, def));
        et.setPadding(0, dp(10), 0, dp(8));
        return et;
    }

    private Spinner makeSpinner(String[] items, String key, int defIdx) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, items
        );
        sp.setAdapter(adapter);
        sp.setSelection(prefs.getInt(key, defIdx));
        return sp;
    }

    private View labeled(String label, View field) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(6), 0, dp(6));
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(0xFFB0B8C4);
        tv.setTextSize(12f);
        box.addView(tv);
        box.addView(field);
        return box;
    }

    private int parseIntSafe(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static int blend(int c1, int c2, float t) {
        int a = (int) (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * t);
        int r = (int) (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t);
        int g = (int) (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t);
        int b = (int) (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t);
        return Color.argb(a, r, g, b);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
