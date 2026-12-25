package com.rohanrusho.trailvault;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.rohanrusho.trailvault.backup.BackupManager;
import com.rohanrusho.trailvault.backup.RestoreManager;
import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.repository.StatisticsRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DatabaseAndBackupTest {

    private TrailVaultDatabase db;

    @Before
    public void setUp() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, TrailVaultDatabase.class)
                .allowMainThreadQueries()
                .build();
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void testPersistenceCascadeAndBackupRestore() throws Exception {
        JourneyEntity j = new JourneyEntity("journey-abc", "Hill Ride");
        j.type = JourneyType.MOTORCYCLE;
        j.status = JourneyStatus.COMPLETED;
        j.totalDistanceM = 12500.0;
        j.totalDurationMs = 900_000L;
        j.movingDurationMs = 800_000L;
        j.maxSpeedMs = 22.0;
        j.totalAscentM = 140.0;
        j.acceptedPointCount = 2;
        db.journeyDao().insert(j);

        LocationPointEntity p1 = new LocationPointEntity(j.id);
        p1.sequence = 1; p1.latitude = 23.81; p1.longitude = 90.41; p1.timestampMs = 1000L;
        LocationPointEntity p2 = new LocationPointEntity(j.id);
        p2.sequence = 2; p2.latitude = 23.85; p2.longitude = 90.44; p2.timestampMs = 60_000L;
        db.locationPointDao().insertAll(Arrays.asList(p1, p2));

        StopEntity s = new StopEntity("stop-1", j.id);
        s.name = "Viewpoint"; s.latitude = 23.83; s.longitude = 90.42; s.durationMs = 120_000L;
        db.stopDao().insert(s);

        BookmarkEntity b = new BookmarkEntity("bm-1", j.id);
        b.title = "Fuel"; b.category = BookmarkCategory.FUEL; b.latitude = 23.82; b.longitude = 90.42;
        db.bookmarkDao().insert(b);

        JourneyNoteEntity n = new JourneyNoteEntity("note-1", j.id);
        n.title = "Tip"; n.content = "Best at sunrise";
        db.journeyNoteDao().insert(n);

        // Verify StatisticsRepository computes directly from Room
        StatisticsRepository stats = new StatisticsRepository(db);
        StatisticsRepository.AnalyticsReport report = stats.computeReportSync(0, Long.MAX_VALUE);
        assertEquals(1, report.totalJourneys);
        assertEquals(12500.0, report.totalDistanceM, 0.1);
        assertEquals(22.0, report.maxSpeedMs, 0.01);

        // Create ZIP backup
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        BackupManager.BackupResult bRes = BackupManager.createBackup(db, baos);
        assertEquals(1, bRes.journeys);
        assertEquals(2, bRes.points);
        assertEquals(1, bRes.stops);
        assertEquals(1, bRes.bookmarks);
        assertEquals(1, bRes.notes);
        byte[] zipBytes = baos.toByteArray();

        // Restoring into non-empty DB skips duplicate without overwriting
        RestoreManager.RestoreResult dupRes = RestoreManager.restoreBackup(db, new ByteArrayInputStream(zipBytes), false);
        assertEquals(0, dupRes.journeysImported);
        assertEquals(1, dupRes.journeysSkipped);

        // Delete journey -> cascade wipes child rows
        db.journeyDao().deleteById(j.id);
        assertEquals(0, db.locationPointDao().getPointCountSync(j.id));
        assertEquals(0, db.stopDao().getForJourneySync(j.id).size());
        assertEquals(0, db.bookmarkDao().getForJourneySync(j.id).size());
        assertEquals(0, db.journeyNoteDao().getForJourneySync(j.id).size());

        // Restore ZIP backup into clean DB
        RestoreManager.RestoreResult res = RestoreManager.restoreBackup(db, new ByteArrayInputStream(zipBytes), true);
        assertEquals(1, res.journeysImported);
        assertEquals(2, res.pointsImported);
        assertEquals(1, res.stopsImported);
        assertEquals(1, res.bookmarksImported);
        assertEquals(1, res.notesImported);
        assertTrue(res.settingsRestored);
        assertNotNull(db.journeyDao().getByIdSync(j.id));
    }

    @Test(expected = Exception.class)
    public void testCorruptBackupRejected() throws Exception {
        byte[] garbage = "not a zip backup".getBytes();
        RestoreManager.restoreBackup(db, new ByteArrayInputStream(garbage), false);
    }
}
