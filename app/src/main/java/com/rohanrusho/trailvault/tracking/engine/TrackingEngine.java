package com.rohanrusho.trailvault.tracking.engine;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.prefs.PreferencesManager;
import com.rohanrusho.trailvault.tracking.filter.ElevationSmoother;
import com.rohanrusho.trailvault.tracking.filter.GpsPointFilter;
import com.rohanrusho.trailvault.tracking.filter.StopDetector;
import com.rohanrusho.trailvault.tracking.model.GpsFix;
import com.rohanrusho.trailvault.tracking.model.GpsSignalStatus;
import com.rohanrusho.trailvault.tracking.model.TrackingSnapshot;
import com.rohanrusho.trailvault.util.AppExecutors;
import com.rohanrusho.trailvault.util.DateUtils;

import java.util.List;
import java.util.UUID;

/**
 * Authoritative GPS journey state machine and live telemetry aggregator.
 * Lifecycle: IDLE -> RECORDING -> PAUSED -> RECORDING -> COMPLETED (or DISCARDED).
 * All writes are persisted promptly to Room so Activity destruction never loses recorded fixes.
 */
public class TrackingEngine {

    private final TrailVaultDatabase db;
    private final PreferencesManager prefs;
    private final AppExecutors executors;

    private final GpsPointFilter filter;
    private final ElevationSmoother elevationSmoother;
    private final StopDetector stopDetector;

    private final MutableLiveData<TrackingSnapshot> snapshotLive = new MutableLiveData<>(new TrackingSnapshot());
    private TrackingSnapshot state = new TrackingSnapshot();

    private JourneyEntity activeJourney;
    private GpsFix lastAcceptedFix;
    private long pauseStartedAtMs;
    private long lastTickMs;
    private int pointSequence;
    private AppSettingsEntity currentSettings;

    private final Object lock = new Object();

    public TrackingEngine(TrailVaultDatabase db, PreferencesManager prefs, AppExecutors executors) {
        this.db = db;
        this.prefs = prefs;
        this.executors = executors;
        this.currentSettings = new AppSettingsEntity();
        this.filter = new GpsPointFilter(
                currentSettings.accuracyThresholdM,
                currentSettings.minDistanceM,
                currentSettings.maxSpeedSpikeMs
        );
        this.elevationSmoother = new ElevationSmoother(
                currentSettings.elevationSmoothingAlpha,
                currentSettings.elevationHysteresisM
        );
        this.stopDetector = new StopDetector(
                currentSettings.autoStopEnabled,
                currentSettings.autoStopRadiusM,
                currentSettings.autoStopDurationSec
        );
    }

    public LiveData<TrackingSnapshot> observeSnapshot() {
        return snapshotLive;
    }

    public TrackingSnapshot getSnapshot() {
        synchronized (lock) {
            return state.copy();
        }
    }

    public JourneyStatus getStatus() {
        synchronized (lock) {
            return state.status;
        }
    }

    public void reloadSettings(AppSettingsEntity settings) {
        if (settings == null) return;
        synchronized (lock) {
            this.currentSettings = settings;
            filter.configure(settings.accuracyThresholdM, settings.minDistanceM, settings.maxSpeedSpikeMs);
            elevationSmoother.configure(settings.elevationSmoothingAlpha, settings.elevationHysteresisM);
            stopDetector.configure(settings.autoStopEnabled, settings.autoStopRadiusM, settings.autoStopDurationSec);
        }
    }

    public void setActiveProviderName(String name) {
        synchronized (lock) {
            state.activeProvider = name == null ? "—" : name;
            emit();
        }
    }

    public void setSignalStatus(GpsSignalStatus status) {
        synchronized (lock) {
            state.signalStatus = status;
            emit();
        }
    }

    public String startNewJourney(JourneyType type, String optionalName) {
        long now = System.currentTimeMillis();
        String id = UUID.randomUUID().toString();
        JourneyType chosenType = type == null ? JourneyType.MOTORCYCLE : type;
        String name = (optionalName == null || optionalName.trim().isEmpty())
                ? DateUtils.generateJourneyName(chosenType, now)
                : optionalName.trim();

        synchronized (lock) {
            activeJourney = new JourneyEntity(id, name);
            activeJourney.type = chosenType;
            activeJourney.status = JourneyStatus.RECORDING;
            activeJourney.startTimeMs = now;
            activeJourney.createdAtMs = now;
            activeJourney.updatedAtMs = now;

            lastAcceptedFix = null;
            pauseStartedAtMs = 0L;
            lastTickMs = now;
            pointSequence = 0;
            elevationSmoother.reset();
            stopDetector.reset();

            state = new TrackingSnapshot();
            state.status = JourneyStatus.RECORDING;
            state.journeyId = id;
            state.journeyName = name;
            state.journeyType = chosenType;
            state.signalStatus = GpsSignalStatus.SEARCHING;

            prefs.setActiveSession(id, JourneyStatus.RECORDING);
            final JourneyEntity copy = activeJourney;
            executors.db().execute(() -> db.journeyDao().insert(copy));
            emit();
            return id;
        }
    }

    public boolean restoreActiveSessionIfAny() {
        JourneyEntity j = db.journeyDao().getActiveJourneySync();
        if (j == null) {
            prefs.clearActiveSession();
            return false;
        }
        List<LocationPointEntity> pts = db.locationPointDao().getAcceptedForJourneySync(j.id);
        int totalPts = db.locationPointDao().getPointCountSync(j.id);
        int stops = db.stopDao().getForJourneySync(j.id).size();
        int bms = db.bookmarkDao().getForJourneySync(j.id).size();

        synchronized (lock) {
            activeJourney = j;
            pointSequence = totalPts;
            elevationSmoother.reset();
            stopDetector.reset();

            state = new TrackingSnapshot();
            state.status = j.status;
            state.journeyId = j.id;
            state.journeyName = j.name;
            state.journeyType = j.type;
            state.elapsedMs = j.totalDurationMs;
            state.movingMs = j.movingDurationMs;
            state.pausedMs = j.pausedDurationMs;
            state.stopMs = j.stopDurationMs;
            state.distanceM = j.totalDistanceM;
            state.avgSpeedMs = j.avgSpeedMs;
            state.movingAvgSpeedMs = j.movingAvgSpeedMs;
            state.maxSpeedMs = j.maxSpeedMs;
            state.hasAltitude = j.hasAltitude;
            state.totalAscentM = j.totalAscentM;
            state.totalDescentM = j.totalDescentM;
            state.totalPoints = totalPts;
            state.acceptedPoints = pts.size();
            state.rejectedPoints = Math.max(0, totalPts - pts.size());
            state.stopCount = stops;
            state.bookmarkCount = bms;
            state.recentRoute.addAll(pts);

            if (!pts.isEmpty()) {
                LocationPointEntity last = pts.get(pts.size() - 1);
                lastAcceptedFix = new GpsFix(
                        last.latitude, last.longitude, last.hasAltitude, last.altitudeM,
                        last.horizontalAccuracyM, last.hasVerticalAccuracy, last.verticalAccuracyM,
                        last.hasSpeed, last.speedMs, last.hasBearing, last.bearingDeg,
                        last.timestampMs, last.provider
                );
                state.hasCurrentLocation = true;
                state.currentLat = last.latitude;
                state.currentLng = last.longitude;
                state.currentBearingDeg = last.bearingDeg;
                state.currentAccuracyM = last.horizontalAccuracyM;
                if (last.hasAltitude) {
                    state.currentAltitudeM = last.smoothedAltitudeM;
                }
            }
            lastTickMs = System.currentTimeMillis();
            if (j.status == JourneyStatus.PAUSED) {
                pauseStartedAtMs = lastTickMs;
            }
            prefs.setActiveSession(j.id, j.status);
            emit();
            return true;
        }
    }

    public void pauseJourney() {
        synchronized (lock) {
            if (activeJourney == null || state.status != JourneyStatus.RECORDING) return;
            long now = System.currentTimeMillis();
            advanceTimersLocked(now);
            state.status = JourneyStatus.PAUSED;
            state.currentSpeedMs = 0f;
            pauseStartedAtMs = now;
            activeJourney.status = JourneyStatus.PAUSED;
            syncJourneyAggregatesLocked(now);
            prefs.setActiveSession(activeJourney.id, JourneyStatus.PAUSED);
            persistJourneyLocked();
            emit();
        }
    }

    public void resumeJourney() {
        synchronized (lock) {
            if (activeJourney == null || state.status != JourneyStatus.PAUSED) return;
            long now = System.currentTimeMillis();
            if (pauseStartedAtMs > 0L) {
                state.pausedMs += Math.max(0L, now - pauseStartedAtMs);
                pauseStartedAtMs = 0L;
            }
            lastTickMs = now;
            state.status = JourneyStatus.RECORDING;
            activeJourney.status = JourneyStatus.RECORDING;
            syncJourneyAggregatesLocked(now);
            prefs.setActiveSession(activeJourney.id, JourneyStatus.RECORDING);
            persistJourneyLocked();
            emit();
        }
    }

    public String stopAndCompleteJourney() {
        synchronized (lock) {
            if (activeJourney == null) return null;
            long now = System.currentTimeMillis();
            if (state.status == JourneyStatus.RECORDING) {
                advanceTimersLocked(now);
            } else if (state.status == JourneyStatus.PAUSED && pauseStartedAtMs > 0L) {
                state.pausedMs += Math.max(0L, now - pauseStartedAtMs);
                pauseStartedAtMs = 0L;
            }
            StopEntity openStop = stopDetector.flushActiveStop();
            if (openStop != null) {
                state.stopMs += openStop.durationMs;
                final StopEntity stopToSave = openStop;
                executors.db().execute(() -> db.stopDao().insert(stopToSave));
            }
            activeJourney.status = JourneyStatus.COMPLETED;
            activeJourney.endTimeMs = now;
            syncJourneyAggregatesLocked(now);
            final String completedId = activeJourney.id;
            persistJourneyLocked();
            prefs.clearActiveSession();

            activeJourney = null;
            lastAcceptedFix = null;
            state = new TrackingSnapshot();
            state.status = JourneyStatus.IDLE;
            emit();
            return completedId;
        }
    }

    public void discardActiveJourney() {
        synchronized (lock) {
            if (activeJourney == null) return;
            final String id = activeJourney.id;
            prefs.clearActiveSession();
            executors.db().execute(() -> db.journeyDao().deleteById(id));
            activeJourney = null;
            lastAcceptedFix = null;
            state = new TrackingSnapshot();
            state.status = JourneyStatus.IDLE;
            emit();
        }
    }

    public void tickClock() {
        synchronized (lock) {
            if (activeJourney == null || state.status != JourneyStatus.RECORDING) return;
            long now = System.currentTimeMillis();
            advanceTimersLocked(now);
            recomputeSpeedsLocked();
            emit();
        }
    }

    public void onLocationFix(GpsFix fix) {
        synchronized (lock) {
            state.signalStatus = filter.evaluateSignal(fix);
            if (fix != null) {
                state.currentAccuracyM = fix.horizontalAccuracyM;
            }

            if (activeJourney == null || state.status != JourneyStatus.RECORDING) {
                if (fix != null && fix.horizontalAccuracyM <= currentSettings.accuracyThresholdM) {
                    state.hasCurrentLocation = true;
                    state.currentLat = fix.latitude;
                    state.currentLng = fix.longitude;
                    if (fix.hasBearing) state.currentBearingDeg = fix.bearingDeg;
                    if (fix.hasAltitude) {
                        state.hasAltitude = true;
                        state.currentAltitudeM = fix.altitudeM;
                    }
                }
                emit();
                return;
            }

            long now = System.currentTimeMillis();
            advanceTimersLocked(now);

            GpsPointFilter.FilterDecision decision = filter.evaluate(fix, lastAcceptedFix);
            pointSequence++;
            LocationPointEntity entity = new LocationPointEntity(activeJourney.id);
            entity.sequence = pointSequence;
            entity.latitude = fix.latitude;
            entity.longitude = fix.longitude;
            entity.hasAltitude = fix.hasAltitude;
            entity.altitudeM = fix.altitudeM;
            entity.horizontalAccuracyM = fix.horizontalAccuracyM;
            entity.hasVerticalAccuracy = fix.hasVerticalAccuracy;
            entity.verticalAccuracyM = fix.verticalAccuracyM;
            entity.hasSpeed = fix.hasSpeed;
            entity.speedMs = decision.accepted ? decision.effectiveSpeedMs : fix.speedMs;
            entity.hasBearing = fix.hasBearing || decision.accepted;
            entity.bearingDeg = decision.accepted ? decision.effectiveBearingDeg : fix.bearingDeg;
            entity.timestampMs = fix.timestampMs;
            entity.elapsedMs = state.elapsedMs;
            entity.provider = fix.provider;
            entity.isAccepted = decision.accepted;
            entity.rejectReason = decision.reason;
            entity.isRawStationary = decision.isStationary;

            state.totalPoints++;

            if (decision.accepted) {
                state.acceptedPoints++;
                state.distanceM += decision.distanceFromLastM;
                state.currentSpeedMs = decision.effectiveSpeedMs;
                if (decision.effectiveSpeedMs > state.maxSpeedMs) {
                    state.maxSpeedMs = decision.effectiveSpeedMs;
                }
                state.hasCurrentLocation = true;
                state.currentLat = fix.latitude;
                state.currentLng = fix.longitude;
                state.currentBearingDeg = decision.effectiveBearingDeg;

                if (fix.hasAltitude) {
                    double smoothed = elevationSmoother.addSample(fix.altitudeM);
                    entity.smoothedAltitudeM = smoothed;
                    state.hasAltitude = true;
                    state.currentAltitudeM = smoothed;
                    state.totalAscentM = elevationSmoother.getTotalAscent();
                    state.totalDescentM = elevationSmoother.getTotalDescent();

                    if (!activeJourney.hasAltitude) {
                        activeJourney.hasAltitude = true;
                        activeJourney.minAltitudeM = smoothed;
                        activeJourney.maxAltitudeM = smoothed;
                    } else {
                        if (smoothed < activeJourney.minAltitudeM) activeJourney.minAltitudeM = smoothed;
                        if (smoothed > activeJourney.maxAltitudeM) activeJourney.maxAltitudeM = smoothed;
                    }
                }

                if (!activeJourney.hasStartCoords) {
                    activeJourney.hasStartCoords = true;
                    activeJourney.startLat = fix.latitude;
                    activeJourney.startLng = fix.longitude;
                }
                activeJourney.hasEndCoords = true;
                activeJourney.endLat = fix.latitude;
                activeJourney.endLng = fix.longitude;

                if (!activeJourney.hasBoundingBox) {
                    activeJourney.hasBoundingBox = true;
                    activeJourney.bboxMinLat = fix.latitude;
                    activeJourney.bboxMaxLat = fix.latitude;
                    activeJourney.bboxMinLng = fix.longitude;
                    activeJourney.bboxMaxLng = fix.longitude;
                } else {
                    if (fix.latitude < activeJourney.bboxMinLat) activeJourney.bboxMinLat = fix.latitude;
                    if (fix.latitude > activeJourney.bboxMaxLat) activeJourney.bboxMaxLat = fix.latitude;
                    if (fix.longitude < activeJourney.bboxMinLng) activeJourney.bboxMinLng = fix.longitude;
                    if (fix.longitude > activeJourney.bboxMaxLng) activeJourney.bboxMaxLng = fix.longitude;
                }

                // Stop detection
                StopEntity detectedStop = stopDetector.onFix(activeJourney.id, fix.latitude, fix.longitude, fix.timestampMs);
                if (detectedStop != null) {
                    final StopEntity stopCopy = detectedStop;
                    executors.db().execute(() -> {
                        db.stopDao().insert(stopCopy);
                        int count = db.stopDao().getForJourneySync(stopCopy.journeyId).size();
                        synchronized (lock) {
                            state.stopCount = count;
                            emit();
                        }
                    });
                }

                // Moving time only increments when speed > 0.5 m/s (~1.8 km/h) and not in detected stop
                if (decision.effectiveSpeedMs >= 0.5f && !stopDetector.isCurrentlyStopped()) {
                    // Already counted on next advance via moving flag
                }

                lastAcceptedFix = fix;
                state.recentRoute.add(entity);
                if (state.recentRoute.size() > 800) {
                    state.recentRoute.remove(0);
                }
            } else {
                state.rejectedPoints++;
            }

            recomputeSpeedsLocked();
            syncJourneyAggregatesLocked(now);
            final LocationPointEntity pointToSave = entity;
            final JourneyEntity journeyCopy = copyJourney(activeJourney);
            executors.db().execute(() -> {
                db.locationPointDao().insert(pointToSave);
                db.journeyDao().update(journeyCopy);
            });
            emit();
        }
    }

    public void addBookmarkAtCurrentLocation(String title, BookmarkCategory category, String note) {
        synchronized (lock) {
            if (activeJourney == null || !state.hasCurrentLocation) return;
            BookmarkEntity bm = new BookmarkEntity(UUID.randomUUID().toString(), activeJourney.id);
            bm.title = (title == null || title.trim().isEmpty()) ? category.getDisplayName() : title.trim();
            bm.category = category == null ? BookmarkCategory.CUSTOM : category;
            bm.note = note == null ? "" : note.trim();
            bm.latitude = state.currentLat;
            bm.longitude = state.currentLng;
            bm.hasAltitude = state.hasAltitude;
            bm.altitudeM = state.currentAltitudeM;
            bm.timestampMs = System.currentTimeMillis();
            state.bookmarkCount++;
            executors.db().execute(() -> db.bookmarkDao().insert(bm));
            emit();
        }
    }

    private void advanceTimersLocked(long nowMs) {
        if (lastTickMs <= 0L) {
            lastTickMs = nowMs;
            return;
        }
        long dt = Math.max(0L, nowMs - lastTickMs);
        lastTickMs = nowMs;
        state.elapsedMs += dt;
        if (stopDetector.isCurrentlyStopped()) {
            state.stopMs += dt;
        } else if (state.currentSpeedMs >= 0.5f) {
            state.movingMs += dt;
        }
    }

    private void recomputeSpeedsLocked() {
        double activeSec = state.elapsedMs / 1000.0;
        double movingSec = state.movingMs / 1000.0;
        state.avgSpeedMs = activeSec > 1.0 ? state.distanceM / activeSec : 0.0;
        state.movingAvgSpeedMs = movingSec > 1.0 ? state.distanceM / movingSec : state.avgSpeedMs;
    }

    private void syncJourneyAggregatesLocked(long nowMs) {
        if (activeJourney == null) return;
        activeJourney.totalDurationMs = state.elapsedMs;
        activeJourney.movingDurationMs = state.movingMs;
        activeJourney.pausedDurationMs = state.pausedMs;
        activeJourney.stopDurationMs = state.stopMs;
        activeJourney.totalDistanceM = state.distanceM;
        activeJourney.avgSpeedMs = state.avgSpeedMs;
        activeJourney.movingAvgSpeedMs = state.movingAvgSpeedMs;
        activeJourney.maxSpeedMs = state.maxSpeedMs;
        activeJourney.totalAscentM = state.totalAscentM;
        activeJourney.totalDescentM = state.totalDescentM;
        activeJourney.pointCount = state.totalPoints;
        activeJourney.acceptedPointCount = state.acceptedPoints;
        activeJourney.updatedAtMs = nowMs;
    }

    private void persistJourneyLocked() {
        if (activeJourney == null) return;
        final JourneyEntity snapshot = copyJourney(activeJourney);
        executors.db().execute(() -> db.journeyDao().update(snapshot));
    }

    private JourneyEntity copyJourney(JourneyEntity src) {
        JourneyEntity c = new JourneyEntity(src.id, src.name);
        c.description = src.description;
        c.type = src.type;
        c.status = src.status;
        c.startTimeMs = src.startTimeMs;
        c.endTimeMs = src.endTimeMs;
        c.totalDurationMs = src.totalDurationMs;
        c.movingDurationMs = src.movingDurationMs;
        c.pausedDurationMs = src.pausedDurationMs;
        c.stopDurationMs = src.stopDurationMs;
        c.totalDistanceM = src.totalDistanceM;
        c.avgSpeedMs = src.avgSpeedMs;
        c.movingAvgSpeedMs = src.movingAvgSpeedMs;
        c.maxSpeedMs = src.maxSpeedMs;
        c.hasAltitude = src.hasAltitude;
        c.minAltitudeM = src.minAltitudeM;
        c.maxAltitudeM = src.maxAltitudeM;
        c.totalAscentM = src.totalAscentM;
        c.totalDescentM = src.totalDescentM;
        c.hasStartCoords = src.hasStartCoords;
        c.startLat = src.startLat;
        c.startLng = src.startLng;
        c.hasEndCoords = src.hasEndCoords;
        c.endLat = src.endLat;
        c.endLng = src.endLng;
        c.hasBoundingBox = src.hasBoundingBox;
        c.bboxMinLat = src.bboxMinLat;
        c.bboxMaxLat = src.bboxMaxLat;
        c.bboxMinLng = src.bboxMinLng;
        c.bboxMaxLng = src.bboxMaxLng;
        c.pointCount = src.pointCount;
        c.acceptedPointCount = src.acceptedPointCount;
        c.isFavorite = src.isFavorite;
        c.createdAtMs = src.createdAtMs;
        c.updatedAtMs = src.updatedAtMs;
        return c;
    }

    private void emit() {
        snapshotLive.postValue(state.copy());
    }
}
