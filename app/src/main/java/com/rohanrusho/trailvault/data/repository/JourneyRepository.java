package com.rohanrusho.trailvault.data.repository;

import androidx.lifecycle.LiveData;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.DashboardSummary;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.util.AppExecutors;

import java.util.List;
import java.util.UUID;

/**
 * Single source of truth for journeys, route points, stops, bookmarks, and notes.
 */
public class JourneyRepository {

    private final TrailVaultDatabase db;
    private final AppExecutors executors;

    public JourneyRepository(TrailVaultDatabase db, AppExecutors executors) {
        this.db = db;
        this.executors = executors;
    }

    public LiveData<DashboardSummary> observeDashboardSummary() {
        return db.journeyDao().observeDashboardSummary();
    }

    public LiveData<List<JourneyEntity>> observeRecentJourneys(int limit) {
        return db.journeyDao().observeRecent(limit);
    }

    public LiveData<List<JourneyEntity>> observeCompletedJourneys() {
        return db.journeyDao().observeCompletedJourneys();
    }

    public LiveData<JourneyEntity> observeJourney(String journeyId) {
        return db.journeyDao().observeById(journeyId);
    }

    public LiveData<List<LocationPointEntity>> observeAcceptedPoints(String journeyId) {
        return db.locationPointDao().observeAcceptedForJourney(journeyId);
    }

    public LiveData<List<StopEntity>> observeStops(String journeyId) {
        return db.stopDao().observeForJourney(journeyId);
    }

    public LiveData<List<BookmarkEntity>> observeBookmarks(String journeyId) {
        return db.bookmarkDao().observeForJourney(journeyId);
    }

    public LiveData<List<JourneyNoteEntity>> observeNotes(String journeyId) {
        return db.journeyNoteDao().observeForJourney(journeyId);
    }

    public JourneyEntity getJourneySync(String journeyId) {
        return db.journeyDao().getByIdSync(journeyId);
    }

    public JourneyEntity getActiveJourneySync() {
        return db.journeyDao().getActiveJourneySync();
    }

    public List<LocationPointEntity> getAcceptedPointsSync(String journeyId) {
        return db.locationPointDao().getAcceptedForJourneySync(journeyId);
    }

    public List<LocationPointEntity> getAllPointsSync(String journeyId) {
        return db.locationPointDao().getAllForJourneySync(journeyId);
    }

    public List<StopEntity> getStopsSync(String journeyId) {
        return db.stopDao().getForJourneySync(journeyId);
    }

    public List<BookmarkEntity> getBookmarksSync(String journeyId) {
        return db.bookmarkDao().getForJourneySync(journeyId);
    }

    public List<JourneyNoteEntity> getNotesSync(String journeyId) {
        return db.journeyNoteDao().getForJourneySync(journeyId);
    }

    public void insertJourneySync(JourneyEntity journey) {
        db.journeyDao().insert(journey);
    }

    public void updateJourneySync(JourneyEntity journey) {
        journey.updatedAtMs = System.currentTimeMillis();
        db.journeyDao().update(journey);
    }

    public void updateJourneyMetadata(String journeyId, String name, String description, JourneyType type) {
        executors.db().execute(() -> {
            JourneyEntity j = db.journeyDao().getByIdSync(journeyId);
            if (j != null) {
                j.name = name;
                j.description = description == null ? "" : description;
                j.type = type == null ? JourneyType.OTHER : type;
                j.updatedAtMs = System.currentTimeMillis();
                db.journeyDao().update(j);
            }
        });
    }

    public void toggleFavorite(String journeyId, boolean favorite) {
        executors.db().execute(() ->
                db.journeyDao().setFavorite(journeyId, favorite, System.currentTimeMillis()));
    }

    public void deleteJourney(String journeyId, Runnable onDone) {
        executors.db().execute(() -> {
            db.journeyDao().deleteById(journeyId);
            if (onDone != null) executors.runOnMain(onDone);
        });
    }

    public void addBookmark(String journeyId, String title, BookmarkCategory category, String note,
                            double lat, double lng, boolean hasAlt, double altM, long timestampMs) {
        executors.db().execute(() -> {
            BookmarkEntity bm = new BookmarkEntity(UUID.randomUUID().toString(), journeyId);
            bm.title = (title == null || title.trim().isEmpty()) ? category.getDisplayName() : title.trim();
            bm.category = category == null ? BookmarkCategory.CUSTOM : category;
            bm.note = note == null ? "" : note.trim();
            bm.latitude = lat;
            bm.longitude = lng;
            bm.hasAltitude = hasAlt;
            bm.altitudeM = altM;
            bm.timestampMs = timestampMs;
            db.bookmarkDao().insert(bm);
        });
    }

    public void updateBookmark(BookmarkEntity bookmark) {
        executors.db().execute(() -> db.bookmarkDao().update(bookmark));
    }

    public void deleteBookmark(BookmarkEntity bookmark) {
        executors.db().execute(() -> db.bookmarkDao().delete(bookmark));
    }

    public void updateStop(StopEntity stop) {
        executors.db().execute(() -> db.stopDao().update(stop));
    }

    public void deleteStop(StopEntity stop) {
        executors.db().execute(() -> db.stopDao().delete(stop));
    }

    public void addNote(String journeyId, String title, String content) {
        executors.db().execute(() -> {
            JourneyNoteEntity note = new JourneyNoteEntity(UUID.randomUUID().toString(), journeyId);
            note.title = title == null ? "" : title.trim();
            note.content = content == null ? "" : content.trim();
            db.journeyNoteDao().insert(note);
        });
    }

    public void updateNote(JourneyNoteEntity note) {
        executors.db().execute(() -> {
            note.updatedAtMs = System.currentTimeMillis();
            db.journeyNoteDao().update(note);
        });
    }

    public void deleteNote(JourneyNoteEntity note) {
        executors.db().execute(() -> db.journeyNoteDao().delete(note));
    }

    public void clearAllData(Runnable onDone) {
        executors.db().execute(() -> {
            db.runInTransaction(() -> {
                db.locationPointDao().deleteAll();
                db.stopDao().deleteAll();
                db.bookmarkDao().deleteAll();
                db.journeyNoteDao().deleteAll();
                db.journeyDao().deleteAll();
            });
            if (onDone != null) executors.runOnMain(onDone);
        });
    }

    public void getJourneyPreviewPointsAsync(String journeyId, java.util.function.Consumer<List<LocationPointEntity>> cb) {
        executors.db().execute(() -> {
            List<LocationPointEntity> pts = db.locationPointDao().getAcceptedForJourneySync(journeyId);
            executors.runOnMain(() -> cb.accept(pts));
        });
    }
}
