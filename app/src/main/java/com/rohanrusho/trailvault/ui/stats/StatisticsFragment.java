package com.rohanrusho.trailvault.ui.stats;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.data.repository.StatisticsRepository;
import com.rohanrusho.trailvault.databinding.FragmentStatsBinding;
import com.rohanrusho.trailvault.util.AppExecutors;
import com.rohanrusho.trailvault.util.UnitFormatter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Offline statistics & analytics screen with date-range filtering and custom Canvas charts.
 */
public class StatisticsFragment extends Fragment {

    private FragmentStatsBinding binding;
    private TrailVaultApp app;
    private UnitSystem units = UnitSystem.METRIC;
    private long fromMs = 0L;
    private long toMs = Long.MAX_VALUE;
    private int granularity = 0; // 0 = Daily, 1 = Weekly, 2 = Monthly
    private StatisticsRepository.AnalyticsReport lastReport;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = (TrailVaultApp) requireActivity().getApplication();
        units = app.getPreferencesManager().getUnitSystem();

        binding.chartElevationProfile.setAccentColor(ContextCompat.getColor(requireContext(), R.color.tv_secondary));

        binding.chipRangeAll.setOnClickListener(v -> { fromMs = 0L; toMs = Long.MAX_VALUE; loadStats(); });
        binding.chipRange7d.setOnClickListener(v -> setDaysRange(7));
        binding.chipRange30d.setOnClickListener(v -> setDaysRange(30));
        binding.chipRange90d.setOnClickListener(v -> setDaysRange(90));
        binding.chipRangeCustom.setOnClickListener(v -> pickCustomRange());

        binding.btnChartGranularity.setOnClickListener(v -> {
            granularity = (granularity + 1) % 3;
            binding.btnChartGranularity.setText(granularity == 0 ? "Daily" : granularity == 1 ? "Weekly" : "Monthly");
            renderBarChart();
        });

        app.getSettingsRepository().observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                units = s.unitSystem;
                if (lastReport != null) renderReport(lastReport);
            }
        });

        loadStats();
    }

    private void setDaysRange(int days) {
        long now = System.currentTimeMillis();
        fromMs = now - days * 86_400_000L;
        toMs = now + 86_400_000L;
        loadStats();
    }

    private void pickCustomRange() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(requireContext(), (v, y1, m1, d1) -> {
            Calendar start = Calendar.getInstance();
            start.set(y1, m1, d1, 0, 0, 0);
            new DatePickerDialog(requireContext(), (v2, y2, m2, d2) -> {
                Calendar end = Calendar.getInstance();
                end.set(y2, m2, d2, 23, 59, 59);
                fromMs = start.getTimeInMillis();
                toMs = end.getTimeInMillis();
                loadStats();
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void loadStats() {
        AppExecutors.getInstance().db().execute(() -> {
            StatisticsRepository.AnalyticsReport r = app.getStatisticsRepository().computeReportSync(fromMs, toMs);
            AppExecutors.getInstance().runOnMain(() -> {
                if (binding != null) renderReport(r);
            });
        });
    }

    private void renderReport(StatisticsRepository.AnalyticsReport r) {
        lastReport = r;
        binding.tvStTotalDist.setText(UnitFormatter.formatDistance(r.totalDistanceM, units));
        binding.tvStTotalJourneys.setText(String.valueOf(r.totalJourneys));
        binding.tvStMovingTime.setText(UnitFormatter.formatDurationHuman(r.totalMovingTimeMs));
        binding.tvStMaxSpeed.setText(UnitFormatter.formatSpeed(r.maxSpeedMs, units));
        binding.tvStAvgDist.setText(UnitFormatter.formatDistance(r.avgDistanceM, units));
        binding.tvStAscent.setText(UnitFormatter.formatAltitude(r.totalAscentM, units));

        renderBarChart();
        binding.chartDonutTypes.setDistribution(r.distanceByType);

        if (r.distanceByType.isEmpty()) {
            binding.tvDonutLegend.setText("No completed journeys in selected period.");
        } else {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<JourneyType, Double> e : r.distanceByType.entrySet()) {
                double pct = r.totalDistanceM > 0 ? (e.getValue() / r.totalDistanceM) * 100.0 : 0.0;
                sb.append(String.format(Locale.US, "%s · %s (%.0f%%)\n",
                        e.getKey().getDisplayName(),
                        UnitFormatter.formatDistance(e.getValue(), units), pct));
            }
            binding.tvDonutLegend.setText(sb.toString().trim());
        }

        if (!r.latestJourneyName.isEmpty()) {
            binding.tvSpeedProfileTitle.setText("Speed profile · " + r.latestJourneyName);
        }
        List<Float> speedDisplay = new ArrayList<>();
        for (float ms : r.latestSpeedProfileMs) speedDisplay.add((float) UnitFormatter.toDisplaySpeedUnit(ms, units));
        binding.chartSpeedProfile.setValues(speedDisplay);

        List<Float> altDisplay = new ArrayList<>();
        for (float m : r.latestElevationProfileM) altDisplay.add((float) UnitFormatter.toDisplayAltitudeUnit(m, units));
        binding.chartElevationProfile.setValues(altDisplay);
    }

    private void renderBarChart() {
        if (lastReport == null || binding == null) return;
        List<StatisticsRepository.BarEntry> src = granularity == 0 ? lastReport.dailyDistance
                : granularity == 1 ? lastReport.weeklyDistance : lastReport.monthlyDistance;
        List<StatisticsRepository.BarEntry> converted = new ArrayList<>();
        for (StatisticsRepository.BarEntry e : src) {
            converted.add(new StatisticsRepository.BarEntry(e.label, UnitFormatter.toDisplayDistanceUnit(e.value, units)));
        }
        binding.chartDistance.setEntries(converted);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
