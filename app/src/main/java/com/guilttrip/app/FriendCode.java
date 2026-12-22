package com.guilttrip.app;

import java.security.SecureRandom;
import java.util.Locale;

/** Friend codes: 6 characters with no look-alikes (no I, O, 0 or 1). Pure Java, so it can be tested. */
public final class FriendCode {
    private FriendCode() {}

    public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int LENGTH = 6;
    private static final SecureRandom RNG = new SecureRandom();

    public static String generate() {
        StringBuilder b = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) b.append(ALPHABET.charAt(RNG.nextInt(ALPHABET.length())));
        return b.toString();
    }

    /** What the user typed or pasted → a code, or null if it can't be one. Accepts "abc 23x", "ABC-23X", a shared message… */
    public static String normalize(String typed) {
        if (typed == null) return null;
        String s = typed.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        // A pasted invite like "Add me on Guilt Trip: ABC23X" → take the last 6 characters that form a code.
        if (s.length() > LENGTH) {
            String tail = s.substring(s.length() - LENGTH);
            if (valid(tail)) return tail;
            return null;
        }
        s = s.replace('O', '0').replace('I', '1'); // then reject: we never use these
        return valid(s) ? s : null;
    }

    public static boolean valid(String s) {
        if (s == null || s.length() != LENGTH) return false;
        for (int i = 0; i < s.length(); i++) if (ALPHABET.indexOf(s.charAt(i)) < 0) return false;
        return true;
    }

    /** "ABC23X" → "ABC 23X", easier to read out loud. */
    public static String pretty(String code) {
        return code == null || code.length() != LENGTH ? "" : code.substring(0, 3) + " " + code.substring(3);
    }

    /** Nicknames: trimmed, single spaces, at most 20 characters. Empty means "not valid". */
    public static String cleanNick(String s) {
        if (s == null) return "";
        String n = s.trim().replaceAll("\\s+", " ");
        if (n.length() > 20) {
            int end = 20;
            if (Character.isHighSurrogate(n.charAt(end - 1))) end--; // don't cut an emoji in half
            n = n.substring(0, end).trim();
        }
        return n;
    }
}
