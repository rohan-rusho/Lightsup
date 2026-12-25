package com.rohanrusho.trailvault.ui.settings;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rohanrusho.trailvault.BuildConfig;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.backup.BackupManager;
import com.rohanrusho.trailvault.backup.RestoreManager;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.model.ThemeMode;
import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.databinding.FragmentSettingsBinding;
import com.rohanrusho.trailvault.util.AppExecutors;
import com.rohanrusho.trailvault.util.DateUtils;
import com.rohanrusho.trailvault.util.StorageUtils;
import com.rohanrusho.trailvault.util.UnitFormatter;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Full settings, ZIP backup & restore, storage inspection, privacy overview, and clear-data controls.
 */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private TrailVaultApp app;
    private AppSettingsEntity settings = new AppSettingsEntity();

    private final ActivityResultLauncher<String> backupLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/zip"), this::performBackup);

    private final ActivityResultLauncher<String[]> restoreLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::performRestore);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = (TrailVaultApp) requireActivity().getApplication();

        binding.tvAboutVersion.setText("TrailVault v" + BuildConfig.VERSION_NAME + " · Md. Rohan Islam");

        app.getSettingsRepository().observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s == null) return;
            settings = s;
            renderSettings(s);
        });

        binding.rowSettingTheme.setOnClickListener(v -> pickTheme());
        binding.rowSettingUnits.setOnClickListener(v -> pickUnits());
        binding.rowSettingName.setOnClickListener(v -> editDisplayName());
        binding.rowSettingMode.setOnClickListener(v -> pickTrackingMode());
        binding.rowSettingInterval.setOnClickListener(v -> pickInterval());
        binding.rowSettingDistance.setOnClickListener(v -> pickMinDistance());
        binding.rowSettingAccuracy.setOnClickListener(v -> pickAccuracy());

        binding.switchAutoStop.setOnCheckedChangeListener((b, checked) -> {
            if (settings.autoStopEnabled != checked) {
                settings.autoStopEnabled = checked;
                save();
            }
        });
        binding.switchNotifStats.setOnCheckedChangeListener((b, checked) -> {
            if (settings.showNotificationStats != checked) {
                settings.showNotificationStats = checked;
                save();
            }
        });

        binding.btnBackupZip.setOnClickListener(v ->
                backupLauncher.launch("trailvault_backup_" + DateUtils.formatFileTimestamp(System.currentTimeMillis()) + ".zip"));
        binding.btnRestoreZip.setOnClickListener(v ->
                restoreLauncher.launch(new String[]{"application/zip", "application/octet-stream"}));
        binding.btnClearAllData.setOnClickListener(v -> confirmClearAll());

        binding.rowPrivacyInfo.setOnClickListener(v -> startActivity(new Intent(requireContext(), PrivacyActivity.class)));
        binding.rowBatterySettings.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));

        refreshStorageUsage();
    }

    private void renderSettings(AppSettingsEntity s) {
        binding.rowSettingTheme.setText("Theme: " + s.themeMode.getDisplayName());
        binding.rowSettingUnits.setText("Units: " + s.unitSystem.getDisplayName());
        binding.rowSettingName.setText("Display Name: " + (s.userDisplayName == null ? "Explorer" : s.userDisplayName));
        binding.rowSettingMode.setText("Tracking Mode: " + s.trackingMode.getDisplayName());
        binding.rowSettingInterval.setText("GPS Interval: " + (s.gpsIntervalMs / 1000L) + " seconds");
        binding.rowSettingDistance.setText("Min Distance: " + (int) s.minDistanceM + " m");
        binding.rowSettingAccuracy.setText("Accuracy Threshold: " + (int) s.accuracyThresholdM + " m");
        binding.switchAutoStop.setChecked(s.autoStopEnabled);
        binding.switchNotifStats.setChecked(s.showNotificationStats);
    }

    private void pickTheme() {
        ThemeMode[] modes = ThemeMode.values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) labels[i] = modes[i].getDisplayName();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Appearance")
                .setItems(labels, (d, which) -> {
                    settings.themeMode = modes[which];
                    save();
                })
                .show();
    }

    private void pickUnits() {
        UnitSystem[] vals = UnitSystem.values();
        String[] labels = new String[vals.length];
        for (int i = 0; i < vals.length; i++) labels[i] = vals[i].getDisplayName();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Units")
                .setItems(labels, (d, which) -> {
                    settings.unitSystem = vals[which];
                    save();
                })
                .show();
    }

    private void editDisplayName() {
        EditText et = new EditText(requireContext());
        et.setText(settings.userDisplayName);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Display Name")
                .setView(et)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    settings.userDisplayName = et.getText().toString().trim().isEmpty() ? "Explorer" : et.getText().toString().trim();
                    save();
                })
                .show();
    }

    private void pickTrackingMode() {
        TrackingMode[] modes = TrackingMode.values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) labels[i] = modes[i].getDisplayName();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Tracking Mode")
                .setItems(labels, (d, which) -> {
                    TrackingMode m = modes[which];
                    settings.trackingMode = m;
                    settings.gpsIntervalMs = m.getDefaultIntervalMs();
                    settings.minDistanceM = m.getDefaultMinDistanceM();
                    settings.accuracyThresholdM = m.getDefaultAccuracyThresholdM();
                    save();
                })
                .show();
    }

    private void pickInterval() {
        long[] vals = {1000L, 2000L, 3000L, 5000L, 10000L};
        String[] labels = {"1 second", "2 seconds (Recommended)", "3 seconds", "5 seconds", "10 seconds"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("GPS Update Interval")
                .setItems(labels, (d, which) -> { settings.gpsIntervalMs = vals[which]; save(); })
                .show();
    }

    private void pickMinDistance() {
        float[] vals = {0f, 3f, 5f, 10f, 20f};
        String[] labels = {"0 m (Every fix)", "3 m (Recommended)", "5 m", "10 m", "20 m"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Minimum Distance")
                .setItems(labels, (d, which) -> { settings.minDistanceM = vals[which]; save(); })
                .show();
    }

    private void pickAccuracy() {
        float[] vals = {15f, 25f, 35f, 50f, 100f};
        String[] labels = {"15 m (Strict)", "25 m (Recommended)", "35 m", "50 m", "100 m (Lenient)"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Accuracy Threshold")
                .setItems(labels, (d, which) -> { settings.accuracyThresholdM = vals[which]; save(); })
                .show();
    }

    private void save() {
        app.getSettingsRepository().saveSettings(settings);
        app.getTrackingEngine().reloadSettings(settings);
    }

    private void performBackup(Uri uri) {
        if (uri == null) return;
        AppExecutors.getInstance().io().execute(() -> {
            try (OutputStream out = requireContext().getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("Cannot write backup file");
                BackupManager.BackupResult r = BackupManager.createBackup(app.getDatabase(), out);
                AppExecutors.getInstance().runOnMain(() ->
                        Toast.makeText(requireContext(),
                                "Backup complete: " + r.journeys + " journeys, " + r.points + " GPS points.",
                                Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                AppExecutors.getInstance().runOnMain(() ->
                        Toast.makeText(requireContext(), "Backup failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void performRestore(Uri uri) {
        if (uri == null) return;
        AppExecutors.getInstance().io().execute(() -> {
            try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IllegalStateException("Cannot open backup file");
                RestoreManager.RestoreResult r = RestoreManager.restoreBackup(app.getDatabase(), in, true);
                AppExecutors.getInstance().runOnMain(() -> {
                    Toast.makeText(requireContext(),
                            "Restored " + r.journeysImported + " journeys (" + r.journeysSkipped + " duplicates skipped).",
                            Toast.LENGTH_LONG).show();
                    refreshStorageUsage();
                });
            } catch (Exception e) {
                AppExecutors.getInstance().runOnMain(() ->
                        Toast.makeText(requireContext(), "Restore failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void confirmClearAll() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Clear ALL TrailVault data?")
                .setMessage("This permanently deletes every journey, GPS point, stop, bookmark, and note on this device. Consider creating a ZIP backup first.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete Everything", (d, w) -> app.getJourneyRepository().clearAllData(() -> {
                    Toast.makeText(requireContext(), "All local journey data cleared.", Toast.LENGTH_SHORT).show();
                    refreshStorageUsage();
                }))
                .show();
    }

    private void refreshStorageUsage() {
        AppExecutors.getInstance().io().execute(() -> {
            long dbBytes = StorageUtils.getDatabaseSizeBytes(requireContext());
            long cacheBytes = StorageUtils.getDirectorySizeBytes(requireContext().getCacheDir());
            AppExecutors.getInstance().runOnMain(() -> {
                if (binding != null) {
                    binding.tvStorageUsage.setText("Database: " + UnitFormatter.formatFileSize(dbBytes)
                            + "  ·  Export cache: " + UnitFormatter.formatFileSize(cacheBytes));
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
