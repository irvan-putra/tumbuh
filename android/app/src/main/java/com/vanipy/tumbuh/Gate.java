package com.vanipy.tumbuh;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * The two words a restore that drops something has to be confirmed with: one syllable each and
 * one spelling each, so they can be typed on a phone without a second look.
 */
final class Gate {
    private static final String[] WORDS = {
        "ember", "ash", "spark", "flame", "glow", "dusk", "moon", "star", "log", "smoke"
    };

    private Gate() {}

    static List<String> words() {
        return Arrays.asList(WORDS);
    }

    /** Two different words, in a random order. */
    static String pick(Random r) {
        int first = r.nextInt(WORDS.length);
        int other = r.nextInt(WORDS.length - 1);
        int second = other >= first ? other + 1 : other;
        return WORDS[first] + " " + WORDS[second];
    }

    /** Case and the spaces around the words do not matter; the letters do. */
    static boolean matches(String typed, String phrase) {
        return typed.trim().toLowerCase(Locale.ROOT).equals(phrase.toLowerCase(Locale.ROOT));
    }
}
