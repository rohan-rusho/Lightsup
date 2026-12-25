package com.rohanrusho.trailvault.ui.journeys;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.databinding.ActivityJourneySummaryBinding;
import com.rohanrusho.trailvault.util.DateUtils;
import com.rohanrusho.trailvault.util.UnitFormatter;

/**
 * Post-recording summary screen celebrating the completed offline journey.
 */
public class JourneySummaryActivity extends AppCompatActivity {

    public static final String EXTRA_JOURNEY_ID = "extra_journey_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityJourneySummaryBinding binding = ActivityJourneySummaryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        TrailVaultApp app = (TrailVaultApp) getApplication();
        String journeyId = getIntent().getStringExtra(EXTRA_JOURNEY_ID);
        UnitSystem units = app.getPreferencesManager().getUnitSystem();
        if (journeyId == null) {
            finish();
            return;
        }

        binding.btnSummaryDone.setOnClickListener(v -> finish());
        binding.btnSummaryOpenDetail.setOnClickListener(v -> {
            Intent i = new Intent(this, JourneyDetailActivity.class);
            i.putExtra(JourneyDetailActivity.EXTRA_JOURNEY_ID, journeyId);
            startActivity(i);
            finish();
        });

        app.getJourneyRepository().observeJourney(journeyId).observe(this, j -> {
            if (j == null) return;
            binding.tvSummaryTitle.setText(j.name);
            binding.tvSummarySubtitle.setText(j.type.getDisplayName() + " · " + DateUtils.formatDateTime(j.startTimeMs));
            binding.tvSummaryStats.setText(
                    "Distance:  " + UnitFormatter.formatDistance(j.totalDistanceM, units) + "\n" +
                            "Total Duration:  " + UnitFormatter.formatDuration(j.totalDurationMs) + "\n" +
                            "Moving Time:  " + UnitFormatter.formatDuration(j.movingDurationMs) + "\n" +
                            "Avg Speed:  " + UnitFormatter.formatSpeed(j.avgSpeedMs, units) + "\n" +
                            "Max Speed:  " + UnitFormatter.formatSpeed(j.maxSpeedMs, units) + "\n" +
                            "Elevation Gain:  " + UnitFormatter.formatAltitude(j.totalAscentM, units) + "\n" +
                            "GPS Points Saved:  " + j.acceptedPointCount
            );
        });

        app.getJourneyRepository().observeAcceptedPoints(journeyId).observe(this, pts ->
                binding.summaryRouteMap.setData(pts, null, null));
    }
}
