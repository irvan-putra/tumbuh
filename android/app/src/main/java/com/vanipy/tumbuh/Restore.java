package com.vanipy.tumbuh;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a restore would drop. A backup is a copy taken at one moment and the working copy is
 * whatever the app has written since, so a backup can be behind the phone in two ways: it has no
 * copy of an item at all, or it has an older version of one.
 */
final class Restore {
    private Restore() {}

    /** The names a restore from {@code backup} would lose from {@code working}; empty when nothing would. */
    static List<String> wouldLose(List<Item> working, List<Item> backup) throws JSONException {
        Map<Long, String> saved = new HashMap<>();
        for (Item b : backup) saved.put(b.id, Codec.itemKey(b));
        List<String> out = new ArrayList<>();
        for (Item w : working) {
            String inBackup = saved.get(w.id);
            if (inBackup == null || !inBackup.equals(Codec.itemKey(w))) out.add(name(w));
        }
        return out;
    }

    private static String name(Item it) {
        return it.title.isEmpty() ? "Untitled item" : it.title;
    }
}
