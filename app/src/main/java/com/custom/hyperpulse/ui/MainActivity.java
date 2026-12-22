package com.custom.hyperpulse.ui;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.custom.hyperpulse.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private TextView headerTitle;
    private ImageView headerIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View topHeader = findViewById(R.id.top_header);
        View bottomWrapper = findViewById(R.id.bottom_blur_wrapper);
        View blurBg = findViewById(R.id.bottom_blur_bg);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        headerTitle = findViewById(R.id.header_title);
        headerIcon = findViewById(R.id.header_icon);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_container), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topHeader.setPadding(
                    topHeader.getPaddingLeft(),
                    systemBars.top + dp(12),
                    topHeader.getPaddingRight(),
                    dp(12)
            );
            bottomWrapper.setTranslationY(-systemBars.bottom);
            return insets;
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurBg != null) {
            blurBg.setRenderEffect(RenderEffect.createBlurEffect(24f, 24f, Shader.TileMode.CLAMP));
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchTab(new HomeFragment(), "HyperPulse", android.R.drawable.ic_media_play);
                return true;
            } else if (id == R.id.nav_settings) {
                switchTab(new SettingsFragment(), "Настройки", android.R.drawable.ic_menu_preferences);
                return true;
            } else if (id == R.id.nav_info) {
                switchTab(new InfoFragment(), "Инфо и кредиты", android.R.drawable.ic_menu_info_details);
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    private void switchTab(Fragment fragment, String title, int iconRes) {
        headerTitle.setText(title);
        headerIcon.setImageResource(iconRes);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host_container, fragment)
                .commit();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
