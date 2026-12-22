package dev.landofif.tacklebox.input;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.landofif.tacklebox.menu.FishMenu;
import dev.landofif.tacklebox.menu.Locations.Location;
import dev.landofif.tacklebox.menu.QuickTravel;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.util.Glyphs;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.command.CommandSource;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * `/travel <place>` and /cyp, /biwa, ...: sends /tt, clicks the place, then clicks its teleport (menu/QuickTravel picks
 * both). A number after the place takes that teleport (/murray 2). Two clicks, once per typed command; the two menus are
 * not shown. A plain /travel still goes to the server.
 * Allowed by the owner as an exception to the no-automation rule (docs/rules/text-and-automation.md).
 */
public final class TravelCommand {
    private enum Step { NONE, SEND, PLACE, SPOT }

    private static final long WAIT_MS = 4000;
    private static Step step = Step.NONE;
    private static Location target;
    /** The teleport number typed, or QuickTravel.DEFAULT. */
    private static int number;
    private static long deadline;
    /** How many teleports the place's menu has, when that is fewer than the number typed; else 0. */
    private static int tooFew;
    /** How long the rest of a menu's items get to come in before a number counts as too high. */
    private static final long SETTLE_MS = 500;
    private static int placeSync = -1;
    /** The place's menu after the teleport click, closed if the server leaves it open. */
    private static int doneSync = -1;
    private static long closeAt;

    private TravelCommand() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("travel")
                .then(ClientCommandManager.argument("place", StringArgumentType.greedyString())
                        .suggests((ctx, builder) -> CommandSource.suggestMatching(QuickTravel.suggestions(), builder))
                        .executes(ctx -> {
                            QuickTravel.Typed typed = QuickTravel.parse(StringArgumentType.getString(ctx, "place"));
                            return start(typed.place(), typed.number());
                        })));
        for (String name : QuickTravel.COMMANDS) {
            dispatcher.register(ClientCommandManager.literal(name).executes(ctx -> start(name, QuickTravel.DEFAULT))
                    .then(ClientCommandManager.argument("number", IntegerArgumentType.integer(1))
                            .executes(ctx -> start(name, IntegerArgumentType.getInteger(ctx, "number")))));
        }
    }

    static boolean busy() {
        return step != Step.NONE;
    }

    /** While a travel runs, the server's chests open hidden: no travel map or menu panel flashing up. */
    public static boolean hides(Screen screen) {
        return busy() && screen instanceof GenericContainerScreen;
    }

    private static int start(String typed, int spot) {
        if (!TriggerEngine.isOnFishOnMc()) {
            say("travel only works on fishonmc");
            return 0;
        }
        Location l = QuickTravel.find(typed);
        if (l == null) {
            say("no place called \"" + typed.trim() + "\". try " + String.join(", ", QuickTravel.suggestions()));
            return 0;
        }
        if (spot == 0) {
            say("teleport numbers start at 1");
            return 0;
        }
        if (busy() || InstanceCommand.busy()) {
            return 0; // one travel at a time
        }
        target = l;
        number = spot;
        tooFew = 0;
        step = Step.SEND; // /tt goes out on the next tick, after this command is done
        deadline = Util.getMeasuringTimeMs() + WAIT_MS;
        return 1;
    }

    public static void tick(MinecraftClient mc) {
        long now = Util.getMeasuringTimeMs();
        if (step == Step.NONE) {
            if (closeAt > 0 && now >= closeAt) {
                closeAt = 0;
                if (mc.player != null && mc.currentScreen == null && mc.player.currentScreenHandler.syncId == doneSync) {
                    mc.player.closeHandledScreen();
                }
            }
            return;
        }
        if (mc.player == null || mc.interactionManager == null) {
            step = Step.NONE;
            return;
        }
        if (step == Step.SEND) {
            step = Step.PLACE;
            mc.player.networkHandler.sendChatCommand("tt");
            return;
        }
        if (now > deadline) {
            fail(mc, step == Step.PLACE ? "the travel menu did not open" : tooFew > 0
                    ? target.name() + " has only " + tooFew + (tooFew == 1 ? " teleport" : " teleports")
                    : "no teleport menu came up for " + target.name());
            return;
        }
        ScreenHandler h = mc.player.currentScreenHandler;
        if (!(h instanceof GenericContainerScreenHandler)) {
            return;
        }
        List<QuickTravel.Item> items = items(h);
        if (step == Step.PLACE) {
            if (!QuickTravel.isTravelMenu(items)) {
                return; // its items are not in yet
            }
            int slot = QuickTravel.placeSlot(items, target);
            if (slot < 0) {
                fail(mc, target.name() + " is not in the travel menu");
                return;
            }
            click(mc, h, slot);
            placeSync = h.syncId;
            step = Step.SPOT;
            deadline = now + WAIT_MS;
            return;
        }
        if (h.syncId == placeSync && QuickTravel.isTravelMenu(items)) {
            return; // the place's menu has not replaced the travel menu yet
        }
        int slot = QuickTravel.spotSlot(items, target, number);
        if (slot < 0) {
            int spots = QuickTravel.spots(items);
            if (spots > 0) {
                if (tooFew == 0) {
                    deadline = now + SETTLE_MS;
                }
                tooFew = spots;
            }
            return;
        }
        click(mc, h, slot);
        doneSync = h.syncId;
        closeAt = now + 1500;
        finish();
    }

    private static List<QuickTravel.Item> items(ScreenHandler h) {
        List<QuickTravel.Item> out = new ArrayList<>();
        for (Slot s : h.slots) {
            ItemStack stack = s.getStack();
            if (s.inventory instanceof PlayerInventory || stack.isEmpty()) {
                continue;
            }
            NbtComponent c = stack.get(DataComponentTypes.CUSTOM_DATA);
            NbtCompound data = c == null ? null : c.copyNbt();
            out.add(new QuickTravel.Item(s.id, Glyphs.plain(stack.getName()),
                    data != null && data.contains("fastTravel"), data != null && data.contains("tp")));
        }
        return out;
    }

    static void click(MinecraftClient mc, ScreenHandler h, int slot) {
        mc.interactionManager.clickSlot(h.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }

    private static void fail(MinecraftClient mc, String why) {
        closeHidden(mc);
        finish();
        say(why);
    }

    /** Closes a menu that was opened without a screen. */
    static void closeHidden(MinecraftClient mc) {
        if (mc.currentScreen == null && mc.player.currentScreenHandler != mc.player.playerScreenHandler) {
            mc.player.closeHandledScreen();
        }
    }

    private static void finish() {
        step = Step.NONE;
        placeSync = -1;
        FishMenu.forgetCommand(); // the /tt we sent should not swap the next chest
    }

    static void say(String line) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("tacklebox » ").withColor(Foe.TITLE & 0xFFFFFF)
                    .append(Text.literal(line).withColor(Foe.DIM & 0xFFFFFF)), false);
        }
    }
}
