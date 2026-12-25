package com.rohanrusho.trailvault.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.fragment.app.Fragment;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.databinding.ActivityMainBinding;
import com.rohanrusho.trailvault.ui.home.HomeFragment;
import com.rohanrusho.trailvault.ui.journeys.JourneysFragment;
import com.rohanrusho.trailvault.ui.onboarding.PermissionEducationActivity;
import com.rohanrusho.trailvault.ui.record.RecordFragment;
import com.rohanrusho.trailvault.ui.settings.SettingsFragment;
import com.rohanrusho.trailvault.ui.stats.StatisticsFragment;

/**
 * Single-activity host with 5-tab floating pill bottom navigation preserving active recording state.
 */
public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN_TAB = "extra_open_tab";
    public static final int TAB_HOME = 0;
    public static final int TAB_JOURNEYS = 1;
    public static final int TAB_RECORD = 2;
    public static final int TAB_STATS = 3;
    public static final int TAB_SETTINGS = 4;

    private ActivityMainBinding binding;
    private int currentTab = -1;

    private HomeFragment homeFragment;
    private JourneysFragment journeysFragment;
    private RecordFragment recordFragment;
    private StatisticsFragment statsFragment;
    private SettingsFragment settingsFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        TrailVaultApp app = (TrailVaultApp) getApplication();
        if (!app.getPreferencesManager().hasSeenPermissionEducation()) {
            startActivity(new Intent(this, PermissionEducationActivity.class));
        }

        binding.navHome.setOnClickListener(v -> selectTab(TAB_HOME));
        binding.navJourneys.setOnClickListener(v -> selectTab(TAB_JOURNEYS));
        binding.navRecord.setOnClickListener(v -> selectTab(TAB_RECORD));
        binding.navStats.setOnClickListener(v -> selectTab(TAB_STATS));
        binding.navSettings.setOnClickListener(v -> selectTab(TAB_SETTINGS));

        int initialTab = getIntent() != null ? getIntent().getIntExtra(EXTRA_OPEN_TAB, TAB_HOME) : TAB_HOME;
        if (savedInstanceState != null) {
            initialTab = savedInstanceState.getInt("current_tab", initialTab);
        }
        selectTab(initialTab);

        // Pulse indicator tint on Record icon while actively recording
        app.getTrackingEngine().observeSnapshot().observe(this, snap -> {
            if (currentTab != TAB_RECORD && snap != null && snap.status == JourneyStatus.RECORDING) {
                binding.navRecordIcon.setColorFilter(ContextCompat.getColor(this, R.color.tv_recording_dot));
            } else if (currentTab != TAB_RECORD) {
                binding.navRecordIcon.setColorFilter(ContextCompat.getColor(this, R.color.tv_nav_inactive));
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra(EXTRA_OPEN_TAB)) {
            selectTab(intent.getIntExtra(EXTRA_OPEN_TAB, TAB_HOME));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("current_tab", currentTab);
    }

    public void selectTab(int tab) {
        if (tab == currentTab) return;
        currentTab = tab;

        Fragment target;
        switch (tab) {
            case TAB_JOURNEYS:
                if (journeysFragment == null) journeysFragment = new JourneysFragment();
                target = journeysFragment;
                break;
            case TAB_RECORD:
                if (recordFragment == null) recordFragment = new RecordFragment();
                target = recordFragment;
                break;
            case TAB_STATS:
                if (statsFragment == null) statsFragment = new StatisticsFragment();
                target = statsFragment;
                break;
            case TAB_SETTINGS:
                if (settingsFragment == null) settingsFragment = new SettingsFragment();
                target = settingsFragment;
                break;
            case TAB_HOME:
            default:
                if (homeFragment == null) homeFragment = new HomeFragment();
                target = homeFragment;
                break;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, target)
                .commit();

        updateNavVisual(binding.navHome, binding.navHomeIcon, binding.navHomeLabel, tab == TAB_HOME);
        updateNavVisual(binding.navJourneys, binding.navJourneysIcon, binding.navJourneysLabel, tab == TAB_JOURNEYS);
        updateNavVisual(binding.navRecord, binding.navRecordIcon, binding.navRecordLabel, tab == TAB_RECORD);
        updateNavVisual(binding.navStats, binding.navStatsIcon, binding.navStatsLabel, tab == TAB_STATS);
        updateNavVisual(binding.navSettings, binding.navSettingsIcon, binding.navSettingsLabel, tab == TAB_SETTINGS);
    }

    private void updateNavVisual(LinearLayout container, ImageView icon, TextView label, boolean active) {
        if (active) {
            container.setBackgroundResource(R.drawable.bg_nav_active);
            int fg = ContextCompat.getColor(this, R.color.tv_nav_active_text);
            icon.setColorFilter(fg);
            label.setTextColor(fg);
            label.setVisibility(View.VISIBLE);
        } else {
            container.setBackground(null);
            icon.setColorFilter(ContextCompat.getColor(this, R.color.tv_nav_inactive));
            label.setVisibility(View.GONE);
        }
    }
}
