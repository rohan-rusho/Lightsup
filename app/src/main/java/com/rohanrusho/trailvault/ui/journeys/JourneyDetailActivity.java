package com.rohanrusho.trailvault.ui.journeys;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.databinding.ActivityJourneyDetailBinding;
import com.rohanrusho.trailvault.export.ExportManager;
import com.rohanrusho.trailvault.ui.view.RouteMapView;
import com.rohanrusho.trailvault.util.AppExecutors;
import com.rohanrusho.trailvault.util.DateUtils;
import com.rohanrusho.trailvault.util.UnitFormatter;

import java.io.File;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Full journey details with interactive offline route map, point inspection,
 * editable metadata, bookmarks, stops, notes, SAF export, and share sheet.
 */
public class JourneyDetailActivity extends AppCompatActivity {

    public static final String EXTRA_JOURNEY_ID = "extra_journey_id";

    private ActivityJourneyDetailBinding binding;
    private TrailVaultApp app;
    private ExportManager exportManager;
    private String journeyId;
    private JourneyEntity currentJourney;
    private List<LocationPointEntity> currentPoints = new ArrayList<>();
    private List<StopEntity> currentStops = new ArrayList<>();
    private List<BookmarkEntity> currentBookmarks = new ArrayList<>();
    private UnitSystem units = UnitSystem.METRIC;
    private ExportManager.Format pendingExportFormat = ExportManager.Format.GPX;

    private final ActivityResultLauncher<String> createDocLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("*/*"), this::writeExportToUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityJourneyDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        app = (TrailVaultApp) getApplication();
        exportManager = new ExportManager(this, app.getDatabase());
        units = app.getPreferencesManager().getUnitSystem();
        journeyId = getIntent().getStringExtra(EXTRA_JOURNEY_ID);
        if (journeyId == null) {
            finish();
            return;
        }

        binding.btnDetailBack.setOnClickListener(v -> finish());
        binding.btnDetailResetMap.setOnClickListener(v -> binding.detailRouteMap.resetCamera());
        binding.btnDetailFav.setOnClickListener(v -> {
            if (currentJourney != null) {
                app.getJourneyRepository().toggleFavorite(currentJourney.id, !currentJourney.isFavorite);
            }
        });
        binding.btnDetailEdit.setOnClickListener(v -> showEditJourneyDialog());
        binding.btnDetailDelete.setOnClickListener(v -> confirmDelete());
        binding.btnDetailExport.setOnClickListener(v -> showFormatPicker(false));
        binding.btnDetailShare.setOnClickListener(v -> showFormatPicker(true));
        binding.btnAddDetailBookmark.setOnClickListener(v -> showAddBookmarkDialog());
        binding.btnAddNote.setOnClickListener(v -> showAddNoteDialog());

        binding.detailRouteMap.setOnPointInspectListener(new RouteMapView.OnPointInspectListener() {
            @Override
            public void onPointSelected(LocationPointEntity p) {
                binding.tvInspectedPoint.setVisibility(View.VISIBLE);
                binding.tvInspectedPoint.setText(
                        UnitFormatter.formatCoords(p.latitude, p.longitude) +
                                " · " + UnitFormatter.formatSpeed(p.speedMs, units) +
                                (p.hasAltitude ? " · " + UnitFormatter.formatAltitude(p.smoothedAltitudeM, units) : "")
                );
            }

            @Override
            public void onBookmarkSelected(BookmarkEntity b) {
                binding.tvInspectedPoint.setVisibility(View.VISIBLE);
                binding.tvInspectedPoint.setText("Bookmark: " + b.title + " (" + b.category.getDisplayName() + ")");
            }

            @Override
            public void onStopSelected(StopEntity s) {
                binding.tvInspectedPoint.setVisibility(View.VISIBLE);
                binding.tvInspectedPoint.setText("Stop: " + s.name + " · " + UnitFormatter.formatDurationHuman(s.durationMs));
            }
        });

        app.getJourneyRepository().observeJourney(journeyId).observe(this, j -> {
            if (j == null) return;
            currentJourney = j;
            renderJourney(j);
        });
        app.getJourneyRepository().observeAcceptedPoints(journeyId).observe(this, pts -> {
            currentPoints = pts == null ? new ArrayList<>() : pts;
            binding.detailRouteMap.setData(currentPoints, currentStops, currentBookmarks);
        });
        app.getJourneyRepository().observeStops(journeyId).observe(this, stops -> {
            currentStops = stops == null ? new ArrayList<>() : stops;
            binding.detailRouteMap.setData(currentPoints, currentStops, currentBookmarks);
            renderStops(currentStops);
        });
        app.getJourneyRepository().observeBookmarks(journeyId).observe(this, bms -> {
            currentBookmarks = bms == null ? new ArrayList<>() : bms;
            binding.detailRouteMap.setData(currentPoints, currentStops, currentBookmarks);
            renderBookmarks(currentBookmarks);
        });
        app.getJourneyRepository().observeNotes(journeyId).observe(this, this::renderNotes);
    }

    private void renderJourney(JourneyEntity j) {
        binding.tvDetailType.setText(j.type.getDisplayName().toUpperCase());
        binding.tvDetailTitle.setText(j.name);
        binding.tvDetailDate.setText(DateUtils.formatDateTime(j.startTimeMs));
        binding.tvDetailDesc.setText((j.description == null || j.description.isEmpty()) ? "Tap edit icon to add a description." : j.description);
        binding.btnDetailFav.setImageResource(j.isFavorite ? R.drawable.ic_star : R.drawable.ic_star_outline);

        String stats = "Distance: " + UnitFormatter.formatDistance(j.totalDistanceM, units) + "\n"
                + "Total Duration: " + UnitFormatter.formatDuration(j.totalDurationMs)
                + "  (Moving: " + UnitFormatter.formatDuration(j.movingDurationMs) + ")\n"
                + "Avg Speed: " + UnitFormatter.formatSpeed(j.avgSpeedMs, units)
                + "  ·  Max Speed: " + UnitFormatter.formatSpeed(j.maxSpeedMs, units) + "\n"
                + "Ascent: " + UnitFormatter.formatAltitude(j.totalAscentM, units)
                + "  ·  Descent: " + UnitFormatter.formatAltitude(j.totalDescentM, units) + "\n"
                + "GPS Points: " + j.acceptedPointCount + " accepted / " + j.pointCount + " total\n"
                + "Start: " + (j.hasStartCoords ? UnitFormatter.formatCoords(j.startLat, j.startLng) : "—") + "\n"
                + "Finish: " + (j.hasEndCoords ? UnitFormatter.formatCoords(j.endLat, j.endLng) : "—");
        binding.tvDetailMetricsBlock.setText(stats);
    }

    private void renderBookmarks(List<BookmarkEntity> bms) {
        binding.containerBookmarks.removeAllViews();
        if (bms.isEmpty()) {
            binding.containerBookmarks.addView(makeEmptyRow("No bookmarks saved."));
            return;
        }
        for (BookmarkEntity b : bms) {
            TextView tv = makeRow(b.title + " · " + b.category.getDisplayName() + "\n" +
                    UnitFormatter.formatCoords(b.latitude, b.longitude) +
                    (b.note.isEmpty() ? "" : "\n" + b.note));
            tv.setOnClickListener(v -> showEditBookmarkDialog(b));
            binding.containerBookmarks.addView(tv);
        }
    }

    private void renderStops(List<StopEntity> stops) {
        binding.containerStops.removeAllViews();
        if (stops.isEmpty()) {
            binding.containerStops.addView(makeEmptyRow("No stationary stops recorded."));
            return;
        }
        for (StopEntity s : stops) {
            TextView tv = makeRow(s.name + " · " + UnitFormatter.formatDurationHuman(s.durationMs) + "\n" +
                    DateUtils.formatTime(s.arrivalTimeMs) + " – " + DateUtils.formatTime(s.departureTimeMs) +
                    (s.note.isEmpty() ? "" : "\n" + s.note));
            tv.setOnClickListener(v -> showEditStopDialog(s));
            binding.containerStops.addView(tv);
        }
    }

    private void renderNotes(List<JourneyNoteEntity> notes) {
        binding.containerNotes.removeAllViews();
        if (notes == null || notes.isEmpty()) {
            binding.containerNotes.addView(makeEmptyRow("No journey notes yet."));
            return;
        }
        for (JourneyNoteEntity n : notes) {
            TextView tv = makeRow((n.title.isEmpty() ? "Note" : n.title) + "\n" + n.content);
            tv.setOnLongClickListener(v -> {
                app.getJourneyRepository().deleteNote(n);
                Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show();
                return true;
            });
            binding.containerNotes.addView(tv);
        }
    }

    private TextView makeEmptyRow(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTextColor(ContextCompat.getColor(this, R.color.tv_text_muted));
        tv.setPadding(4, 6, 4, 6);
        return tv;
    }

    private TextView makeRow(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTextColor(ContextCompat.getColor(this, R.color.tv_text_primary));
        tv.setBackgroundResource(R.drawable.bg_pill_subtle);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (8 * getResources().getDisplayMetrics().density);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void showEditJourneyDialog() {
        if (currentJourney == null) return;
        LinearLayout layout = makeDialogLayout();
        EditText etName = new EditText(this);
        etName.setHint("Journey name");
        etName.setText(currentJourney.name);
        layout.addView(etName);

        EditText etDesc = new EditText(this);
        etDesc.setHint("Description");
        etDesc.setText(currentJourney.description);
        layout.addView(etDesc);

        Spinner spType = new Spinner(this);
        String[] types = new String[JourneyType.values().length];
        for (int i = 0; i < types.length; i++) types[i] = JourneyType.values()[i].getDisplayName();
        spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));
        spType.setSelection(currentJourney.type.ordinal());
        layout.addView(spType);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Journey")
                .setView(layout)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> app.getJourneyRepository().updateJourneyMetadata(
                        currentJourney.id,
                        etName.getText().toString().trim().isEmpty() ? currentJourney.name : etName.getText().toString().trim(),
                        etDesc.getText().toString().trim(),
                        JourneyType.values()[spType.getSelectedItemPosition()]
                ))
                .show();
    }

    private void showAddBookmarkDialog() {
        if (currentPoints.isEmpty()) {
            Toast.makeText(this, "No GPS coordinates in this journey.", Toast.LENGTH_SHORT).show();
            return;
        }
        LocationPointEntity anchor = currentPoints.get(currentPoints.size() - 1);
        LinearLayout layout = makeDialogLayout();
        EditText etTitle = new EditText(this);
        etTitle.setHint("Bookmark title");
        layout.addView(etTitle);
        Spinner sp = new Spinner(this);
        String[] cats = new String[BookmarkCategory.values().length];
        for (int i = 0; i < cats.length; i++) cats[i] = BookmarkCategory.values()[i].getDisplayName();
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats));
        layout.addView(sp);
        EditText etNote = new EditText(this);
        etNote.setHint("Note");
        layout.addView(etNote);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Add Bookmark")
                .setView(layout)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> app.getJourneyRepository().addBookmark(
                        journeyId, etTitle.getText().toString(),
                        BookmarkCategory.values()[sp.getSelectedItemPosition()],
                        etNote.getText().toString(),
                        anchor.latitude, anchor.longitude, anchor.hasAltitude, anchor.smoothedAltitudeM,
                        anchor.timestampMs
                ))
                .show();
    }

    private void showEditBookmarkDialog(BookmarkEntity bm) {
        LinearLayout layout = makeDialogLayout();
        EditText etTitle = new EditText(this);
        etTitle.setText(bm.title);
        layout.addView(etTitle);
        EditText etNote = new EditText(this);
        etNote.setHint("Note");
        etNote.setText(bm.note);
        layout.addView(etNote);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Bookmark")
                .setView(layout)
                .setNeutralButton(R.string.action_delete, (d, w) -> app.getJourneyRepository().deleteBookmark(bm))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    bm.title = etTitle.getText().toString().trim();
                    bm.note = etNote.getText().toString().trim();
                    app.getJourneyRepository().updateBookmark(bm);
                })
                .show();
    }

    private void showEditStopDialog(StopEntity stop) {
        LinearLayout layout = makeDialogLayout();
        EditText etName = new EditText(this);
        etName.setText(stop.name);
        layout.addView(etName);
        EditText etNote = new EditText(this);
        etNote.setHint("Optional note");
        etNote.setText(stop.note);
        layout.addView(etNote);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Stop")
                .setView(layout)
                .setNeutralButton(R.string.action_delete, (d, w) -> app.getJourneyRepository().deleteStop(stop))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    stop.name = etName.getText().toString().trim();
                    stop.note = etNote.getText().toString().trim();
                    app.getJourneyRepository().updateStop(stop);
                })
                .show();
    }

    private void showAddNoteDialog() {
        LinearLayout layout = makeDialogLayout();
        EditText etTitle = new EditText(this);
        etTitle.setHint("Title");
        layout.addView(etTitle);
        EditText etContent = new EditText(this);
        etContent.setHint("Write your note…");
        layout.addView(etContent);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add Note")
                .setView(layout)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> app.getJourneyRepository().addNote(
                        journeyId, etTitle.getText().toString(), etContent.getText().toString()
                ))
                .show();
    }

    private void showFormatPicker(boolean shareMode) {
        if (currentJourney == null) return;
        ExportManager.Format[] fmts = ExportManager.Format.values();
        String[] labels = {"GPX 1.1 (Tracks & Waypoints)", "KML (Google Earth / Maps)", "CSV (Spreadsheet)", "JSON (Full Data)", "PDF Journey Report"};
        new MaterialAlertDialogBuilder(this)
                .setTitle(shareMode ? "Share format" : "Export format")
                .setItems(labels, (d, which) -> {
                    ExportManager.Format fmt = fmts[which];
                    if (shareMode) {
                        shareExport(fmt);
                    } else {
                        pendingExportFormat = fmt;
                        createDocLauncher.launch(exportManager.suggestedFilename(currentJourney, fmt));
                    }
                })
                .show();
    }

    private void writeExportToUri(Uri uri) {
        if (uri == null) return;
        AppExecutors.getInstance().io().execute(() -> {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("Cannot open output stream");
                exportManager.exportToStream(journeyId, pendingExportFormat, units, out);
                AppExecutors.getInstance().runOnMain(() ->
                        Toast.makeText(this, "Exported " + pendingExportFormat.name() + " successfully", Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                AppExecutors.getInstance().runOnMain(() ->
                        Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void shareExport(ExportManager.Format fmt) {
        AppExecutors.getInstance().io().execute(() -> {
            try {
                File f = exportManager.exportToShareCache(journeyId, fmt, units);
                Intent share = exportManager.buildShareIntent(f, fmt);
                AppExecutors.getInstance().runOnMain(() -> startActivity(share));
            } catch (Exception e) {
                AppExecutors.getInstance().runOnMain(() ->
                        Toast.makeText(this, "Share failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete journey?")
                .setMessage("This permanently removes this journey, all GPS points, stops, bookmarks, and notes from your device.")
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) ->
                        app.getJourneyRepository().deleteJourney(journeyId, this::finish))
                .show();
    }

    private LinearLayout makeDialogLayout() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        l.setPadding(pad, pad / 2, pad, 0);
        return l;
    }
}
