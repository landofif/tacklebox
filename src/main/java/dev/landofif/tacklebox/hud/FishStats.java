package dev.landofif.tacklebox.hud;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.landofif.tacklebox.chat.DryStreaks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The fish stats hud (docs/huds/fish-stats.md): your catches counted by rarity, size and variant, pets and other drops, and the
 * time spent fishing. Pure, so the tests run it; {@link FishStatsHud} feeds it. Replaces FOECollab's fish tracker; no code was
 * copied, only its saved file is read once ({@link #fromFoeCollab}).
 */
public final class FishStats {
    /** What is saved. The counts go by the ids the fish's custom_data uses ("mythical", "gigantic", "albino"). */
    public static final class Data {
        public long fish;
        public Map<String, Long> rarity = new LinkedHashMap<>();
        public Map<String, Long> size = new LinkedHashMap<>();
        public Map<String, Long> variant = new LinkedHashMap<>();
        public long pets, shards, bottles, capsules;
        /** Time spent catching, and the catches inside it (the first catch after a pause starts the clock and is not one of them). */
        public long activeMillis, timedFish;
        public transient long lastCatchAt;

        public Data fixed() {
            if (rarity == null) rarity = new LinkedHashMap<>();
            if (size == null) size = new LinkedHashMap<>();
            if (variant == null) variant = new LinkedHashMap<>();
            return this;
        }

        /** Adds {@code o}'s counts and time to these. */
        public void add(Data o) {
            fish += o.fish;
            o.rarity.forEach((k, v) -> rarity.merge(k, v, Long::sum));
            o.size.forEach((k, v) -> size.merge(k, v, Long::sum));
            o.variant.forEach((k, v) -> variant.merge(k, v, Long::sum));
            pets += o.pets;
            shards += o.shards;
            bottles += o.bottles;
            capsules += o.capsules;
            activeMillis += o.activeMillis;
            timedFish += o.timedFish;
        }
    }

    /** A row the hud can show: its key in {@code fishStatsRows} and its label. */
    public record RowKind(String key, String label) {}

    public static final List<String> RARITIES = List.of("common", "rare", "epic", "legendary", "mythical");
    public static final List<String> SIZES = List.of("baby", "juvenile", "adult", "large", "gigantic");
    public static final List<String> VARIANTS = List.of("albino", "melanistic", "trophy", "fabled");

    public static final List<RowKind> ROWS = rows();
    /** The rows a new hud shows: the ones luna had on in FOECollab's tracker. */
    public static final Set<String> DEFAULT_ROWS = Set.of("time", "rate", "shards", "gigantic", "albino", "melanistic", "trophy");

    /** No catch for this long pauses the clock. */
    public static final long PAUSE_MS = 60_000;

    private FishStats() {}

    private static List<RowKind> rows() {
        List<RowKind> out = new ArrayList<>(List.of(new RowKind("fish", "fish caught"), new RowKind("time", "time"),
                new RowKind("rate", "fish per hour"), new RowKind("pets", "pets"), new RowKind("shards", "shards"),
                new RowKind("bottles", "lightning bottles"), new RowKind("capsules", "infusion capsules")));
        for (String k : RARITIES) out.add(new RowKind(k, k));
        for (String k : SIZES) out.add(new RowKind(k, k));
        for (String k : VARIANTS) out.add(new RowKind(k, k));
        return List.copyOf(out);
    }

    /** One of your catches; empty ids are not counted under rarity, size or variant. */
    public static void onCatch(Data d, String rarity, String size, String variant, long now) {
        d.fish++;
        count(d.rarity, rarity);
        count(d.size, size);
        count(d.variant, variant);
        if (d.lastCatchAt > 0 && now - d.lastCatchAt <= PAUSE_MS && now >= d.lastCatchAt) {
            d.activeMillis += now - d.lastCatchAt;
            d.timedFish++;
        }
        d.lastCatchAt = now;
    }

    private static void count(Map<String, Long> m, String id) {
        if (id != null && !id.isEmpty()) {
            m.merge(id.toLowerCase(Locale.ROOT), 1L, Long::sum);
        }
    }

    /** A drop line of yours ({@code line} normalized): pets, shards (their number), bottles and capsules. True when counted. */
    public static boolean onChat(Data d, String line) {
        DryStreaks.Drop drop = DryStreaks.parse(line);
        if (drop == null) {
            return false;
        }
        switch (drop.kind()) {
            case DryStreaks.PET -> d.pets++;
            case DryStreaks.SHARD -> d.shards += drop.count();
            case DryStreaks.BOTTLE -> d.bottles += drop.count();
            case DryStreaks.CAPSULE -> d.capsules += drop.count();
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The time spent catching, the running stretch since the last catch included while the clock is not paused. */
    public static long active(Data d, long now) {
        long live = d.lastCatchAt > 0 && now >= d.lastCatchAt && now - d.lastCatchAt <= PAUSE_MS ? now - d.lastCatchAt : 0;
        return d.activeMillis + live;
    }

    /** Catches per hour over the counted time, or -1 before a minute was counted. */
    public static long perHour(Data d) {
        return d.activeMillis < 60_000 ? -1 : Math.round(d.timedFish * 3_600_000.0 / d.activeMillis);
    }

    /** The hud's rows for the switched on {@code keys}, in the order of {@link #ROWS}. */
    public static List<TextHud.Row> rows(Data d, Set<String> keys, long now) {
        List<TextHud.Row> out = new ArrayList<>();
        for (RowKind k : ROWS) {
            if (keys.contains(k.key())) {
                out.add(new TextHud.Row(k.label(), value(d, k.key(), now)));
            }
        }
        return out;
    }

    static String value(Data d, String key, long now) {
        return switch (key) {
            case "fish" -> number(d.fish);
            case "time" -> time(active(d, now));
            case "rate" -> perHour(d) < 0 ? "-" : number(perHour(d));
            case "pets" -> number(d.pets);
            case "shards" -> number(d.shards);
            case "bottles" -> number(d.bottles);
            case "capsules" -> number(d.capsules);
            default -> number(RARITIES.contains(key) ? d.rarity.getOrDefault(key, 0L)
                    : SIZES.contains(key) ? d.size.getOrDefault(key, 0L) : d.variant.getOrDefault(key, 0L));
        };
    }

    /** Up to 9,999 as it is, then like the server's own: 225,577 gives 225.58k, 1,547,700 gives 1.55m. */
    public static String number(long n) {
        if (n < 10_000) {
            return String.format(Locale.ROOT, "%,d", n);
        }
        String s = String.format(Locale.ROOT, "%.2f", n >= 1_000_000 ? n / 1_000_000.0 : n / 1000.0);
        return s.replaceAll("\\.?0+$", "") + (n >= 1_000_000 ? "m" : "k");
    }

    /** {@code 4m}, {@code 3h 04m}. */
    public static String time(long millis) {
        long m = millis / 60_000;
        return m < 60 ? m + "m" : String.format(Locale.ROOT, "%dh %02dm", m / 60, m % 60);
    }

    /**
     * The counts in FOECollab's saved stats ({@code config/foe/stats/<uuid>.json}): its all-time set ({@code allFishCaughtCount},
     * {@code allRarityCounts} ...), each falling back to the tracker's own field when missing, and its fishing time
     * ({@code activeTime}) with the catches inside it ({@code timerFishCaughtCount}), so fish per hour stays what FOECollab showed.
     * Its "normal" variant count is left out (it only holds the tracker's count). Null when it holds no catches.
     */
    public static Data fromFoeCollab(JsonObject o) {
        Data d = new Data();
        d.fish = num(o, "allFishCaughtCount", "fishCaughtCount");
        if (d.fish <= 0) {
            return null;
        }
        map(o, d.rarity, "allRarityCounts", "rarityCounts");
        map(o, d.size, "allFishSizeCounts", "fishSizeCounts");
        map(o, d.variant, "allVariantCounts", "variantCounts");
        d.variant.remove("normal");
        d.pets = num(o, "allPetCaughtCount", "petCaughtCount");
        d.shards = num(o, "allShardCaughtCount", "shardCaughtCount");
        d.bottles = num(o, "allLightningBottleCount", "lightningBottleCount");
        d.capsules = num(o, "allInfusionCapsuleCount", "infusionCapsuleCount");
        d.activeMillis = num(o, "activeTime", "activeTime");
        d.timedFish = d.activeMillis > 0 ? num(o, "timerFishCaughtCount", "fishCaughtCount") : 0;
        return d;
    }

    private static long num(JsonObject o, String key, String fallback) {
        JsonElement e = o.has(key) ? o.get(key) : o.get(fallback);
        try {
            return e == null || !e.isJsonPrimitive() ? 0 : Math.max(0, e.getAsLong());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static void map(JsonObject o, Map<String, Long> into, String key, String fallback) {
        JsonElement e = o.has(key) ? o.get(key) : o.get(fallback);
        if (e == null || !e.isJsonObject()) {
            return;
        }
        for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
            try {
                long v = en.getValue().getAsLong();
                if (v > 0) {
                    into.put(en.getKey().toLowerCase(Locale.ROOT), v);
                }
            } catch (RuntimeException ignored) {
                // not a number: left out
            }
        }
    }
}
