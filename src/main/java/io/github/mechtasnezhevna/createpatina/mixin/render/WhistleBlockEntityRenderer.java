package io.github.mechtasnezhevna.createpatina.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.decoration.steamWhistle.WhistleBlock.WhistleSize;
import com.simibubi.create.content.decoration.steamWhistle.WhistleBlockEntity;
import com.simibubi.create.content.decoration.steamWhistle.WhistleSoundInstance;
import io.github.mechtasnezhevna.createpatina.sound.PatinaSoundEvents;
import io.github.mechtasnezhevna.createpatina.sound.PatinaWhistleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Routes ordinary (on-tank) steam whistle sounds of weathered whistles to stage-specific
 * Patina events.
 *
 * <p>Create's {@code WhistleBlockEntity.tickAudio} constructs {@code new WhistleSoundInstance(size, pos)}
 * and plays {@code AllSoundEvents.WHISTLE_CHIFF}. Both the sustained whistle and the chiff are
 * intercepted: a weathered or waxed-weathered whistle uses the Patina event for its stage when
 * one exists, otherwise Create's event remains in use.</p>
 */
@Mixin(value = WhistleBlockEntity.class, remap = false)
public class WhistleBlockEntityRenderer {

    @WrapOperation(
            method = "tickAudio",
            at = @At(
                    value = "NEW",
                    target = "com/simibubi/create/content/decoration/steamWhistle/WhistleSoundInstance"
            )
    )
    private WhistleSoundInstance patina$whistleInstance(WhistleSize size, BlockPos pos,
                                                       Operation<WhistleSoundInstance> original) {
        String stage = patina$stage((WhistleBlockEntity) (Object) this);
        if (stage == null) {
            return original.call(size, pos);
        }
        PatinaSoundEvents.Role role = switch (size) {
            case SMALL -> PatinaSoundEvents.Role.WHISTLE_HIGH;
            case MEDIUM -> PatinaSoundEvents.Role.WHISTLE;
            case LARGE -> PatinaSoundEvents.Role.WHISTLE_LOW;
        };
        SoundEvent event = PatinaSoundEvents.resolve(stage, role);
        if (event == null) {
            return original.call(size, pos);
        }
        return new PatinaWhistleSoundInstance(size, pos, event);
    }

    @WrapOperation(
            method = "tickAudio",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/AllSoundEvents$SoundEntry;playAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Vec3i;FFZ)V",
                    ordinal = 0
            )
    )
    private void patina$chiff(AllSoundEvents.SoundEntry entry, Level level, Vec3i pos,
                              float volume, float pitch, boolean global,
                              Operation<Void> original) {
        String stage = patina$stage((WhistleBlockEntity) (Object) this);
        if (stage != null) {
            SoundEvent chiff = PatinaSoundEvents.resolve(stage, PatinaSoundEvents.Role.CHIFF);
            if (chiff != null) {
                // Matches SoundEntry.playAt(Level, Vec3i, ...): a positional local sound at the center.
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        chiff, SoundSource.RECORDS, volume, pitch, global);
                return;
            }
        }
        original.call(entry, level, pos, volume, pitch, global);
    }

    private static String patina$stage(WhistleBlockEntity be) {
        return PatinaSoundEvents.stageOf(be.getBlockState().getBlock());
    }
}
