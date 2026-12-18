package com.guilttrip.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All the roasts for one language, as loaded from assets/roasts/<lang>.json. Plain Java. */
final class RoastBook {
    static final String[] TONES = {"gentle", "honest", "savage", "promax"};

    /** tone -> 5 tiers -> lines */
    final Map<String, List<List<String>>> tiers = new HashMap<>();
    /** Zero-goal mode: 5 levels -> "mild"/"harsh" -> lines */
    final List<Map<String, List<String>>> zero = new ArrayList<>();
    /** app key -> "mild"/"harsh" -> lines */
    final Map<String, Map<String, List<String>>> apps = new HashMap<>();
    /** night, morning, unlocks, equiv, streak, streak_broken -> "mild"/"harsh" -> lines */
    final Map<String, Map<String, List<String>>> extras = new HashMap<>();
    /** Doomscroll lines for specific apps: app key -> "mild"/"harsh" -> lines */
    final Map<String, Map<String, List<String>>> doomApps = new HashMap<>();
    String gateTitleGoal = "%o", gateTitleZero = "%t", gateTitleLimit = "%c";
    final List<String> shareText = new ArrayList<>();
    /** v0.5: weekly report card, grade letter -> lines */
    final Map<String, List<String>> weekly = new HashMap<>();
    String weeklyTitle = "%G", weeklySummary = "%t", weeklySummaryNoApp = "%t";
    /** grade letter -> lines */
    final Map<String, List<String>> report = new HashMap<>();
    String reportTitle = "%G";
    String reportSummary = "%t · %u";
    String reportSummaryNoApp = "%t · %u";

    List<String> tier(int tone, int tier) {
        List<List<String>> t = tiers.get(TONES[Math.max(0, Math.min(3, tone))]);
        return t == null || tier >= t.size() ? new ArrayList<>() : t.get(tier);
    }

    List<String> zero(int tier, boolean mild) {
        if (tier >= zero.size()) return new ArrayList<>();
        return zero.get(tier).getOrDefault(mild ? "mild" : "harsh", new ArrayList<>());
    }

    List<String> app(String key, boolean mild) {
        Map<String, List<String>> m = apps.get(key);
        return m == null ? new ArrayList<>() : m.getOrDefault(mild ? "mild" : "harsh", new ArrayList<>());
    }

    List<String> doomApp(String key, boolean mild) {
        Map<String, List<String>> m = doomApps.get(key);
        return m == null ? new ArrayList<>() : m.getOrDefault(mild ? "mild" : "harsh", new ArrayList<>());
    }

    List<String> extra(String name, boolean mild) {
        Map<String, List<String>> m = extras.get(name);
        return m == null ? new ArrayList<>() : m.getOrDefault(mild ? "mild" : "harsh", new ArrayList<>());
    }
}
