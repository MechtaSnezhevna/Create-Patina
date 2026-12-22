package io.github.mechtasnezhevna.createpatina.mixin;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntry;
import io.github.mechtasnezhevna.createpatina.registry.BlockRegistry;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes Create's steam engine logic treat the Patina weathering steam engine variants as steam
 * engines in {@code getTargetAngle} and {@code tick}.
 *
 * <p>Deliberately named {@code ...PatinaMixin} to stay distinct from
 * {@link SteamEngineBlockEntityMixin}, which overrides {@code isValid} for Patina fluid tanks.
 * Both target the same class and must be listed in {@code createpatina.mixins.json}.</p>
 */
@Mixin(value = SteamEngineBlockEntity.class, remap = false)
public class SteamEngineBlockEntityPatinaMixin {

    @Redirect(
            method = "getTargetAngle",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tterrag/registrate/util/entry/BlockEntry;has(Lnet/minecraft/world/level/block/state/BlockState;)Z"
            ),
            remap = false
    )
    private boolean redirectHasInGetTargetAngle(BlockEntry<?> entry, BlockState state) {
        if (entry == AllBlocks.STEAM_ENGINE) {
            return BlockRegistry.STEAM_ENGINE_SET.has(state);
        }
        return entry.has(state);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tterrag/registrate/util/entry/BlockEntry;has(Lnet/minecraft/world/level/block/state/BlockState;)Z"
            ),
            remap = false
    )
    private boolean redirectHasInTick(BlockEntry<?> entry, BlockState state) {
        if (entry == AllBlocks.STEAM_ENGINE) {
            return BlockRegistry.STEAM_ENGINE_SET.has(state);
        }
        return entry.has(state);
    }
}
