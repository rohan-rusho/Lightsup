package com.rohanrusho.trailvault.ui.journeys;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.databinding.FragmentJourneysBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Journey history with live search, type filtering, favorites toggle, and sort options.
 */
public class JourneysFragment extends Fragment {

    private enum SortMode {
        NEWEST("Newest"),
        OLDEST("Oldest"),
        DISTANCE("Distance"),
        DURATION("Duration");
        final String label;
        SortMode(String label) { this.label = label; }
    }

    private FragmentJourneysBinding binding;
    private TrailVaultApp app;
    private JourneyAdapter adapter;
    private List<JourneyEntity> allJourneys = new ArrayList<>();
    private String searchQuery = "";
    private JourneyType filterType = null; // null = All
    private boolean favoritesOnly = false;
    private SortMode sortMode = SortMode.NEWEST;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentJourneysBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = (TrailVaultApp) requireActivity().getApplication();

        adapter = new JourneyAdapter(app.getJourneyRepository(), new JourneyAdapter.Listener() {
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
        binding.rvJourneys.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvJourneys.setAdapter(adapter);

        setupTypeChips();

        binding.etSearchJourneys.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.US);
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnFilterFavorites.setOnClickListener(v -> {
            favoritesOnly = !favoritesOnly;
            binding.btnFilterFavorites.setImageResource(favoritesOnly ? R.drawable.ic_star : R.drawable.ic_star_outline);
            applyFilters();
        });

        binding.btnSortJourneys.setOnClickListener(v -> showSortDialog());

        app.getSettingsRepository().observeSettings().observe(getViewLifecycleOwner(), s -> {
            UnitSystem u = s != null ? s.unitSystem : UnitSystem.METRIC;
            adapter.setUnits(u);
        });

        app.getJourneyRepository().observeCompletedJourneys().observe(getViewLifecycleOwner(), list -> {
            allJourneys = list == null ? new ArrayList<>() : new ArrayList<>(list);
            applyFilters();
        });
    }

    private void setupTypeChips() {
        binding.chipGroupFilterType.removeAllViews();
        Chip allChip = createChip("All", true, () -> {
            filterType = null;
            applyFilters();
        });
        binding.chipGroupFilterType.addView(allChip);

        for (JourneyType t : JourneyType.values()) {
            binding.chipGroupFilterType.addView(createChip(t.getDisplayName(), false, () -> {
                filterType = t;
                applyFilters();
            }));
        }
    }

    private Chip createChip(String label, boolean checked, Runnable onClick) {
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setChipCornerRadius(999f);
        chip.setOnClickListener(v -> onClick.run());
        return chip;
    }

    private void showSortDialog() {
        String[] labels = new String[SortMode.values().length];
        for (int i = 0; i < SortMode.values().length; i++) labels[i] = SortMode.values()[i].label;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sort journeys")
                .setItems(labels, (d, which) -> {
                    sortMode = SortMode.values()[which];
                    binding.btnSortJourneys.setText(sortMode.label);
                    applyFilters();
                })
                .show();
    }

    private void applyFilters() {
        List<JourneyEntity> filtered = new ArrayList<>();
        for (JourneyEntity j : allJourneys) {
            if (favoritesOnly && !j.isFavorite) continue;
            if (filterType != null && j.type != filterType) continue;
            if (!searchQuery.isEmpty()) {
                String hay = (j.name + " " + (j.description == null ? "" : j.description) + " " + j.type.getDisplayName())
                        .toLowerCase(Locale.US);
                if (!hay.contains(searchQuery)) continue;
            }
            filtered.add(j);
        }

        Comparator<JourneyEntity> cmp;
        switch (sortMode) {
            case OLDEST:
                cmp = Comparator.comparingLong(j -> j.startTimeMs);
                break;
            case DISTANCE:
                cmp = (a, b) -> Double.compare(b.totalDistanceM, a.totalDistanceM);
                break;
            case DURATION:
                cmp = (a, b) -> Long.compare(b.totalDurationMs, a.totalDurationMs);
                break;
            case NEWEST:
            default:
                cmp = (a, b) -> Long.compare(b.startTimeMs, a.startTimeMs);
                break;
        }
        Collections.sort(filtered, cmp);

        boolean empty = filtered.isEmpty();
        binding.emptyJourneysList.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvJourneys.setVisibility(empty ? View.GONE : View.VISIBLE);
        adapter.submitList(filtered);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
