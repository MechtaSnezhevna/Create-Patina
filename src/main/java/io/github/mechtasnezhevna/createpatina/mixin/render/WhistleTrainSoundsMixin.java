package io.github.mechtasnezhevna.createpatina.mixin.render;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageSounds;
import io.github.mechtasnezhevna.createpatina.sound.PatinaSoundEvents;
import io.github.mechtasnezhevna.createpatina.sound.WhistleStageTracker;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Redirects the manual honk of weathered steam whistles to the Patina stage events.
 *
 * <p>Create's {@code CarriageSounds.tick} picks one of the manual entries:
 * {@code WHISTLE_TRAIN_MANUAL_END} / {@code WHISTLE_TRAIN_MANUAL_LOW_END} for the end sample
 * and {@code WHISTLE_TRAIN_MANUAL} / {@code WHISTLE_TRAIN_MANUAL_LOW} for the loop. Each pick
 * is a ternary on {@code Train.lowHonk}, with a separate GETSTATIC per branch. MixinExtras'
 * {@code @WrapOperation} rejects GETSTATIC as an injection point, so vanilla {@code @Redirect}
 * is used; the weathered stage is resolved from the carriage entity passed to {@code tick}.</p>
 */
@Mixin(value = CarriageSounds.class, remap = false)
public abstract class WhistleTrainSoundsMixin {

    @Redirect(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllSoundEvents;WHISTLE_TRAIN_MANUAL_END:Lcom/simibubi/create/AllSoundEvents$SoundEntry;"
            )
    )
    private AllSoundEvents.SoundEntry patina$manualEnd(
            @Local(argsOnly = true) Carriage.DimensionalCarriageEntity dimensional) {
        return patina$swap(PatinaSoundEvents.Role.MANUAL_END, dimensional);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllSoundEvents;WHISTLE_TRAIN_MANUAL_LOW_END:Lcom/simibubi/create/AllSoundEvents$SoundEntry;"
            )
    )
    private AllSoundEvents.SoundEntry patina$manualLowEnd(
            @Local(argsOnly = true) Carriage.DimensionalCarriageEntity dimensional) {
        return patina$swap(PatinaSoundEvents.Role.MANUAL_LOW_END, dimensional);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllSoundEvents;WHISTLE_TRAIN_MANUAL:Lcom/simibubi/create/AllSoundEvents$SoundEntry;"
            )
    )
    private AllSoundEvents.SoundEntry patina$manual(
            @Local(argsOnly = true) Carriage.DimensionalCarriageEntity dimensional) {
        return patina$swap(PatinaSoundEvents.Role.MANUAL, dimensional);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    opcode = Opcodes.GETSTATIC,
                    target = "Lcom/simibubi/create/AllSoundEvents;WHISTLE_TRAIN_MANUAL_LOW:Lcom/simibubi/create/AllSoundEvents$SoundEntry;"
            )
    )
    private AllSoundEvents.SoundEntry patina$manualLow(
            @Local(argsOnly = true) Carriage.DimensionalCarriageEntity dimensional) {
        return patina$swap(PatinaSoundEvents.Role.MANUAL_LOW, dimensional);
    }

    private static AllSoundEvents.SoundEntry patina$swap(PatinaSoundEvents.Role role,
                                                         Carriage.DimensionalCarriageEntity dimensional) {
        String stage = null;
        if (dimensional != null && dimensional.entity != null && dimensional.entity.get() != null) {
            try {
                stage = WhistleStageTracker.findStage(dimensional.entity.get());
            } catch (Throwable ignored) {
                // never let a sound redirect crash the client
            }
        }
        if (stage == null) {
            return fallback(role);
        }
        return PatinaSoundEvents.entry(stage, role);
    }

    private static AllSoundEvents.SoundEntry fallback(PatinaSoundEvents.Role role) {
        return switch (role) {
            case MANUAL_END -> AllSoundEvents.WHISTLE_TRAIN_MANUAL_END;
            case MANUAL_LOW_END -> AllSoundEvents.WHISTLE_TRAIN_MANUAL_LOW_END;
            case MANUAL -> AllSoundEvents.WHISTLE_TRAIN_MANUAL;
            case MANUAL_LOW -> AllSoundEvents.WHISTLE_TRAIN_MANUAL_LOW;
            default -> null;
        };
    }
}
