package com.rohanrusho.trailvault.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Centralized background executors for database writes, exports, and analytics.
 */
public class AppExecutors {

    private static volatile AppExecutors INSTANCE;

    private final ExecutorService dbExecutor;
    private final ExecutorService ioExecutor;
    private final Handler mainHandler;

    public AppExecutors() {
        this.dbExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, "tv-db"));
        this.ioExecutor = Executors.newFixedThreadPool(2, r -> new Thread(r, "tv-io"));
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static AppExecutors getInstance() {
        if (INSTANCE == null) {
            synchronized (AppExecutors.class) {
                if (INSTANCE == null) {
                    INSTANCE = new AppExecutors();
                }
            }
        }
        return INSTANCE;
    }

    public ExecutorService db() { return dbExecutor; }
    public ExecutorService io() { return ioExecutor; }
    public void runOnMain(Runnable r) { mainHandler.post(r); }
}
