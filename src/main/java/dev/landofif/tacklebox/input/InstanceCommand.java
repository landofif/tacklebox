package dev.landofif.tacklebox.input;

import com.mojang.brigadier.CommandDispatcher;
import dev.landofif.tacklebox.menu.FishMenu;
import dev.landofif.tacklebox.menu.Instances;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.util.Glyphs;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** /i1 to /i5: sends /instances and clicks that instance once, with the menu hidden, like the place commands (TravelCommand). */
public final class InstanceCommand {
    private enum Step { NONE, SEND, PICK }

    private static final long WAIT_MS = 4000;
    private static Step step = Step.NONE;
    private static int target;
    private static long deadline;
    /** The menu after the click, closed if the server leaves it open. */
    private static int doneSync = -1;
    private static long closeAt;

    private InstanceCommand() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        for (int n = 1; n <= Instances.COUNT; n++) {
            int number = n;
            dispatcher.register(ClientCommandManager.literal("i" + n).executes(ctx -> start(number)));
        }
    }

    static boolean busy() {
        return step != Step.NONE;
    }

    /** While the command runs, the server's chests open hidden. */
    public static boolean hides(Screen screen) {
        return busy() && screen instanceof GenericContainerScreen;
    }

    private static int start(int number) {
        if (!TriggerEngine.isOnFishOnMc()) {
            TravelCommand.say("/i" + number + " only works on fishonmc");
            return 0;
        }
        if (busy() || TravelCommand.busy()) {
            return 0;
        }
        target = number;
        step = Step.SEND; // /instances goes out on the next tick, after this command is done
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
            step = Step.PICK;
            mc.player.networkHandler.sendChatCommand("instances");
            return;
        }
        ScreenHandler h = mc.player.currentScreenHandler;
        List<Instances.Item> items = h instanceof GenericContainerScreenHandler ? items(h) : List.of();
        Instances.Item item = Instances.find(items, target);
        if (item == null) {
            if (now > deadline) { // until then the menu or some of its items may still be on their way
                boolean open = FishMenu.isInstanceList(items.stream().map(Instances.Item::name).toList());
                stop(mc, open ? "instance " + target + " is not in the list" : "the instance menu did not open");
            }
            return;
        }
        if (Instances.connected(item)) {
            stop(mc, "you're already in instance " + target);
            return;
        }
        TravelCommand.click(mc, h, item.slot());
        doneSync = h.syncId;
        closeAt = now + 1500;
        step = Step.NONE;
    }

    private static List<Instances.Item> items(ScreenHandler h) {
        List<Instances.Item> out = new ArrayList<>();
        for (Slot s : h.slots) {
            ItemStack stack = s.getStack();
            if (s.inventory instanceof PlayerInventory || stack.isEmpty()) {
                continue;
            }
            List<String> lore = stack.getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT).lines().stream()
                    .map(Glyphs::plain).toList();
            out.add(new Instances.Item(s.id, Glyphs.plain(stack.getName()), lore));
        }
        return out;
    }

    private static void stop(MinecraftClient mc, String why) {
        step = Step.NONE;
        TravelCommand.closeHidden(mc);
        TravelCommand.say(why);
    }
}
