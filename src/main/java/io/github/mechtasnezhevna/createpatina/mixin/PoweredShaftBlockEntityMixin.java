package io.github.mechtasnezhevna.createpatina.mixin;

import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the Steam Engine's {@code capacityKey} fresh on {@link PoweredShaftBlockEntity}.
 * <p>
 * Create only refreshes {@code capacityKey} inside {@code update()} when the engine's efficiency or
 * rotation direction changed, so a weathering Steam Engine that stays at a stable boiler level keeps
 * driving the shaft with its old (unaffected) capacity forever. Because the weathering variants are
 * distinct blocks with config-driven capacities, the stored key must follow the actual block, and the
 * kinetic network must be told about the change even when efficiency and direction did not move.
 */
@Mixin(value = PoweredShaftBlockEntity.class, remap = false)
public abstract class PoweredShaftBlockEntityMixin {

    @Inject(method = "update", at = @At("HEAD"))
    private void createpatina$refreshEngineCapacityKey(BlockPos sourcePos, int direction, float efficiency, CallbackInfo ci) {
        PoweredShaftBlockEntity self = (PoweredShaftBlockEntity) (Object) this;
        if (self.getLevel() == null) {
            return;
        }
        Block newKey = self.getLevel().getBlockState(sourcePos).getBlock();
        if (newKey == self.capacityKey) {
            return;
        }
        self.capacityKey = newKey;
        // update() early-returns when efficiency and direction are unchanged, skipping the network
        // recalculation; trigger it here so a weathering stage change applies to the network at once.
        if (Mth.equal(efficiency, self.engineEfficiency) && self.movementDirection == direction) {
            self.updateGeneratedRotation();
        }
    }
}
