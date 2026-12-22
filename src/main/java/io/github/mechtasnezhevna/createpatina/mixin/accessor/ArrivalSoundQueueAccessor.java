package io.github.mechtasnezhevna.createpatina.mixin.accessor;

import com.google.common.collect.Multimap;
import com.simibubi.create.content.trains.entity.ArrivalSoundQueue;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes {@code ArrivalSoundQueue.sources}, which is package-private in Create. */
@Mixin(value = ArrivalSoundQueue.class, remap = false)
public interface ArrivalSoundQueueAccessor {

    @Accessor(value = "sources", remap = false)
    Multimap<Integer, BlockPos> createpatina$getSources();
}
