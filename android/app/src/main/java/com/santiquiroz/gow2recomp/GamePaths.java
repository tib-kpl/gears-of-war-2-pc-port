// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026, Santiago Quiroz Upegui and the gow2-recomp contributors
package com.santiquiroz.gow2recomp;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.os.StatFs;

import com.santiquiroz.gow2recomp.setup.GameFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

final class GamePaths {
    private static final String GAME_FOLDER = "game";
    private static final String STAGING_FOLDER = "game.incoming";
    private static final String PREFS = "storage";
    private static final String PREF_VOLUME = "volume";

    /** One app folder (Android/data/<package>/files) on the internal storage or on an SD card or USB drive. */
    static final class Volume {
        final File dir;
        final boolean internal;
        final long freeBytes;

        Volume(File dir, boolean internal, long freeBytes) {
            this.dir = dir;
            this.internal = internal;
            this.freeBytes = freeBytes;
        }
    }

    private final File dataDir;
    private final File cacheDir;

    GamePaths(File dataDir, File cacheDir) {
        this.dataDir = dataDir;
        this.cacheDir = cacheDir;
    }

    static GamePaths of(Context context) {
        File chosen = chosenVolume(context);
        File external = chosen != null ? chosen : context.getExternalFilesDir(null);
        // Android/data/<package>/files is reachable over USB; fall back to private storage when unmounted.
        File dataDir = external != null ? external : context.getFilesDir();
        return new GamePaths(dataDir, context.getCacheDir());
    }

    /** The mounted app folders: index 0 of getExternalFilesDirs is the internal storage, the others are SD or USB. */
    static List<Volume> volumes(Context context) {
        List<Volume> volumes = new ArrayList<>();
        File[] dirs = context.getExternalFilesDirs(null);
        for (int i = 0; dirs != null && i < dirs.length; i++) {
            File dir = dirs[i];
            if (dir == null || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))) {
                continue;
            }
            if (!dir.isDirectory() && !dir.mkdirs()) {
                continue;
            }
            volumes.add(new Volume(dir, i == 0, freeSpace(dir)));
        }
        return volumes;
    }

    /** Remembers the volume the game files live on. */
    static void choose(Context context, File volumeDir) {
        prefs(context).edit().putString(PREF_VOLUME, volumeDir.getAbsolutePath()).apply();
    }

    /** The volume the player picked, or null for the default (internal) one or when it is no longer mounted. */
    private static File chosenVolume(Context context) {
        String saved = prefs(context).getString(PREF_VOLUME, null);
        if (saved == null) {
            return null;
        }
        for (Volume volume : volumes(context)) {
            if (volume.dir.getAbsolutePath().equals(saved)) {
                return volume.dir;
            }
        }
        return null;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static long freeSpace(File dir) {
        try {
            return new StatFs(dir.getAbsolutePath()).getAvailableBytes();
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }

    File dataDir() {
        return dataDir;
    }

    File cacheDir() {
        return cacheDir;
    }

    File gameDir() {
        return new File(dataDir, GAME_FOLDER);
    }

    File stagingDir() {
        return new File(dataDir, STAGING_FOLDER);
    }

    boolean isGameInstalled() {
        return GameFolder.containsMainExecutable(gameDir().list());
    }
}
