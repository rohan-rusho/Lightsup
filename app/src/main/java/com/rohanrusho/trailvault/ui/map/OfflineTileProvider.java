package com.rohanrusho.trailvault.ui.map;

import android.graphics.Bitmap;

/**
 * Extension point for optional future offline map tile packs (e.g. MBTiles / local PNG cache).
 * TrailVault never requires an internet-based map provider.
 */
public interface OfflineTileProvider {
    Bitmap getTile(int zoom, int tileX, int tileY);
    boolean isAvailable();
}
