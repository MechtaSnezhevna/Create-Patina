package io.github.mechtasnezhevna.createpatina.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.ArrivalSoundQueue;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import io.github.mechtasnezhevna.createpatina.sound.WhistleStageTracker;
import net.createmod.catnip.data.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Resolves the weathering stage of the first weathered steam whistle in a train's carriages,
 * mirroring {@code ArrivalSoundQueue.getFirstWhistle}, so the manual honk uses the same
 * whistle that decides {@code Train.lowHonk} / {@code Train.honkPitch}.
 */
@Mixin(value = Train.class, remap = false)
public class TrainWhistleStageMixin {

    @WrapOperation(
            method = "determineHonk",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/content/trains/entity/ArrivalSoundQueue;getFirstWhistle(Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;)Lnet/createmod/catnip/data/Pair;"
            )
    )
    private Pair<Boolean, Integer> patina$trackWhistleStage(
            ArrivalSoundQueue queue, CarriageContraptionEntity entity,
            Operation<Pair<Boolean, Integer>> original) {
        Pair<Boolean, Integer> result = original.call(queue, entity);
        WhistleStageTracker.clear();
        if (result != null && entity != null) {
            String stage = WhistleStageTracker.findStage((Train) (Object) this, queue, entity);
            WhistleStageTracker.set(stage);
        }
        return result;
    }
}
