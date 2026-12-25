package com.rohanrusho.trailvault.ui.settings;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.databinding.ActivityPrivacyBinding;

/**
 * Displays live permission overview and TrailVault's strict offline/privacy guarantee.
 */
public class PrivacyActivity extends AppCompatActivity {

    private ActivityPrivacyBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPrivacyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnPrivacyBack.setOnClickListener(v -> finish());
        binding.btnOpenAppSettings.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.fromParts("package", getPackageName(), null));
            startActivity(i);
        });
        refreshPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissions();
    }

    private void refreshPermissions() {
        boolean fine = granted(Manifest.permission.ACCESS_FINE_LOCATION);
        boolean bg = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
        boolean notif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || granted(Manifest.permission.POST_NOTIFICATIONS);
        boolean net = granted(Manifest.permission.INTERNET);

        binding.tvPermissionStatus.setText(
                "PERMISSION OVERVIEW\n\n" +
                        "• Precise Location: " + (fine ? "Granted" : "Not granted") + "\n" +
                        "• Background Location: " + (bg ? "Granted" : "Not granted") + "\n" +
                        "• Notifications: " + (notif ? "Granted" : "Not granted") + "\n" +
                        "• INTERNET Permission: " + (net ? "PRESENT" : "Removed (Strictly Offline)")
        );
    }

    private boolean granted(String p) {
        return ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED;
    }
}
