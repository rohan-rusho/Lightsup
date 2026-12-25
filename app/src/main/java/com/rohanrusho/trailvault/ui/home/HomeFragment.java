package com.rohanrusho.trailvault.ui.home;

import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.databinding.FragmentHomeBinding;
import com.rohanrusho.trailvault.ui.MainActivity;
import com.rohanrusho.trailvault.ui.journeys.JourneyAdapter;
import com.rohanrusho.trailvault.ui.journeys.JourneyDetailActivity;
import com.rohanrusho.trailvault.util.DateUtils;
import com.rohanrusho.trailvault.util.UnitFormatter;

/**
 * Home dashboard backed entirely by Room database queries and live TrackingEngine snapshots.
 */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private TrailVaultApp app;
    private JourneyAdapter recentAdapter;
    private UnitSystem units = UnitSystem.METRIC;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = (TrailVaultApp) requireActivity().getApplication();
        units = app.getPreferencesManager().getUnitSystem();

        binding.tvHomeDate.setText(DateUtils.formatDate(System.currentTimeMillis()));
        refreshGpsStatus();

        recentAdapter = new JourneyAdapter(app.getJourneyRepository(), new JourneyAdapter.Listener() {
            @Override
            public void onJourneyClick(JourneyEntity journey) {
                Intent i = new Intent(requireContext(), JourneyDetailActivity.class);
                i.putExtra(JourneyDetailActivity.EXTRA_JOURNEY_ID, journey.id);
                startActivity(i);
            }

            @Override
            public void onToggleFavorite(JourneyEntity journey) {
                app.getJourneyRepository().toggleFavorite(journey.id, !journey.isFavorite);
            }
        });
        recentAdapter.setUnits(units);
        binding.rvRecentJourneys.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentJourneys.setAdapter(recentAdapter);

        binding.btnHomeSettings.setOnClickListener(v -> navTo(MainActivity.TAB_SETTINGS));
        binding.btnHeroStart.setOnClickListener(v -> navTo(MainActivity.TAB_RECORD));
        binding.btnQaJourneys.setOnClickListener(v -> navTo(MainActivity.TAB_JOURNEYS));
        binding.btnQaStats.setOnClickListener(v -> navTo(MainActivity.TAB_STATS));
        binding.btnQaExport.setOnClickListener(v -> navTo(MainActivity.TAB_SETTINGS));
        binding.tvSeeAllJourneys.setOnClickListener(v -> navTo(MainActivity.TAB_JOURNEYS));

        app.getSettingsRepository().observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                units = s.unitSystem;
                recentAdapter.setUnits(units);
                binding.tvHomeGreeting.setText(DateUtils.getGreeting() + ", " +
                        (s.userDisplayName == null || s.userDisplayName.isEmpty() ? "Explorer" : s.userDisplayName));
            }
        });

        app.getJourneyRepository().observeDashboardSummary().observe(getViewLifecycleOwner(), sum -> {
            if (sum == null) return;
            binding.tvStatJourneys.setText(String.valueOf(sum.totalJourneys));
            binding.tvStatDistance.setText(UnitFormatter.formatDistance(sum.totalDistanceM, units));
            binding.tvStatTime.setText(UnitFormatter.formatDurationHuman(sum.totalDurationMs));
            binding.tvStatPoints.setText(String.valueOf(sum.totalPoints));
        });

        app.getJourneyRepository().observeRecentJourneys(5).observe(getViewLifecycleOwner(), list -> {
            boolean empty = list == null || list.isEmpty();
            binding.emptyRecentState.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.rvRecentJourneys.setVisibility(empty ? View.GONE : View.VISIBLE);
            recentAdapter.submitList(list);
        });

        app.getTrackingEngine().observeSnapshot().observe(getViewLifecycleOwner(), snap -> {
            if (snap == null) return;
            boolean active = snap.status == JourneyStatus.RECORDING || snap.status == JourneyStatus.PAUSED;
            if (active) {
                binding.tvHeroStatusLabel.setText(snap.status == JourneyStatus.PAUSED ? "RECORDING PAUSED" : "RECORDING LIVE");
                binding.tvHeroTitle.setText(snap.journeyName);
                binding.btnHeroStart.setText(R.string.action_open_live);
            } else {
                binding.tvHeroStatusLabel.setText("READY TO RECORD");
                binding.tvHeroTitle.setText("Private Offline GPS");
                binding.btnHeroStart.setText(R.string.action_start_journey);
            }
            binding.tvHeroDistance.setText(UnitFormatter.formatDistance(snap.distanceM, units));
            binding.tvHeroDuration.setText(UnitFormatter.formatDuration(snap.elapsedMs));
            binding.tvHeroSpeed.setText(UnitFormatter.formatSpeed(snap.currentSpeedMs, units));
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshGpsStatus();
    }

    private void refreshGpsStatus() {
        LocationManager lm = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        boolean gpsOn = lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        binding.tvHomeGpsStatus.setText(gpsOn ? "GPS Ready" : "GPS Off");
    }

    private void navTo(int tab) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).selectTab(tab);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
