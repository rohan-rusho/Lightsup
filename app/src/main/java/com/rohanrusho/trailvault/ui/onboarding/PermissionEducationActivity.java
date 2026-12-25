package com.rohanrusho.trailvault.ui.onboarding;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.databinding.ActivityPermissionEducationBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * Transparent permission education screen shown on first launch.
 */
public class PermissionEducationActivity extends AppCompatActivity {

    private final ActivityResultLauncher<String[]> launcher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> finish());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityPermissionEducationBinding b = ActivityPermissionEducationBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        TrailVaultApp app = (TrailVaultApp) getApplication();
        app.getPreferencesManager().setSeenPermissionEducation(true);

        b.btnGrantPermissions.setOnClickListener(v -> {
            List<String> perms = new ArrayList<>();
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
            perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            launcher.launch(perms.toArray(new String[0]));
        });
        b.btnSkipPermissions.setOnClickListener(v -> finish());
    }
}
