package com.custom.hyperpulse.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.custom.hyperpulse.R;
import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);
        MaterialSwitch swEnabled = v.findViewById(R.id.switch_visualizer);

        SharedPreferences prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
        swEnabled.setChecked(prefs.getBoolean("visualizer_enabled", true));
        swEnabled.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean("visualizer_enabled", isChecked).apply()
        );
        return v;
    }
}
