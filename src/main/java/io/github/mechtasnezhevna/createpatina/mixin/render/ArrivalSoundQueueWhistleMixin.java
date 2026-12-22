package io.github.mechtasnezhevna.createpatina.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.decoration.steamWhistle.WhistleBlock;
import com.simibubi.create.content.trains.entity.ArrivalSoundQueue;
import io.github.mechtasnezhevna.createpatina.sound.PatinaSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Train-triggered whistle routing for weathered steam whistles.
 *
 * <p>{@code ArrivalSoundQueue.play} plays {@code WHISTLE_TRAIN} or {@code WHISTLE_TRAIN_LOW}
 * with a pitch derived from the block entity's {@code Pitch} NBT. We remember the stage of the
 * weathered whistle being played for the duration of the call and swap the event; pitch and
 * volume are untouched.</p>
 */
@Mixin(value = ArrivalSoundQueue.class, remap = false)
public class ArrivalSoundQueueWhistleMixin {

    @Unique
    private static final ThreadLocal<String> PATINA_STAGE = new ThreadLocal<>();

    @Inject(method = "play", at = @At("HEAD"))
    private static void patina$rememberStage(
            com.simibubi.create.content.trains.entity.CarriageContraptionEntity entity,
            StructureBlockInfo info, CallbackInfo ci) {
        PATINA_STAGE.remove();
        if (info == null) {
            return;
        }
        BlockState state = info.state();
        if (state.getBlock() instanceof WhistleBlock) {
            String stage = PatinaSoundEvents.stageOf(state.getBlock());
            if (stage != null) {
                PATINA_STAGE.set(stage);
            }
        }
    }

    @Inject(method = "play", at = @At("RETURN"))
    private static void patina$clearStage(
            com.simibubi.create.content.trains.entity.CarriageContraptionEntity entity,
            StructureBlockInfo info, CallbackInfo ci) {
        PATINA_STAGE.remove();
    }

    /**
     * {@code play} calls {@code getMainEvent()} twice: once for the haunted bell (ordinal 0)
     * and once for the whistle ternary (ordinal 1). Only the second one is rewritten.
     */
    @WrapOperation(
            method = "play",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/AllSoundEvents$SoundEntry;getMainEvent()Lnet/minecraft/sounds/SoundEvent;",
                    ordinal = 1
            )
    )
    private static SoundEvent patina$whistle(AllSoundEvents.SoundEntry entry, Operation<SoundEvent> original) {
        String stage = PATINA_STAGE.get();
        if (stage == null) {
            return original.call(entry);
        }
        boolean low = entry == AllSoundEvents.WHISTLE_TRAIN_LOW;
        PatinaSoundEvents.Role role = low
                ? PatinaSoundEvents.Role.TRAIN_LOW
                : PatinaSoundEvents.Role.TRAIN;
        return PatinaSoundEvents.resolve(stage, role);
    }
}
