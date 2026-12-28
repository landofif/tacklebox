package dev.landofif.tacklebox;

import dev.landofif.tacklebox.chat.ChatTweaks;
import dev.landofif.tacklebox.chat.ChatPeek;
import dev.landofif.tacklebox.display.FishTooltip;
import dev.landofif.tacklebox.display.PetSale;
import dev.landofif.tacklebox.menu.CompendiumLevels;
import dev.landofif.tacklebox.display.PetTooltip;
import dev.landofif.tacklebox.display.SoundQueue;
import dev.landofif.tacklebox.display.TitleOverlay;
import dev.landofif.tacklebox.hud.ServerInfo;
import dev.landofif.tacklebox.hud.XpEstimate;
import dev.landofif.tacklebox.screen.ChatFilterScreen;
import dev.landofif.tacklebox.screen.SettingsScreen;
import dev.landofif.tacklebox.trigger.Alerts;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.trigger.TriggerStore;
import dev.landofif.tacklebox.util.ConfigMigration;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.nbt.NbtCompound;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.function.Supplier;

public final class Tacklebox implements ClientModInitializer {
    public static final String MOD_ID = "tacklebox";
    public static final Logger LOGGER = LoggerFactory.getLogger("tacklebox");
    /** When to send /communityevent after joining (0 = not pending); sent once per game start. */
    private static long communityAskAt;
    private static boolean communityAsked;
    /** When to send /active (0 = not pending), 2 seconds after /communityevent so the boosts hud knows the running boosters. */
    private static long activeAskAt;

    private static void saveCommunity() {
        TackleboxSettings s = TackleboxSettings.get();
        s.communityCurrent = dev.landofif.tacklebox.hud.CommunityGoal.current();
        s.communityGoal = dev.landofif.tacklebox.hud.CommunityGoal.goal();
        s.communityMine = dev.landofif.tacklebox.hud.CommunityGoal.mine();
    }

    /** Screen to open on the next tick (a chat command can't open one directly: chat closes after it). */
    private static Screen pendingScreen;

    /** Opens /tacklebox. Right shift by default; change it in options → controls → tacklebox. */
    private static KeyBinding openKey;

    /** Dumps the open screen (title, slots, lore) to a file and the clipboard, see display/DebugDump.gui. F8 by default. */
    private static KeyBinding dumpKey;
    private static KeyBinding baitSortKey;

    @Override
    public void onInitializeClient() {
        // first, before anything reads the config folder
        try {
            if (ConfigMigration.run(FabricLoader.getInstance().getConfigDir(), MOD_ID)) {
                LOGGER.info("moved config/dofisaddons to config/{}", MOD_ID);
            }
        } catch (IOException e) {
            LOGGER.error("Could not move config/dofisaddons to config/{}; starting with fresh settings", MOD_ID, e);
        }
        try {
            java.nio.file.Path zip = dev.landofif.tacklebox.util.ConfigBackups.run(TackleboxSettings.dir(), java.time.LocalDate.now(),
                    dev.landofif.tacklebox.util.ConfigBackups.KEEP);
            if (zip != null) {
                LOGGER.info("backed up config/{} to {}", MOD_ID, zip.getFileName());
            }
        } catch (IOException e) {
            LOGGER.error("Could not back up config/{}", MOD_ID, e);
        }
        dev.landofif.tacklebox.display.TooltipScroll.register();
        dev.landofif.tacklebox.menu.Vaults.register();
        dev.landofif.tacklebox.menu.VaultButtons.register();
        dev.landofif.tacklebox.screen.InvButtonOverlay.register();
        dev.landofif.tacklebox.screen.FoePlusButtons.register();
        dev.landofif.tacklebox.screen.ItemSearchBar.register();
        TriggerStore.load();
        TackleboxSettings.load();
        dev.landofif.tacklebox.util.ServerPackHook.startup();
        Alerts.load();
        if (!TackleboxSettings.get().alertsMigrated) {
            TriggerStore.backup("triggers.before-alerts.json");
            Alerts.migrate();
            TriggerStore.save();
            Alerts.save();
            TackleboxSettings.save();
        }
        TackleboxSettings cs = TackleboxSettings.get();
        dev.landofif.tacklebox.hud.CommunityGoal.restore(cs.communityCurrent, cs.communityGoal, cs.communityMine);
        dev.landofif.tacklebox.hud.NowPlaying.start();
        dev.landofif.tacklebox.display.FlatLeaves.register();
        dev.landofif.tacklebox.display.ScreenshotPreview.register();

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay) {
                XpEstimate.onChat(message);
                dev.landofif.tacklebox.hud.ServerHud.onChat(message);
                dev.landofif.tacklebox.hud.BoostsHud.onChat(message);
                dev.landofif.tacklebox.menu.QuestRedo.onChat(message);
                dev.landofif.tacklebox.hud.CommunityGoal.onChat(dev.landofif.tacklebox.trigger.Matcher.normalize(message.getString()));
                if (dev.landofif.tacklebox.hud.CryptidHud.onChat(dev.landofif.tacklebox.trigger.Matcher.normalize(message.getString()), System.currentTimeMillis())) {
                    TackleboxSettings.save();
                }
                dev.landofif.tacklebox.hud.AlertWatch.check(MinecraftClient.getInstance()); // after the huds read the line
            }
            boolean show = TriggerEngine.onGameMessage(message, overlay);
            return show && (overlay || ChatTweaks.allow(message));
        });
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> ChatTweaks.allow(message));

        // after foecollabs own tooltip handlers (default phase), which have swapped their tag fonts by then
        Identifier shortTooltips = Identifier.of(MOD_ID, "short_tooltips");
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, shortTooltips);
        ItemTooltipCallback.EVENT.register(shortTooltips, (stack, context, type, lines) -> {
            TackleboxSettings settings = TackleboxSettings.get();
            NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (data == null || !(settings.shortFishTooltips || settings.shortPetTooltips)) {
                return;
            }
            NbtCompound nbt = data.copyNbt();
            if (settings.shortFishTooltips && FishTooltip.isFish(nbt)) {
                FishTooltip.shorten(lines);
            } else if (settings.shortPetTooltips && PetTooltip.isPet(nbt)) {
                PetTooltip.shorten(lines);
            }
        });

        Identifier petProfit = Identifier.of(MOD_ID, "pet_profit");
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, petProfit);
        ItemTooltipCallback.EVENT.register(petProfit, (stack, context, type, lines) -> {
            if (TackleboxSettings.get().petProfitMarks) {
                PetSale.of(stack).ifPresent(sale -> PetSale.addLine(lines, sale));
            }
        });

        Identifier compendiumLevels = Identifier.of(MOD_ID, "compendium_levels");
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, compendiumLevels);
        ItemTooltipCallback.EVENT.register(compendiumLevels, (stack, context, type, lines) -> {
            CompendiumLevels.Level level = TackleboxSettings.get().compendiumLevels ? CompendiumLevels.of(stack) : null;
            if (level != null) {
                CompendiumLevels.addLine(lines, level);
            }
        });

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.tacklebox.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ChatPeek.key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.tacklebox.chat_peek", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));
        dumpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.tacklebox.dump_gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, category));
        baitSortKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.tacklebox.sort_bait", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));
        dev.landofif.tacklebox.input.FishKey.key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.tacklebox.fish", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));
        ClientTickEvents.START_CLIENT_TICK.register(dev.landofif.tacklebox.input.FishKey::tick); // before the game reads its keys
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
                net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.afterKeyPress(screen).register((s, input) -> {
                    if (dumpKey.matchesKey(input)) {
                        dev.landofif.tacklebox.display.DebugDump.gui(s);
                    }
                    if (baitSortKey.matchesKey(input)) {
                        dev.landofif.tacklebox.input.BaitSort.start(s);
                    }
                }));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            dev.landofif.tacklebox.chat.ChatRestore.join(handler.getRegistryManager());
            if (!communityAsked) {
                communityAskAt = System.currentTimeMillis() + 5000; // luna 2026-10-18: ask the server once per game start
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            communityAskAt = 0;
            activeAskAt = 0;
            saveCommunity();
            TackleboxSettings.save(); // what the quests left hud learned
            dev.landofif.tacklebox.hud.ServerHud.reset();
            dev.landofif.tacklebox.hud.AlertWatch.reset();
            dev.landofif.tacklebox.hud.BoostsHud.reset();
            dev.landofif.tacklebox.display.Chummers.reset();
            dev.landofif.tacklebox.input.FishKey.reset();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            dev.landofif.tacklebox.chat.ChatRestore.stopping(client);
            saveCommunity();
            TackleboxSettings.save();
        });

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "custom_huds"), (context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            // These screens draw HUD boxes themselves.
            if (client.options.hudHidden || dev.landofif.tacklebox.hud.HudMover.isMover(client.currentScreen)) {
                return;
            }
            XpEstimate.renderHud(context);
            dev.landofif.tacklebox.hud.ServerHud.renderHud(context);
            dev.landofif.tacklebox.hud.BoostsHud.renderHud(context);
            dev.landofif.tacklebox.hud.CryptidHud.renderHud(context);
            dev.landofif.tacklebox.hud.InventoryHud.renderHud(context);
            dev.landofif.tacklebox.hud.SlotsLeft.renderHud(context);
            dev.landofif.tacklebox.hud.NowPlaying.renderHud(context);
            dev.landofif.tacklebox.display.BobberTimer.renderHud(context);
        });
        dev.landofif.tacklebox.display.StatusBars.register();
        HudElementRegistry.attachElementAfter(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,
                Identifier.of(MOD_ID, "chat_boxes"), (context, tickCounter) -> {
                    if (!dev.landofif.tacklebox.hud.HudMover.isMover(MinecraftClient.getInstance().currentScreen)) { // it draws the boxes itself
                        dev.landofif.tacklebox.chat.ChatBoxes.render(context, tickCounter);
                    }
                });
        HudElementRegistry.addLast(Identifier.of(MOD_ID, "trigger_titles"), (context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            // The settings draw a played alert on top of themselves.
            if (client.options.hudHidden || client.currentScreen instanceof SettingsScreen) {
                return;
            }
            TitleOverlay.render(context);
        });

        dev.landofif.tacklebox.input.CommandAliases.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SoundQueue.tick();
            dev.landofif.tacklebox.display.CatchWatch.tick(client);
            dev.landofif.tacklebox.input.BaitSort.tick(client);
            dev.landofif.tacklebox.input.TravelCommand.tick(client);
            dev.landofif.tacklebox.input.InstanceCommand.tick(client);
            if (communityAskAt > 0 && System.currentTimeMillis() >= communityAskAt && client.player != null) {
                communityAskAt = 0;
                if (TriggerEngine.isOnFishOnMc()) {
                    communityAsked = true;
                    client.player.networkHandler.sendChatCommand("communityevent");
                    activeAskAt = System.currentTimeMillis() + 2000; // luna 2026-10-29
                }
            }
            if (activeAskAt > 0 && System.currentTimeMillis() >= activeAskAt && client.player != null) {
                activeAskAt = 0;
                client.player.networkHandler.sendChatCommand("active");
            }
            ServerInfo.tick(client);
            XpEstimate.tick(client);
            dev.landofif.tacklebox.display.BobberTimer.tick(client);
            dev.landofif.tacklebox.display.RodIdle.tick(client);
            dev.landofif.tacklebox.hud.AlertWatch.tick(client);
            dev.landofif.tacklebox.display.PetHeads.tick(client);
            dev.landofif.tacklebox.display.PetRating.tick(client);
            dev.landofif.tacklebox.display.TotemPop.tick(client);
            dev.landofif.tacklebox.display.Chummers.tick(client);
            dev.landofif.tacklebox.input.KeyCommands.tick(client);
            ChatPeek.tick(client);
            TriggerEngine.tick();
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new SettingsScreen(null));
                }
            }
            if (pendingScreen != null) {
                client.setScreen(pendingScreen);
                pendingScreen = null;
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(settingsCommand("tacklebox"));
            dispatcher.register(settingsCommand("dofi")); // the name before the rename still works
            dispatcher.register(ClientCommandManager.literal("triggers").executes(ctx -> open(() -> new SettingsScreen(null, "alerts"))));
            dev.landofif.tacklebox.input.TravelCommand.register(dispatcher);
            dev.landofif.tacklebox.input.InstanceCommand.register(dispatcher);
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> settingsCommand(String name) {
        LiteralArgumentBuilder<FabricClientCommandSource> command = ClientCommandManager.literal(name);
        return command
                .executes(ctx -> open(() -> new SettingsScreen(null)))
                .then(ClientCommandManager.literal("alerts").executes(ctx -> open(() -> new SettingsScreen(null, "alerts"))))
                .then(ClientCommandManager.literal("triggers").executes(ctx -> open(() -> new SettingsScreen(null, "alerts"))))
                .then(ClientCommandManager.literal("words").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.WordSwapScreen(null))))
                .then(ClientCommandManager.literal("keys").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.KeyCommandScreen(null))))
                .then(ClientCommandManager.literal("viewmodel").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.ViewmodelScreen(null))))
                .then(ClientCommandManager.literal("bobber").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.BobberScreen(null))))
                .then(ClientCommandManager.literal("serverhud").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.ServerHudScreen(null))))
                .then(ClientCommandManager.literal("bait").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.BaitScreen(null))))
                .then(ClientCommandManager.literal("power").executes(ctx -> open(() -> new dev.landofif.tacklebox.screen.PowerScreen(null))))
                .then(ClientCommandManager.literal("chat").executes(ctx -> open(() -> new ChatFilterScreen(null))))
                .then(ClientCommandManager.literal("debug")
                        .then(ClientCommandManager.literal("displays").executes(ctx -> dev.landofif.tacklebox.display.DebugDump.toggleDisplays()))
                        .then(ClientCommandManager.literal("count").executes(ctx -> dev.landofif.tacklebox.display.DebugDump.count()))
                        .then(ClientCommandManager.literal("item").executes(ctx -> dev.landofif.tacklebox.display.DebugDump.heldItem()))
                        .then(ClientCommandManager.literal("entities").executes(ctx -> dev.landofif.tacklebox.display.DebugDump.entities(24))
                                .then(ClientCommandManager.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> dev.landofif.tacklebox.display.DebugDump.entities(
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "radius"))))))
                .then(ClientCommandManager.literal("move").executes(ctx -> open(() -> new dev.landofif.tacklebox.hud.HudMover(null))));
    }

    private static int open(Supplier<Screen> screen) {
        pendingScreen = screen.get();
        return 1;
    }
}
