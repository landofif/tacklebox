package dev.landofif.tacklebox.hud;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.menu.Locations;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Alerts for what no single chat line says: events the server announces over several lines or lists when you join, clocks, the
 * inventory and the bait on the rod. When one of them starts, a "TACKLEBOX » ..." line goes to the trigger engine (not to chat), and
 * the built-in alert with that line shows ({@code trigger/Alerts}). Looked at after every chat line and twice a second.
 */
public final class AlertWatch {
    static final long SOON = 5 * 60_000L;
    /** Several things found at once (joining in the middle of a few events) show one after the other, this far apart. */
    static final long APART = 3000;
    /** The moonrise the next one is counted from may be this old; the server shifts its clock now and then. */
    static final long MOON_TRUST = 24 * 60 * 60_000L;

    /** Uses left on the rod's bait or lure. */
    record Bait(String name, int left) {}

    private static Set<String> on = new HashSet<>();
    private static final Deque<Text> WAITING = new ArrayDeque<>();
    private static long shownAt;
    private static Bait bait;
    private static int ticks;

    private AlertWatch() {}

    public static void tick(MinecraftClient client) {
        if (ticks++ % 10 == 0) {
            check(client);
        }
    }

    /** Right after a chat line too, so an event's alert comes with its line. */
    public static void check(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) {
            return;
        }
        if (!TriggerEngine.isOnFishOnMc()) {
            reset();
            return;
        }
        for (ItemStack hand : List.of(client.player.getMainHandStack(), client.player.getOffHandStack())) {
            NbtComponent data = hand.isOf(Items.FISHING_ROD) ? hand.get(DataComponentTypes.CUSTOM_DATA) : null;
            if (data != null) {
                bait = bait(data.copyNbt());
                break;
            }
        }
        long now = System.currentTimeMillis();
        look(now, SlotsLeft.free(client), bait);
        next(now);
    }

    /** Finds what started since the last look and puts its lines in the queue, the most important first. */
    static void look(long now, int free, Bait bait) {
        TackleboxSettings s = TackleboxSettings.get();
        String[] caught = ServerHud.takeFabledCaught();
        if (caught != null) {
            WAITING.add(line("fabled caught by " + caught[0] + (caught[1].isEmpty() ? "" : " at " + Locations.shown(caught[1])), 0));
        }
        Map<String, Text> is = new LinkedHashMap<>();
        String fabled = ServerHud.fabledPlace();
        if (!fabled.isEmpty()) {
            is.put("fabled " + fabled, line("fabled event at " + Locations.shown(fabled), 0));
        }
        long frenzy = BoostsHud.frenzyLeft(now);
        if (frenzy > 0) {
            is.put("frenzy " + BoostsHud.frenzyPlace(), line("fish frenzy at " + BoostsHud.frenzyPlace() + " for " + length(frenzy), 0));
        }
        Cryptids.State state = state(now);
        Map<String, String> spots = Cryptids.briefs(state);
        String moon = ServerHud.moon();
        if (!moon.isEmpty()) {
            is.put("moon", colored("moon: ", moon, spots, Cryptids.color(moon.toLowerCase(java.util.Locale.ROOT))));
        }
        for (Cryptids.Window w : Cryptids.WINDOWS) {
            if (spots.containsKey(w.name()) && Cryptids.open(w, state.clock())) {
                is.put("hours " + w.name(), colored("hours: ", w.name(), spots, 0));
            }
        }
        String storm = ServerHud.event("Storm");
        if (storm != null) {
            String kind = storm.equalsIgnoreCase("supercell") ? "supercell" : "thunderstorm";
            is.put("storm " + kind, colored("storm: ", kind, spots, 0));
        }
        for (String tag : List.of("Rainbow", "Gold Rush", "Blooming Oasis", "Rain")) {
            String name = ServerHud.event(tag);
            if (name != null) {
                String gives = spots.getOrDefault(tag.toLowerCase(java.util.Locale.ROOT), ServerHud.bonus(tag));
                is.put("weather " + tag, colored("weather: ", name, Map.of(name.toLowerCase(java.util.Locale.ROOT), gives), ServerHud.color(tag)));
            }
        }
        if (bait != null && bait.left <= s.alertBaitAt) {
            is.put("bait " + bait.name, line("bait low: " + bait.name + ", " + bait.left + " left", 0));
        }
        if (free <= s.alertSlotsAt) {
            is.put("bag", line(free + " slots left", 0));
        }
        long rise = Cryptids.nextMoon(s.moonRiseAt, now);
        if (moon.isEmpty() && rise > 0 && rise - now <= SOON && now - s.moonRiseAt < MOON_TRUST) {
            is.put("moon soon", line("moon in " + minutes(rise - now) + "m", 0));
        }
        if (Timers.tackleIn(now) <= SOON) {
            is.put("tackle soon", line("tackle shop in " + minutes(Timers.tackleIn(now)) + "m", 0));
        }
        if (Timers.cosmeticReset(now) != null) {
            WAITING.add(line("cosmetic store reset", 0));
        }
        is.forEach((key, line) -> {
            if (!on.contains(key)) {
                WAITING.add(line);
            }
        });
        on = new HashSet<>(is.keySet());
    }

    /** Hands the next line to the engine, unless the last one just showed. */
    static void next(long now) {
        if (!WAITING.isEmpty() && now - shownAt >= APART) {
            shownAt = now;
            TriggerEngine.onGameMessage(WAITING.poll(), false);
        }
    }

    /** The lines still to show; for tests. */
    static List<String> waiting() {
        return new ArrayList<>(WAITING).stream().map(Text::getString).toList();
    }

    /** The cryptids hud's switches only hide the clock hours here; moons, rainbows and storms have alerts of their own. */
    private static Cryptids.State state(long now) {
        Cryptids.State s = CryptidHud.state(now);
        Set<String> off = new HashSet<>(s.off());
        off.removeAll(Set.of("moons", "rainbow", "storms", "fabled"));
        return new Cryptids.State(s.now(), s.moon(), s.moonRise(), s.storm(), s.rainbow(), s.fabled(), s.clock(), off, s.dry());
    }

    private static Text line(String text, int color) {
        MutableText t = Text.literal("TACKLEBOX » ");
        return t.append(color == 0 ? Text.literal(text) : Text.literal(text).styled(st -> st.withColor(color & 0xFFFFFF)));
    }

    /** "moon: Blood Moon (toledo rougarou 1/300)", the name in its own colour. */
    private static Text colored(String kind, String name, Map<String, String> spots, int color) {
        MutableText t = Text.literal("TACKLEBOX » " + kind);
        t.append(color == 0 ? Text.literal(name) : Text.literal(name).styled(st -> st.withColor(color & 0xFFFFFF)));
        return t.append(Text.literal(" (" + spots.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), "") + ")"));
    }

    static long minutes(long ms) {
        return Math.max(1, (ms + 59_999) / 60_000);
    }

    /** "1h", "33m", "1h 5m". */
    static String length(long ms) {
        long m = minutes(ms);
        return m < 60 ? m + "m" : m / 60 + "h" + (m % 60 == 0 ? "" : " " + m % 60 + "m");
    }

    /** The bait or lure in the rod's custom_data ({@code activeBait}, a serialized item whose {@code counter} is the uses left), or null. */
    static Bait bait(NbtCompound rod) {
        return find(rod.get("activeBait"));
    }

    private static Bait find(NbtElement e) {
        if (e instanceof NbtCompound c) {
            var left = c.getInt("counter");
            if (left.isPresent()) {
                String name = c.getString("name").orElse("").replace('_', ' ').trim();
                return new Bait(name.isEmpty() ? "bait" : name, left.get());
            }
            for (String key : c.getKeys()) {
                Bait b = find(c.get(key));
                if (b != null) {
                    return b;
                }
            }
        } else if (e instanceof NbtList l) {
            for (int i = 0; i < l.size(); i++) {
                Bait b = find(l.get(i));
                if (b != null) {
                    return b;
                }
            }
        }
        return null;
    }

    /** Leaving the server: joining again looks at everything as new. */
    public static void reset() {
        on = new HashSet<>();
        WAITING.clear();
        shownAt = 0;
        bait = null;
        Timers.reset();
    }
}
