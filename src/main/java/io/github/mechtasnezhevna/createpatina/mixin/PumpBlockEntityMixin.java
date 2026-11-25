package io.github.mechtasnezhevna.createpatina.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import io.github.mechtasnezhevna.createpatina.PatinaConfig;
import io.github.mechtasnezhevna.createpatina.util.WeatheringType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Limits how far a weathering Mechanical Pump can push fluids: the pump's head is the maximum
 * height in blocks it can lift, implemented as a per-variant override of Create's pump range
 * (which is what bounds lift height; pressure only affects flow speed). While the penalty is
 * disabled the pump keeps Create's global range.
 */
@Mixin(value = PumpBlockEntity.class, remap = false)
public abstract class PumpBlockEntityMixin {

    @ModifyExpressionValue(
            method = "distributePressureTo",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/fluids/FluidPropagator;getPumpRange()I",
                    remap = false)
    )
    private int createpatina$overridePumpRange(int globalRange) {
        PumpBlockEntity self = (PumpBlockEntity) (Object) this;
        PatinaConfig config = PatinaConfig.CONFIG;
        if (!config.isOxidizedComponentStressPenaltyEnabled()) {
            return globalRange;
        }
        return config.getPumpHead(WeatheringType.fromBlock(self.getBlockState().getBlock()), globalRange);
    }
}
