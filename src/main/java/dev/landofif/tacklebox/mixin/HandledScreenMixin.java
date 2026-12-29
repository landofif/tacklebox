package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.Hypr;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.landofif.tacklebox.display.PetSale;
import dev.landofif.tacklebox.hud.ServerHud;
import dev.landofif.tacklebox.menu.CompendiumLevels;
import dev.landofif.tacklebox.menu.Locations;
import dev.landofif.tacklebox.menu.QuestRedo;
import dev.landofif.tacklebox.menu.QuestSquares;
import dev.landofif.tacklebox.menu.TackleShop;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.Generic3x3ContainerScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.HopperScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Plain grid menus with no box: the name where the box would put it and no slot boxes. Dropping fishonmc's title glyphs
 * drops its menu art too (util/Glyphs). Furnaces, anvils and the like keep their textures: they carry arrows and buttons.
 */
@Mixin(HandledScreen.class)
abstract class HandledScreenMixin<T extends ScreenHandler> extends Screen {
    @Shadow
    protected int x;
    @Shadow
    protected int y;
    @Shadow
    protected int backgroundWidth;
    @Shadow
    protected int backgroundHeight;
    @Shadow
    @Final
    protected T handler;
    @Shadow
    protected @Nullable Slot focusedSlot;

    private HandledScreenMixin(Text title) {
        super(title);
    }

    @Unique
    private boolean tacklebox$restyled() {
        Object self = this;
        // the auction house pages (title art U+D541-D546) keep the server's chest art
        return TackleboxSettings.get().flatMenus && !title.getString().chars().anyMatch(c -> c >= 0xD541 && c <= 0xD546) && (self instanceof GenericContainerScreen || self instanceof ShulkerBoxScreen || self instanceof HopperScreen
                || self instanceof Generic3x3ContainerScreen || self instanceof InventoryScreen);
    }

    /** Top of your own inventory grid (relative to the panel), or -1 if the screen has none. */
    @Unique
    private int tacklebox$playerGridTop() {
        int top = Integer.MAX_VALUE;
        for (Slot slot : handler.slots) {
            if (slot.inventory instanceof PlayerInventory && slot.getIndex() >= 9 && slot.getIndex() < 36) {
                top = Math.min(top, slot.y);
            }
        }
        return top == Integer.MAX_VALUE ? -1 : top;
    }

    @WrapOperation(method = "renderBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawBackground(Lnet/minecraft/client/gui/DrawContext;FII)V"))
    private void tacklebox$panel(HandledScreen<?> self, DrawContext ctx, float delta, int mouseX, int mouseY, Operation<Void> original) {
        if (!tacklebox$restyled()) {
            original.call(self, ctx, delta, mouseX, mouseY);
            return;
        }
        dev.landofif.tacklebox.display.MenuBackground.draw(ctx, x, y, backgroundWidth, backgroundHeight);
        boolean inventory = self instanceof InventoryScreen;
        if (!inventory) { // the armour slots start at the top of the inventory, so it has no title
            Foe.title(ctx, x, y, Foe.text(Glyphs.menuName(title)));
        }
        int grid = tacklebox$playerGridTop();
        if (grid > 0 && !inventory) {
            ctx.drawTextWithShadow(textRenderer, Foe.text("inventory"), x + 8, y + grid - 11, Hypr.acc());
        }
        if (inventory && client != null && client.player != null) {
            // the player preview and the crafting arrow were part of the texture
            InventoryScreen.drawEntity(ctx, x + 26, y + 8, x + 75, y + 78, 30, 0.0625F, mouseX, mouseY, client.player);
            ctx.drawCenteredTextWithShadow(textRenderer, Foe.text("→"), x + 143, y + 32, Foe.DIM);
        }
    }

    /** Flat quest buttons: a /quests coloured block is drawn as a square of its colour, not the block. */
    @Inject(method = "drawSlot", at = @At("HEAD"), cancellable = true)
    private void tacklebox$questSquare(DrawContext ctx, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (QuestSquares.flat(this, slot)) {
            ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, QuestSquares.color(slot.getStack()));
            ci.cancel();
        }
    }

    /** A pet the store would pay more for than the auction asks: a see-through green square behind its item (setting petProfitMarks). */
    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void tacklebox$profitTint(DrawContext ctx, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (TackleboxSettings.get().petProfitMarks && PetSale.of(slot.getStack()).filter(PetSale.Sale::profitable).isPresent()) {
            ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x6655FF55);
        }
    }

    /** In the /travel chest a place in a frenzy gets a see-through green square behind its item, the fabled event's place a red one. */
    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void tacklebox$travelMark(DrawContext ctx, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (slot.inventory instanceof PlayerInventory || slot.getStack().isEmpty()) {
            return;
        }
        int mark = Locations.mark(slot.getStack().getName().getString(), ServerHud.fabledPlace());
        NbtComponent data = mark != 0 ? slot.getStack().get(DataComponentTypes.CUSTOM_DATA) : null;
        if (data != null && Locations.isTravelItem(data.copyNbt())) {
            ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x88000000 | (mark & 0xFFFFFF));
        }
    }

    /** In the tackle shop an item you have not bought yet gets a green square behind it (setting tackleShopMarks). */
    @Inject(method = "drawSlots", at = @At("HEAD"))
    private void tacklebox$tackleShopMarks(DrawContext ctx, int mouseX, int mouseY, CallbackInfo ci) {
        if (!TackleboxSettings.get().tackleShopMarks || !TackleShop.isShop(getTitle())) {
            return;
        }
        for (Slot slot : handler.slots) {
            if (!(slot.inventory instanceof PlayerInventory) && TackleShop.unbought(slot.getStack())) {
                ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, TackleShop.MARK);
            }
        }
    }

    /**
     * In the fish compendium each location shows its level where a stack count goes (setting compendiumLevels). Drawn as
     * plain text on vanilla's spot, not with drawStackOverlay: FOE+ replaces the stack count there and drops a text handed to it.
     */
    @Inject(method = "drawSlots", at = @At("TAIL"))
    private void tacklebox$compendiumLevels(DrawContext ctx, int mouseX, int mouseY, CallbackInfo ci) {
        if (!TackleboxSettings.get().compendiumLevels) {
            return;
        }
        for (Slot slot : handler.slots) {
            CompendiumLevels.Level level = slot.inventory instanceof PlayerInventory ? null : CompendiumLevels.of(slot.getStack());
            if (level != null) {
                String n = String.valueOf(level.level());
                ctx.drawText(textRenderer, n, slot.x + 17 - textRenderer.getWidth(n), slot.y + 9, 0xFFFFFFFF, true);
            }
        }
    }

    /** The item search: a see-through green square behind every item that matches (screen/ItemSearchBar). */
    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void tacklebox$searchMark(DrawContext ctx, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        dev.landofif.tacklebox.screen.ItemSearchBar.mark(ctx, this, slot);
    }

    /**
     * In /quests the quest items are remembered, and the difficulty and tier the clicked quest had get a red outline.
     */
    @Inject(method = "drawSlots", at = @At("TAIL"))
    private void tacklebox$questRedo(DrawContext ctx, int mouseX, int mouseY, CallbackInfo ci) {
        if (!"quests".equals(Glyphs.menuName(getTitle()))) {
            return;
        }
        for (Slot slot : handler.slots) {
            if (slot.inventory instanceof PlayerInventory || slot.getStack().isEmpty()) {
                continue;
            }
            String name = slot.getStack().getName().getString();
            List<Text> lore = slot.getStack().getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT).lines();
            QuestRedo.see(QuestRedo.number(name, slot.id), lore);
            if (QuestRedo.marks(name, lore)) {
                ctx.drawStrokedRectangle(slot.x - 1, slot.y - 1, 18, 18, 0xFFFF5555);
            }
        }
    }

    @Inject(method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V", at = @At("HEAD"))
    private void tacklebox$questClick(Slot slot, int slotId, int button, SlotActionType action, CallbackInfo ci) {
        if (slot == null || slot.inventory instanceof PlayerInventory || slot.getStack().isEmpty() || !"quests".equals(Glyphs.menuName(getTitle()))) {
            return;
        }
        QuestRedo.click(QuestRedo.number(slot.getStack().getName().getString(), slot.id),
                slot.getStack().getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT).lines());
    }

    /** The title and the "inventory" label are drawn in the box now. */
    @WrapOperation(method = "renderMain", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawForeground(Lnet/minecraft/client/gui/DrawContext;II)V"))
    private void tacklebox$noForeground(HandledScreen<?> self, DrawContext ctx, int mouseX, int mouseY, Operation<Void> original) {
        if (!tacklebox$restyled()) {
            original.call(self, ctx, mouseX, mouseY);
        }
    }
}
