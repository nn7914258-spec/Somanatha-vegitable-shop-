package com.somannth.pae;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;
import com.somannth.pae.data.PrefsManager;

/**
 * Application entry point for Somanatha Vegetable Shop Pay.
 * Initializes Firebase and applies the saved Dark/Light theme mode.
 */
public class SomanathaApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        PrefsManager prefs = new PrefsManager(this);
        applySavedTheme(prefs.isLightMode());

        FirebaseApp.initializeApp(this);
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception ignored) {
            // Persistence may already be enabled or unavailable in tests
        }
    }

    public static void applySavedTheme(boolean lightMode) {
        AppCompatDelegate.setDefaultNightMode(
                lightMode ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES
        );
    }
}
