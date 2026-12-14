package com.fadcam.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.fadcam.Constants;
import com.fadcam.FLog;
import com.fadcam.MainActivity;
import com.fadcam.R;
import com.fadcam.SharedPreferencesManager;
import com.google.android.material.button.MaterialButton;

/**
 * Single-step onboarding: grant the permissions LensLock needs, then start.
 */
public class OnboardingActivity extends AppCompatActivity {

    private MaterialButton doneButton;
    private boolean permissionsGranted;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
            getWindow().setStatusBarContrastEnforced(false);
        }

        doneButton = findViewById(R.id.onboarding_done);
        updateDoneState();
        doneButton.setOnClickListener(v -> {
            if (permissionsGranted) finishOnboarding();
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.onboarding_container, new OnboardingPermissionsFragment())
                    .commit();
        }
    }

    public void onPermissionsStateChanged() {
        OnboardingPermissionsFragment fragment =
                (OnboardingPermissionsFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.onboarding_container);
        permissionsGranted = fragment != null && fragment.arePermissionsGranted();
        updateDoneState();
    }

    private void updateDoneState() {
        if (doneButton == null) return;
        doneButton.setEnabled(permissionsGranted);
        doneButton.setAlpha(permissionsGranted ? 1f : 0.45f);
    }

    public void finishOnboarding() {
        SharedPreferencesManager preferences = SharedPreferencesManager.getInstance(this);
        preferences.sharedPreferences.edit()
                .putBoolean(Constants.COMPLETED_ONBOARDING_KEY, true)
                .commit();
        preferences.setShowOnboarding(false);
        FLog.d("OnboardingActivity", "Onboarding marked as completed");

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
