package com.rohanrusho.trailvault.util;

import android.content.Context;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;

import java.io.File;

/**
 * Computes local app storage usage transparently without touching external storage.
 */
public final class StorageUtils {

    private StorageUtils() {}

    public static long getDatabaseSizeBytes(Context context) {
        long total = 0L;
        File dbFile = context.getDatabasePath(TrailVaultDatabase.DATABASE_NAME);
        if (dbFile != null && dbFile.exists()) total += dbFile.length();
        File walFile = context.getDatabasePath(TrailVaultDatabase.DATABASE_NAME + "-wal");
        if (walFile != null && walFile.exists()) total += walFile.length();
        File shmFile = context.getDatabasePath(TrailVaultDatabase.DATABASE_NAME + "-shm");
        if (shmFile != null && shmFile.exists()) total += shmFile.length();
        return total;
    }

    public static long getDirectorySizeBytes(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        if (dir.isFile()) return dir.length();
        long sum = 0L;
        File[] children = dir.listFiles();
        if (children != null) {
            for (File child : children) {
                sum += getDirectorySizeBytes(child);
            }
        }
        return sum;
    }

    public static String sanitizeFilename(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "trailvault_journey";
        return raw.trim().replaceAll("[^a-zA-Z0-9._-]+", "_");
    }
}
