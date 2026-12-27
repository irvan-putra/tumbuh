package com.vanipy.tumbuh;

import org.json.JSONException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The copies the app takes just before a restore replaces the list. Each one is a full backup in the
 * same format, named after the moment it was taken, and kept in the app's own storage.
 */
final class Copies {
    static final String PREFIX = "before-restore-";
    static final String SUFFIX = ".json";

    private Copies() {}

    /** Newest first. Anything that is not one of these copies is left out. */
    static List<File> in(File dir) {
        File[] files = dir.listFiles();
        List<File> out = new ArrayList<>();
        if (files == null) return out;
        for (File f : files) {
            if (taken(f) > 0) out.add(f);
        }
        out.sort(Comparator.comparingLong(Copies::taken).reversed());
        return out;
    }

    /** When the copy was taken, from its name, or 0 when the name is not one of ours. */
    static long taken(File f) {
        String name = f.getName();
        if (!name.startsWith(PREFIX) || !name.endsWith(SUFFIX)) return 0;
        try {
            return Long.parseLong(name.substring(PREFIX.length(), name.length() - SUFFIX.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static List<Item> read(File f) throws IOException, JSONException {
        try (FileInputStream in = new FileInputStream(f)) {
            return Codec.decode(Storage.readAll(in));
        }
    }

    static void clear(File dir) {
        for (File f : in(dir)) f.delete();
    }
}
