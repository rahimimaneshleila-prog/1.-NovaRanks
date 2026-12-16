package com.nova.ranks.data;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class RankData {
    public String name;
    /** Rank identifier derived from its name; permission edits never change it. */
    public String id;
    public String prefix;
    public String color = "white";
    public boolean permanentFlight;
    public int flightSeconds;
    public Map<String, EffectRule> effects = new LinkedHashMap<>();
    public boolean particles;
    public String joinMessage = "";
    /** LuckPerms-style permission nodes, e.g. novaranks.fly or novaranks.* */
    public Set<String> permissions = new LinkedHashSet<>();
    /** Optional inherited parent group name. */
    public String parent = "";

    public RankData() {}
    public RankData(String name, String prefix, String color) {
        this.name = name;
        this.id = name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
        this.prefix = prefix;
        this.color = color;
    }

    public static class EffectRule {
        public int amplifier;
        public int durationSeconds;
        public int usesPerDay;
        public EffectRule() {}
        public EffectRule(int amplifier, int durationSeconds, int usesPerDay) {
            this.amplifier = amplifier;
            this.durationSeconds = durationSeconds;
            this.usesPerDay = usesPerDay;
        }
    }
}
