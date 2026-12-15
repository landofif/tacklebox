package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.SimpleBlockStateModel;
import net.minecraft.client.render.model.json.ModelVariant;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Set;

/**
 * Flat leaves (from fishutils): a client pack cannot override the server pack's 3d leaves, so the loaded leaf models are
 * swapped for flat ones in the mod (tintindex 0 keeps biome colours). Models only rebuild on a resource reload.
 */
public final class FlatLeaves {
    private static final Set<String> KNOWN_LEAVES = Set.of(
            "oak_leaves", "spruce_leaves", "birch_leaves", "jungle_leaves", "acacia_leaves",
            "dark_oak_leaves", "mangrove_leaves", "cherry_leaves", "pale_oak_leaves",
            "azalea_leaves", "flowering_azalea_leaves");

    private FlatLeaves() {}

    public static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelOnLoad().register((model, context) -> {
            if (!TackleboxSettings.get().flatLeaves) {
                return model;
            }
            // no BlockTags.LEAVES: tags arent loaded yet during the startup model bake
            BlockState state = context.state();
            String path = Registries.BLOCK.getId(state.getBlock()).getPath();
            if (!KNOWN_LEAVES.contains(path)) {
                return model;
            }
            return new SimpleBlockStateModel.Unbaked(new ModelVariant(Identifier.of("tacklebox", "block/" + path + "_flat"))).cached();
        }));
    }
}
