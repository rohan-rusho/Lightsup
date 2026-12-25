package com.rohanrusho.trailvault.ui.record;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.databinding.FragmentRecordBinding;
import com.rohanrusho.trailvault.tracking.model.TrackingSnapshot;
import com.rohanrusho.trailvault.tracking.service.LocationTrackingService;
import com.rohanrusho.trailvault.ui.journeys.JourneySummaryActivity;
import com.rohanrusho.trailvault.util.UnitFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * Immersive Live Recording screen with offline route canvas, compass dial, live telemetry,
 * bookmark creation, Pause/Resume, Discard, and Stop confirmation opening JourneySummaryActivity.
 */
public class RecordFragment extends Fragment {

    private FragmentRecordBinding binding;
    private TrailVaultApp app;
    private UnitSystem units = UnitSystem.METRIC;
    private JourneyType selectedType = JourneyType.MOTORCYCLE;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasFineLocation()) {
                    startRecordingService();
                } else {
                    Toast.makeText(requireContext(), "Fine location permission is required to record GPS routes.", Toast.LENGTH_LONG).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRecordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = (TrailVaultApp) requireActivity().getApplication();
        units = app.getPreferencesManager().getUnitSystem();
        selectedType = app.getPreferencesManager().getDefaultJourneyType();

        setupTypeChips();

        binding.btnLiveRecenter.setOnClickListener(v -> binding.liveRouteMap.resetCamera());
        binding.btnRecordStart.setOnClickListener(v -> attemptStartRecording());
        binding.btnRecordPauseResume.setOnClickListener(v -> togglePauseResume());
        binding.btnRecordStop.setOnClickListener(v -> confirmStop());
        binding.btnRecordDiscard.setOnClickListener(v -> confirmDiscard());
        binding.btnRecordBookmark.setOnClickListener(v -> showAddBookmarkDialog());

        app.getSettingsRepository().observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                units = s.unitSystem;
                binding.tvLiveSpeedUnit.setText(UnitFormatter.getSpeedUnit(units));
            }
        });

        app.getTrackingEngine().observeSnapshot().observe(getViewLifecycleOwner(), this::renderSnapshot);
    }

    private void setupTypeChips() {
        binding.chipGroupRecordType.removeAllViews();
        for (JourneyType t : JourneyType.values()) {
            Chip chip = new Chip(requireContext());
            chip.setText(t.getDisplayName());
            chip.setCheckable(true);
            chip.setChecked(t == selectedType);
            chip.setChipCornerRadius(999f);
            chip.setOnClickListener(v -> selectedType = t);
            binding.chipGroupRecordType.addView(chip);
        }
    }

    private void renderSnapshot(TrackingSnapshot snap) {
        if (binding == null || snap == null) return;
        boolean idle = snap.status == JourneyStatus.IDLE;
        boolean paused = snap.status == JourneyStatus.PAUSED;

        binding.scrollTypePicker.setVisibility(idle ? View.VISIBLE : View.GONE);
        binding.btnRecordStart.setVisibility(idle ? View.VISIBLE : View.GONE);
        binding.layoutActiveControls.setVisibility(idle ? View.GONE : View.VISIBLE);

        binding.tvRecordState.setText(idle ? getString(R.string.state_idle)
                : paused ? getString(R.string.state_paused) : getString(R.string.state_recording));
        binding.tvRecordAccuracy.setText(UnitFormatter.formatAccuracy(snap.currentAccuracyM, units));
        binding.tvRecordSignal.setText(snap.signalStatus.getLabel());
        binding.tvLiveProvider.setText("Provider: " + snap.activeProvider);

        binding.tvLiveSpeed.setText(UnitFormatter.formatSpeedNumber(snap.currentSpeedMs, units));
        binding.tvLiveSpeedUnit.setText(UnitFormatter.getSpeedUnit(units));
        binding.tvLiveDistance.setText(UnitFormatter.formatDistance(snap.distanceM, units));
        binding.tvLiveDuration.setText(UnitFormatter.formatDuration(snap.elapsedMs));
        binding.tvLiveAvg.setText(UnitFormatter.formatSpeed(snap.avgSpeedMs, units));
        binding.tvLiveMax.setText(UnitFormatter.formatSpeed(snap.maxSpeedMs, units));
        binding.tvLiveAlt.setText(snap.hasAltitude ? UnitFormatter.formatAltitude(snap.currentAltitudeM, units) : "—");
        binding.tvLiveAscent.setText(UnitFormatter.formatAltitude(snap.totalAscentM, units));
        binding.tvLiveMeta.setText("Descent: " + UnitFormatter.formatAltitude(snap.totalDescentM, units)
                + " · Points: " + snap.acceptedPoints
                + " · Stops: " + snap.stopCount
                + " · Bookmarks: " + snap.bookmarkCount);

        binding.liveCompass.setBearing(snap.currentBearingDeg);
        binding.liveRouteMap.setCurrentLocation(snap.currentLat, snap.currentLng, snap.hasCurrentLocation, snap.currentBearingDeg);
        binding.liveRouteMap.setData(snap.recentRoute, null, null);

        if (paused) {
            binding.btnRecordPauseResume.setText(R.string.action_resume);
            binding.btnRecordPauseResume.setIconResource(R.drawable.ic_play);
        } else {
            binding.btnRecordPauseResume.setText(R.string.action_pause);
            binding.btnRecordPauseResume.setIconResource(R.drawable.ic_pause);
        }
    }

    private boolean hasFineLocation() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void attemptStartRecording() {
        List<String> needed = new ArrayList<>();
        if (!hasFineLocation()) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!needed.isEmpty()) {
            permissionLauncher.launch(needed.toArray(new String[0]));
            return;
        }
        startRecordingService();
    }

    private void startRecordingService() {
        LocationTrackingService.startNew(requireContext(), selectedType, null);
    }

    private void togglePauseResume() {
        JourneyStatus st = app.getTrackingEngine().getStatus();
        if (st == JourneyStatus.RECORDING) {
            LocationTrackingService.sendAction(requireContext(), LocationTrackingService.ACTION_PAUSE);
        } else if (st == JourneyStatus.PAUSED) {
            LocationTrackingService.sendAction(requireContext(), LocationTrackingService.ACTION_RESUME);
        }
    }

    private void confirmStop() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.stop_confirm_title)
                .setMessage(R.string.stop_confirm_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    String completedId = app.getTrackingEngine().getSnapshot().journeyId;
                    LocationTrackingService.sendAction(requireContext(), LocationTrackingService.ACTION_STOP);
                    if (completedId != null) {
                        Intent i = new Intent(requireContext(), JourneySummaryActivity.class);
                        i.putExtra(JourneySummaryActivity.EXTRA_JOURNEY_ID, completedId);
                        startActivity(i);
                    }
                })
                .show();
    }

    private void confirmDiscard() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.discard_confirm_title)
                .setMessage(R.string.discard_confirm_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_discard, (d, w) ->
                        LocationTrackingService.sendAction(requireContext(), LocationTrackingService.ACTION_DISCARD))
                .show();
    }

    private void showAddBookmarkDialog() {
        TrackingSnapshot snap = app.getTrackingEngine().getSnapshot();
        if (!snap.hasCurrentLocation) {
            Toast.makeText(requireContext(), "Waiting for a GPS fix before adding a bookmark.", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        EditText etTitle = new EditText(requireContext());
        etTitle.setHint("Bookmark name");
        layout.addView(etTitle);

        Spinner spCat = new Spinner(requireContext());
        String[] labels = new String[BookmarkCategory.values().length];
        for (int i = 0; i < BookmarkCategory.values().length; i++) {
            labels[i] = BookmarkCategory.values()[i].getDisplayName();
        }
        spCat.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels));
        layout.addView(spCat);

        EditText etNote = new EditText(requireContext());
        etNote.setHint("Optional note");
        layout.addView(etNote);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Bookmark")
                .setView(layout)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    BookmarkCategory cat = BookmarkCategory.values()[spCat.getSelectedItemPosition()];
                    app.getTrackingEngine().addBookmarkAtCurrentLocation(
                            etTitle.getText().toString(),
                            cat,
                            etNote.getText().toString()
                    );
                    Toast.makeText(requireContext(), "Bookmark saved locally", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
