package com.example.medimate.ui.activities;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.appcompat.app.AppCompatActivity;
import com.example.medimate.databinding.ActivitySplashBinding;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2000;
    private ActivitySplashBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Fade in animation
        binding.ivLogo.setAlpha(0f);
        binding.tvAppName.setAlpha(0f);

        ObjectAnimator logoFadeIn = ObjectAnimator.ofFloat(binding.ivLogo,
                View.ALPHA, 0f, 1f);
        logoFadeIn.setDuration(1000);
        logoFadeIn.setInterpolator(new AccelerateDecelerateInterpolator());
        logoFadeIn.start();

        ObjectAnimator textFadeIn = ObjectAnimator.ofFloat(binding.tvAppName,
                View.ALPHA, 0f, 1f);
        textFadeIn.setDuration(1000);
        textFadeIn.setStartDelay(500);
        textFadeIn.setInterpolator(new AccelerateDecelerateInterpolator());
        textFadeIn.start();

        // Navigate to MainActivity after delay
        new Handler().postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }, SPLASH_DURATION);
    }
}